package vn.edu.vju.lms.dao.impl;

import java.util.Collection;
import java.util.List;
import org.springframework.stereotype.Repository;
import vn.edu.vju.lms.common.dao.HibernateGenericDao;
import vn.edu.vju.lms.dao.ICourseScheduleDao;
import vn.edu.vju.lms.entity.CourseSchedule;

@Repository
public class CourseScheduleDaoImpl extends HibernateGenericDao<String, CourseSchedule> implements ICourseScheduleDao {

    public CourseScheduleDaoImpl() {
        super(CourseSchedule.class);
    }

    @Override
    public List<CourseSchedule> findByCourse(String value) {
        return where("courseId", value, "e.startAt");
    }

    @Override
    public List<CourseSchedule> findByCourses(Collection<String> values) {
        return whereIn("courseId", values);
    }
}
