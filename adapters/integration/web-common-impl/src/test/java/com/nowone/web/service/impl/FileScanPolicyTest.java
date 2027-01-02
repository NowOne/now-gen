package com.nowone.web.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.flm.cmm.dto.FlmFile;
import com.nowone.flm.cmm.dto.FlmFileItem;
import com.nowone.flm.service.FlmFileInterService;
import com.nowone.web.mvc.upload.FileScanner;
import com.nowone.web.mvc.upload.FileUploadInfo;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

class FileScanPolicyTest {
    @TempDir
    Path root;

    private final FlmFileInterService files = mock();
    private final LoggedInfoService login = mock();

    private DefaultFileUploadService service(FileScanner scanner) {
        when(login.loginUser())
                .thenReturn(CmUserInfo.builder().oid("me").compOid("corp").build());
        return new DefaultFileUploadService(files, login, root.toString(), Optional.ofNullable(scanner));
    }

    /** 같은 바이트라도 회사별로 파일을 분리하고 켠 회사에서만 저장 공간을 재사용한다. */
    @Test
    void companyDeduplication() throws Exception {
        when(files.saveFile(anyString(), any(), anyBoolean()))
                .thenAnswer(call -> FlmFile.DTO
                        .builder()
                        .oid(((FlmFileItem.DTO) call.getArgument(1)).getStorageKey())
                        .build());
        DefaultFileUploadService adapter = new DefaultFileUploadService(
                files, login, root.toString(), Optional.empty(), new FileDeduplication(java.util.Set.of("A", "C")));
        for (String company : java.util.List.of("A", "B", "C")) {
            when(login.loginUser())
                    .thenReturn(
                            CmUserInfo.builder().compOid(company).oid("owner").build());
            ScopedValue.where(
                            com.nowone.cm.context.CmScopedHelper.CTX,
                            new com.nowone.cm.context.CmRequestContext("r", "s", company, company))
                    .call(() -> {
                        assertNotEquals(
                                adapter.uploadFile(uploaded(company + "1")).fileOid(),
                                adapter.uploadFile(uploaded(company + "2")).fileOid());
                        return null;
                    });
            assertEquals(
                    !company.equals("B"), Files.isSameFile(root.resolve(company + "1"), root.resolve(company + "2")));
        }
        assertFalse(Files.isSameFile(root.resolve("A1"), root.resolve("C1")));
        Files.delete(root.resolve("A1"));
        assertEquals(42, Files.readAllBytes(root.resolve("A2"))[0]);
        ScopedValue.where(
                        com.nowone.cm.context.CmScopedHelper.CTX,
                        new com.nowone.cm.context.CmRequestContext("r", "s", "A", "A"))
                .run(() -> assertThrows(IllegalArgumentException.class, () -> adapter.uploadFile(uploaded("foreign"))));
        verify(files, times(6)).saveFile(anyString(), any(), anyBoolean());
    }

    /** 내부 링크는 지정한 수신자만 읽고, 외부 링크는 운영 설정과 철회 여부를 매번 확인한다. */
    @Test
    void sharing() throws Exception {
        DefaultFileUploadService source = service(null);
        Files.writeString(root.resolve("origin"), "only this file");
        when(files.getFile("file"))
                .thenReturn(FlmFile.DTO
                        .builder()
                        .oid("file")
                        .itemStatus("ENABLED")
                        .fileName("name")
                        .fileSize(14L)
                        .currentItemOid("i")
                        .item(FlmFileItem.DTO
                                .builder()
                                .oid("i")
                                .storageKey("origin")
                                .storageType("LOCAL")
                                .fileSize(14L)
                                .scanStatus("CLEAN")
                                .build())
                        .build());
        java.util.concurrent.atomic.AtomicBoolean allowed = new java.util.concurrent.atomic.AtomicBoolean();
        FileShares shares = new FileShares(
                files,
                source,
                login,
                (action, args) -> login.loginUser().getOid().equals("me"),
                Optional.of(company -> allowed.get()),
                root.toString());
        com.nowone.cm.context.CmRequestContext request =
                new com.nowone.cm.context.CmRequestContext("r", "s", "corp", "A");
        ScopedValue.where(com.nowone.cm.context.CmScopedHelper.CTX, request).call(() -> {
            assertThrows(
                    org.springframework.web.server.ResponseStatusException.class, () -> shares.issue("file", "", true));
            String personal = shares.issue("file", "reader", false).token();
            allowed.set(true);
            String external = shares.issue("file", "", true).token();
            assertEquals(
                    "only this file", new String(shares.open(external).getBody().getContentAsByteArray()));
            allowed.set(false);
            assertThrows(org.springframework.web.server.ResponseStatusException.class, () -> shares.open(external));
            allowed.set(true);
            shares.revoke(external);
            assertThrows(org.springframework.web.server.ResponseStatusException.class, () -> shares.open(external));
            assertThrows(org.springframework.web.server.ResponseStatusException.class, () -> shares.open(personal));
            when(login.loginUser())
                    .thenReturn(
                            CmUserInfo.builder().oid("reader").compOid("corp").build());
            assertThrows(
                    org.springframework.web.server.ResponseStatusException.class,
                    () -> shares.issue("file", "reader", false));
            assertThrows(org.springframework.web.server.ResponseStatusException.class, () -> shares.revoke(personal));
            assertEquals(
                    "only this file", new String(shares.open(personal).getBody().getContentAsByteArray()));
            ScopedValue.where(
                            com.nowone.cm.context.CmScopedHelper.CTX,
                            new com.nowone.cm.context.CmRequestContext("r", "s", "other", "B"))
                    .run(() -> assertThrows(
                            org.springframework.web.server.ResponseStatusException.class, () -> shares.open(personal)));
            return null;
        });
    }

    private FileUploadInfo uploaded() throws IOException {
        return uploaded("item");
    }

    private FileUploadInfo uploaded(String key) throws IOException {
        return FileUploadInfo.from(
                new MockMultipartFile("file", "file.txt", "text/plain", new byte[] {42}),
                Map.of("folderOid", "folder", "scanStatus", "CLEAN"),
                root,
                root.resolve(key),
                20,
                20);
    }

    /** 회사가 다르면 과거 항목을 조회하지 않으며 같은 회사여도 위험 판정을 다시 적용한다. */
    @Test
    void revisionRequiresCompanyAndScan() {
        DefaultFileUploadService adapter = service(input -> FileScanner.Result.CLEAN);
        ScopedValue.where(
                        com.nowone.cm.context.CmScopedHelper.CTX,
                        new com.nowone.cm.context.CmRequestContext("r", "s", "other", "B"))
                .run(() -> assertNull(adapter.revision("file", 1, null)));
        verifyNoInteractions(files);
        when(files.revision("file", 1, null))
                .thenReturn(FlmFileItem.DTO
                        .builder()
                        .fileOid("file")
                        .scanStatus("INFECTED")
                        .build());
        ScopedValue.where(
                        com.nowone.cm.context.CmScopedHelper.CTX,
                        new com.nowone.cm.context.CmRequestContext("r", "s", "corp", "A"))
                .run(() -> assertThrows(IllegalArgumentException.class, () -> adapter.revision("file", 1, null)));
    }

    /** 저장 후 원본이 사라지거나 잘린 경우 검사기 없이도 일반 파일과 첨부 등록을 모두 중단한다. */
    @Test
    void rejectsMissingOrTruncatedFileBeforeRegistration() throws IOException {
        FileUploadInfo upload = uploaded();
        DefaultFileUploadService adapter = service(null);
        Files.write(upload.targetPath(), new byte[0]);
        assertThrows(UncheckedIOException.class, () -> adapter.uploadFile(upload));
        assertThrows(UncheckedIOException.class, () -> adapter.uploadAttach(upload));
        Files.delete(upload.targetPath());
        assertThrows(UncheckedIOException.class, () -> adapter.uploadFile(upload));
        assertThrows(UncheckedIOException.class, () -> adapter.uploadAttach(upload));
        verifyNoInteractions(files);
    }

    /** 요청에 위조한 정상 판정이 있더라도 미설치면 미검사, 설치했을 때만 실제 저장한 바이트로 판정한다. */
    @Test
    void trustedScannerAloneCanAssertClean() throws Exception {
        FileUploadInfo upload = uploaded();
        when(files.saveFile(anyString(), any(), anyBoolean()))
                .thenReturn(FlmFile.DTO.builder().oid("file").build());
        service(null).uploadFile(upload);
        service(input -> input.read() == 42 ? FileScanner.Result.CLEAN : FileScanner.Result.INFECTED)
                .uploadFile(upload);
        verify(files).saveFile(eq("folder"), argThat(item -> "SKIPPED".equals(item.getScanStatus())), eq(false));
        verify(files).saveFile(eq("folder"), argThat(item -> "CLEAN".equals(item.getScanStatus())), eq(false));
    }

    /** 위험·판정 불가·장애가 발생하면 일반 파일과 임시 첨부 모두 DB에 등록하지 않는다. */
    @Test
    void rejectsUnsafeOrUnavailableScanner() throws Exception {
        FileUploadInfo upload = uploaded();
        for (FileScanner scanner : new FileScanner[] {
            input -> FileScanner.Result.INFECTED,
            input -> FileScanner.Result.UNKNOWN,
            input -> null,
            input -> {
                throw new IOException("unavailable");
            }
        }) {
            DefaultFileUploadService adapter = service(scanner);
            assertThrows(RuntimeException.class, () -> adapter.uploadFile(upload));
            assertThrows(RuntimeException.class, () -> adapter.uploadAttach(upload));
        }
        verifyNoInteractions(files);
    }

    /** 재검사 중이거나 위험 상태인 저장 파일과 파생본의 다운로드 정보를 반환하지 않는다. */
    @Test
    void unavailableAndUnsafeArtifactsRemainBlocked() {
        for (String status : new String[] {"PENDING", "SKIPPED", "FAILED", "INFECTED"}) {
            FlmFileItem.DTO item = FlmFileItem.DTO.builder().scanStatus(status).build();
            when(files.getAttachItem("item")).thenReturn(item);
            when(files.getFile("file"))
                    .thenReturn(FlmFile.DTO.builder().item(item).build());
            DefaultFileUploadService adapter = service(input -> FileScanner.Result.CLEAN);
            assertThrows(IllegalArgumentException.class, () -> adapter.getAttachDownInfo("item"));
            assertThrows(IllegalArgumentException.class, () -> adapter.getFileDownInfo("file"));
        }
    }
}
