package vn.edu.vju.lms.service;

import java.text.Normalizer;
import java.util.Locale;

/** Search and answer comparison ignore letter case, extra spaces and (for search) Vietnamese diacritics. */
public final class TextNormalizer {

    private TextNormalizer() {
    }

    public static String answer(String value) {
        return value == null ? "" : value.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }

    public static String search(String value) {
        if (value == null) {
            return "";
        }
        String stripped = Normalizer.normalize(value.replace('đ', 'd').replace('Đ', 'D'), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return answer(stripped);
    }

    /** True when the query is blank or any of the fields contains it. */
    public static boolean matches(String query, String... fields) {
        String q = search(query);
        if (q.isEmpty()) {
            return true;
        }
        for (String field : fields) {
            if (search(field).contains(q)) {
                return true;
            }
        }
        return false;
    }
}
