package vn.edu.vju.lms.dao.impl;

import org.springframework.stereotype.Repository;
import vn.edu.vju.lms.common.dao.HibernateGenericDao;
import vn.edu.vju.lms.dao.IAgentClientDao;
import vn.edu.vju.lms.entity.AgentClient;

@Repository
public class AgentClientDaoImpl extends HibernateGenericDao<String, AgentClient> implements IAgentClientDao {

    public AgentClientDaoImpl() {
        super(AgentClient.class);
    }

    @Override
    public int deleteUnusedCreatedBefore(long cutoff) {
        return entityManager.createQuery("DELETE FROM AgentClient c WHERE c.createdAt < :cutoff"
                        + " AND NOT EXISTS (SELECT g.id FROM AgentGrant g WHERE g.clientId = c.id)")
                .setParameter("cutoff", cutoff).executeUpdate();
    }
}
