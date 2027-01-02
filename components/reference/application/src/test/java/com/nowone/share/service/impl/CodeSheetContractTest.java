package com.nowone.share.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.BulkWrite.Mode;
import com.nowone.cm.service.BulkWrite.Result;
import com.nowone.share.service.ShareCodeService;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

class CodeSheetContractTest {
    private static final String LIST = "GQL:ShareCodeQuery.list";
    private final AuthorizedCodeBatch authorizedCodeBatch = mock(AuthorizedCodeBatch.class);
    private final ShareCodeService shareCodeService = mock(ShareCodeService.class);
    private final CmRequestContext company = new CmRequestContext("request", "session", "A", "A");

    private AnnotationConfigApplicationContext context() {
        AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();
        context.registerBean(AuthorizedCodeBatch.class, () -> authorizedCodeBatch);
        context.registerBean(ShareCodeService.class, () -> shareCodeService);
        context.register(CodeSheet.class);
        context.refresh();
        return context;
    }

    /** 기본 배치 구현을 등록하지 않아도 Spring이 두 계약으로 파일 서비스를 조립하고 CSV 사전 검증을 위임해야 한다. */
    @Test
    void delegatesValidationToReplacementBatch() {
        when(authorizedCodeBatch.authorize(LIST))
                .thenReturn(CmUserInfo.builder().oid("actor").compOid("A").build());
        when(authorizedCodeBatch.write(anyList(), eq(Mode.VALIDATE_ONLY))).thenReturn(List.of(Result.VALID));
        try (AnnotationConfigApplicationContext context = context()) {
            CodeSheet sheet = context.getBean(CodeSheet.class);
            byte[] csv = TabularFile.write(CodeSheet.Format.CSV, List.of(List.of(List.of("code"), List.of("001"))));
            ScopedValue.where(CmScopedHelper.CTX, company).run(() -> {
                CodeSheet.Report report = sheet.read(CodeSheet.Format.CSV, csv, Map.of(), Mode.VALIDATE_ONLY);
                assertEquals(List.of(Result.VALID), report.results());
            });
        }
        verify(authorizedCodeBatch).authorize(LIST);
        verify(authorizedCodeBatch)
                .write(
                        argThat(rows ->
                                rows.size() == 1 && "001".equals(rows.getFirst().getCode())),
                        eq(Mode.VALIDATE_ONLY));
        verifyNoMoreInteractions(authorizedCodeBatch);
        verifyNoInteractions(shareCodeService);
    }

    /** 같은 사용자의 내보내기 권한을 첫 요청 뒤 회수하면 두 번째 요청은 코드 조회 전에 거절해야 한다. */
    @Test
    void rejectsExportBeforeReadingRowsWhenPermissionIsRevoked() {
        when(authorizedCodeBatch.authorize(LIST))
                .thenReturn(CmUserInfo.builder().oid("actor").compOid("A").build())
                .thenThrow(new CmException(CmErrorCode.ACCESS_DENIED));
        try (AnnotationConfigApplicationContext context = context()) {
            CodeSheet sheet = context.getBean(CodeSheet.class);
            ScopedValue.where(CmScopedHelper.CTX, company).run(() -> {
                sheet.export(CodeSheet.Format.CSV, List.of());
                assertThrows(CmException.class, () -> sheet.export(CodeSheet.Format.CSV, List.of("restricted")));
            });
        }
        verify(authorizedCodeBatch, times(2)).authorize(LIST);
        verifyNoInteractions(shareCodeService);
    }
}
