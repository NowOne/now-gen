package com.nowone.cm.data.jpa.persistence.abst;

import java.util.Objects;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/** offset과 limit를 이용한 Pageable. 유효하지 않은 값은 offset 0, limit 10으로 정규화한다. */
public final class OffsetLimitPageable implements Pageable {

    private static final long DEFAULT_OFFSET = 0L;
    static final int DEFAULT_LIMIT = 10;

    private final long offset;
    private final int limit;
    private final Sort sort;

    public OffsetLimitPageable(int offset, int limit) {
        this(offset, limit, Sort.unsorted());
    }

    public OffsetLimitPageable(int offset, int limit, Sort sort) {
        this((long) offset, limit, sort);
    }

    private OffsetLimitPageable(long offset, int limit, Sort sort) {
        this.offset = offset >= 0 ? offset : DEFAULT_OFFSET;
        this.limit = limit > 0 ? limit : DEFAULT_LIMIT;
        this.sort = sort != null ? sort : Sort.unsorted();
    }

    public static OffsetLimitPageable of(int offset, int limit) {
        return of(offset, limit, Sort.unsorted());
    }

    public static OffsetLimitPageable of(int offset, int limit, Sort sort) {
        return new OffsetLimitPageable(offset, limit, sort);
    }

    @Override
    public int getPageNumber() {
        long pageNumber = offset / limit;
        return pageNumber > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) pageNumber;
    }

    @Override
    public int getPageSize() {
        return limit;
    }

    @Override
    public long getOffset() {
        return offset;
    }

    @Override
    public Sort getSort() {
        return sort;
    }

    @Override
    public OffsetLimitPageable next() {
        long nextOffset = offset > Long.MAX_VALUE - limit ? Long.MAX_VALUE : offset + limit;
        return new OffsetLimitPageable(nextOffset, limit, sort);
    }

    @Override
    public OffsetLimitPageable previousOrFirst() {
        return hasPrevious() ? new OffsetLimitPageable(Math.max(DEFAULT_OFFSET, offset - limit), limit, sort) : first();
    }

    @Override
    public OffsetLimitPageable first() {
        return new OffsetLimitPageable(DEFAULT_OFFSET, limit, sort);
    }

    @Override
    public OffsetLimitPageable withPage(int pageNumber) {
        int normalizedPageNumber = Math.max(pageNumber, 0);
        return new OffsetLimitPageable((long) normalizedPageNumber * limit, limit, sort);
    }

    @Override
    public boolean hasPrevious() {
        return offset > DEFAULT_OFFSET;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof OffsetLimitPageable that)) return false;
        return offset == that.offset && limit == that.limit && sort.equals(that.sort);
    }

    @Override
    public int hashCode() {
        return Objects.hash(offset, limit, sort);
    }

    @Override
    public String toString() {
        return "OffsetLimitPageable{" + "offset=" + offset + ", limit=" + limit + ", sort=" + sort + '}';
    }
}
