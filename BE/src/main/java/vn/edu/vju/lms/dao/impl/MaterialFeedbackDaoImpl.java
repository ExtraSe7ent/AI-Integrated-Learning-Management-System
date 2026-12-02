package vn.edu.vju.lms.dao.impl;

import java.util.List;
import org.springframework.stereotype.Repository;
import vn.edu.vju.lms.common.dao.HibernateGenericDao;
import vn.edu.vju.lms.dao.IMaterialFeedbackDao;
import vn.edu.vju.lms.entity.MaterialFeedback;

@Repository
public class MaterialFeedbackDaoImpl extends HibernateGenericDao<String, MaterialFeedback> implements IMaterialFeedbackDao {

    public MaterialFeedbackDaoImpl() {
        super(MaterialFeedback.class);
    }

    @Override
    public List<MaterialFeedback> findByCourse(String value) {
        return where("courseId", value, "e.createdAt DESC");
    }

    @Override
    public List<MaterialFeedback> findByLesson(String value) {
        return where("lessonId", value, "e.createdAt DESC");
    }

    @Override
    public List<MaterialFeedback> findByLeader(String value) {
        return where("leaderId", value, "e.createdAt DESC");
    }

    @Override
    public List<MaterialFeedback> findByLecturer(String value) {
        return where("lecturerId", value, "e.createdAt DESC");
    }
}
