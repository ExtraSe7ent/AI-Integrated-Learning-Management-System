package vn.edu.vju.lms.service;

import java.util.List;
import java.util.Map;
import vn.edu.vju.lms.wrapper.AssessmentWrappers.AttemptView;
import vn.edu.vju.lms.wrapper.AssessmentWrappers.EssayReviewItem;
import vn.edu.vju.lms.wrapper.AssessmentWrappers.PostClassView;
import vn.edu.vju.lms.wrapper.AssessmentWrappers.PreClassView;

/**
 * Bài tập trước lớp (mục 2.4) và sau lớp (mục 2.5, 2.6). After-class work is timed, saved automatically and
 * submitted automatically when time runs out; only attempt 1 counts, later attempts are practice.
 */
public interface AssessmentService {

    PreClassView preClass(String lessonId);

    PreClassView savePre(String lessonId, Map<String, List<String>> answers);

    PreClassView submitPre(String lessonId);

    PostClassView postClass(String lessonId);

    AttemptView startPost(String lessonId);

    AttemptView attempt(String attemptId);

    AttemptView saveAnswers(String attemptId, Map<String, List<String>> answers);

    AttemptView submit(String attemptId);

    List<EssayReviewItem> essayReviews(String courseId);

    void approveEssay(String attemptId, String questionId, double points);
}
