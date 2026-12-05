package com.example.busbookingmanagement.application.common;

public record PageQuery(int page, int size, String sortBy, boolean ascending) {
    public PageQuery {
        page = Math.max(page, 0);
        size = Math.min(Math.max(size, 1), 200);
        sortBy = sortBy == null || sortBy.isBlank() ? "createdAt" : sortBy;
    }
}
