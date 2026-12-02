package vn.edu.vju.lms.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;
import vn.edu.vju.lms.ai.EssayGrader;
import vn.edu.vju.lms.entity.Attempt;
import vn.edu.vju.lms.entity.GradeItem;
import vn.edu.vju.lms.entity.Question;

/**
 * Grading rules (mục 2.5, 2.6, 3.5): trắc nghiệm all-or-nothing; điền từ split evenly over its blanks, matched
 * without letter case against every accepted answer; tự luận gets an AI draft that stays "tạm tính" until the
 * lecturer approves it. An unanswered question scores 0.
 */
@Component
public class AssessmentGrader {

    public static final String CORRECT = "CORRECT";
    public static final String PARTIAL = "PARTIAL";
    public static final String WRONG = "WRONG";
    public static final String PENDING = "PENDING";
    private static final Pattern BLANK = Pattern.compile("_{3,}");

    private final EssayGrader essayGrader;

    public AssessmentGrader(EssayGrader essayGrader) {
        this.essayGrader = essayGrader;
    }

    public static int blankCount(String content) {
        Matcher matcher = BLANK.matcher(content == null ? "" : content);
        int count = 0;
        while (matcher.find()) {
            count++;
        }
        return count;
    }

    public GradeItem grade(Question question, List<String> answer, GradeItem previous) {
        double max = question.getPoints();
        List<String> given = answer == null ? List.of() : answer;
        switch (question.getType()) {
            case "MCQ" -> {
                boolean right = !given.isEmpty() && question.getCorrectIndex() != null
                        && given.get(0).equals(String.valueOf(question.getCorrectIndex()));
                return new GradeItem(right ? max : 0, max, right ? CORRECT : WRONG, null, null, true);
            }
            case "FILL" -> {
                List<List<String>> blanks = question.getBlanks();
                if (blanks.isEmpty()) {
                    return new GradeItem(0, max, WRONG, null, null, true);
                }
                int right = 0;
                for (int i = 0; i < blanks.size(); i++) {
                    String value = i < given.size() ? TextNormalizer.answer(given.get(i)) : "";
                    if (!value.isEmpty() && blanks.get(i).stream().map(TextNormalizer::answer).anyMatch(value::equals)) {
                        right++;
                    }
                }
                double points = Math.round(max * right / blanks.size() * 100) / 100.0;
                String status = right == blanks.size() ? CORRECT : right == 0 ? WRONG : PARTIAL;
                return new GradeItem(points, max, status, null, null, true);
            }
            default -> {
                String text = given.isEmpty() ? "" : given.get(0);
                // A grade the lecturer already approved (or set in an appeal) is final.
                if (previous != null && previous.isApproved() && !PENDING.equals(previous.getStatus())
                        && previous.getAiDraft() != null) {
                    return previous;
                }
                if (text.isBlank()) {
                    return new GradeItem(0, max, WRONG, 0.0, "Chưa có câu trả lời.", true);
                }
                EssayGrader.Draft draft = essayGrader.grade(question.getContent(), question.getSampleAnswer(), text, max);
                return new GradeItem(draft.points(), max, PENDING, draft.points(), draft.comment(), false);
            }
        }
    }

    /** Grades every question and recomputes the total; approved essay grades are kept as they are. */
    public void gradeAttempt(Attempt attempt, List<Question> questions) {
        Map<String, GradeItem> results = new LinkedHashMap<>();
        for (Question question : questions) {
            GradeItem previous = attempt.getResults().get(question.getId());
            results.put(question.getId(), grade(question, attempt.getAnswers().get(question.getId()), previous));
        }
        attempt.setResults(results);
        total(attempt);
    }

    public static void total(Attempt attempt) {
        double score = 0;
        double max = 0;
        boolean pending = false;
        for (GradeItem item : attempt.getResults().values()) {
            score += item.getPoints();
            max += item.getMax();
            pending |= PENDING.equals(item.getStatus()) && !item.isApproved();
        }
        attempt.setScore(Math.round(score * 100) / 100.0);
        attempt.setMaxScore(max);
        attempt.setPendingReview(pending);
    }

    /** Status of a points value against its maximum, used after a lecturer regrades a question. */
    public static String statusFor(double points, double max) {
        return points >= max ? CORRECT : points <= 0 ? WRONG : PARTIAL;
    }

    /** The answer key as shown in "Chi tiết bài làm" (đáp án đúng). */
    public static List<String> correctAnswer(Question question) {
        return switch (question.getType()) {
            case "MCQ" -> question.getCorrectIndex() == null ? List.of() : List.of(String.valueOf(question.getCorrectIndex()));
            case "FILL" -> new ArrayList<>(question.getBlanks().stream().map(b -> String.join(" / ", b)).toList());
            default -> question.getSampleAnswer() == null ? List.of() : List.of(question.getSampleAnswer());
        };
    }
}
