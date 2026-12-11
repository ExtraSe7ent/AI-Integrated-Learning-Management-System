package vn.edu.vju.lms.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Grade of one question inside an attempt, stored as JSON on the attempt row.
 * status: CORRECT, PARTIAL or WRONG. An essay's AI grade is official at once; manual marks a grade the lecturer set
 * while answering an appeal, which no automatic regrade overwrites.
 */
@Data
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class GradeItem {

    private double points;

    private double max;

    private String status;

    /** Points the AI gave an essay (kept for reference after a manual regrade). */
    private Double aiPoints;

    /** The AI's short explanation of an essay grade, shown to the student and to the lecturer handling an appeal. */
    private String aiComment;

    private boolean manual;

    /** The lecturer's note when approving an AI essay draft ("Chấm nháp và phản hồi"). */
    private String lecturerComment;

    public GradeItem(double points, double max, String status, Double aiPoints, String aiComment, boolean manual) {
        this.points = points;
        this.max = max;
        this.status = status;
        this.aiPoints = aiPoints;
        this.aiComment = aiComment;
        this.manual = manual;
    }
}
