package vn.edu.vju.lms.dao.impl;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Repository;
import vn.edu.vju.lms.common.dao.HibernateGenericDao;
import vn.edu.vju.lms.dao.IAgentGrantDao;
import vn.edu.vju.lms.entity.AgentGrant;

@Repository
public class AgentGrantDaoImpl extends HibernateGenericDao<String, AgentGrant> implements IAgentGrantDao {

    public AgentGrantDaoImpl() {
        super(AgentGrant.class);
    }

    @Override
    public Optional<AgentGrant> findByRefreshHashForUpdate(String refreshHash) {
        entityManager.flush();
        return entityManager.createQuery("SELECT g FROM AgentGrant g WHERE g.refreshHash = :h OR g.prevRefreshHash = :h",
                        AgentGrant.class)
                .setParameter("h", refreshHash).setMaxResults(1).setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .getResultList().stream().findFirst();
    }

    @Override
    public List<AgentGrant> findByUser(String userId) {
        return list("SELECT g FROM AgentGrant g WHERE g.userId = :userId ORDER BY g.createdAt, g.id", Map.of("userId", userId));
    }

    @Override
    public int deleteExpired(long epochSeconds) {
        return entityManager.createQuery("DELETE FROM AgentGrant g WHERE g.expiresAt <= :t")
                .setParameter("t", epochSeconds).executeUpdate();
    }
}
