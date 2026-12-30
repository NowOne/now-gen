package com.nowone.cm.a2ui;

import tools.jackson.databind.JsonNode;

/** 신뢰하는 회사와 경로에 편집본을 저장한다. revision은 게시 여부와 무관한 현재 편집 버전이다. */
public record A2uiPageCommand(String company, String slug, String source, long revision, JsonNode spec) {}
