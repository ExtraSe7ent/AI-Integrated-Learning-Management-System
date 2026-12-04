package vn.edu.vju.lms.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import vn.edu.vju.lms.ai.AiClient;
import vn.edu.vju.lms.ai.EssayGrader;
import vn.edu.vju.lms.config.LmsProperties;
import vn.edu.vju.lms.entity.GradeItem;
import vn.edu.vju.lms.entity.Question;

/** Quy tắc chấm điểm (mục 2.5, 2.6, 3.5) không cần cơ sở dữ liệu. */
class GradingRulesTest {

    private final AssessmentGrader grader = new AssessmentGrader(new EssayGrader(new AiClient(new LmsProperties())));

    private static Question question(String type, double points) {
        Question q = new Question();
        q.setId("q");
        q.setType(type);
        q.setPoints(points);
        q.setCreatedAt(Instant.now());
        return q;
    }

    @Test
    void multipleChoiceIsAllOrNothing() {
        Question q = question("MCQ", 3);
        q.setOptions(new ArrayList<>(List.of("GET", "POST")));
        q.setCorrectIndex(1);
        assertThat(grader.grade(q, List.of("1"), null).getPoints()).isEqualTo(3);
        assertThat(grader.grade(q, List.of("0"), null).getStatus()).isEqualTo(AssessmentGrader.WRONG);
        assertThat(grader.grade(q, List.of(), null).getPoints()).isZero();
    }

    @Test
    void fillInIsSplitOverBlanksAndIgnoresCase() {
        Question q = question("FILL", 3);
        q.setContent("Tạo sách dùng ___ và trả về ___.");
        q.setBlanks(new ArrayList<>(List.of(List.of("POST"), List.of("201", "201 Created"))));
        GradeItem half = grader.grade(q, List.of("post", "200"), null);
        assertThat(half.getPoints()).isEqualTo(1.5);
        assertThat(half.getStatus()).isEqualTo(AssessmentGrader.PARTIAL);
        assertThat(grader.grade(q, List.of(" POST ", "201  created"), null).getStatus()).isEqualTo(AssessmentGrader.CORRECT);
        assertThat(AssessmentGrader.blankCount(q.getContent())).isEqualTo(2);
    }

    @Test
    void essayAiGradeIsOfficialAndAManualRegradeIsKept() {
        Question q = question("ESSAY", 4);
        q.setContent("Thiết kế endpoint mượn sách");
        q.setSampleAnswer("POST loans mượn sách PATCH loans trả sách");
        GradeItem graded = grader.grade(q, List.of("POST loans để mượn sách và PATCH loans để trả sách"), null);
        assertThat(graded.getStatus()).isEqualTo(AssessmentGrader.statusFor(graded.getPoints(), 4));
        assertThat(graded.getAiPoints()).isEqualTo(graded.getPoints());
        assertThat(graded.isManual()).isFalse();
        assertThat(graded.getPoints()).isBetween(0.0, 4.0);
        assertThat(grader.grade(q, List.of(""), null).getPoints()).isZero();
        GradeItem regraded = new GradeItem(4, 4, AssessmentGrader.CORRECT, graded.getAiPoints(), graded.getAiComment(), true);
        assertThat(grader.grade(q, List.of("bất kỳ"), regraded)).isSameAs(regraded);
    }

    @Test
    void ruleBasedEssayGradeRewardsAnAnswerThatCoversTheKeyIdeas() {
        Question q = question("ESSAY", 4);
        q.setContent("Thiết kế các endpoint cho chức năng mượn và trả sách.");
        q.setSampleAnswer("POST /loans để tạo phiếu mượn sách; PATCH /loans/{id} để trả sách và cập nhật trạng thái; "
                + "GET /loans để xem danh sách phiếu mượn. Dùng danh từ cho tài nguyên, phương thức HTTP thể hiện thao tác.");
        double good = grader.grade(q, List.of("POST /loans để mượn sách, PATCH /loans/{id} để trả sách, GET /loans xem danh sách"), null).getPoints();
        double weak = grader.grade(q, List.of("Dùng GET để lấy sách"), null).getPoints();
        assertThat(good).isGreaterThanOrEqualTo(2.5);
        assertThat(weak).isLessThan(good);
    }

    @Test
    void numbersUseTheVietnameseDecimalComma() {
        assertThat(LearningMetrics.number(4.5)).isEqualTo("4,5");
        assertThat(LearningMetrics.number(10.0)).isEqualTo("10");
    }

    @Test
    void searchIgnoresDiacriticsAndCase() {
        assertThat(TextNormalizer.matches("nguyen quang", "Nguyễn Quang Anh")).isTrue();
        assertThat(TextNormalizer.matches("Đức", "Vũ Đức Minh")).isTrue();
        assertThat(TextNormalizer.matches("xyz", "Vũ Đức Minh")).isFalse();
    }
}
