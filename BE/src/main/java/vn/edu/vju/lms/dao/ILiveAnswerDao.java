package vn.edu.vju.lms.dao;

import java.util.List;
import vn.edu.vju.lms.common.dao.IGenericDao;
import vn.edu.vju.lms.entity.LiveAnswer;

public interface ILiveAnswerDao extends IGenericDao<String, LiveAnswer> {

    List<LiveAnswer> findBySession(String value);
}
