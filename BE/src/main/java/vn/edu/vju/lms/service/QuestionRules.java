package vn.edu.vju.lms.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import vn.edu.vju.lms.common.exception.BusinessRuleException;
import vn.edu.vju.lms.entity.Question;
import vn.edu.vju.lms.wrapper.QuestionWrappers.QuestionRequest;

/** Rules of a question form (mục 3.5 bước 3 – 5), shared by question editing and "Cập nhật" of a published lesson. */
public final class QuestionRules {

    public static final int MAX_BLANKS = 5;

    private QuestionRules() {
    }

    public static void validate(QuestionRequest request) {
        if (!List.of("PRE", "POST").contains(request.phase())) {
            throw new BusinessRuleException("Nhóm câu hỏi phải là Trước giờ học hoặc Sau giờ học.");
        }
        if (request.points() == null || request.points() <= 0) {
            throw new BusinessRuleException("Điểm của câu hỏi phải lớn hơn 0.");
        }
        switch (request.type()) {
            case "MCQ" -> {
                List<String> options = clean(request.options());
                if (options.size() < 2) {
                    throw new BusinessRuleException("Câu trắc nghiệm cần ít nhất 2 lựa chọn.");
                }
                if (request.correctIndex() == null || request.correctIndex() < 0 || request.correctIndex() >= options.size()) {
                    throw new BusinessRuleException("Chọn một đáp án đúng cho câu trắc nghiệm.");
                }
            }
            case "FILL" -> {
                int blanks = AssessmentGrader.blankCount(request.content());
                if (blanks == 0) {
                    throw new BusinessRuleException("Gõ \"___\" vào chỗ muốn sinh viên điền.");
                }
                if (blanks > MAX_BLANKS) {
                    throw new BusinessRuleException("Một câu điền từ có tối đa 5 chỗ trống.");
                }
                List<List<String>> answers = request.blanks() == null ? List.of() : request.blanks();
                if (answers.size() != blanks || answers.stream().anyMatch(a -> clean(a).isEmpty())) {
                    throw new BusinessRuleException("Nhập đáp án cho từng chỗ trống.");
                }
            }
            case "ESSAY" -> {
                if (request.sampleAnswer() == null || request.sampleAnswer().isBlank()) {
                    throw new BusinessRuleException("Nhập đáp án mẫu cho câu tự luận.");
                }
            }
            default -> throw new BusinessRuleException("Loại câu hỏi không hợp lệ.");
        }
    }

    public static void apply(Question question, QuestionRequest request) {
        question.setPhase(request.phase());
        question.setType(request.type());
        question.setContent(request.content().trim());
        question.setPoints(request.points());
        question.setExplanation(request.explanation());
        question.setOptions("MCQ".equals(request.type()) ? clean(request.options()) : new ArrayList<>());
        question.setCorrectIndex("MCQ".equals(request.type()) ? request.correctIndex() : null);
        question.setBlanks("FILL".equals(request.type())
                ? new ArrayList<>(request.blanks().stream().map(QuestionRules::clean).toList()) : new ArrayList<>());
        question.setSampleAnswer("ESSAY".equals(request.type()) ? request.sampleAnswer().trim() : null);
    }

    public static QuestionRequest toRequest(Question q) {
        return new QuestionRequest(q.getPhase(), q.getType(), q.getContent(), q.getOptions(), q.getCorrectIndex(),
                q.getBlanks(), q.getSampleAnswer(), q.getExplanation(), q.getPoints());
    }

    /** Short description of what an edit changes, e.g. "thêm đáp án chấp nhận URL" (Hình 36). */
    public static String describe(Question before, QuestionRequest after) {
        List<String> parts = new ArrayList<>();
        if (!Objects.equals(before.getContent(), after.content() == null ? null : after.content().trim())) {
            parts.add("sửa nội dung câu hỏi");
        }
        if ("MCQ".equals(after.type())) {
            if (!Objects.equals(before.getOptions(), clean(after.options()))) {
                parts.add("sửa các lựa chọn");
            }
            if (!Objects.equals(before.getCorrectIndex(), after.correctIndex())) {
                parts.add("đổi đáp án đúng");
            }
        }
        if ("FILL".equals(after.type()) && after.blanks() != null) {
            List<String> added = new ArrayList<>();
            for (int i = 0; i < after.blanks().size(); i++) {
                List<String> old = i < before.getBlanks().size() ? before.getBlanks().get(i) : List.of();
                clean(after.blanks().get(i)).stream().filter(a -> !old.contains(a)).forEach(added::add);
            }
            if (!added.isEmpty()) {
                parts.add("thêm đáp án chấp nhận " + String.join(", ", added));
            }
        }
        if (after.points() != null && after.points() != before.getPoints()) {
            parts.add("đổi điểm " + LearningMetrics.number(before.getPoints()) + " → " + LearningMetrics.number(after.points()));
        }
        if (!Objects.equals(before.getType(), after.type())) {
            parts.add("đổi loại câu hỏi");
        }
        return parts.isEmpty() ? "sửa câu hỏi" : String.join(", ", parts);
    }

    private static List<String> clean(List<String> values) {
        return values == null ? new ArrayList<>() : new ArrayList<>(values.stream()
                .filter(Objects::nonNull).map(String::trim).filter(v -> !v.isEmpty()).toList());
    }
}
