package vn.edu.vju.lms.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Grade of one question inside an attempt, stored as JSON on the attempt row.
 * status: CORRECT, PARTIAL, WRONG, or PENDING for an essay whose AI draft the lecturer has not approved yet.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class GradeItem {

    private double points;

    private double max;

    private String status;

    /** AI draft for an essay; counts as "tạm tính" until the lecturer approves it. */
    private Double aiDraft;

    private String aiComment;

    private boolean approved;
}
