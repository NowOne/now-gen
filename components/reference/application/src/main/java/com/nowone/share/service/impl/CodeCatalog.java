package com.nowone.share.service.impl;

import com.google.gson.Gson;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.share.cmm.dto.ShareCode;
import com.nowone.share.cmm.util.ShareCodeRules;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

final class CodeCatalog {
    enum Policy {
        SYSTEM,
        STANDARD,
        EXTENDABLE,
        USER
    }

    record Entry(String type, Policy policy, String code, String name) {}

    private final Map<String, Policy> types = new HashMap<>();
    private final Set<List<String>> fixed = new HashSet<>();
    final List<Entry> entries;

    static CodeCatalog load() {
        List<String> files = new ArrayList<>();
        try {
            for (Resource resource :
                    new PathMatchingResourcePatternResolver().getResources("classpath*:META-INF/nowone/codes.json"))
                files.add(resource.getContentAsString(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException("코드 정의 읽기 실패", e);
        }
        return new CodeCatalog(files);
    }

    CodeCatalog(List<String> files) {
        List<Entry> all = new ArrayList<>();
        for (String file : files)
            for (Entry entry : new Gson().fromJson(file, Entry[].class)) {
                ShareCode.DTO row = ShareCodeRules.validate(
                        ShareCode.DTO
                                .builder()
                                .codeType(entry.type())
                                .code(entry.code())
                                .codeName(entry.name())
                                .build(),
                        true);
                Policy previous = types.putIfAbsent(entry.type(), Objects.requireNonNull(entry.policy()));
                if (previous != null && previous != entry.policy()
                        || !fixed.add(List.of(entry.type(), entry.code()))
                        || !entry.type().equals(row.getCodeType())
                        || !entry.code().equals(row.getCode())
                        || !entry.name().equals(row.getCodeName()))
                    throw new IllegalArgumentException("코드 정의 중복 또는 충돌");
                all.add(entry);
            }
        entries = List.copyOf(all);
    }

    void requireWrite(ShareCode.DTO before, ShareCode.DTO change) {
        String type = before == null ? change.getCodeType() : before.getCodeType();
        Policy policy = types.getOrDefault(type, Policy.USER);
        if (change != null
                && change.getCodeType() != null
                && !type.equals(change.getCodeType())
                && types.containsKey(change.getCodeType())) deny();
        if (policy == Policy.USER) return;
        if (policy == Policy.SYSTEM || before == null && policy == Policy.STANDARD) deny();
        if (before == null) {
            if (fixed.contains(List.of(type, change.getCode()))) deny();
        } else if (change == null) {
            if (policy == Policy.STANDARD || fixed.contains(List.of(type, before.getCode()))) deny();
        } else if ((policy == Policy.STANDARD || fixed.contains(List.of(type, before.getCode())))
                && change.getItemStatus() != null
                && !change.getItemStatus().equals(before.getItemStatus())) {
            deny();
        } else if (change.getCodeType() != null && !type.equals(change.getCodeType())
                || change.getCode() != null && !before.getCode().equals(change.getCode())) deny();
    }

    private static void deny() {
        throw new CmException(CmErrorCode.ACCESS_DENIED);
    }
}
