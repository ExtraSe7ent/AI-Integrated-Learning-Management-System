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
 * without letter case against every accepted answer; tự luận is graded by AI against the sample answer and that
 * grade is official at once. A student who disagrees sends an appeal and the lecturer regrades by hand (mục 2.7, 3.9).
 * An unanswered question scores 0.
 */
@Component
public class AssessmentGrader {

    public static final String CORRECT = "CORRECT";
    public static final String PARTIAL = "PARTIAL";
    public static final String WRONG = "WRONG";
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
                return new GradeItem(right ? max : 0, max, right ? CORRECT : WRONG, null, null, false);
            }
            case "FILL" -> {
                List<List<String>> blanks = question.getBlanks();
                if (blanks.isEmpty()) {
                    return new GradeItem(0, max, WRONG, null, null, false);
                }
                int right = 0;
                for (int i = 0; i < blanks.size(); i++) {
                    String value = i < given.size() ? TextNormalizer.answer(given.get(i)) : "";
                    if (!value.isEmpty() && blanks.get(i).stream().map(TextNormalizer::answer).anyMatch(value::equals)) {
                        right++;
                    }
                }
                double points = Math.round(max * right / blanks.size() * 100) / 100.0;
                return new GradeItem(points, max, statusFor(points, max), null, null, false);
            }
            default -> {
                // A lecturer's appeal regrade is final; an AI grade on the same scale is not recomputed either, so an
                // unrelated "Cập nhật" of the lesson does not move essay scores.
                if (previous != null && (previous.isManual() || previous.getAiPoints() != null) && previous.getMax() == max) {
                    return previous;
                }
                String text = given.isEmpty() ? "" : given.get(0);
                if (text.isBlank()) {
                    return new GradeItem(0, max, WRONG, 0.0, "Chưa có câu trả lời.", false);
                }
                EssayGrader.Draft graded = essayGrader.grade(question.getContent(), question.getSampleAnswer(), text, max);
                return new GradeItem(graded.points(), max, statusFor(graded.points(), max), graded.points(), graded.comment(), false);
            }
        }
    }

    /**
     * Grades every question and recomputes the total. Answers of a submitted attempt never change, so on a regrade
     * after "Cập nhật" the previous essay grade is passed in and kept.
     */
    public void gradeAttempt(Attempt attempt, List<Question> questions) {
        Map<String, GradeItem> results = new LinkedHashMap<>();
        for (Question question : questions) {
            results.put(question.getId(), grade(question, attempt.getAnswers().get(question.getId()),
                    attempt.getResults().get(question.getId())));
        }
        attempt.setResults(results);
        total(attempt);
    }

    public static void total(Attempt attempt) {
        double score = 0;
        double max = 0;
        for (GradeItem item : attempt.getResults().values()) {
            score += item.getPoints();
            max += item.getMax();
        }
        attempt.setScore(Math.round(score * 100) / 100.0);
        attempt.setMaxScore(max);
    }

    /** Status of a points value against its maximum. */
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
