package com.nowone.login.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.search.SearchColumn;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.login.cmm.dto.LoginAlk;
import com.nowone.login.persistence.LoginAlkRepository;
import com.nowone.login.service.LoginAlkService;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/** 공개 create-only 메서드와 저장소 경계를 검증한다. 실제 DB 경합/트랜잭션 롤백을 입증하는 테스트는 아니다. */
class DefaultLoginAlkServiceTest {
    private IdGenerator idGenerator;
    private LoginAlkRepository loginAlkRepository;
    private DefaultLoginAlkService defaultLoginAlkService;

    @BeforeEach
    void prepareRepositoryBoundary() {
        idGenerator = mock(IdGenerator.class);
        loginAlkRepository = mock(LoginAlkRepository.class);
        defaultLoginAlkService = new DefaultLoginAlkService(idGenerator, loginAlkRepository);
    }

    @Test
    void returnsExistingSameOwnerWithoutUpdatingAnyField() {
        // 같은 키/소유자는 입력 OID·설명·회사 등으로 기존 행을 덮어쓰지 않고 기존 객체 그대로 반환한다.
        LoginAlk.DTO existing = connection("owner-1").toBuilder()
                .oid("existing-oid")
                .alkNote("original")
                .build();
        LoginAlk.DTO requested = connection("owner-1").toBuilder()
                .oid("untrusted-oid")
                .alkNote("replacement")
                .build();
        when(loginAlkRepository.getFirst(any(SearchParam.class))).thenReturn(existing);
        assertSame(existing, defaultLoginAlkService.addIfAbsent(requested));
        assertEquals("original", existing.getAlkNote());
        verify(loginAlkRepository, never()).add(any());
        verify(loginAlkRepository, never()).edit(any());
        verifyNoInteractions(idGenerator);
    }

    @Test
    void rejectsAnotherOwnerWithoutOverwrite() {
        // 이미 연결된 계정의 소유자를 바꾸려는 요청은 고정 SNS 오류로 거부하고 쓰기를 호출하지 않는다.
        LoginAlk.DTO existing =
                connection("owner-1").toBuilder().oid("existing-oid").build();
        when(loginAlkRepository.getFirst(any(SearchParam.class))).thenReturn(existing);
        CmException exception =
                assertThrows(CmException.class, () -> defaultLoginAlkService.addIfAbsent(connection("owner-2")));
        assertEquals(CmErrorCode.SNS_FAILED.getErrorId(), exception.getErrorId());
        assertEquals("owner-1", existing.getUserOid());
        verify(loginAlkRepository, never()).edit(any());
        verify(loginAlkRepository, never()).add(any());
        verifyNoInteractions(idGenerator);
    }

    @Test
    void insertsWithFreshOidIgnoringInputOidAndUsesExistingGlobalKey() {
        // 호출자 OID는 재사용하지 않는다. 기존 company 없는 세 항목 키를 SearchParam으로 조회한다.
        LoginAlk.DTO requested =
                connection("owner-1").toBuilder().oid("caller-chosen-oid").build();
        when(idGenerator.id()).thenReturn("fresh-oid");
        when(loginAlkRepository.add(any(LoginAlk.DTO.class)))
                .thenAnswer(invocation -> invocation.getArgument(0, LoginAlk.DTO.class));
        LoginAlk.DTO result = defaultLoginAlkService.addIfAbsent(requested);
        assertNotSame(requested, result);
        assertEquals("fresh-oid", result.getOid());
        assertEquals("caller-chosen-oid", requested.getOid());
        assertEquals("owner-1", result.getUserOid());
        ArgumentCaptor<SearchParam> searchParam = ArgumentCaptor.forClass(SearchParam.class);
        verify(loginAlkRepository).getFirst(searchParam.capture());
        assertEquals(
                List.of(
                        new SearchColumn("alkType", "SNS"),
                        new SearchColumn("alkSite", "LinkedIn"),
                        new SearchColumn("alkId", "subject-hash")),
                searchParam.getValue().getColumnList());
        verify(loginAlkRepository, times(1)).add(result);
        verify(loginAlkRepository, never()).edit(any());
        verify(idGenerator, times(1)).id();
    }

    @Test
    void rejectsMissingDtoKeyOrOwnerBeforeRepositoryAccess() {
        // null·빈 문자열·공백 필수값이 저장소의 넓은 조회나 잘못된 insert 조건으로 흘러가지 않아야 한다.
        LoginAlk.DTO valid = connection("owner-1");
        List<LoginAlk.DTO> invalid = Arrays.asList(
                null,
                valid.toBuilder().alkType(null).build(),
                valid.toBuilder().alkType(" ").build(),
                valid.toBuilder().alkSite("").build(),
                valid.toBuilder().alkSite("\t").build(),
                valid.toBuilder().alkId(null).build(),
                valid.toBuilder().alkId(" ").build(),
                valid.toBuilder().userOid(null).build(),
                valid.toBuilder().userOid("").build());
        for (LoginAlk.DTO requested : invalid) {
            assertThrows(CmException.class, () -> defaultLoginAlkService.addIfAbsent(requested));
        }
        verifyNoInteractions(loginAlkRepository, idGenerator);
    }

    @Test
    void propagatesInsertFailureWithoutRetryOrEditFallback() {
        // 저장소의 경합/쓰기 실패를 같은 트랜잭션에서 성공으로 바꾸지 않는다. 실제 unique 제약 검증은 별도다.
        IllegalStateException writeFailure = new IllegalStateException("fixture insert conflict");
        when(idGenerator.id()).thenReturn("fresh-oid");
        when(loginAlkRepository.add(any(LoginAlk.DTO.class))).thenThrow(writeFailure);
        assertSame(
                writeFailure,
                assertThrows(
                        IllegalStateException.class, () -> defaultLoginAlkService.addIfAbsent(connection("owner-1"))));
        verify(loginAlkRepository, times(1)).add(any(LoginAlk.DTO.class));
        verify(loginAlkRepository, never()).edit(any());
        verify(loginAlkRepository, times(1)).getFirst(any(SearchParam.class));
    }

    @Test
    void retainsLegacyAddUpsertContractOnlyOnLegacyEntryPoint() {
        // 기존 범용 add의 upsert 의미는 유지한다. SNS 신규 경로가 이를 호출하지 않는 것은 위 테스트로 구분한다.
        LoginAlk.DTO existing =
                connection("owner-1").toBuilder().oid("existing-oid").build();
        LoginAlk.DTO requested =
                connection("owner-2").toBuilder().oid("provided-oid").build();
        when(loginAlkRepository.getFirst(any(SearchParam.class))).thenReturn(existing);
        when(loginAlkRepository.edit(any(LoginAlk.DTO.class)))
                .thenAnswer(invocation -> invocation.getArgument(0, LoginAlk.DTO.class));
        LoginAlk.DTO result = defaultLoginAlkService.add(requested);
        assertEquals("existing-oid", result.getOid());
        assertEquals("owner-2", result.getUserOid());
        verify(loginAlkRepository).edit(result);
        verify(loginAlkRepository, never()).add(any());
    }

    @Test
    void defaultContractRejectsUnsupportedImplementationsWithoutUpsertFallback() {
        // 실제 인터페이스 default body를 실행한다. 내부 reflection이나 기존 add로의 대체 구현은 쓰지 않는다.
        LoginAlkService loginAlkService = mock(LoginAlkService.class, CALLS_REAL_METHODS);
        assertThrows(UnsupportedOperationException.class, () -> loginAlkService.addIfAbsent(connection("owner-1")));
        verify(loginAlkService, never()).add(any(LoginAlk.DTO.class));
        verify(loginAlkService, never()).edit(any(LoginAlk.DTO.class));
    }

    private LoginAlk.DTO connection(String owner) {
        return LoginAlk.DTO
                .builder()
                .compOid("corpcompany0001")
                .alkType("SNS")
                .alkSite("LinkedIn")
                .alkId("subject-hash")
                .userOid(owner)
                .build();
    }
}
