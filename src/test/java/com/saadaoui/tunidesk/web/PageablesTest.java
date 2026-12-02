package com.saadaoui.tunidesk.web;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PageablesTest {

    private static final Set<String> ALLOWED = Set.of("createdAt", "title");

    @Test
    void capsRequestedSizeAtMaximum() {

        Pageable pageable = Pageables.create(0, 5_000, "createdAt", "desc", ALLOWED);

        assertThat(pageable.getPageSize()).isEqualTo(Pageables.MAX_PAGE_SIZE);
        assertThat(pageable.getSort().getOrderFor("createdAt").getDirection())
                .isEqualTo(Sort.Direction.DESC);
    }

    @Test
    void appliesAscendingDirection() {

        Pageable pageable = Pageables.create(2, 25, "title", "asc", ALLOWED);

        assertThat(pageable.getPageNumber()).isEqualTo(2);
        assertThat(pageable.getPageSize()).isEqualTo(25);
        assertThat(pageable.getSort().getOrderFor("title").getDirection())
                .isEqualTo(Sort.Direction.ASC);
    }

    @Test
    void rejectsNegativePage() {

        assertThatThrownBy(() -> Pageables.create(-1, 10, "createdAt", "desc", ALLOWED))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Page index");
    }

    @Test
    void rejectsNonPositiveSize() {

        assertThatThrownBy(() -> Pageables.create(0, 0, "createdAt", "desc", ALLOWED))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Page size");
    }

    @Test
    void rejectsUnsupportedSortField() {

        assertThatThrownBy(() -> Pageables.create(0, 10, "password", "desc", ALLOWED))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Unsupported sort field");
    }

    @Test
    void rejectsUnsupportedDirection() {

        assertThatThrownBy(() -> Pageables.create(0, 10, "createdAt", "sideways", ALLOWED))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Unsupported sort direction");
    }
}
