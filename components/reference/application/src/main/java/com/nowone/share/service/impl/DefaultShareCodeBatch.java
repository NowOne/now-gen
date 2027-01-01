package com.nowone.share.service.impl;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.BatchRunner;
import com.nowone.cm.service.BatchTransactions;
import com.nowone.cm.service.BatchTransactions.Outcome;
import com.nowone.cm.service.BulkWrite;
import com.nowone.cm.service.CmAccessChecker;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.share.cmm.dto.ShareCode;
import com.nowone.share.cmm.util.ShareCodeRules;
import com.nowone.share.service.ShareCodeBatch;
import com.nowone.share.service.ShareCodeService;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;

@Service
public class DefaultShareCodeBatch implements ShareCodeBatch {
    private final PlatformTransactionManager platformTransactionManager;
    private final ShareCodeService shareCodeService;
    private final Optional<LoggedInfoService> loggedInfoService;
    private final Optional<CmAccessChecker> cmAccessChecker;

    public DefaultShareCodeBatch(
            PlatformTransactionManager platformTransactionManager,
            ShareCodeService shareCodeService,
            Optional<LoggedInfoService> loggedInfoService,
            @Qualifier("gqlAmAccessChecker") Optional<CmAccessChecker> cmAccessChecker) {
        this.platformTransactionManager = platformTransactionManager;
        this.shareCodeService = shareCodeService;
        this.loggedInfoService = loggedInfoService;
        this.cmAccessChecker = cmAccessChecker;
    }

    @Override
    public List<Outcome> validate(List<ShareCode.DTO> rows) {
        return BatchTransactions.validate(platformTransactionManager, prepare(rows), validator());
    }

    @Override
    public List<Outcome> add(List<ShareCode.DTO> rows, BatchTransactions<ShareCode.DTO> units) {
        return units.apply(platformTransactionManager, prepare(rows), validator(), shareCodeService::add);
    }

    @Override
    public BatchRunner.Run start(List<ShareCode.DTO> rows, BatchRunner runner) {
        List<ShareCode.DTO> input = prepare(rows);
        String schema = CmScopedHelper.ctx().getSchemaId();
        Set<Key> keys = new HashSet<>();
        for (ShareCode.DTO row : input)
            if (!keys.add(new Key(row.getCodeType(), row.getCode())))
                throw new CmException("rows", CmErrorCode.DATA_VALIDATE_ERROR);
        return runner.start(
                input.size(),
                () -> {
                    CmUserInfo actor = authorize();
                    ShareCode.DTO first = input.getFirst();
                    if (!schema.equals(CmScopedHelper.ctx().getSchemaId())
                            || !actor.getCompOid().equals(first.getCompOid())
                            || !actor.getOid().equals(first.getInsertUser()))
                        throw new CmException(CmErrorCode.ACCESS_DENIED);
                },
                (from, to) -> BatchTransactions.<ShareCode.DTO>all()
                        .apply(
                                platformTransactionManager,
                                input.subList(from, to),
                                validator(),
                                shareCodeService::add));
    }

    @Override
    public List<BulkWrite.Result> write(List<ShareCode.DTO> rows, BulkWrite.Mode mode) {
        CmUserInfo actor = authorize("GQL:ShareCodeQuery.list");
        switch (mode) {
            case INSERT, INSERT_IGNORE -> authorize("GQL:ShareCodeMutation.add");
            case UPDATE -> authorize("GQL:ShareCodeMutation.edit");
            case UPSERT, VALIDATE_ONLY -> {
                authorize("GQL:ShareCodeMutation.add");
                authorize("GQL:ShareCodeMutation.edit");
            }
        }
        List<ShareCode.DTO> input = prepare(rows, actor, true);
        return BulkWrite.apply(
                platformTransactionManager,
                input,
                mode,
                row -> resolve(row, mode),
                shareCodeService::add,
                shareCodeService::edit);
    }

    private BulkWrite.Target<Key, ShareCode.DTO> resolve(ShareCode.DTO row, BulkWrite.Mode mode) {
        String type = row.getCodeType();
        String code = row.getCode();
        ShareCode.DTO before;
        if (row.getOid() != null && !row.getOid().isBlank()) {
            before = shareCodeService.get(row.getOid());
            if (before == null
                    || type != null && !type.equals(before.getCodeType())
                    || code != null && !code.equals(before.getCode())) return null;
            type = before.getCodeType();
            code = before.getCode();
        } else {
            if (type == null || type.isBlank() || code == null || code.isBlank()) return null;
            List<ShareCode.DTO> matches = shareCodeService.list(SearchParam.builder()
                    .isOr(false)
                    .addColumn("codeType", type)
                    .addColumn("code", code)
                    .build());
            if (matches.size() > 1) return null;
            before = matches.isEmpty() ? null : matches.getFirst();
            if (before != null && (!type.equals(before.getCodeType()) || !code.equals(before.getCode()))) return null;
        }
        if (!ShareCodeRules.issues(row, before == null, 1).isEmpty()) return null;
        if (before == null && row.getUpdateTime() != null) return null;
        if (before != null && mode != BulkWrite.Mode.INSERT_IGNORE) {
            if (row.getUpdateTime() == null || !row.getUpdateTime().equals(before.getUpdateTime())) return null;
            row = row.toBuilder()
                    .oid(before.getOid())
                    .itemStatus(null)
                    .insertUser(null)
                    .updateUser(row.getInsertUser())
                    .build();
        }
        return new BulkWrite.Target<>(new Key(type, code), before != null, row);
    }

    private CmUserInfo authorize() {
        return authorize("GQL:ShareCodeMutation.add");
    }

    private CmUserInfo authorize(String permission) {
        CmRequestContext context = CmScopedHelper.ctx();
        CmUserInfo actor = loggedInfoService
                .filter(LoggedInfoService::isLogin)
                .map(LoggedInfoService::loginUser)
                .orElse(null);
        if (context == null
                || context.getSchemaId().isBlank()
                || actor == null
                || actor.getOid() == null
                || actor.getOid().isBlank()
                || actor.getCompOid() == null
                || actor.getCompOid().isBlank()
                || !actor.getCompOid().equals(context.getCompOid())
                || cmAccessChecker.isEmpty()
                || !cmAccessChecker.get().check(actor.getOid(), permission))
            throw new CmException(CmErrorCode.ACCESS_DENIED);
        return actor;
    }

    private List<ShareCode.DTO> prepare(List<ShareCode.DTO> rows) {
        return prepare(rows, authorize(), false);
    }

    private List<ShareCode.DTO> prepare(List<ShareCode.DTO> rows, CmUserInfo actor, boolean identify) {
        if (rows == null || rows.isEmpty() || rows.size() > 100)
            throw new CmException("rows", CmErrorCode.DATA_VALIDATE_ERROR);
        // 개별 커밋을 시작하기 전에 마지막 행까지 검사한다. 등록자와 상태는 서버에서 정한다.
        return rows.stream()
                .<ShareCode.DTO>map(row -> {
                    if (row == null
                            || !identify
                                    && row.getOid() != null
                                    && !row.getOid().isBlank())
                        throw new CmException("rows", CmErrorCode.DATA_VALIDATE_ERROR);
                    if (row.getCompOid() != null && !actor.getCompOid().equals(row.getCompOid()))
                        throw new CmException(CmErrorCode.ACCESS_DENIED);
                    return ShareCode.DTO
                            .builder()
                            .oid(identify ? strip(row.getOid()) : null)
                            .updateTime(identify ? row.getUpdateTime() : null)
                            .codeType(strip(row.getCodeType()))
                            .code(strip(row.getCode()))
                            .codeName(row.getCodeName())
                            .codeNote(row.getCodeNote())
                            .sortOrder(row.getSortOrder())
                            .clearCodeNote(row.getClearCodeNote())
                            .defaultSortOrder(row.getDefaultSortOrder())
                            .compOid(actor.getCompOid())
                            .insertUser(actor.getOid())
                            .itemStatus(CmConst.ItemStatus.ENABLED)
                            .build();
                })
                .toList();
    }

    private static String strip(String value) {
        return value == null ? null : value.strip();
    }

    private record Key(String type, String code) {}

    private Predicate<ShareCode.DTO> validator() {
        Set<Key> seen = new HashSet<>();
        return row -> ShareCodeRules.issues(row, true, 1).isEmpty()
                && seen.add(new Key(row.getCodeType(), row.getCode()))
                && shareCodeService.count(SearchParam.builder()
                                .isOr(false)
                                .addColumn("codeType", row.getCodeType())
                                .addColumn("code", row.getCode())
                                .build())
                        == 0;
    }
}
