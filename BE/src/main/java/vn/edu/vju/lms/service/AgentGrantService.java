package vn.edu.vju.lms.service;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.vju.lms.common.exception.BusinessRuleException;
import vn.edu.vju.lms.common.exception.ForbiddenOperationException;
import vn.edu.vju.lms.common.exception.ResourceNotFoundException;
import vn.edu.vju.lms.config.LmsProperties;
import vn.edu.vju.lms.dao.IAgentClientDao;
import vn.edu.vju.lms.dao.IAgentGrantDao;
import vn.edu.vju.lms.dao.IUserAccountDao;
import vn.edu.vju.lms.crypto.AesService;
import vn.edu.vju.lms.entity.AgentClient;
import vn.edu.vju.lms.entity.AgentGrant;
import vn.edu.vju.lms.entity.UserAccount;
import vn.edu.vju.lms.security.JwtService;
import vn.edu.vju.lms.security.Role;

/**
 * The durable record of which AI applications a lecturer connected. The MCP service holds no connection state of its
 * own: it can restart, sleep or move without anyone reconnecting. A grant expires after lms.mcp.grant-idle-days
 * without a refresh (the window slides forward on every refresh); the account's current role and status are checked
 * every time the grant is used, so disabling a lecturer cuts every connection immediately.
 */
@Service
public class AgentGrantService {

    public record GrantView(String id, String userId, String clientId, String clientName, List<String> scopes,
            long createdAt, long expiresAt) { }

    /** backendToken is a short-lived LMS login for the grant's lecturer; it never leaves the MCP service. */
    public record Session(String userId, String clientId, List<String> scopes, long expiresAt, String backendToken) { }

    public record Rotated(String grantId, String userId, String clientId, List<String> scopes, long expiresAt) { }

    private static final Pattern CLIENT_ID = Pattern.compile("[A-Za-z0-9_.:-]{1,128}");
    private static final Pattern GRANT_ID = Pattern.compile("[A-Za-z0-9_-]{1,64}");
    private static final Pattern SCOPE = Pattern.compile("[a-z]{2,20}:[a-z]{2,20}");
    private static final Pattern HASH = Pattern.compile("[0-9a-f]{64}");
    private static final int MAX_CLIENTS = 1000;
    private static final int MAX_GRANTS = 1000;
    private static final int MAX_GRANTS_PER_USER = 50;
    private static final int MAX_METADATA = 16000;
    private static final long UNUSED_CLIENT_SECONDS = 86400;
    private static final long REFRESH_GRACE_SECONDS = 60;
    private static final long TOUCH_EVERY_SECONDS = 60;
    private static final Duration SESSION_TOKEN_TTL = Duration.ofMinutes(10);

    private final IAgentClientDao clientDao;
    private final IAgentGrantDao grantDao;
    private final IUserAccountDao userDao;
    private final JwtService jwtService;
    private final AesService aesService;
    private final LmsProperties properties;
    private final SecureRandom random = new SecureRandom();

    public AgentGrantService(IAgentClientDao clientDao, IAgentGrantDao grantDao, IUserAccountDao userDao,
            JwtService jwtService, AesService aesService, LmsProperties properties) {
        this.clientDao = clientDao;
        this.grantDao = grantDao;
        this.userDao = userDao;
        this.jwtService = jwtService;
        this.aesService = aesService;
        this.properties = properties;
    }

    @Transactional
    public void registerClient(String clientId, String metadata) {
        if (clientId == null || !CLIENT_ID.matcher(clientId).matches() || metadata == null || metadata.length() > MAX_METADATA) {
            throw new BusinessRuleException("Đăng ký ứng dụng không hợp lệ.");
        }
        purge(now());
        if (clientDao.count() >= MAX_CLIENTS) {
            throw new BusinessRuleException("Quá nhiều ứng dụng đang đăng ký. Thử lại sau.");
        }
        if (clientDao.findById(clientId).isPresent()) {
            throw new BusinessRuleException("Ứng dụng đã được đăng ký.");
        }
        AgentClient client = new AgentClient();
        client.setId(clientId);
        client.setMetadata(aesService.encrypt(metadata));
        client.setCreatedAt(now());
        clientDao.persist(client);
    }

    @Transactional(readOnly = true)
    public Optional<String> client(String clientId) {
        return clientDao.findById(clientId).map(AgentClient::getMetadata).map(aesService::decrypt);
    }

    @Transactional
    public GrantView createGrant(String userId, String clientId, String clientName, List<String> scopes, String refreshHash) {
        if (clientId == null || !CLIENT_ID.matcher(clientId).matches() || !validScopes(scopes)
                || refreshHash == null || !HASH.matcher(refreshHash).matches()) {
            throw new BusinessRuleException("Yêu cầu cấp quyền không hợp lệ.");
        }
        UserAccount user = userDao.findById(String.valueOf(userId)).filter(AgentGrantService::mayConnect)
                .orElseThrow(() -> new ForbiddenOperationException("Chỉ giảng viên hoặc Trưởng nhóm học phần đang hoạt động được kết nối."));
        if (clientDao.findById(clientId).isEmpty()) {
            throw new ResourceNotFoundException("Ứng dụng chưa đăng ký.");
        }
        long now = now();
        purge(now);
        if (grantDao.count() >= MAX_GRANTS) {
            throw new BusinessRuleException("Quá nhiều kết nối đang hoạt động. Thử lại sau.");
        }
        List<AgentGrant> mine = grantDao.findByUser(user.getId());
        for (int i = 0; i <= mine.size() - MAX_GRANTS_PER_USER; i++) {
            grantDao.remove(mine.get(i));
        }
        AgentGrant grant = new AgentGrant();
        grant.setId(token());
        grant.setUserId(user.getId());
        grant.setClientId(clientId);
        grant.setClientName(name(clientName));
        grant.setScopes(String.join(" ", scopes));
        grant.setRefreshHash(refreshHash);
        grant.setCreatedAt(now);
        grant.setExpiresAt(now + idleSeconds());
        grantDao.persist(grant);
        return view(grant);
    }

    /** Empty when the grant is unknown, revoked, idle past its expiry, or its lecturer may no longer connect. */
    @Transactional
    public Optional<Session> session(String grantId) {
        return live(grantId).flatMap(grant -> userDao.findById(grant.getUserId()).filter(AgentGrantService::mayConnect).map(user -> {
            long now = now();
            if (grant.getLastUsedAt() == null || now - grant.getLastUsedAt() >= TOUCH_EVERY_SECONDS) {
                grant.setLastUsedAt(now);
            }
            return new Session(grant.getUserId(), grant.getClientId(), scopes(grant), grant.getExpiresAt(),
                    jwtService.issue(user.getId(), SESSION_TOKEN_TTL));
        }));
    }

    /**
     * Replaces the refresh token and slides the idle window. Empty when the token is unknown, stale or for another
     * client. requestedScopes (may be null) can narrow the access scopes of the answer but never widen the grant.
     */
    @Transactional
    public Optional<Rotated> rotate(String refreshHash, String newRefreshHash, String clientId, List<String> requestedScopes) {
        if (refreshHash == null || newRefreshHash == null || !HASH.matcher(refreshHash).matches()
                || !HASH.matcher(newRefreshHash).matches() || clientId == null) {
            return Optional.empty();
        }
        long now = now();
        return grantDao.findByRefreshHashForUpdate(refreshHash)
                .filter(grant -> grant.getExpiresAt() > now && grant.getClientId().equals(clientId))
                .filter(grant -> refreshHash.equals(grant.getRefreshHash())
                        || (refreshHash.equals(grant.getPrevRefreshHash()) && grant.getPrevValidUntil() != null && grant.getPrevValidUntil() > now))
                .flatMap(grant -> userDao.findById(grant.getUserId()).filter(AgentGrantService::mayConnect).map(user -> {
                    if (requestedScopes != null && !scopes(grant).containsAll(requestedScopes)) {
                        throw new BusinessRuleException("Không thể mở rộng quyền đã cấp.");
                    }
                    if (refreshHash.equals(grant.getRefreshHash())) {
                        grant.setPrevRefreshHash(grant.getRefreshHash());
                        grant.setPrevValidUntil(now + REFRESH_GRACE_SECONDS);
                    }
                    grant.setRefreshHash(newRefreshHash);
                    grant.setExpiresAt(now + idleSeconds());
                    grant.setLastUsedAt(now);
                    return new Rotated(grant.getId(), grant.getUserId(), grant.getClientId(),
                            requestedScopes == null || requestedScopes.isEmpty() ? scopes(grant) : requestedScopes, grant.getExpiresAt());
                }));
    }

    @Transactional(readOnly = true)
    public List<GrantView> grantsOf(String userId) {
        long now = now();
        return grantDao.findByUser(userId).stream().filter(g -> g.getExpiresAt() > now).map(AgentGrantService::view).toList();
    }

    @Transactional
    public boolean revokeForUser(String grantId, String userId) {
        return grantId != null && GRANT_ID.matcher(grantId).matches() && grantDao.findById(grantId)
                .filter(grant -> grant.getUserId().equals(userId)).map(grant -> { grantDao.remove(grant); return true; }).orElse(false);
    }

    @Transactional
    public int revokeAllForUser(String userId) {
        List<AgentGrant> mine = grantDao.findByUser(userId);
        mine.forEach(grantDao::remove);
        return mine.size();
    }

    /** RFC 7009 revocation by the application itself: only its own grants, by grant id or by refresh token. */
    @Transactional
    public boolean revokeForClient(String grantId, String refreshHash, String clientId) {
        Optional<AgentGrant> found = grantId != null && GRANT_ID.matcher(grantId).matches() ? grantDao.findById(grantId)
                : refreshHash != null && HASH.matcher(refreshHash).matches() ? grantDao.findByRefreshHashForUpdate(refreshHash)
                : Optional.empty();
        return found.filter(grant -> grant.getClientId().equals(clientId)).map(grant -> { grantDao.remove(grant); return true; }).orElse(false);
    }

    private Optional<AgentGrant> live(String grantId) {
        if (grantId == null || !GRANT_ID.matcher(grantId).matches()) {
            return Optional.empty();
        }
        long now = now();
        return grantDao.findById(grantId).filter(grant -> grant.getExpiresAt() > now);
    }

    private void purge(long now) {
        grantDao.deleteExpired(now);
        clientDao.deleteUnusedCreatedBefore(now - UNUSED_CLIENT_SECONDS);
    }

    private static boolean mayConnect(UserAccount user) {
        return user.isActive() && !user.isMustChange() && (user.getRole() == Role.LECTURER || user.getRole() == Role.COURSE_LEADER);
    }

    private static boolean validScopes(List<String> scopes) {
        return scopes != null && !scopes.isEmpty() && scopes.size() <= 8 && scopes.stream().allMatch(s -> s != null && SCOPE.matcher(s).matches());
    }

    private static String name(String clientName) {
        String trimmed = clientName == null ? "" : clientName.strip();
        return trimmed.isEmpty() ? "Ứng dụng AI" : trimmed.substring(0, Math.min(200, trimmed.length()));
    }

    private static List<String> scopes(AgentGrant grant) {
        return List.of(grant.getScopes().split(" "));
    }

    private static GrantView view(AgentGrant grant) {
        return new GrantView(grant.getId(), grant.getUserId(), grant.getClientId(), grant.getClientName(), scopes(grant),
                grant.getCreatedAt(), grant.getExpiresAt());
    }

    private long idleSeconds() {
        return Math.max(1, properties.getMcp().getGrantIdleDays()) * 86400;
    }

    private String token() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static long now() {
        return Instant.now().getEpochSecond();
    }
}
