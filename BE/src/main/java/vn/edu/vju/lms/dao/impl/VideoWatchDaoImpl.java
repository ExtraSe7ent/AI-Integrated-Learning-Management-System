package vn.edu.vju.lms.dao.impl;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Repository;
import vn.edu.vju.lms.common.dao.HibernateGenericDao;
import vn.edu.vju.lms.dao.IVideoWatchDao;
import vn.edu.vju.lms.entity.VideoWatch;

@Repository
public class VideoWatchDaoImpl extends HibernateGenericDao<String, VideoWatch> implements IVideoWatchDao {

    public VideoWatchDaoImpl() {
        super(VideoWatch.class);
    }

    @Override
    public Optional<VideoWatch> find(String referenceId, String studentId) {
        return single("SELECT e FROM VideoWatch e WHERE e.referenceId = :ref AND e.studentId = :student",
                Map.of("ref", referenceId, "student", studentId));
    }

    @Override
    public List<VideoWatch> findByLessonAndStudent(String lessonId, String studentId) {
        return list("SELECT e FROM VideoWatch e WHERE e.lessonId = :lesson AND e.studentId = :student",
                Map.of("lesson", lessonId, "student", studentId));
    }

    @Override
    public void deleteByReference(String referenceId) {
        entityManager.createQuery("DELETE FROM VideoWatch e WHERE e.referenceId = :ref")
                .setParameter("ref", referenceId).executeUpdate();
    }
}
