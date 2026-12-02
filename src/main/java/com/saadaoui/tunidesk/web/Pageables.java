package com.saadaoui.tunidesk.web;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.Locale;
import java.util.Set;

public final class Pageables {

    public static final int DEFAULT_PAGE_SIZE = 10;

    public static final int MAX_PAGE_SIZE = 100;

    private Pageables() {
    }

    public static Pageable create(int page, int size, String sortBy, String direction,
                                  Set<String> allowedSortFields) {

        if (page < 0) {
            throw new IllegalArgumentException("Page index must not be negative");
        }

        if (size < 1) {
            throw new IllegalArgumentException("Page size must be at least 1");
        }

        if (sortBy == null || !allowedSortFields.contains(sortBy)) {
            throw new IllegalArgumentException("Unsupported sort field: " + sortBy);
        }

        Sort.Direction sortDirection = switch (direction == null ? "" : direction.toLowerCase(Locale.ROOT)) {
            case "asc" -> Sort.Direction.ASC;
            case "desc" -> Sort.Direction.DESC;
            default -> throw new IllegalArgumentException("Unsupported sort direction: " + direction);
        };

        return PageRequest.of(page, Math.min(size, MAX_PAGE_SIZE), Sort.by(sortDirection, sortBy));
    }
}
