package vn.edu.vju.lms.service;

import vn.edu.vju.lms.wrapper.GradebookWrappers.Gradebook;

public interface GradebookService {

    /** Roster and recorded scores of one class the caller may read; students never reach it. */
    Gradebook gradebook(String classId);
}
