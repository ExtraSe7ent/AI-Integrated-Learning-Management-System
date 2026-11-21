package vn.edu.vju.lms.wrapper;

import java.util.List;

public final class GradebookWrappers {

    private GradebookWrappers() {
    }

    /** A published assignment of the class; one column of the grade sheet. */
    public record Column(String id, String title) {
    }

    /** score is absent until the student has a recorded score; approved is false while essay grading is pending. */
    public record Grade(String assignmentId, Double score, Boolean approved, String submitted) {
    }

    public record Row(String id, String name, String email, List<Grade> grades) {
    }

    public record Gradebook(String classId, String className, List<Column> assignments, List<Row> students) {
    }
}
