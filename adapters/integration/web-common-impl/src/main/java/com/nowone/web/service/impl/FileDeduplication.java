package com.nowone.web.service.impl;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.flm.cmm.dto.FlmFileItem;
import com.nowone.web.mvc.upload.FileSystemStorage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.*;
import java.util.*;

/** 불변 로컬 원본만 대상으로 한다. 경로는 참조별로 유지하고 마지막 링크 삭제 시 저장 공간이 반환된다. */
public final class FileDeduplication {
    private record Key(String company, String schema, String hash) {}

    private final Set<String> enabled;
    private final LinkedHashMap<Key, String> recent = new LinkedHashMap<>(128, .75f, true);

    public FileDeduplication(Set<String> enabled) {
        this.enabled = Set.copyOf(enabled);
    }

    synchronized void store(FileSystemStorage storage, FlmFileItem.DTO item) {
        String company = item.getCompOid();
        CmRequestContext context = CmScopedHelper.ctx();
        if (context != null && !Objects.equals(context.getCompOid(), company))
            throw new IllegalArgumentException("회사 불일치");
        if (enabled.isEmpty()) return;
        if (company == null
                || company.isBlank()
                || context == null
                || context.getSchemaId().isBlank()
                || item.getInsertUser() == null
                || item.getInsertUser().isBlank()) throw new IllegalArgumentException("파일 저장 회사와 사용자 확인 필요");
        if (!enabled.contains(company)
                || item.getFileHash() == null
                || item.getFileHash().isBlank()) return;
        Key key = new Key(company, context.getSchemaId(), item.getFileHash());
        String previous = recent.get(key);
        try {
            if (previous != null && !previous.equals(item.getStorageKey())) {
                Optional<Path> original = storage.find(previous);
                Path target = storage.requireFile(item.getStorageKey());
                if (original.isPresent() && Files.mismatch(original.get(), target) == -1) {
                    Path link = target.resolveSibling(UUID.randomUUID().toString());
                    Files.createLink(link, original.get());
                    try {
                        Files.move(link, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                    } finally {
                        Files.deleteIfExists(link);
                    }
                }
            }
            recent.put(key, item.getStorageKey());
            if (recent.size() > 10000) recent.pollFirstEntry();
        } catch (IOException failure) {
            throw new UncheckedIOException("회사 내 중복 저장 처리 실패", failure);
        }
    }
}
