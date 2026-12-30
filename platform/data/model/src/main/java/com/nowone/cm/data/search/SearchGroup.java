package com.nowone.cm.data.search;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/** 자식 그룹과 직접 조건을 같은 논리 연산으로 묶는다. 분배법칙으로 조건을 늘리지 않는다. */
public record SearchGroup(boolean or, List<SearchColumn> columnList, List<SearchGroup> groups) implements Serializable {
    static final int MAX_DEPTH = 5;
    static final int MAX_NODES = 64;

    public SearchGroup {
        columnList = List.copyOf(columnList);
        groups = List.copyOf(groups);
        if (columnList.isEmpty() && groups.isEmpty()) {
            throw new IllegalArgumentException("빈 검색 그룹");
        }
        for (SearchColumn column : columnList) {
            if (column.getColumn() == null || column.getColumn().isBlank()) {
                throw new IllegalArgumentException("검색 필드 누락");
            }
        }
        checkLimits(columnList.size(), groups, 1, MAX_NODES);
    }

    /** 하위 조건을 포함한 누적 예산을 검사한다. */
    static int checkLimits(int columns, List<SearchGroup> groups, int depth, int remaining) {
        if (depth > MAX_DEPTH || columns >= remaining) {
            throw new IllegalArgumentException("검색 조건 한도 초과");
        }
        remaining -= 1 + columns;
        for (SearchGroup child : groups) {
            remaining = checkLimits(child.columnList.size(), child.groups, depth + 1, remaining);
        }
        return remaining;
    }

    Stream<SearchColumn> columns() {
        return Stream.concat(columnList.stream(), groups.stream().flatMap(SearchGroup::columns));
    }

    /** 전송 객체의 가변 목록과 분리한다. 깊이를 먼저 확인해 순환 입력도 차단한다. */
    static SearchGroup from(SearchInput.Group input) {
        return input == null ? null : convert(input, 1, new int[] {MAX_NODES});
    }

    private static SearchGroup convert(SearchInput.Group input, int depth, int[] budget) {
        if (input == null || depth > MAX_DEPTH || --budget[0] < 0) {
            throw new IllegalArgumentException("검색 그룹 한도 초과");
        }
        List<SearchColumn> columns = new ArrayList<>();
        if (input.columnList() != null) {
            for (SearchInput.Column column : input.columnList()) {
                if (column == null || --budget[0] < 0) {
                    throw new IllegalArgumentException("검색 조건 오류");
                }
                columns.add(new SearchColumn(column.getColumn(), column.getKeyword(), column.getOpType()));
            }
        }
        List<SearchGroup> children = new ArrayList<>();
        if (input.groups() != null) {
            for (SearchInput.Group child : input.groups()) {
                children.add(convert(child, depth + 1, budget));
            }
        }
        return new SearchGroup(Boolean.TRUE.equals(input.or()), columns, children);
    }

    SearchInput.Group toInput() {
        return new SearchInput.Group(
                or,
                columnList.stream()
                        .map(c -> new SearchInput.Column(c.getColumn(), c.getKeyword(), c.getOpType()))
                        .toList(),
                groups.stream().map(SearchGroup::toInput).toList());
    }
}
