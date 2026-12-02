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
    public List<AgentGrant> findByUser(String userId) {
        return list("SELECT g FROM AgentGrant g WHERE g.userId = :userId ORDER BY g.createdAt", Map.of("userId", userId));
    }

    @Override
    public Optional<AgentGrant> findByRefreshHashForUpdate(String refreshHash) {
        return entityManager.createQuery("SELECT g FROM AgentGrant g WHERE g.refreshHash = :hash OR g.prevRefreshHash = :hash",
                        AgentGrant.class)
                .setParameter("hash", refreshHash)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .setMaxResults(1)
                .getResultStream().findFirst();
    }

    @Override
    public int deleteExpired(long now) {
        return entityManager.createQuery("DELETE FROM AgentGrant g WHERE g.expiresAt <= :now")
                .setParameter("now", now).executeUpdate();
    }
}
