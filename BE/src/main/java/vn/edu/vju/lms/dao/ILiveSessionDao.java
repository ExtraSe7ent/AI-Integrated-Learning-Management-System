package vn.edu.vju.lms.dao;

import java.util.List;
import java.util.Optional;
import vn.edu.vju.lms.common.dao.IGenericDao;
import vn.edu.vju.lms.entity.LiveSession;

public interface ILiveSessionDao extends IGenericDao<String, LiveSession> {

    List<LiveSession> findByCreator(String value);

    Optional<LiveSession> findByCode(String value);

    List<LiveSession> findByCourse(String value);
}
