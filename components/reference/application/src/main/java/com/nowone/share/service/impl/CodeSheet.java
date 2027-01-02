package com.nowone.share.service.impl;

import com.nowone.cm.constant.FieldGrade;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.BulkWrite.Mode;
import com.nowone.cm.service.BulkWrite.Result;
import com.nowone.share.cmm.dto.ShareCode;
import com.nowone.share.service.ShareCodeService;
import com.nowone.share.service.impl.TabularFile.Line;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Function;
import org.springframework.stereotype.Service;

/** 공통 코드의 서버 측 파일 입출력. 한 파일의 모든 시트를 같은 트랜잭션으로 반영한다. */
@Service
public class CodeSheet {
    public enum Format {
        CSV,
        TSV,
        XLSX
    }

    public record Error(int sheet, int row, String field, String reason) {}

    public record Report(List<Result> results, List<Error> errors) {
        public byte[] csv() {
            List<List<String>> rows = new ArrayList<>();
            rows.add(List.of("sheet", "row", "field", "reason"));
            for (Error error : errors)
                rows.add(List.of("" + error.sheet(), "" + error.row(), error.field(), error.reason()));
            return TabularFile.write(Format.CSV, List.of(rows));
        }
    }

    private record Column(String name, Function<ShareCode.DTO, ?> get) {}

    private static final List<Column> COLUMNS = List.of(
                    new Column("codeType", ShareCode.DTO::getCodeType), new Column("code", ShareCode.DTO::getCode),
                    new Column("codeName", ShareCode.DTO::getCodeName),
                            new Column("codeNote", ShareCode.DTO::getCodeNote),
                    new Column("sortOrder", ShareCode.DTO::getSortOrder),
                            new Column("updateTime", ShareCode.DTO::getUpdateTime))
            .stream()
            .filter(c -> !FieldGrade.of(c.name()).protectedStorage())
            .toList();
    private final DefaultShareCodeBatch defaultShareCodeBatch;
    private final ShareCodeService shareCodeService;

    public CodeSheet(DefaultShareCodeBatch defaultShareCodeBatch, ShareCodeService shareCodeService) {
        this.defaultShareCodeBatch = defaultShareCodeBatch;
        this.shareCodeService = shareCodeService;
    }

    /** 빈 목록은 양식만 출력한다. */
    public byte[] export(Format format, List<String> ids) {
        identity();
        if (ids.size() > 100) throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR);
        List<List<String>> table = new ArrayList<>();
        table.add(COLUMNS.stream().map(Column::name).toList());
        for (String id : ids) {
            ShareCode.DTO row = shareCodeService.get(id);
            if (row == null) throw new CmException(CmErrorCode.ACCESS_DENIED);
            table.add(COLUMNS.stream()
                    .map(c -> Objects.toString(c.get().apply(row), ""))
                    .toList());
        }
        return TabularFile.write(format, List.of(table));
    }

    private List<String> identity() {
        String actor =
                defaultShareCodeBatch.authorize("GQL:ShareCodeQuery.list").getOid();
        return List.of(
                actor, CmScopedHelper.ctx().getCompOid(), CmScopedHelper.ctx().getSchemaId());
    }

    /** 실행기는 회사와 인증 컨텍스트를 복원해야 한다. 실행 직전에 주체와 권한을 재확인한다. */
    public CompletableFuture<Report> submit(
            Executor executor, Format format, byte[] file, Map<String, String> aliases, Mode mode) {
        List<String> owner = identity();
        byte[] copy = file.clone();
        Map<String, String> mapping = Map.copyOf(aliases);
        return CompletableFuture.supplyAsync(
                () -> {
                    if (!owner.equals(identity())) throw new CmException(CmErrorCode.ACCESS_DENIED);
                    return read(format, copy, mapping, mode);
                },
                executor);
    }

    public Report read(Format format, byte[] file, Map<String, String> aliases, Mode mode) {
        identity();
        List<Line> locations = new ArrayList<>();
        List<ShareCode.DTO> rows = new ArrayList<>();
        List<Error> errors = new ArrayList<>();
        List<String> header = List.of();
        int sheet = 0;
        for (Line line : TabularFile.read(format, file)) {
            if (sheet != line.sheet()) {
                sheet = line.sheet();
                header = line.values().stream()
                        .map(v -> aliases.getOrDefault(v, v))
                        .toList();
                if (!COLUMNS.stream().map(Column::name).toList().containsAll(header)
                        || new HashSet<>(header).size() != header.size())
                    throw new CmException(CmErrorCode.ACCESS_DENIED);
                continue;
            }
            locations.add(line);
            if (line.values().size() > header.size()) {
                errors.add(new Error(sheet, line.row(), "", "columns"));
                continue;
            }
            Map<String, String> values = new HashMap<>();
            for (int i = 0; i < line.values().size(); i++)
                values.put(header.get(i), line.values().get(i));
            rows.add(ShareCode.DTO
                    .builder()
                    .codeType(values.get("codeType"))
                    .code(values.get("code"))
                    .codeName(values.get("codeName"))
                    .codeNote(values.get("codeNote"))
                    .sortOrder(number(values, "sortOrder", line, errors))
                    .updateTime(number(values, "updateTime", line, errors))
                    .build());
        }
        if (locations.isEmpty() || locations.size() > 100) throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR);
        if (!errors.isEmpty()) return new Report(List.of(), List.copyOf(errors));
        List<Result> results = defaultShareCodeBatch.write(rows, mode);
        for (int i = 0; i < results.size(); i++)
            if (results.get(i) == Result.INVALID) {
                Line line = locations.get(i);
                errors.add(new Error(line.sheet(), line.row(), "", "invalid"));
            }
        return new Report(results, List.copyOf(errors));
    }

    private static Long number(Map<String, String> values, String key, Line line, List<Error> errors) {
        String raw = values.get(key);
        if (raw == null || raw.isBlank()) return null;
        try {
            return Long.valueOf(raw);
        } catch (NumberFormatException e) {
            errors.add(new Error(line.sheet(), line.row(), key, "integer"));
            return null;
        }
    }
}
