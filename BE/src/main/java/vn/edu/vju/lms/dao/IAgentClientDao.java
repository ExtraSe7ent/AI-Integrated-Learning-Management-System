package vn.edu.vju.lms.dao;

import vn.edu.vju.lms.common.dao.IGenericDao;
import vn.edu.vju.lms.entity.AgentClient;

public interface IAgentClientDao extends IGenericDao<String, AgentClient> {

    /** Registrations nobody completed a connection with. */
    int deleteUnusedCreatedBefore(long epochSeconds);
}
