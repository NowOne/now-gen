package com.nowone.share.service.impl;

import com.nowone.cm.cache.CmCache;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.CmAccessChecker;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.share.cmm.constant.ShareConst.CacheKey;
import java.time.Instant;
import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

/** 회사별 공유 모델 캐시만 다룬다. 임의 키와 인증 캐시를 받지 않는다. */
@Service
public class CacheOperations {
    public enum Scope {
        CONFIG,
        CODE,
        COMMON_IP
    }

    public record Audit(Instant time, String actor, Scope scope, String category, String result) {}

    public record Stats(long cleared, long absent, long failed) {}

    private static final Logger log = LoggerFactory.getLogger(CacheOperations.class);
    private final CmCache<Object> cmObjectCache;
    private final Optional<LoggedInfoService> loggedInfoService;
    private final Optional<CmAccessChecker> cmAccessChecker;
    private final Map<String, Deque<Audit>> recent = new HashMap<>();

    public CacheOperations(
            @Qualifier("cmObjectCache") CmCache<Object> cmObjectCache,
            Optional<LoggedInfoService> loggedInfoService,
            @Qualifier("gqlAmAccessChecker") Optional<CmAccessChecker> cmAccessChecker) {
        this.cmAccessChecker = cmAccessChecker;
        this.cmObjectCache = cmObjectCache;
        this.loggedInfoService = loggedInfoService;
    }

    private String authorize(String company) {
        CmRequestContext ctx = CmScopedHelper.ctx();
        CmUserInfo user = loggedInfoService
                .filter(LoggedInfoService::isLogin)
                .map(LoggedInfoService::loginUser)
                .orElse(null);
        if (ctx == null
                || ctx.getSchemaId().isBlank()
                || user == null
                || user.getOid() == null
                || user.getOid().isBlank()
                || company == null
                || company.isBlank()
                || company.contains(":")
                || !company.equals(ctx.getCompOid())
                || !company.equals(user.getCompOid())
                || cmAccessChecker.isEmpty()
                || !cmAccessChecker.get().check(user.getOid(), "GQL:ShareSolidCacheMutation.remove"))
            throw new CmException(CmErrorCode.ACCESS_DENIED);
        return user.getOid();
    }

    public Audit clear(String company, Scope scope, String category) {
        String actor = authorize(company);
        if (scope == null
                || (scope == Scope.CODE
                        ? category == null || !category.matches("[\\p{L}0-9_.-]{1,20}")
                        : category != null)) throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR);
        String key = switch (scope) {
            case CODE -> CacheKey.shareCode(company, category);
            case CONFIG -> CacheKey.configMap(company);
            case COMMON_IP -> CacheKey.commonIp(company);
        };
        String result = "FAILED";
        Audit audit;
        try {
            if (!cmObjectCache.keys().contains(key)) result = "ABSENT";
            else {
                cmObjectCache.remove(key);
                if (cmObjectCache.keys().contains(key)) throw new IllegalStateException("캐시 제거 확인 실패");
                result = "CLEARED";
            }
        } finally {
            audit = new Audit(Instant.now(), actor, scope, category, result);
            record(company, audit);
        }
        return audit;
    }

    private synchronized void record(String company, Audit audit) {
        log.info("공유 캐시 초기화 company={} audit={}", company, audit);
        Deque<Audit> entries = recent.computeIfAbsent(company, k -> new ArrayDeque<>());
        if (entries.size() >= 500) entries.removeFirst();
        entries.addLast(audit);
    }

    public synchronized List<Audit> history(String company) {
        authorize(company);
        return List.copyOf(recent.getOrDefault(company, new ArrayDeque<>()));
    }

    /** 해당 회사의 최근 500건 중 지정한 범위의 처리 통계다. */
    public Stats stats(String company, Scope scope) {
        List<Audit> records = history(company).stream()
                .filter(entry -> entry.scope() == scope)
                .toList();
        return new Stats(count(records, "CLEARED"), count(records, "ABSENT"), count(records, "FAILED"));
    }

    private static long count(List<Audit> records, String result) {
        return records.stream().filter(entry -> entry.result().equals(result)).count();
    }
}
