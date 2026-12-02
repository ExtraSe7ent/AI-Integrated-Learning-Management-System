package vn.edu.vju.lms.dao.impl;

import java.util.List;
import org.springframework.stereotype.Repository;
import vn.edu.vju.lms.common.dao.HibernateGenericDao;
import vn.edu.vju.lms.dao.ILessonReviewDao;
import vn.edu.vju.lms.entity.LessonReview;

@Repository
public class LessonReviewDaoImpl extends HibernateGenericDao<String, LessonReview> implements ILessonReviewDao {

    public LessonReviewDaoImpl() {
        super(LessonReview.class);
    }

    @Override
    public List<LessonReview> findByLeader(String value) {
        return where("leaderId", value, null);
    }
}
