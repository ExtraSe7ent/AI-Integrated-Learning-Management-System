package vn.edu.vju.lms.common.web;

import java.util.List;

public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {

    /** Pages an already filtered list in memory; page is 0-based and size is clamped to 1..200. */
    public static <T> PageResponse<T> of(List<T> all, int page, int size) {
        int safeSize = Math.min(Math.max(size, 1), 200);
        int safePage = Math.max(page, 0);
        int from = Math.min(safePage * safeSize, all.size());
        int to = Math.min(from + safeSize, all.size());
        int pages = (int) Math.ceil(all.size() / (double) safeSize);
        return new PageResponse<>(List.copyOf(all.subList(from, to)), safePage, safeSize, all.size(), pages);
    }
}
