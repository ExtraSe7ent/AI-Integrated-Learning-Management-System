package vn.edu.vju.lms.rest.impl;

import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import vn.edu.vju.lms.rest.LessonRest;
import vn.edu.vju.lms.service.LessonService;
import vn.edu.vju.lms.service.StudyService;
import vn.edu.vju.lms.wrapper.LessonWrappers.CreateLessonRequest;
import vn.edu.vju.lms.wrapper.LessonWrappers.LessonDetail;
import vn.edu.vju.lms.wrapper.LessonWrappers.LessonItem;
import vn.edu.vju.lms.wrapper.LessonWrappers.LessonStudentRow;
import vn.edu.vju.lms.wrapper.LessonWrappers.LinkRequest;
import vn.edu.vju.lms.wrapper.LessonWrappers.OrderRequest;
import vn.edu.vju.lms.wrapper.LessonWrappers.PendingChanges;
import vn.edu.vju.lms.wrapper.LessonWrappers.ReferenceView;
import vn.edu.vju.lms.wrapper.LessonWrappers.SlideDescriptionRequest;
import vn.edu.vju.lms.wrapper.LessonWrappers.SlideDescriptionView;
import vn.edu.vju.lms.wrapper.LessonWrappers.VideoChapterRequest;
import vn.edu.vju.lms.wrapper.LessonWrappers.VideoChapterView;
import vn.edu.vju.lms.wrapper.LessonWrappers.VideoDescriptionRequest;
import vn.edu.vju.lms.wrapper.LessonWrappers.VideoDescriptionView;
import vn.edu.vju.lms.wrapper.StudyWrappers.CourseOutline;
import vn.edu.vju.lms.wrapper.StudyWrappers.StudentLesson;

@RestController
public class LessonRestImpl implements LessonRest {

    private final LessonService service;
    private final StudyService study;

    public LessonRestImpl(LessonService service, StudyService study) {
        this.service = service;
        this.study = study;
    }

    @Override
    public ResponseEntity<List<LessonItem>> lessons(String courseId) {
        return ResponseEntity.ok(service.lessons(courseId));
    }

    @Override
    public ResponseEntity<LessonItem> create(String courseId, CreateLessonRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(courseId, request.title()));
    }

    @Override
    public ResponseEntity<List<LessonItem>> reorder(String courseId, OrderRequest request) {
        return ResponseEntity.ok(service.reorder(courseId, request.lessonIds()));
    }

    @Override
    public ResponseEntity<LessonDetail> detail(String lessonId) {
        return ResponseEntity.ok(service.detail(lessonId));
    }

    @Override
    public ResponseEntity<LessonItem> rename(String lessonId, CreateLessonRequest request) {
        return ResponseEntity.ok(service.rename(lessonId, request.title()));
    }

    @Override
    public ResponseEntity<LessonDetail> uploadSlide(String lessonId, MultipartFile file) {
        return ResponseEntity.ok(service.uploadSlide(lessonId, file));
    }

    @Override
    public ResponseEntity<ReferenceView> addFile(String lessonId, MultipartFile file) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.addFile(lessonId, file));
    }

    @Override
    public ResponseEntity<ReferenceView> addLink(String lessonId, LinkRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.addLink(lessonId, request));
    }

    @Override
    public ResponseEntity<Void> deleteReference(String referenceId) {
        service.deleteReference(referenceId);
        return ResponseEntity.noContent().build();
    }

    @Override
    public ResponseEntity<List<LessonStudentRow>> students(String lessonId) {
        return ResponseEntity.ok(service.students(lessonId));
    }

    @Override
    public ResponseEntity<LessonDetail> publish(String lessonId) {
        return ResponseEntity.ok(service.publish(lessonId));
    }

    @Override
    public ResponseEntity<PendingChanges> pendingChanges(String lessonId) {
        return ResponseEntity.ok(service.pendingChanges(lessonId));
    }

    @Override
    public ResponseEntity<LessonDetail> applyChanges(String lessonId) {
        return ResponseEntity.ok(service.applyChanges(lessonId));
    }

    @Override
    public ResponseEntity<LessonDetail> discardChanges(String lessonId) {
        return ResponseEntity.ok(service.discardChanges(lessonId));
    }

    @Override
    public ResponseEntity<CourseOutline> previewOutline(String lessonId) {
        return ResponseEntity.ok(study.previewOutline(lessonId));
    }

    @Override
    public ResponseEntity<StudentLesson> previewLesson(String lessonId) {
        return ResponseEntity.ok(study.previewLesson(lessonId));
    }

    @Override
    public ResponseEntity<SlideDescriptionView> getSlideDescription(String lessonId) {
        return ResponseEntity.ok(service.getSlideDescription(lessonId));
    }

    @Override
    public ResponseEntity<SlideDescriptionView> updateSlideDescription(String lessonId, SlideDescriptionRequest request) {
        return ResponseEntity.ok(service.updateSlideDescription(lessonId, request));
    }

    @Override
    public ResponseEntity<SlideDescriptionView> generateSlideDescription(String lessonId) {
        return ResponseEntity.ok(service.generateSlideDescription(lessonId));
    }

    @Override
    public ResponseEntity<List<VideoChapterView>> getVideoChapters(String referenceId) {
        return ResponseEntity.ok(service.getVideoChapters(referenceId));
    }

    @Override
    public ResponseEntity<VideoDescriptionView> getVideoDescription(String referenceId) {
        return ResponseEntity.ok(service.getVideoDescription(referenceId));
    }

    @Override
    public ResponseEntity<VideoDescriptionView> updateVideoDescription(String referenceId, VideoDescriptionRequest request) {
        return ResponseEntity.ok(service.updateVideoDescription(referenceId, request));
    }

    @Override
    public ResponseEntity<VideoDescriptionView> generateVideoDescription(String referenceId) {
        return ResponseEntity.ok(service.generateVideoDescription(referenceId));
    }

    @Override
    public ResponseEntity<List<VideoChapterView>> updateVideoChapters(String referenceId, List<VideoChapterRequest> chapters) {
        return ResponseEntity.ok(service.updateVideoChapters(referenceId, chapters));
    }
}
