package vn.edu.vju.lms.service;

import java.util.List;
import vn.edu.vju.lms.wrapper.FeedbackWrappers.FeedbackBox;
import vn.edu.vju.lms.wrapper.FeedbackWrappers.FeedbackRequest;
import vn.edu.vju.lms.wrapper.FeedbackWrappers.FeedbackView;
import vn.edu.vju.lms.wrapper.FeedbackWrappers.FixedRequest;

/**
 * Góp ý học liệu. The course leader comments, the lecturer answers "Đã sửa" or "Giữ nguyên" with a reason, and the
 * leader closes, replies or reminds (mục 3.10, 4.3, 4.4). Only the lecturer edits the material itself.
 */
public interface FeedbackService {

    FeedbackView create(String lessonId, FeedbackRequest request);

    List<FeedbackView> forLesson(String lessonId);

    FeedbackView get(String feedbackId);

    FeedbackBox box(String courseId, String tab);

    FeedbackView keep(String feedbackId, String reason);

    FeedbackView fixed(String feedbackId, FixedRequest request);

    FeedbackView reply(String feedbackId, String content);

    FeedbackView close(String feedbackId);

    FeedbackView reopen(String feedbackId, String content);

    FeedbackView remind(String feedbackId);
}
