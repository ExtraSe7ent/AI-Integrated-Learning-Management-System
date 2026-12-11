package vn.edu.vju.lms.service;

import vn.edu.vju.lms.wrapper.AssistWrappers.PracticeRequest;
import vn.edu.vju.lms.wrapper.AssistWrappers.PracticeSet;
import vn.edu.vju.lms.wrapper.AssistWrappers.TutorAnswer;

/** Trợ lý học tập theo học liệu và luyện tập từ slide (sinh viên, Figma 06 · 10 – 11). */
public interface StudyAssistService {

    TutorAnswer ask(String lessonId, String question);

    PracticeSet practice(String lessonId, PracticeRequest request);
}
