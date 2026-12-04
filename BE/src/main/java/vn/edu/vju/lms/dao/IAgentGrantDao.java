package vn.edu.vju.lms.dao;

import java.util.List;
import java.util.Optional;
import vn.edu.vju.lms.common.dao.IGenericDao;
import vn.edu.vju.lms.entity.AgentGrant;

public interface IAgentGrantDao extends IGenericDao<String, AgentGrant> {

    /** Oldest first. */
    List<AgentGrant> findByUser(String userId);

    /** The grant whose current or previous refresh hash matches, row-locked so two refreshes cannot both win. */
    Optional<AgentGrant> findByRefreshHashForUpdate(String refreshHash);

    int deleteExpired(long now);
}
