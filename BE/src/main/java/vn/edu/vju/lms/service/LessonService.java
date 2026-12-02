package vn.edu.vju.lms.service;

import java.util.List;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;
import vn.edu.vju.lms.wrapper.LessonWrappers.LessonDetail;
import vn.edu.vju.lms.wrapper.LessonWrappers.LessonItem;
import vn.edu.vju.lms.wrapper.LessonWrappers.LessonStudentRow;
import vn.edu.vju.lms.wrapper.LessonWrappers.LinkRequest;
import vn.edu.vju.lms.wrapper.LessonWrappers.PendingChanges;
import vn.edu.vju.lms.wrapper.LessonWrappers.ReferenceView;

/**
 * Bài học, slide và tài liệu tham khảo (mục 3.3, 3.4, 3.6). Changes to a published lesson wait as pending changes
 * until the lecturer presses "Cập nhật" and confirms; a draft lesson changes at once.
 */
public interface LessonService {

    record FileDownload(Resource resource, String fileName, String mime) {
    }

    List<LessonItem> lessons(String courseId);

    LessonItem create(String courseId, String title);

    LessonItem rename(String lessonId, String title);

    List<LessonItem> reorder(String courseId, List<String> lessonIds);

    LessonDetail detail(String lessonId);

    LessonDetail uploadSlide(String lessonId, MultipartFile file);

    ReferenceView addFile(String lessonId, MultipartFile file);

    ReferenceView addLink(String lessonId, LinkRequest request);

    void deleteReference(String referenceId);

    List<LessonStudentRow> students(String lessonId);

    LessonDetail publish(String lessonId);

    PendingChanges pendingChanges(String lessonId);

    LessonDetail applyChanges(String lessonId);

    LessonDetail discardChanges(String lessonId);

    FileDownload slideFile(String lessonId, boolean pending);

    FileDownload referenceFile(String referenceId);
}
