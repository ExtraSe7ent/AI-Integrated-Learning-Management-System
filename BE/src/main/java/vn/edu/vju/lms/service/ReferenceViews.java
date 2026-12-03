package vn.edu.vju.lms.service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;
import vn.edu.vju.lms.entity.ReferenceItem;
import vn.edu.vju.lms.entity.VideoWatch;
import vn.edu.vju.lms.security.MediaTokenService;
import vn.edu.vju.lms.security.UserPrincipal;
import vn.edu.vju.lms.wrapper.LessonWrappers.ReferenceView;
import vn.edu.vju.lms.wrapper.LessonWrappers.VideoInfo;
import vn.edu.vju.lms.wrapper.LessonWrappers.WatchInfo;

/** Builds the reference rows of a lesson for staff (Hình 34, 55) and for students (Hình 12, 28). */
@Component
public class ReferenceViews {

    public static final String VIDEO = "VIDEO";

    /** Videos first ("video ở đầu danh sách"), then files and links, each in the order they were added. */
    public static final Comparator<ReferenceItem> ORDER = Comparator
            .comparing((ReferenceItem r) -> VIDEO.equals(r.getKind()) ? 0 : 1)
            .thenComparing(ReferenceItem::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder()));

    private final CourseCards cards;
    private final MediaTokenService tokens;

    public ReferenceViews(CourseCards cards, MediaTokenService tokens) {
        this.cards = cards;
        this.tokens = tokens;
    }

    public static boolean isVideo(ReferenceItem ref) {
        return VIDEO.equals(ref.getKind());
    }

    /** A student sees a video only once it is processed; files and links always. */
    public static boolean playable(ReferenceItem ref) {
        return !isVideo(ref) || VideoProcessingService.READY.equals(ref.getVideoStatus());
    }

    public List<ReferenceView> forStaff(List<ReferenceItem> refs, Map<String, Integer> opened, int total) {
        return refs.stream().sorted(ORDER).map(r -> new ReferenceView(r.getId(), r.getKind(), r.getTitle(), r.getUrl(),
                r.getFileName(), r.getFileSize(), r.getMime(), r.getCreatedAt(), opened.getOrDefault(r.getId(), 0), total,
                r.getPendingAction(), null, video(r), null)).toList();
    }

    public ReferenceView forStaff(ReferenceItem r) {
        return forStaff(List.of(r), Map.of(), 0).get(0);
    }

    public List<ReferenceView> forStudent(List<ReferenceItem> refs, List<String> opened, Map<String, VideoWatch> watches) {
        return refs.stream().filter(ReferenceViews::playable).sorted(ORDER).map(r -> new ReferenceView(r.getId(), r.getKind(),
                r.getTitle(), r.getUrl(), r.getFileName(), r.getFileSize(), r.getMime(), r.getCreatedAt(), null, null, null,
                opened.contains(r.getId()), video(r), isVideo(r) ? watch(r, watches.get(r.getId())) : null)).toList();
    }

    public static WatchInfo watch(ReferenceItem ref, VideoWatch watch) {
        if (watch == null) {
            return new WatchInfo(0, 0, false);
        }
        Integer duration = ref.getDurationSeconds();
        int percent = watch.isCompleted() ? 100
                : duration == null || duration <= 0 ? 0 : (int) Math.min(99, Math.round(watch.getFurthestSeconds() * 100.0 / duration));
        return new WatchInfo(watch.getPositionSeconds(), percent, watch.isCompleted());
    }

    private VideoInfo video(ReferenceItem r) {
        if (!isVideo(r)) {
            return null;
        }
        boolean upload = VideoLinks.UPLOAD.equals(r.getVideoSource());
        String watchUrl = upload ? null : VideoLinks.YOUTUBE.equals(r.getVideoSource())
                ? "https://www.youtube.com/watch?v=" + r.getVideoId() : "https://vimeo.com/" + r.getVideoId();
        String stream = upload && VideoProcessingService.READY.equals(r.getVideoStatus())
                ? "/api/media/videos/" + r.getId() + "?token=" + tokens.issue(r.getId(), UserPrincipal.current().id()) : null;
        return new VideoInfo(r.getVideoSource(), r.getVideoId(), watchUrl, r.getThumbnailUrl(), r.getDurationSeconds(),
                r.getVideoStatus(), r.getStatusMessage(), r.getDescription(), r.getCreatedBy() == null ? null : cards.name(r.getCreatedBy()),
                stream);
    }
}
