package vn.edu.vju.lms.service;

import java.util.List;
import vn.edu.vju.lms.wrapper.AssistWrappers.CourseInsights;
import vn.edu.vju.lms.wrapper.AssistWrappers.EssayDraft;
import vn.edu.vju.lms.wrapper.AssistWrappers.ReviewRequest;

/** Chấm nháp tự luận và phân tích học tập (giảng viên, Figma 06 · 12 – 13). */
public interface TeachingAssistService {

    /** Essays graded by AI that the lecturer has not approved yet. */
    List<EssayDraft> drafts(String courseId);

    EssayDraft approve(String attemptId, String questionId, ReviewRequest request);

    CourseInsights insights(String courseId);
}
