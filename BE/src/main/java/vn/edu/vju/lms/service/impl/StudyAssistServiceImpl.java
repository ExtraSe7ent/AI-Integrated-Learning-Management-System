package vn.edu.vju.lms.service.impl;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.vju.lms.ai.AiClient;
import vn.edu.vju.lms.ai.QuestionGenerator;
import vn.edu.vju.lms.common.exception.BusinessRuleException;
import vn.edu.vju.lms.entity.Lesson;
import vn.edu.vju.lms.security.AccessPolicy;
import vn.edu.vju.lms.service.FileStorageService;
import vn.edu.vju.lms.service.StudyAssistService;
import vn.edu.vju.lms.service.TextNormalizer;
import vn.edu.vju.lms.wrapper.AssistWrappers.PracticeQuestion;
import vn.edu.vju.lms.wrapper.AssistWrappers.PracticeRequest;
import vn.edu.vju.lms.wrapper.AssistWrappers.PracticeSet;
import vn.edu.vju.lms.wrapper.AssistWrappers.TutorAnswer;

@Service
public class StudyAssistServiceImpl implements StudyAssistService {

    static final String OUT_OF_SCOPE = "Câu hỏi này nằm ngoài nội dung học liệu của bài. Trợ lý không tự tạo nguồn; "
            + "hãy hỏi giảng viên trên lớp hoặc qua mục góp ý.";
    private static final int MAX_SOURCE_PAGES = 2;
    private static final Set<String> STOPWORDS = Set.of("la", "gi", "cua", "va", "cac", "nhung", "mot", "cho", "voi", "nao",
            "the", "nhu", "khi", "trong", "duoc", "co", "khong", "hay", "sao", "tai", "vi", "de", "ve", "thi", "nay");

    private final AccessPolicy access;
    private final FileStorageService storage;
    private final AiClient ai;
    private final QuestionGenerator generator;

    public StudyAssistServiceImpl(AccessPolicy access, FileStorageService storage, AiClient ai, QuestionGenerator generator) {
        this.access = access;
        this.storage = storage;
        this.ai = ai;
        this.generator = generator;
    }

    @Override
    @Transactional(readOnly = true)
    public TutorAnswer ask(String lessonId, String question) {
        Lesson lesson = access.lessonForStudent(lessonId);
        List<String> pages = storage.pageTexts(lesson.getSlidePath());
        List<Integer> sources = rank(pages, question);
        if (sources.isEmpty()) {
            return new TutorAnswer(OUT_OF_SCOPE, List.of(), false, !ai.enabled());
        }
        if (ai.enabled()) {
            StringBuilder source = new StringBuilder();
            sources.forEach(p -> source.append("--- Trang ").append(p).append(" ---\n").append(pages.get(p - 1)).append('\n'));
            var reply = ai.complete("Bạn là trợ lý học tập. Chỉ dùng nội dung slide được cung cấp, trả lời ngắn gọn bằng tiếng Việt. "
                    + "Nếu slide không có thông tin, trả lời đúng câu: KHÔNG CÓ TRONG HỌC LIỆU.",
                    "Bài học: " + lesson.getTitle() + "\n" + source + "\nCâu hỏi: " + question);
            if (reply.isPresent()) {
                String text = reply.get().trim();
                return text.contains("KHÔNG CÓ TRONG HỌC LIỆU") ? new TutorAnswer(OUT_OF_SCOPE, List.of(), false, false)
                        : new TutorAnswer(text, sources, true, false);
            }
        }
        return new TutorAnswer(extract(pages.get(sources.get(0) - 1), question), sources, true, true);
    }

    /** Pages ordered by how many of the question's key words they contain; pages without any are dropped. */
    static List<Integer> rank(List<String> pages, String question) {
        Set<String> terms = terms(question);
        if (terms.isEmpty()) {
            return List.of();
        }
        return IntStream.range(0, pages.size())
                .mapToObj(i -> new int[] {i + 1, score(TextNormalizer.search(pages.get(i)), terms)})
                .filter(s -> s[1] > 0)
                .sorted(Comparator.comparingInt((int[] s) -> -s[1]).thenComparingInt(s -> s[0]))
                .limit(MAX_SOURCE_PAGES).map(s -> s[0]).toList();
    }

    static Set<String> terms(String text) {
        return Arrays.stream(TextNormalizer.search(text).split("[^a-z0-9]+"))
                .filter(w -> w.length() >= 2 && !STOPWORDS.contains(w)).collect(Collectors.toSet());
    }

    private static int score(String page, Set<String> terms) {
        Set<String> words = new java.util.HashSet<>(Arrays.asList(page.split("[^a-z0-9]+")));
        return (int) terms.stream().filter(words::contains).count();
    }

    /** Without a model: the slide lines that share most words with the question, quoted as they are. */
    static String extract(String page, String question) {
        Set<String> terms = terms(question);
        List<String> lines = Arrays.stream(page.split("\\R|(?<=[.!?])\\s+")).map(String::trim).filter(l -> l.length() > 3).toList();
        List<String> best = lines.stream()
                .sorted(Comparator.comparingInt((String l) -> -score(TextNormalizer.search(l), terms)))
                .limit(2).filter(l -> score(TextNormalizer.search(l), terms) > 0).toList();
        return best.isEmpty() ? String.join(" ", lines.stream().limit(2).toList()) : String.join(" ", best);
    }

    @Override
    @Transactional(readOnly = true)
    public PracticeSet practice(String lessonId, PracticeRequest request) {
        Lesson lesson = access.lessonForStudent(lessonId);
        List<String> pages = storage.pageTexts(lesson.getSlidePath());
        if (pages.isEmpty()) {
            throw new BusinessRuleException("Bài học chưa có slide PDF để tạo bộ luyện tập.");
        }
        int from = Math.min(request.fromPage(), pages.size());
        int to = Math.max(from, Math.min(request.toPage(), pages.size()));
        int count = request.count() == null ? 3 : request.count();
        List<PracticeQuestion> questions = new ArrayList<>();
        for (QuestionGenerator.Suggestion s : generator.suggest(lesson.getTitle(), pages.subList(from - 1, to), "MCQ", count)) {
            if (s.options() == null || s.options().size() < 2 || s.correctIndex() == null) {
                continue;
            }
            questions.add(new PracticeQuestion(questions.size() + 1, s.content(), s.options(), s.correctIndex(),
                    s.explanation() != null ? s.explanation() : "Đối chiếu bài giảng trang " + from + (to > from ? "–" + to : "") + "."));
        }
        return new PracticeSet(lesson.getTitle(), from, to, questions);
    }
}
