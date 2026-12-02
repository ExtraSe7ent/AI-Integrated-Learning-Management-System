package vn.edu.vju.lms.dao.impl;

import java.util.Collection;
import java.util.List;
import org.springframework.stereotype.Repository;
import vn.edu.vju.lms.common.dao.HibernateGenericDao;
import vn.edu.vju.lms.dao.ICourseDao;
import vn.edu.vju.lms.entity.Course;

@Repository
public class CourseDaoImpl extends HibernateGenericDao<String, Course> implements ICourseDao {

    public CourseDaoImpl() {
        super(Course.class);
    }

    @Override
    public List<Course> findByLecturer(String value) {
        return where("lecturerId", value, "e.code");
    }

    @Override
    public List<Course> findByLeader(String value) {
        return where("leaderId", value, "e.code");
    }

    @Override
    public List<Course> findBySemester(String value) {
        return where("semester", value, "e.code");
    }

    @Override
    public List<Course> findByIds(Collection<String> values) {
        return whereIn("id", values);
    }
}
