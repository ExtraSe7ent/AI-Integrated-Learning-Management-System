package vn.edu.vju.lms.service;

import java.util.List;
import vn.edu.vju.lms.wrapper.LessonWrappers.PhaseSettings;
import vn.edu.vju.lms.wrapper.LessonWrappers.ScheduleRequest;
import vn.edu.vju.lms.wrapper.QuestionWrappers.AiSuggestRequest;
import vn.edu.vju.lms.wrapper.QuestionWrappers.QuestionGroups;
import vn.edu.vju.lms.wrapper.QuestionWrappers.QuestionRequest;
import vn.edu.vju.lms.wrapper.QuestionWrappers.QuestionView;

/** Soạn câu hỏi trước giờ học và sau giờ học (mục 3.5). */
public interface QuestionService {

    QuestionGroups list(String lessonId);

    QuestionView create(String lessonId, QuestionRequest request);

    List<QuestionView> createAll(String lessonId, List<QuestionRequest> requests);

    QuestionView update(String questionId, QuestionRequest request);

    void delete(String questionId);

    PhaseSettings schedule(String lessonId, ScheduleRequest request);

    List<QuestionView> suggest(String lessonId, AiSuggestRequest request);
}
