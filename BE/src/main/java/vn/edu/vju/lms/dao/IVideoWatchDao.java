package vn.edu.vju.lms.dao;

import java.util.List;
import java.util.Optional;
import vn.edu.vju.lms.common.dao.IGenericDao;
import vn.edu.vju.lms.entity.VideoWatch;

public interface IVideoWatchDao extends IGenericDao<String, VideoWatch> {

    Optional<VideoWatch> find(String referenceId, String studentId);

    List<VideoWatch> findByLessonAndStudent(String lessonId, String studentId);

    void deleteByReference(String referenceId);
}
