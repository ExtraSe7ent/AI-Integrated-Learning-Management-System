package vn.edu.vju.lms.dao;

import java.util.List;
import java.util.Optional;
import vn.edu.vju.lms.common.dao.IGenericDao;
import vn.edu.vju.lms.entity.AgentGrant;

public interface IAgentGrantDao extends IGenericDao<String, AgentGrant> {

    /** Row-locked so two refreshes with one token cannot both rotate it unseen. Matches the current or previous hash. */
    Optional<AgentGrant> findByRefreshHashForUpdate(String refreshHash);

    /** Oldest first. */
    List<AgentGrant> findByUser(String userId);

    int deleteExpired(long epochSeconds);
}
