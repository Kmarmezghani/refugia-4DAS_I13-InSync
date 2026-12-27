package com.awd.ms3_familles.dto;

import java.util.List;

public record PageResponse<T>(List<T> content, int page, int size,
                              long totalElements, int totalPages) {
    public static <T> PageResponse<T> de(List<T> all, int page, int size) {
        int p = Math.max(page, 0);
        int s = Math.min(Math.max(size, 1), 100);
        int from = (int) Math.min((long) p * s, all.size());
        int to = Math.min(from + s, all.size());
        return new PageResponse<>(all.subList(from, to), p, s,
                all.size(), (all.size() + s - 1) / s);
    }
}