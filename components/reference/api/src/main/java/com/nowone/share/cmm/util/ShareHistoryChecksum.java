package com.nowone.share.cmm.util;

import com.nowone.cm.util.ShaUtil;
import com.nowone.share.cmm.dto.ShareHistory;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

/** 일반 이력과 롤백 이력이 공유하는 저장 체크섬 형식. 기존 행과 비교할 수 있도록 필드 순서와 null 표기를 유지한다. */
public final class ShareHistoryChecksum {

    private static final String NULL_MARKER = "|";
    private static final String FIELD_SEP = "\u001F"; // Unit Separator (ASCII 31)

    private ShareHistoryChecksum() {}

    public static String calculate(ShareHistory.DTO dto) {
        return sha256(inputOf(dto));
    }

    public static String sha256(String value) {
        return ShaUtil.toSha256Hex(value.getBytes(StandardCharsets.UTF_8));
    }

    public static String inputOf(ShareHistory.DTO dto) {
        Objects.requireNonNull(dto, "dto");

        return String.join(
                FIELD_SEP,
                nullSafe(dto.getActionType()),
                nullSafe(dto.getTargetType()),
                nullSafe(dto.getTargetOid()),
                nullSafe(dto.getHistBefore()),
                nullSafe(dto.getHistAfter()),
                String.valueOf(dto.getEventTime() == null ? 0L : dto.getEventTime()));
    }

    private static String nullSafe(Object value) {
        return value == null ? NULL_MARKER : value.toString();
    }
}
