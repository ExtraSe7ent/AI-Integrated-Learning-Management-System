package vn.edu.vju.lms.service.impl;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import vn.edu.vju.lms.entity.LiveQuestion;
import vn.edu.vju.lms.entity.LiveSession;

/** Diễn biến phiên Hỏi trên lớp: đếm ngược 3 giây, từng câu, 5 giây xem đáp án (mục 3.7 bước 6 – 8). */
class LiveTimelineTest {

    private static LiveQuestion question(int position, int seconds) {
        LiveQuestion q = new LiveQuestion();
        q.setId("q" + position);
        q.setPosition(position);
        q.setSeconds(seconds);
        q.setType("MCQ");
        q.setCorrect(new java.util.ArrayList<>(List.of("1")));
        return q;
    }

    @Test
    void phasesFollowTheClock() {
        Instant start = Instant.parse("2026-12-02T06:00:00Z");
        LiveSession session = new LiveSession();
        session.setStatus("RUNNING");
        session.setStartedAt(start);
        List<LiveQuestion> questions = List.of(question(1, 20), question(2, 30));
        assertThat(LiveServiceImpl.timeline(session, questions, start.plusSeconds(1)).state().phase()).isEqualTo("COUNTDOWN");
        assertThat(LiveServiceImpl.timeline(session, questions, start.plusSeconds(1)).state().countdown()).isEqualTo(2);
        var first = LiveServiceImpl.timeline(session, questions, start.plusSeconds(10));
        assertThat(first.state().phase()).isEqualTo("QUESTION");
        assertThat(first.index()).isZero();
        assertThat(LiveServiceImpl.timeline(session, questions, start.plusSeconds(25)).state().phase()).isEqualTo("REVEAL");
        var second = LiveServiceImpl.timeline(session, questions, start.plusSeconds(29));
        assertThat(second.state().phase()).isEqualTo("QUESTION");
        assertThat(second.index()).isEqualTo(1);
        assertThat(LiveServiceImpl.timeline(session, questions, start.plusSeconds(100)).state().phase()).isEqualTo("FINISHED");
        session.setStatus("ENDED");
        assertThat(LiveServiceImpl.timeline(session, questions, start.plusSeconds(10)).state().phase()).isEqualTo("ENDED");
    }

    @Test
    void fasterCorrectAnswersScoreMore() {
        assertThat(LiveServiceImpl.points(0, 20000)).isEqualTo(1000);
        assertThat(LiveServiceImpl.points(10000, 20000)).isEqualTo(750);
        assertThat(LiveServiceImpl.points(20000, 20000)).isEqualTo(500);
        LiveQuestion fill = question(1, 20);
        fill.setType("FILL");
        fill.setCorrect(new java.util.ArrayList<>(List.of("404", "404 Not Found")));
        assertThat(LiveServiceImpl.correct(fill, List.of(" 404 not found "))).isTrue();
        LiveQuestion multi = question(2, 20);
        multi.setType("MULTI");
        multi.setCorrect(new java.util.ArrayList<>(List.of("0", "2")));
        assertThat(LiveServiceImpl.correct(multi, List.of("2", "0"))).isTrue();
        assertThat(LiveServiceImpl.correct(multi, List.of("0"))).isFalse();
    }
}
