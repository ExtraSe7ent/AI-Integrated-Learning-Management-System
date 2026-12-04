package vn.edu.vju.lms.dao;

import java.util.List;
import vn.edu.vju.lms.common.dao.IGenericDao;
import vn.edu.vju.lms.entity.LessonReview;

public interface ILessonReviewDao extends IGenericDao<String, LessonReview> {

    List<LessonReview> findByLeader(String value);
}
