package vn.edu.vju.lms.service;

import java.time.Instant;
import java.util.List;
import vn.edu.vju.lms.wrapper.LiveWrappers.CreateLiveRequest;
import vn.edu.vju.lms.wrapper.LiveWrappers.JoinResponse;
import vn.edu.vju.lms.wrapper.LiveWrappers.LiveAiRequest;
import vn.edu.vju.lms.wrapper.LiveWrappers.LiveAnswerRequest;
import vn.edu.vju.lms.wrapper.LiveWrappers.LiveHostView;
import vn.edu.vju.lms.wrapper.LiveWrappers.LiveQuestionView;
import vn.edu.vju.lms.wrapper.LiveWrappers.LiveResultView;
import vn.edu.vju.lms.wrapper.LiveWrappers.LiveSessionRow;
import vn.edu.vju.lms.wrapper.LiveWrappers.StudentLiveView;

/**
 * Hỏi trên lớp (mục 2.8, 3.7). The running state is derived from the start time: a 3-second countdown, then each
 * question for its own seconds followed by 5 seconds showing the answer, then the next question.
 */
public interface LiveService {

    String NOT_FOUND = "Mã không đúng hoặc phiên đã kết thúc.";
    String NO_QUESTION = "Phiên chưa có câu hỏi nào. Thêm ít nhất 1 câu hỏi để tạo phiên.";

    List<LiveSessionRow> sessions(String courseId, Instant from, Instant to);

    LiveHostView create(CreateLiveRequest request);

    LiveHostView host(String sessionId);

    LiveHostView start(String sessionId);

    LiveHostView end(String sessionId);

    LiveResultView results(String sessionId);

    List<LiveQuestionView> suggest(LiveAiRequest request);

    JoinResponse join(String code);

    StudentLiveView state(String sessionId);

    StudentLiveView answer(String sessionId, LiveAnswerRequest request);
}
