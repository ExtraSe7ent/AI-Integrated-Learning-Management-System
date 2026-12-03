package vn.edu.vju.lms.service.impl;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import vn.edu.vju.lms.common.exception.BusinessRuleException;
import vn.edu.vju.lms.common.exception.ResourceNotFoundException;
import vn.edu.vju.lms.dao.IReferenceItemDao;
import vn.edu.vju.lms.dao.IUserAccountDao;
import vn.edu.vju.lms.entity.Lesson;
import vn.edu.vju.lms.entity.ReferenceItem;
import vn.edu.vju.lms.entity.UserAccount;
import vn.edu.vju.lms.security.AccessPolicy;
import vn.edu.vju.lms.security.MediaTokenService;
import vn.edu.vju.lms.security.Role;
import vn.edu.vju.lms.service.FileStorageService;
import vn.edu.vju.lms.service.LearningMetrics;
import vn.edu.vju.lms.service.LessonService.FileDownload;
import vn.edu.vju.lms.service.ReferenceViews;
import vn.edu.vju.lms.service.VideoLinks;
import vn.edu.vju.lms.service.VideoLookupService;
import vn.edu.vju.lms.service.VideoProcessingService;
import vn.edu.vju.lms.service.VideoService;
import vn.edu.vju.lms.wrapper.LessonWrappers.ReferenceUpdate;
import vn.edu.vju.lms.wrapper.LessonWrappers.ReferenceView;
import vn.edu.vju.lms.wrapper.LessonWrappers.VideoLinkRequest;
import vn.edu.vju.lms.wrapper.LessonWrappers.VideoLookup;

@Service
public class VideoServiceImpl implements VideoService {

    private static final Logger log = LoggerFactory.getLogger(VideoServiceImpl.class);
    private static final int MAX_DURATION = 24 * 3600;

    private final IReferenceItemDao referenceDao;
    private final IUserAccountDao userDao;
    private final AccessPolicy access;
    private final FileStorageService storage;
    private final VideoLookupService lookup;
    private final VideoProcessingService processing;
    private final MediaTokenService tokens;
    private final ReferenceViews views;

    public VideoServiceImpl(IReferenceItemDao referenceDao, IUserAccountDao userDao, AccessPolicy access,
            FileStorageService storage, VideoLookupService lookup, VideoProcessingService processing,
            MediaTokenService tokens, ReferenceViews views) {
        this.referenceDao = referenceDao;
        this.userDao = userDao;
        this.access = access;
        this.storage = storage;
        this.lookup = lookup;
        this.processing = processing;
        this.tokens = tokens;
        this.views = views;
    }

    @Override
    public VideoLookup lookup(String url) {
        return lookup.lookup(url);
    }

    @Override
    @Transactional
    public ReferenceView addLink(String lessonId, VideoLinkRequest request) {
        Lesson lesson = access.lessonForLecturer(lessonId);
        VideoLookup found = lookup.lookup(request.url());
        ReferenceItem ref = LessonServiceImpl.newReference(lesson, ReferenceViews.VIDEO, request.title().trim());
        ref.setUrl(found.watchUrl());
        ref.setVideoSource(found.source());
        ref.setVideoId(found.videoId());
        ref.setThumbnailUrl(found.thumbnailUrl());
        Integer measured = request.durationSeconds();
        ref.setDurationSeconds(found.durationSeconds() != null ? found.durationSeconds()
                : measured != null && measured > 0 && measured <= MAX_DURATION ? measured : null);
        ref.setDescription(blankToNull(request.description()) != null ? request.description().trim() : found.description());
        ref.setVideoStatus(VideoProcessingService.READY);
        referenceDao.persist(ref);
        log.info("{} video {} added to lesson {}", found.source(), found.videoId(), lessonId);
        return views.forStaff(ref);
    }

    @Override
    @Transactional
    public ReferenceView upload(String lessonId, MultipartFile file, String title, String description) {
        Lesson lesson = access.lessonForLecturer(lessonId);
        FileStorageService.Stored stored = storage.storeVideo(file, "lessons/" + lessonId + "/videos");
        String name = blankToNull(title) != null ? title.trim() : baseName(stored.fileName());
        if (name.length() > 255) {
            name = name.substring(0, 255);
        }
        ReferenceItem ref = LessonServiceImpl.newReference(lesson, ReferenceViews.VIDEO, name);
        ref.setVideoSource(VideoLinks.UPLOAD);
        ref.setFileName(stored.fileName());
        ref.setFilePath(stored.path());
        ref.setFileSize(stored.size());
        ref.setMime(stored.mime());
        ref.setDescription(blankToNull(description));
        ref.setVideoStatus(VideoProcessingService.PROCESSING);
        referenceDao.persist(ref);
        processing.schedule(ref.getId());
        log.info("Video {} ({} bytes) uploaded to lesson {}", stored.fileName(), stored.size(), lessonId);
        return views.forStaff(ref);
    }

    @Override
    @Transactional
    public ReferenceView reupload(String referenceId, MultipartFile file) {
        ReferenceItem ref = video(referenceId);
        access.lessonForLecturer(ref.getLessonId());
        if (!VideoLinks.UPLOAD.equals(ref.getVideoSource()) || !VideoProcessingService.FAILED.equals(ref.getVideoStatus())) {
            throw new BusinessRuleException("Chỉ tải lại được video bị lỗi xử lý.");
        }
        FileStorageService.Stored stored = storage.storeVideo(file, "lessons/" + ref.getLessonId() + "/videos");
        storage.delete(ref.getFilePath());
        ref.setFileName(stored.fileName());
        ref.setFilePath(stored.path());
        ref.setFileSize(stored.size());
        ref.setMime(stored.mime());
        ref.setDurationSeconds(null);
        ref.setStatusMessage(null);
        ref.setVideoStatus(VideoProcessingService.PROCESSING);
        processing.schedule(ref.getId());
        return views.forStaff(ref);
    }

    @Override
    @Transactional
    public ReferenceView update(String referenceId, ReferenceUpdate request) {
        ReferenceItem ref = referenceDao.findById(referenceId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tài liệu."));
        Lesson lesson = access.lessonForLecturer(ref.getLessonId());
        if (AccessPolicy.PUBLISHED.equals(lesson.getStatus()) && !LearningMetrics.CREATE.equals(ref.getPendingAction())) {
            throw new BusinessRuleException("Sinh viên đang xem tài liệu này. Hãy xóa và thêm lại nếu cần đổi tên.");
        }
        ref.setTitle(request.title().trim());
        ref.setDescription(blankToNull(request.description()));
        return views.forStaff(ref);
    }

    @Override
    @Transactional(readOnly = true)
    public FileDownload stream(String referenceId, String token) {
        MediaTokenService.Grant grant = tokens.verify(token, referenceId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy video."));
        ReferenceItem ref = video(referenceId);
        UserAccount user = userDao.findById(grant.userId()).filter(UserAccount::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy video."));
        boolean hidden = !VideoLinks.UPLOAD.equals(ref.getVideoSource()) || !ReferenceViews.playable(ref)
                || user.getRole() == Role.STUDENT && LearningMetrics.CREATE.equals(ref.getPendingAction());
        if (hidden) {
            throw new ResourceNotFoundException("Không tìm thấy video.");
        }
        return new FileDownload(storage.load(ref.getFilePath()), ref.getFileName(), ref.getMime());
    }

    private ReferenceItem video(String referenceId) {
        return referenceDao.findById(referenceId).filter(ReferenceViews::isVideo)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy video."));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static String baseName(String fileName) {
        int dot = fileName.lastIndexOf('.');
        return dot > 0 ? fileName.substring(0, dot) : fileName;
    }
}
