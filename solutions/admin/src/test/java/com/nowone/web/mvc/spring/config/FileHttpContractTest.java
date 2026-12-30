package com.nowone.web.mvc.spring.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.service.CmAccessChecker;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.flm.cmm.dto.FlmAttach;
import com.nowone.flm.cmm.dto.FlmFile;
import com.nowone.flm.cmm.dto.FlmFileFolder;
import com.nowone.flm.cmm.dto.FlmFileItem;
import com.nowone.flm.service.FlmAttachService;
import com.nowone.flm.service.FlmFileFolderService;
import com.nowone.flm.service.FlmFileInterService;
import com.nowone.flm.service.FlmFileService;
import com.nowone.web.mvc.cm.filter.impl.CmRequestContextFilter;
import com.nowone.web.mvc.controller.AdminFileAccessChecker;
import com.nowone.web.mvc.controller.FileHttpBrowseController;
import com.nowone.web.mvc.upload.FileAccessChecker;
import com.nowone.web.mvc.upload.FileDownInfo;
import com.nowone.web.mvc.upload.FileInfo;
import com.nowone.web.mvc.upload.FileStreamActionRegistry;
import com.nowone.web.mvc.upload.FileUploadInfo;
import com.nowone.web.mvc.upload.FileUploadService;
import com.nowone.web.mvc.upload.controller.DefaultFileDownloadController;
import com.nowone.web.mvc.upload.controller.DefaultFileUploadController;
import com.nowone.web.service.impl.DefaultFileUploadService;
import jakarta.servlet.ServletException;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.BeansException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.mock.web.MockServletContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

/** 실제 관리자 보안 체인과 기본 파일 MVC 조립을 외부 서비스 없이 검증한다. */
class FileHttpContractTest {

    private static final String ALLOWED_ADMIN = "allowed-admin";
    private static final String FILE_OID = "file-allowed";
    private static final String ITEM_OID = "item-allowed";
    private static final String UPLOAD = "/api/upload";
    private static final String ATTACH = "/api/attach";
    private static final String DOWNLOAD = "/api/files/download/" + FILE_OID;
    private static final String REMOVE = UPLOAD + "/" + ITEM_OID;
    private static final byte[] FILE_BYTES = "local fixture".getBytes(StandardCharsets.UTF_8);

    @TempDir
    Path storage;

    private final FileUploadService fileUploadService = mock(FileUploadService.class);
    private final CmAccessChecker cmAccessChecker = mock(CmAccessChecker.class);

    private final FlmFileInterService flmFileInterService = mock(FlmFileInterService.class);

    /** http-upload 프로필에서 권한이 있는 업로드는 등록되어 원본과 식별자를 저장한다. */
    @Test
    void uploadIsAvailableWithHttpUploadProfile() throws Exception {
        LocalFileService localFileService = new LocalFileService(storage);
        try (AnnotationConfigWebApplicationContext context = activeContext(localFileService)) {
            assertThat(context.getBeansOfType(FileAccessChecker.class)).hasSize(1);
            assertThat(context.getBeansOfType(DefaultFileUploadController.class))
                    .hasSize(1);
            assertThat(context.getBeansOfType(DefaultFileDownloadController.class))
                    .hasSize(1);
            registerSample(secureMvc(context));
            Path original =
                    storage.resolve(localFileService.getFileDownInfo(FILE_OID).storageKey());
            assertThat(Files.readAllBytes(original)).isEqualTo(FILE_BYTES);
        }
    }

    /** http-upload 프로필이 비활성인 서버에는 업로드·다운로드·목록 주소가 등록되지 않는다. */
    @Test
    void scanningCommonUploadModuleDoesNotRegisterFileEndpoints() throws Exception {
        try (AnnotationConfigWebApplicationContext context = mvcContext()) {
            context.scan("com.nowone.web.mvc.upload");
            context.refresh();
            MockMvc mvc = secureMvc(context);
            mvc.perform(multipart(UPLOAD)
                            .file(sampleFile())
                            .param("folderOid", "folder-allowed")
                            .with(user(ALLOWED_ADMIN).roles("ADMIN"))
                            .with(csrf()))
                    .andExpect(status().isNotFound());
            mvc.perform(get(DOWNLOAD).with(user(ALLOWED_ADMIN).roles("ADMIN"))).andExpect(status().isNotFound());
            mvc.perform(get("/api/files/folders").with(user(ALLOWED_ADMIN).roles("ADMIN")))
                    .andExpect(status().isNotFound());
        }
    }

    /** 검사기가 false를 반환하면 파일 조회와 저장에 진입하기 전에 거부한다. */
    @Test
    void negativeCheckerResultBlocksFileOperations() throws Exception {
        try (AnnotationConfigWebApplicationContext context = mvcContext()) {
            context.getEnvironment().addActiveProfile("http-upload");
            context.scan("com.nowone.web.mvc.upload");
            FileAccessChecker checker = mock(FileAccessChecker.class);
            context.addBeanFactoryPostProcessor(beanFactory -> {
                beanFactory.registerSingleton("fileUploadService", fileUploadService);
                beanFactory.registerSingleton("fileAccessChecker", checker);
            });
            context.refresh();
            MockMvc mvc = secureMvc(context);
            mvc.perform(get(DOWNLOAD).with(user(ALLOWED_ADMIN).roles("ADMIN"))).andExpect(status().isForbidden());
            mvc.perform(multipart(UPLOAD)
                            .file(sampleFile())
                            .param("folderOid", "folder-allowed")
                            .param("fileOid", FILE_OID)
                            .with(user(ALLOWED_ADMIN).roles("ADMIN"))
                            .with(csrf()))
                    .andExpect(status().isForbidden());
            verify(checker).check(FileAccessChecker.downloadType, Map.of("fileId", FILE_OID));
            verify(checker)
                    .check(FileAccessChecker.uploadType, Map.of("folderOid", "folder-allowed", "fileOid", FILE_OID));
            verifyNoInteractions(fileUploadService);
        }
    }

    /** 관리자 파일 경로는 객체 인가가 연결되지 않으면 기동하지 않는다. */
    @Test
    void fileControllersRequireObjectAccess() {
        try (AnnotationConfigWebApplicationContext context = mvcContext()) {
            context.getEnvironment().addActiveProfile("http-upload");
            context.scan("com.nowone.web.mvc.upload");
            context.addBeanFactoryPostProcessor(
                    beanFactory -> beanFactory.registerSingleton(FileUploadService.class.getName(), fileUploadService));
            assertThatThrownBy(context::refresh)
                    .isInstanceOf(BeansException.class)
                    .hasStackTraceContaining("FileAccessChecker");
        }
    }

    /** 취소 대상이 첨부 항목으로 확인되지 않을 경우 동일 ID의 논리 파일을 삭제하면 안 된다. */
    @Test
    void uploadCancellationDoesNotDeleteLogicalFile() {
        DefaultFileUploadService adapter =
                new DefaultFileUploadService(flmFileInterService, mock(LoggedInfoService.class), storage.toString());
        assertThatThrownBy(() -> adapter.removeFile(ITEM_OID)).isInstanceOf(IllegalArgumentException.class);
        verify(flmFileInterService, never()).removeFile(any());
    }
    /** 업로드 응답 유실 시 새 전송 파일만 정리하고 기존 파일 및 무관한 파일을 보존한다. */
    @Test
    void attachmentRetryDiscardsOnlyNewPhysicalArtifact() throws Exception {
        LoggedInfoService loggedInfoService = mock(LoggedInfoService.class);
        when(loggedInfoService.loginUser())
                .thenReturn(CmUserInfo.builder()
                        .oid(ALLOWED_ADMIN)
                        .compOid("company")
                        .build());
        Path existing = storage.resolve("existing.txt");
        Path duplicate = storage.resolve("duplicate.txt");
        Files.write(existing, FILE_BYTES);
        FileUploadInfo upload = FileUploadInfo.from(
                sampleFile(), Map.of("fileOid", FILE_OID, "tempId", ITEM_OID), storage, duplicate, 200, 200);
        FlmFileItem.DTO item = FlmFileItem.DTO
                .builder()
                .oid(ITEM_OID)
                .fileOid(FILE_OID)
                .insertUser(ALLOWED_ADMIN)
                .storageKey("existing.txt")
                .storageType("LOCAL")
                .build();
        when(flmFileInterService.saveAttach(any())).thenReturn(item);
        DefaultFileUploadService adapter =
                new DefaultFileUploadService(flmFileInterService, loggedInfoService, storage.toString());
        assertThat(adapter.uploadAttach(upload).itemOid()).isEqualTo(ITEM_OID);
        assertThat(existing).exists();
        assertThat(duplicate).doesNotExist();
    }

    /** 취소는 확인된 임시 첨부의 항목과 물리 파일만 제거하고 동일 그룹의 다른 파일은 보존한다. */
    @Test
    void cancellationRemovesOnlyTemporaryAttachmentItem() throws Exception {
        LoggedInfoService loggedInfoService = mock(LoggedInfoService.class);
        when(loggedInfoService.loginUser())
                .thenReturn(CmUserInfo.builder()
                        .oid(ALLOWED_ADMIN)
                        .compOid("company")
                        .build());
        Path target = storage.resolve("cancel.txt");
        Path unrelated = storage.resolve("other.txt");
        Files.write(target, FILE_BYTES);
        Files.write(unrelated, FILE_BYTES);
        FlmFileItem.DTO item = FlmFileItem.DTO
                .builder()
                .oid(ITEM_OID)
                .fileOid(FILE_OID)
                .insertUser(ALLOWED_ADMIN)
                .storageKey("cancel.txt")
                .storageType("LOCAL")
                .itemStatus("ENABLED")
                .build();
        when(flmFileInterService.getAttachItem(ITEM_OID)).thenReturn(item);
        when(flmFileInterService.removeAttach(any()))
                .thenReturn(item.toBuilder().itemStatus("DISABLED").build());
        DefaultFileUploadService adapter =
                new DefaultFileUploadService(flmFileInterService, loggedInfoService, storage.toString());
        assertThat(adapter.removeFile(ITEM_OID).itemOid()).isEqualTo(ITEM_OID);
        assertThat(target).doesNotExist();
        assertThat(unrelated).exists();
        verify(flmFileInterService, never()).removeFile(any());
    }
    /** DB 비활성 전이가 실패하면 원본과 썸네일을 지우지 않아야 한다. */
    @Test
    void failedCancellationMetadataPreservesPhysicalArtifacts() throws Exception {
        LoggedInfoService loggedInfoService = mock(LoggedInfoService.class);
        when(loggedInfoService.loginUser())
                .thenReturn(CmUserInfo.builder()
                        .oid(ALLOWED_ADMIN)
                        .compOid("company")
                        .build());
        Path target = storage.resolve("pending.txt");
        Path thumbnail = storage.resolve("pending-thumbnail.txt");
        Files.write(target, FILE_BYTES);
        Files.write(thumbnail, FILE_BYTES);
        FlmFileItem.DTO item = FlmFileItem.DTO
                .builder()
                .oid(ITEM_OID)
                .fileOid(FILE_OID)
                .insertUser(ALLOWED_ADMIN)
                .storageKey("pending.txt")
                .thumbnailPath("pending-thumbnail.txt")
                .storageType("LOCAL")
                .itemStatus("ENABLED")
                .build();
        when(flmFileInterService.getAttachItem(ITEM_OID)).thenReturn(item);
        when(flmFileInterService.removeAttach(any())).thenThrow(new IllegalStateException("db failure"));
        DefaultFileUploadService adapter =
                new DefaultFileUploadService(flmFileInterService, loggedInfoService, storage.toString());
        assertThatThrownBy(() -> adapter.removeFile(ITEM_OID)).hasMessageContaining("db failure");
        assertThat(target).exists();
        assertThat(thumbnail).exists();
    }

    /** 물리 정리 도중 실패해도 접근은 계속 차단되고 동일 취소 ID 재시도에서 남은 파일을 정리한다. */
    @Test
    void disabledCancellationCanRetryAfterPartialPhysicalFailure() throws Exception {
        LoggedInfoService loggedInfoService = mock(LoggedInfoService.class);
        when(loggedInfoService.loginUser())
                .thenReturn(CmUserInfo.builder()
                        .oid(ALLOWED_ADMIN)
                        .compOid("company")
                        .build());
        Path target = storage.resolve("retry-cleanup.txt");
        Path thumbnail = storage.resolve("retry-thumbnail.txt");
        Files.write(target, FILE_BYTES);
        Files.write(thumbnail, FILE_BYTES);
        FlmFileItem.DTO enabled = FlmFileItem.DTO
                .builder()
                .oid(ITEM_OID)
                .fileOid(FILE_OID)
                .insertUser(ALLOWED_ADMIN)
                .storageKey("retry-cleanup.txt")
                .thumbnailPath("retry-thumbnail.txt")
                .storageType("LOCAL")
                .itemStatus("ENABLED")
                .build();
        FlmFileItem.DTO disabled = enabled.toBuilder().itemStatus("DISABLED").build();
        when(flmFileInterService.getAttachItem(ITEM_OID)).thenReturn(enabled, disabled);
        when(flmFileInterService.removeAttach(any())).thenAnswer(invocation -> {
            // DB 비활성 전이 이후 물리 정리 전에 썸네일 대상이 일시적으로 유효하지 않게 된다.
            Files.delete(thumbnail);
            Files.createDirectory(thumbnail);
            return disabled;
        });
        DefaultFileUploadService adapter =
                new DefaultFileUploadService(flmFileInterService, loggedInfoService, storage.toString());
        assertThatThrownBy(() -> adapter.cancelAttach(FILE_OID, ITEM_OID))
                .isInstanceOf(java.io.UncheckedIOException.class);
        assertThat(target).doesNotExist();
        assertThat(thumbnail).isDirectory();
        Files.delete(thumbnail);
        Files.write(thumbnail, FILE_BYTES);
        assertThat(adapter.cancelAttach(FILE_OID, ITEM_OID).itemOid()).isEqualTo(ITEM_OID);
        assertThat(thumbnail).doesNotExist();
        verify(flmFileInterService, times(1)).removeAttach(any());
    }

    /** 늦게 도달하는 업로드를 막기 위해 존재하지 않는 취소 ID도 비활성 상태로 저장한다. */
    @Test
    void cancellationReservesUnknownTemporaryItem() {
        LoggedInfoService loggedInfoService = mock(LoggedInfoService.class);
        when(loggedInfoService.loginUser())
                .thenReturn(CmUserInfo.builder()
                        .oid(ALLOWED_ADMIN)
                        .compOid("company")
                        .build());
        when(flmFileInterService.saveAttach(any())).thenAnswer(invocation -> {
            FlmFileItem.DTO marker = invocation.getArgument(0);
            assertThat(marker.getItemStatus()).isEqualTo("DISABLED");
            assertThat(marker.getUploadStatus()).isEqualTo("FAILED");
            assertThat(marker.getFileSize()).isZero();
            return marker;
        });
        DefaultFileUploadService adapter =
                new DefaultFileUploadService(flmFileInterService, loggedInfoService, storage.toString());
        assertThat(adapter.cancelAttach(FILE_OID, ITEM_OID).itemOid()).isEqualTo(ITEM_OID);
        verify(flmFileInterService, never()).removeAttach(any());
    }

    /** 역할 및 CSRF 실패는 객체 인가보다 먼저 처리되고 저장소를 건드리지 않는다. */
    @Test
    void securityFiltersRejectAnonymousNonAdminAndMissingOrInvalidCsrf() throws Exception {
        try (AnnotationConfigWebApplicationContext context = activeContext()) {
            MockMvc mockMvc = secureMvc(context);
            mockMvc.perform(get(DOWNLOAD)).andExpect(redirectedUrl("/mng/login"));
            mockMvc.perform(get(DOWNLOAD).with(user(ALLOWED_ADMIN).roles("USER")))
                    .andExpect(redirectedUrl("/error/denied"));
            mockMvc.perform(multipart(ATTACH)
                            .file(sampleFile())
                            .param("fileOid", "file-allowed")
                            .with(user(ALLOWED_ADMIN).roles("ADMIN")))
                    .andExpect(redirectedUrl("/error/denied"));
            mockMvc.perform(delete(REMOVE)
                            .with(user(ALLOWED_ADMIN).roles("ADMIN"))
                            .with(csrf().useInvalidToken()))
                    .andExpect(redirectedUrl("/error/denied"));
            verifyNoInteractions(cmAccessChecker);
            verifyNoInteractions(fileUploadService);
            assertThat(storageEntries()).isEmpty();
        }
    }

    /** 역할이 있어도 객체 접근이 거부되면 조회, 업로드, 첨부, 삭제에 진입하지 않는다. */
    @Test
    void deniedOrIndeterminateObjectAccessDoesNotReachStorage() throws Exception {
        Path existing = Files.write(storage.resolve("existing.txt"), FILE_BYTES);
        try (AnnotationConfigWebApplicationContext context = activeContext()) {
            MockMvc mockMvc = secureMvc(context);
            mockMvc.perform(get(DOWNLOAD).with(user("other-admin").roles("ADMIN")))
                    .andExpect(status().isForbidden());
            for (String route : java.util.List.of("download", "view", "thumb", "share", "list", "convert")) {
                mockMvc.perform(get("/api/attach/" + route + "/unknown-file")
                                .with(user(ALLOWED_ADMIN).roles("ADMIN")))
                        .andExpect(status().isForbidden());
            }
            mockMvc.perform(get("/api/files/thumb/unavailable-file")
                            .with(user(ALLOWED_ADMIN).roles("ADMIN")))
                    .andExpect(status().isForbidden());
            mockMvc.perform(multipart(UPLOAD)
                            .file(sampleFile())
                            .param("folderOid", "folder-allowed")
                            .param("ownerOid", ALLOWED_ADMIN)
                            .with(user("other-admin").roles("ADMIN"))
                            .with(csrf()))
                    .andExpect(status().isForbidden());
            mockMvc.perform(multipart(UPLOAD)
                            .file(sampleFile())
                            .param("folderOid", "folder-allowed")
                            .param("fileOid", " " + FILE_OID)
                            .with(user(ALLOWED_ADMIN).roles("ADMIN"))
                            .with(csrf()))
                    .andExpect(status().isForbidden());
            mockMvc.perform(delete(REMOVE)
                            .with(user("other-admin").roles("ADMIN"))
                            .with(csrf()))
                    .andExpect(status().isForbidden());
            mockMvc.perform(multipart(ATTACH)
                            .file(sampleFile())
                            .with(user(ALLOWED_ADMIN).roles("ADMIN"))
                            .with(csrf()))
                    .andExpect(status().isForbidden());
            mockMvc.perform(multipart(UPLOAD)
                            .file(sampleFile())
                            .param("folderOid", "folder-allowed", "other-folder")
                            .with(user(ALLOWED_ADMIN).roles("ADMIN"))
                            .with(csrf()))
                    .andExpect(status().isForbidden());
            verifyNoInteractions(fileUploadService);
            assertThat(storageEntries()).containsExactly(existing);
            assertThat(Files.readAllBytes(existing)).isEqualTo(FILE_BYTES);
        }
    }

    /** 공통 삭제 경로는 임시 그룹과 항목의 소유권을 확인하고 해당 그룹의 취소만 호출한다. */
    @Test
    void commonRemovalRouteCancelsOnlyTheAuthorizedGroup() throws Exception {
        when(fileUploadService.cancelAttach("temporary-group", ITEM_OID))
                .thenReturn(new FileInfo("temporary-group", ITEM_OID, null, null, Map.of()));
        try (AnnotationConfigWebApplicationContext context = activeContext()) {
            MockMvc mvc = secureMvc(context);
            String remove = UPLOAD + "/remove/" + ITEM_OID;
            mvc.perform(delete(remove)
                            .param("fileOid", "other-group")
                            .with(user(ALLOWED_ADMIN).roles("ADMIN"))
                            .with(csrf()))
                    .andExpect(status().isForbidden());
            mvc.perform(delete(remove)
                            .param("fileOid", "temporary-group", "other-group")
                            .with(user(ALLOWED_ADMIN).roles("ADMIN"))
                            .with(csrf()))
                    .andExpect(status().isForbidden());
            verifyNoInteractions(fileUploadService);
            mvc.perform(delete(remove)
                            .param("fileOid", "temporary-group")
                            .with(user(ALLOWED_ADMIN).roles("ADMIN"))
                            .with(csrf()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.itemOid").value(ITEM_OID));
            verify(fileUploadService).cancelAttach("temporary-group", ITEM_OID);
            verify(fileUploadService, never()).removeFile(ITEM_OID);
        }
    }

    /** 신뢰 가능한 ADMIN과 업무 대상이 허용될 때만 실제 MVC 업로드가 파일을 보관한다. */
    @Test
    void authorizedUploadWritesOnlyToTemporaryStorage() throws Exception {
        when(fileUploadService.uploadFile(any()))
                .thenReturn(new FileInfo("file-allowed", "item-allowed", null, null, Map.of()));
        try (AnnotationConfigWebApplicationContext context = activeContext()) {
            secureMvc(context)
                    .perform(multipart(UPLOAD)
                            .file(sampleFile())
                            .param("folderOid", "folder-allowed")
                            .with(user(ALLOWED_ADMIN).roles("ADMIN"))
                            .with(csrf()))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.fileOid").value("file-allowed"))
                    .andExpect(jsonPath("$.itemOid").value("item-allowed"));
            ArgumentCaptor<FileUploadInfo> uploadInfo = ArgumentCaptor.forClass(FileUploadInfo.class);
            verify(fileUploadService).uploadFile(uploadInfo.capture());
            Path saved = uploadInfo.getValue().targetPath();
            assertThat(saved).startsWith(storage);
            assertThat(Files.readAllBytes(saved)).isEqualTo(FILE_BYTES);
            verify(cmAccessChecker).check(ALLOWED_ADMIN, "/adm/flm-file-manager");
        }
    }

    /** 물리 삭제 실패 시 요청이 실패하고 같은 삭제 ID의 메타데이터를 보존하여 재시도할 수 있다. */
    @Test
    void deletionFailurePreservesMetadataAndTheSameIdCanBeRetried() throws Exception {
        String itemOid = "item-allowed";
        Path original = Files.write(storage.resolve("saved.txt"), FILE_BYTES);
        FileInfo fileInfo = new FileInfo("file-allowed", itemOid, "saved.txt", null, Map.of());
        Map<String, FileInfo> metadata = new HashMap<>(Map.of(itemOid, fileInfo));
        AtomicBoolean failNextDelete = new AtomicBoolean(true);
        IOException storageFailure = new IOException("controlled physical deletion failure");
        when(fileUploadService.removeFile(itemOid)).thenAnswer(invocation -> {
            String requestedId = invocation.getArgument(0);
            FileInfo recorded = metadata.get(requestedId);
            if (recorded == null) {
                throw new IllegalStateException("삭제 메타데이터가 없습니다.");
            }
            try {
                if (failNextDelete.getAndSet(false)) {
                    throw storageFailure;
                }
                Files.deleteIfExists(storage.resolve(recorded.storedFilename()));
            } catch (IOException failure) {
                throw new UncheckedIOException(failure);
            }
            return metadata.remove(requestedId);
        });

        try (AnnotationConfigWebApplicationContext context = activeContext()) {
            MockMvc mockMvc = secureMvc(context);
            assertThatThrownBy(() -> mockMvc.perform(delete(REMOVE)
                            .with(user(ALLOWED_ADMIN).roles("ADMIN"))
                            .with(csrf())))
                    .isInstanceOf(ServletException.class)
                    .hasCauseInstanceOf(UncheckedIOException.class)
                    .hasRootCause(storageFailure);
            assertThat(metadata).containsEntry(itemOid, fileInfo);
            assertThat(Files.readAllBytes(original)).isEqualTo(FILE_BYTES);

            mockMvc.perform(delete(REMOVE)
                            .with(user(ALLOWED_ADMIN).roles("ADMIN"))
                            .with(csrf()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.itemOid").value(itemOid));
            assertThat(metadata).isEmpty();
            assertThat(original).doesNotExist();
            verify(fileUploadService, times(2)).removeFile(itemOid);
        }
    }

    /** 명시한 시험용 NAS 마운트의 새 하위 폴더에서만 같은 왕복 계약을 실행한다. */
    @Test
    @EnabledIfEnvironmentVariable(named = "NOW_TEST_NAS_ROOT", matches = ".+")
    void registeredFileRoundTripsOnMountedNas() throws Exception {
        Path root = Path.of(System.getenv("NOW_TEST_NAS_ROOT")).toRealPath();
        String type = Files.getFileStore(root).type().toLowerCase(java.util.Locale.ROOT);
        assertThat(type).isIn("nfs", "nfs4", "smbfs", "cifs", "afpfs");
        storage = Files.createTempDirectory(root, "now-attachment-test-");
        try {
            exerciseFileRoundTrip();
        } finally {
            try (var paths = Files.walk(storage)) {
                for (Path path :
                        paths.sorted(java.util.Comparator.reverseOrder()).toList()) {
                    Files.deleteIfExists(path);
                }
            }
        }
    }

    /** 등록, 비동기 조회, 삭제와 재조회가 별도 요청에서도 같은 로컬 파일과 메타데이터를 사용한다. */
    @Test
    void registeredFileCanBeDownloadedAndDeletedAcrossAuthenticatedRequests() throws Exception {
        exerciseFileRoundTrip();
    }

    private void exerciseFileRoundTrip() throws Exception {
        LocalFileService localFileService = new LocalFileService(storage);
        try (AnnotationConfigWebApplicationContext context = activeContext(localFileService)) {
            MockMvc mockMvc = secureMvc(context);
            registerSample(mockMvc);

            Path original =
                    storage.resolve(localFileService.getFileDownInfo(FILE_OID).storageKey());
            assertThat(original).isRegularFile();
            assertThat(Files.readAllBytes(original)).isEqualTo(FILE_BYTES);
            MvcResult download = mockMvc.perform(
                            get(DOWNLOAD).with(user(ALLOWED_ADMIN).roles("ADMIN")))
                    .andExpect(request().asyncStarted())
                    .andReturn();
            download.getAsyncResult(5_000);
            MvcResult completed = mockMvc.perform(asyncDispatch(download))
                    .andExpect(status().isOk())
                    .andExpect(content().contentType(MediaType.APPLICATION_OCTET_STREAM))
                    .andExpect(content().bytes(FILE_BYTES))
                    .andExpect(header().string(HttpHeaders.CONTENT_LENGTH, Integer.toString(FILE_BYTES.length)))
                    .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                    .andReturn();
            ContentDisposition disposition =
                    ContentDisposition.parse(completed.getResponse().getHeader(HttpHeaders.CONTENT_DISPOSITION));
            assertThat(disposition.isAttachment()).isTrue();
            assertThat(disposition.getFilename()).isEqualTo("sample.txt");

            mockMvc.perform(delete(REMOVE)
                            .with(user(ALLOWED_ADMIN).roles("ADMIN"))
                            .with(csrf()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.itemOid").value(ITEM_OID));
            assertThat(original).doesNotExist();
            assertThat(localFileService.filesByItemOid).isEmpty();
            // 권한이 있는 조회 범위이므로 삭제 후 미존재 여부는 테스트 서비스가 404로 결정한다.
            mockMvc.perform(get(DOWNLOAD).with(user(ALLOWED_ADMIN).roles("ADMIN")))
                    .andExpect(status().isNotFound())
                    .andExpect(request().asyncNotStarted());
        }
    }

    /** 썸네일이 생성되지 않는 일반 업로드는 관리 앱에 번들된 JPEG 대체 이미지를 전송한다. */
    @Test
    void absentThumbnailServesTheBundledJpeg() throws Exception {
        byte[] bundledJpeg;
        try (InputStream input = new ClassPathResource("static/images/no-image.jpg").getInputStream()) {
            bundledJpeg = input.readAllBytes();
        }
        LocalFileService localFileService = new LocalFileService(storage);
        try (AnnotationConfigWebApplicationContext context = activeContext(localFileService)) {
            MockMvc mockMvc = secureMvc(context);
            registerSample(mockMvc);
            assertThat(localFileService.getFileDownInfo(FILE_OID).thumbnailPath())
                    .isNull();

            MvcResult thumbnail = mockMvc.perform(get("/api/files/thumb/" + FILE_OID)
                            .with(user(ALLOWED_ADMIN).roles("ADMIN")))
                    .andExpect(status().isOk())
                    .andExpect(content().contentType(MediaType.IMAGE_JPEG))
                    .andExpect(content().bytes(bundledJpeg))
                    .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                    .andReturn();
            ContentDisposition disposition =
                    ContentDisposition.parse(thumbnail.getResponse().getHeader(HttpHeaders.CONTENT_DISPOSITION));
            assertThat(disposition.isInline()).isTrue();
            assertThat(ImageIO.read(
                            new ByteArrayInputStream(thumbnail.getResponse().getContentAsByteArray())))
                    .isNotNull();
        }
    }

    private static void registerSample(MockMvc mockMvc) throws Exception {
        mockMvc.perform(multipart(UPLOAD)
                        .file(sampleFile())
                        .param("folderOid", "folder-allowed")
                        .with(user(ALLOWED_ADMIN).roles("ADMIN"))
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fileOid").value(FILE_OID));
    }

    private AnnotationConfigWebApplicationContext activeContext() {
        return activeContext(fileUploadService);
    }

    private AnnotationConfigWebApplicationContext activeContext(FileUploadService fileUploadService) {
        AnnotationConfigWebApplicationContext context = mvcContext();
        context.getEnvironment().addActiveProfile("http-upload");
        context.scan("com.nowone.web.mvc.upload");
        context.register(FileHttpBrowseController.class, AdminFileAccessChecker.class);
        when(cmAccessChecker.check(ALLOWED_ADMIN, "/adm/flm-file-manager")).thenReturn(true);
        when(cmAccessChecker.check(ALLOWED_ADMIN, "/adm/flm-attach")).thenReturn(true);

        FlmFileService flmFileService = mock(FlmFileService.class);
        when(flmFileService.get(FILE_OID))
                .thenReturn(FlmFile.DTO
                        .builder()
                        .oid(FILE_OID)
                        .folderOid("folder-allowed")
                        .itemStatus(CmConst.ItemStatus.ENABLED)
                        .build());
        when(flmFileService.get("unavailable-file")).thenThrow(new IllegalStateException("판정 실패"));
        FlmFileFolderService flmFileFolderService = mock(FlmFileFolderService.class);
        when(flmFileFolderService.get("folder-allowed"))
                .thenReturn(FlmFileFolder.DTO
                        .builder()
                        .ownerOid(ALLOWED_ADMIN)
                        .itemStatus(CmConst.ItemStatus.ENABLED)
                        .build());
        FlmAttachService flmAttachService = mock(FlmAttachService.class);
        when(flmAttachService.get("temporary-group"))
                .thenReturn(FlmAttach.DTO
                        .builder()
                        .bizType("TEMP")
                        .insertUser(ALLOWED_ADMIN)
                        .itemStatus(CmConst.ItemStatus.DISABLED)
                        .build());
        when(flmAttachService.getItem(ITEM_OID))
                .thenReturn(FlmFileItem.DTO
                        .builder()
                        .fileOid("temporary-group")
                        .insertUser(ALLOWED_ADMIN)
                        .itemStatus(CmConst.ItemStatus.ENABLED)
                        .build());
        context.addBeanFactoryPostProcessor(beanFactory -> {
            beanFactory.registerSingleton(FileUploadService.class.getName(), fileUploadService);
            beanFactory.registerSingleton("cmAccessChecker", cmAccessChecker);
            beanFactory.registerSingleton("flmAttachService", flmAttachService);
            beanFactory.registerSingleton("flmFileService", flmFileService);
            beanFactory.registerSingleton("flmFileFolderService", flmFileFolderService);
        });
        context.refresh();
        LoggedInfoService loggedInfoService = context.getBean(LoggedInfoService.class);
        when(loggedInfoService.loginUser())
                .thenAnswer(invocation -> CmUserInfo.builder()
                        .oid(SecurityContextHolder.getContext()
                                .getAuthentication()
                                .getName())
                        .compOid("company")
                        .build());
        return context;
    }

    private AnnotationConfigWebApplicationContext mvcContext() {
        AnnotationConfigWebApplicationContext context = new AnnotationConfigWebApplicationContext();
        context.setServletContext(new MockServletContext());
        context.getEnvironment().setActiveProfiles("test");
        context.getEnvironment()
                .getPropertySources()
                .addFirst(new MapPropertySource("temporary-storage", Map.of("file.upload.path", storage.toString())));
        context.register(MvcConfiguration.class);
        AdminSecurityTestContext.register(context);
        return context;
    }

    private static MockMvc secureMvc(AnnotationConfigWebApplicationContext context) {
        return MockMvcBuilders.webAppContextSetup(context)
                .addFilters(new CmRequestContextFilter())
                .apply(springSecurity())
                .build();
    }

    private List<Path> storageEntries() throws IOException {
        try (Stream<Path> paths = Files.list(storage)) {
            return paths.toList();
        }
    }

    private static MockMultipartFile sampleFile() {
        return new MockMultipartFile("file", "sample.txt", "text/plain", FILE_BYTES);
    }

    /** 테스트 컨텍스트에만 명시적으로 연결되는 단일 파일용 로컬 서비스다. */
    private static final class LocalFileService implements FileUploadService {
        private final Path storage;
        private final Map<String, StoredFile> filesByItemOid = new HashMap<>();

        LocalFileService(Path storage) {
            this.storage = storage.toAbsolutePath().normalize();
        }

        /** 컨트롤러가 실제로 저장한 경로와 내용을 조회할 수 있도록 메타데이터를 등록한다. */
        @Override
        public FileInfo uploadFile(FileUploadInfo fileUploadInfo) {
            Path original = fileUploadInfo.targetPath();
            if (!original.startsWith(storage) || !Files.isRegularFile(original) || !filesByItemOid.isEmpty()) {
                throw new IllegalStateException("로컬 픽스처 파일을 등록할 수 없습니다.");
            }
            String storageKey = storage.relativize(original).toString();
            String thumbnailKey = fileUploadInfo.thumbnailPath() == null
                    ? null
                    : storage.relativize(fileUploadInfo.thumbnailPath()).toString();
            FileInfo fileInfo = new FileInfo(FILE_OID, ITEM_OID, storageKey, null, Map.of());
            FileDownInfo fileDownInfo = new FileDownInfo(
                    FILE_OID,
                    fileUploadInfo.itemName(),
                    fileUploadInfo.itemExt(),
                    "LOCAL",
                    null,
                    storageKey,
                    null,
                    thumbnailKey,
                    fileUploadInfo.contentType(),
                    fileUploadInfo.fileSize());
            filesByItemOid.put(ITEM_OID, new StoredFile(fileInfo, fileDownInfo));
            return fileInfo;
        }

        /** 기존 삭제 ID의 로컬 파일을 삭제한 뒤에만 해당 레코드를 제거한다. */
        @Override
        public FileInfo removeFile(String itemOid) {
            StoredFile stored = requireStoredFile(itemOid);
            try {
                Files.deleteIfExists(storage.resolve(stored.fileInfo().storedFilename()));
            } catch (IOException failure) {
                throw new UncheckedIOException(failure);
            }
            filesByItemOid.remove(itemOid);
            return stored.fileInfo();
        }

        /** 승인된 조회 범위에 파일이 없으면 테스트 서비스가 미존재 응답을 선택한다. */
        @Override
        public FileDownInfo getFileDownInfo(String fileOid) {
            StoredFile stored = requireStoredFile(ITEM_OID);
            if (!stored.fileInfo().fileOid().equals(fileOid)) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            }
            return stored.fileDownInfo();
        }

        /** 테스트 파일의 첨부 조회는 기존 항목 ID를 사용한다. */
        @Override
        public FileDownInfo getAttachDownInfo(String itemOid) {
            return requireStoredFile(itemOid).fileDownInfo();
        }

        /** 이 서비스는 같은 로컬 보관 계약으로 첨부 업로드도 기록한다. */
        @Override
        public FileInfo uploadAttach(FileUploadInfo fileUploadInfo) {
            return uploadFile(fileUploadInfo);
        }

        private StoredFile requireStoredFile(String itemOid) {
            StoredFile stored = filesByItemOid.get(itemOid);
            if (stored == null) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            }
            return stored;
        }

        private record StoredFile(FileInfo fileInfo, FileDownInfo fileDownInfo) {}
    }

    @Configuration(proxyBeanMethods = false)
    @EnableWebMvc
    static class MvcConfiguration {
        @Bean
        FileStreamActionRegistry fileStreamActionRegistry() {
            return new FileStreamActionRegistry(Map.of());
        }
    }
}
