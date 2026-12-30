package com.nowone.cm.data.jpa.persistence.abst;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

class OffsetLimitPageableTest {

    @Test
    void usesDefaultsForInvalidArguments() {
        OffsetLimitPageable pageable = OffsetLimitPageable.of(-1, 0, null);

        assertThat(pageable.getOffset()).isZero();
        assertThat(pageable.getPageSize()).isEqualTo(10);
        assertThat(pageable.getSort()).isEqualTo(Sort.unsorted());
    }

    @Test
    void preservesOffsetLimitAndSort() {
        Sort sort = Sort.by(Sort.Direction.DESC, "name");

        OffsetLimitPageable pageable = OffsetLimitPageable.of(25, 10, sort);

        assertThat(pageable.getOffset()).isEqualTo(25);
        assertThat(pageable.getPageNumber()).isEqualTo(2);
        assertThat(pageable.getPageSize()).isEqualTo(10);
        assertThat(pageable.getSort()).isEqualTo(sort);
    }

    @Test
    void navigatesUsingOffsetInsteadOfTreatingItAsPageNumber() {
        OffsetLimitPageable pageable = OffsetLimitPageable.of(25, 10);

        assertThat(pageable.next().getOffset()).isEqualTo(35);
        assertThat(pageable.previousOrFirst().getOffset()).isEqualTo(15);
        assertThat(pageable.first().getOffset()).isZero();
        assertThat(pageable.withPage(3).getOffset()).isEqualTo(30);
    }

    @Test
    void usesFirstPageForNegativePageNumber() {
        Pageable pageable = OffsetLimitPageable.of(25, 10).withPage(-1);

        assertThat(pageable.getOffset()).isZero();
    }
}
