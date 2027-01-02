package com.nowone.cms.graphql;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.retention.RetentionPolicy;
import com.nowone.cm.data.retention.RetentionPolicy.Action;
import com.nowone.cm.data.retention.RetentionPolicy.Hold;
import com.nowone.cm.data.retention.RetentionPolicy.Target;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.event.abst.AbstractEvent;
import com.nowone.cm.event.impl.SpringEventPublisher;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.AttachmentReadAccess;
import com.nowone.cm.service.CmAccessChecker;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cm.service.NoticeCenter;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.persistence.CmsContentPubEventRepository;
import com.nowone.cms.persistence.CmsContentReviewRepository;
import com.nowone.cms.persistence.CmsContentTaxonRepository;
import com.nowone.cms.persistence.jpa.CmsContentJPAdapterRepository;
import com.nowone.cms.persistence.jpa.CmsContentRevisionJPAdapterRepository;
import com.nowone.cms.persistence.jpa.entity.CmsContentEntity;
import com.nowone.cms.persistence.jpa.entity.CmsContentRevisionEntity;
import com.nowone.cms.persistence.jpa.repository.CmsContentJPARepository;
import com.nowone.cms.persistence.jpa.repository.CmsContentRevisionJPARepository;
import com.nowone.cms.service.CmsContentReviewService;
import com.nowone.cms.service.CmsContentRevisionService;
import com.nowone.cms.service.CmsContentService;
import com.nowone.cms.service.impl.CmsAttachmentNoticeRule;
import com.nowone.cms.service.impl.DefaultCmsContentService;
import com.nowone.flm.cmm.dto.FlmFileItem;
import com.nowone.flm.persistence.jpa.FlmAttachJPAdapterRepository;
import com.nowone.flm.persistence.jpa.FlmFileItemJPAdapterRepository;
import com.nowone.flm.persistence.jpa.entity.FlmAttachEntity;
import com.nowone.flm.persistence.jpa.entity.FlmFileItemEntity;
import com.nowone.flm.persistence.jpa.repository.FlmAttachJPARepository;
import com.nowone.flm.persistence.jpa.repository.FlmFileItemJPARepository;
import com.nowone.flm.service.AttachmentDestruction;
import com.nowone.flm.service.AttachmentDestruction.Mode;
import com.nowone.flm.service.FlmArtifactRemoval;
import com.nowone.flm.service.FlmAttachService;
import com.nowone.flm.service.FlmFileFolderService;
import com.nowone.flm.service.FlmFileService;
import com.nowone.flm.service.FlmTemporaryCleanup;
import com.nowone.flm.service.impl.DefaultFlmAttachService;
import com.nowone.flm.service.impl.DefaultFlmFileInterService;
import com.nowone.flm.service.impl.DefaultFlmTemporaryCleanup;
import com.nowone.notice.persistence.jpa.*;
import com.nowone.notice.service.DefaultNoticeCenter;
import com.nowone.web.mvc.controller.AdminFileAccessChecker;
import com.nowone.web.mvc.upload.FileAccessChecker;
import com.nowone.web.mvc.upload.FileStreamActionRegistry;
import com.nowone.web.mvc.upload.RtfDocumentConverter;
import com.nowone.web.mvc.upload.controller.DefaultFileDownloadController;
import com.nowone.web.service.impl.DefaultFileUploadService;
import jakarta.persistence.EntityManager;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.modelmapper.ModelMapper;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.SharedEntityManagerCreator;
import org.springframework.orm.jpa.persistenceunit.PersistenceManagedTypes;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

/** AC-09 선택 조합에서 H2 한 곳에 실제 콘텐츠·첨부·알림을 저장한다. */
class CmsAttachmentNoticeIntegrationTest {
    private final LocalContainerEntityManagerFactoryBean factory = new LocalContainerEntityManagerFactoryBean();
    private final List<String> synchronous = new ArrayList<>();
    private final List<String> afterCommit = new ArrayList<>();
    private final List<Object> signals = new ArrayList<>();
    private TransactionTemplate tx;
    private JdbcTemplate db;
    private CmsContentService content;
    private FlmAttachService attachments;
    private NoticeCenter notices;
    private FlmTemporaryCleanup cleanup;
    private Mode mode = Mode.AUTO;
    private boolean authorized = true;
    private List<String> approvers = List.of();
    private List<Hold> orders = List.of();
    private long scheduled;
    private int checks;
    private int revokeAt;
    private final List<String> audit = new java.util.ArrayList<>();

    @TempDir
    Path directory;

    private boolean draftHeld;
    private boolean storageDown;
    private boolean directoryDown;

    /** 업무와 알림의 JPA 저장소가 같은 트랜잭션을 사용한다. */
    @BeforeEach
    void setup() {
        DriverManagerDataSource source =
                new DriverManagerDataSource("jdbc:h2:mem:ac09_" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1", "sa", "");
        factory.setDataSource(source);
        factory.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
        factory.setManagedTypes(PersistenceManagedTypes.of(
                NoticeOutboxEntity.class.getName(),
                NoticeAttemptEntity.class.getName(),
                NoticeMutedEntity.class.getName(),
                NoticeTemplateEntity.class.getName(),
                NoticeLockEntity.class.getName(),
                CmsContentEntity.class.getName(),
                CmsContentRevisionEntity.class.getName(),
                FlmAttachEntity.class.getName(),
                FlmFileItemEntity.class.getName()));
        factory.setJpaPropertyMap(Map.of("hibernate.hbm2ddl.auto", "create-drop"));
        factory.afterPropertiesSet();
        new ResourceDatabasePopulator(new ClassPathResource("db/notice/lock-rows.sql")).execute(source);
        db = new JdbcTemplate(source);
        JpaTransactionManager manager = new JpaTransactionManager(factory.getObject());
        tx = new TransactionTemplate(manager);
        EntityManager em = SharedEntityManagerCreator.createSharedEntityManager(factory.getObject());
        JpaRepositoryFactory repositories = new JpaRepositoryFactory(em);
        IdGenerator ids = () -> UUID.randomUUID().toString();
        ModelMapper mapper = new ModelMapper();
        EventPublisher events = new SpringEventPublisher(value -> {
            if (!(value instanceof AbstractEvent<?> event)
                    || !event.getTargetType().startsWith("Cms")) return;
            String trace = event.getTraceId();
            assertEquals(trace, event.getParams().get("traceId"));
            synchronous.add(trace);
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    afterCommit.add(trace);
                }
            });
        });
        DefaultFlmAttachService files = new DefaultFlmAttachService(
                ids,
                new FlmAttachJPAdapterRepository(
                        repositories.getRepository(FlmAttachJPARepository.class), em, mapper, ids),
                new FlmFileItemJPAdapterRepository(
                        repositories.getRepository(FlmFileItemJPARepository.class), em, mapper, ids),
                events);
        attachments = files;
        FlmArtifactRemoval removal = item -> {
            if (storageDown) {
                throw new IllegalStateException("storage unavailable");
            }
            try {
                Files.deleteIfExists(directory.resolve(item.getStorageKey()));
            } catch (IOException failure) {
                throw new UncheckedIOException(failure);
            }
        };
        cleanup = new DefaultFlmTemporaryCleanup(
                new FlmAttachJPAdapterRepository(
                        repositories.getRepository(FlmAttachJPARepository.class), em, mapper, ids),
                new FlmFileItemJPAdapterRepository(
                        repositories.getRepository(FlmFileItemJPARepository.class), em, mapper, ids),
                attachments,
                removal,
                manager,
                List.of(group -> draftHeld && "group".equals(group.getOid())),
                List.of(new AttachmentDestruction() {
                    public Decision current(String oid) {
                        return new Decision(
                                "actor",
                                oid,
                                new RetentionPolicy(
                                        "company", "FlmFileItem", Duration.ofMillis(1), Action.DESTROY, orders),
                                mode,
                                scheduled,
                                approvers,
                                authorized && ++checks != revokeAt);
                    }

                    public void audit(Decision decision, String result) {
                        audit.add(result);
                    }
                }));
        var contents = new CmsContentJPAdapterRepository(
                repositories.getRepository(CmsContentJPARepository.class), em, mapper, ids);
        var revisions = new CmsContentRevisionJPAdapterRepository(
                repositories.getRepository(CmsContentRevisionJPARepository.class), em, mapper, ids);
        notices = new DefaultNoticeCenter(
                new JpaNoticeRepository(em, ids),
                manager,
                (company, user, event) -> {
                    if (directoryDown) throw new IllegalStateException("인사 일시 장애");
                    return "actor".equals(user);
                },
                signals::add,
                List.of(new CmsAttachmentNoticeRule(contents, revisions)));
        content = new DefaultCmsContentService(
                ids,
                contents,
                revisions,
                mock(CmsContentReviewRepository.class),
                mock(CmsContentRevisionService.class),
                mock(CmsContentReviewService.class),
                events,
                mock(CmsContentTaxonRepository.class),
                mock(CmsContentPubEventRepository.class),
                Optional.of(files),
                Optional.of(notices));
    }

    @AfterEach
    void close() {
        factory.destroy();
        db.execute("SHUTDOWN");
    }

    private FlmFileItem.DTO upload() {
        return tx.execute(status -> attachments.saveItem(FlmFileItem.DTO
                .builder()
                .compOid("company")
                .oid("item")
                .fileOid("group")
                .itemName("post.txt")
                .insertUser("actor")
                .updateUser("actor")
                .itemStatus("ENABLED")
                .versionNo(1)
                .fileSize(8L)
                .sourceType("UPLOAD")
                .storageKey("file-key")
                .thumbnailPath("file-key_thumb.jpg")
                .parseStatus("SKIPPED")
                .build()));
    }

    private CmsContent.DTO post(String actor) {
        return CmsContent.Input.builder()
                .attachmentOid("group")
                .compOid("company")
                .ownerUserOid(actor)
                .cntTitle("제목")
                .cntType("POST")
                .cntBody("본문")
                .build()
                .toDTO();
    }

    private void assertUncommitted() {
        assertEquals(0, db.queryForObject("select count(*) from now_cms_cnt", Integer.class));
        assertEquals(0, db.queryForObject("select count(*) from now_cms_cnt_rev", Integer.class));
        assertEquals(0, db.queryForObject("select count(*) from now_notice_outbox", Integer.class));
        assertEquals("TEMP", db.queryForObject("select biz_type from now_flm_attach", String.class));
        assertTrue(signals.isEmpty());
    }

    /** 만료 경계의 첨부에 보존 명령이 발효되면 파기 목록에서 제외하고 원본 파일과 행을 보존한다. */
    @Test
    void previewsTemporaryRetention() throws IOException {
        upload();
        Path file = Files.writeString(directory.resolve("file-key"), "example");
        long inserted = db.queryForObject("select insert_time from now_flm_file_item where oid='item'", Long.class);
        long expiry = inserted + 1000;
        RetentionPolicy policy = new RetentionPolicy(
                "company",
                "FlmFileItem",
                Duration.ofSeconds(1),
                Action.DESTROY,
                List.of(new Hold("item", expiry, expiry + 2)));
        List<Map<String, Object>> before = db.queryForList("select * from now_flm_file_item");
        ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext("req", "s", "other"))
                .run(() -> assertThrows(CmException.class, () -> cleanup.previewRetention(policy, expiry, 10)));
        ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext("req", "s", "company"))
                .run(() -> {
                    assertThrows(IllegalArgumentException.class, () -> cleanup.previewRetention(policy, expiry, 501));
                    assertEquals(List.of(), tx.execute(status -> cleanup.previewRetention(policy, expiry - 1, 10)));
                    assertEquals(List.of(), tx.execute(status -> cleanup.previewRetention(policy, expiry, 10)));
                    assertEquals(List.of(), tx.execute(status -> cleanup.previewRetention(policy, expiry + 1, 10)));
                    assertEquals(
                            List.of(new Target("item", Action.DESTROY)),
                            tx.execute(status -> cleanup.previewRetention(policy, expiry + 2, 10)));
                    draftHeld = true;
                    assertEquals(List.of(), tx.execute(status -> cleanup.previewRetention(policy, expiry + 2, 10)));
                });
        assertEquals(before, db.queryForList("select * from now_flm_file_item"));
        assertEquals("example", Files.readString(file));
        assertEquals(1, attachments.activeItems("group").size());
    }

    /** 작성자 위조·업무 롤백은 연결과 전달을 남기지 않는다. 커밋 뒤 같은 임시 첨부의 취소·재연결을 차단한다. */
    @Test
    void commitsAttachmentAndNoticeOnce() throws IOException {
        FlmFileItem.DTO item = upload();
        assertThrows(IllegalArgumentException.class, () -> tx.execute(status -> content.add(post("other"))));
        assertUncommitted();
        tx.executeWithoutResult(status -> {
            content.add(post("actor"));
            status.flush();
            assertEquals(1, db.queryForObject("select count(*) from now_notice_outbox", Integer.class));
            assertTrue(signals.isEmpty());
            assertTrue(afterCommit.isEmpty());
            assertEquals(2, synchronous.size());
            status.setRollbackOnly();
        });
        assertUncommitted();
        assertTrue(afterCommit.isEmpty());
        synchronous.clear();
        CmsContent.DTO saved = tx.execute(status -> content.add(post("actor")));
        String trace = db.queryForObject("select event_id from now_notice_outbox", String.class);
        assertEquals(List.of(trace, trace), synchronous);
        assertEquals(synchronous, afterCommit);
        assertEquals(trace, db.queryForObject("select event_id from now_notice_attempt", String.class));
        assertEquals(List.of(new NoticeCenter.Delivered("company", "actor", trace)), signals);
        assertEquals(
                saved.getOid(),
                db.queryForObject(
                        "select biz_oid from now_flm_attach where biz_type='CMS' and item_status='ENABLED'",
                        String.class));
        assertEquals(1, signals.size());
        assertEquals(1, notices.inbox("company", "actor", 10).size());
        assertTrue(notices.inbox("company", "other", 10).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> tx.execute(status -> attachments.removeItem(item)));
        assertThrows(IllegalArgumentException.class, () -> tx.execute(status -> content.add(post("actor"))));
        assertEquals(1, db.queryForObject("select count(*) from now_cms_cnt", Integer.class));
        assertEquals(1, signals.size());
        assertEquals(0, cleanup.expireBefore(System.currentTimeMillis(), 10));
        checkCurrentDownloadRights(saved.getOid());
        assertTrue(notices.inbox("company", "actor", 10).isEmpty());
    }

    /** 수신자 자격을 회복해도 업무 원문이 사라진 경우에는 전송 없이 사유를 남긴다. */
    @Test
    void obsoleteAttachmentIsSkippedOnRetry() {
        upload();
        directoryDown = true;
        CmsContent.DTO saved = tx.execute(status -> content.add(post("actor")));
        assertEquals("RETRY", db.queryForObject("select state from now_notice_outbox", String.class));
        directoryDown = false;
        db.update("update now_cms_cnt set item_status='DISABLED' where oid=?", saved.getOid());
        assertEquals(0, notices.deliverDue("company", System.currentTimeMillis() + 120000, 10));
        assertEquals(
                List.of("RETRY", "OBSOLETE"),
                db.queryForList("select state from now_notice_attempt order by attempt_no", String.class));
        assertTrue(signals.isEmpty());
        assertTrue(notices.inbox("company", "actor", 10).isEmpty());
    }

    /** 취소된 빈 그룹으로는 콘텐츠를 저장하지 않는다. */
    @Test
    void cancelledUploadCannotBeConfirmed() {
        FlmFileItem.DTO item = upload();
        tx.execute(status -> attachments.removeItem(item));
        assertThrows(IllegalArgumentException.class, () -> tx.execute(status -> content.add(post("actor"))));
        assertUncommitted();
    }

    /** 보류·중복 승인·보존 명령·직전 철회는 실파일과 행을 유지하며 다른 두 명이 승인해야 파기한다. */
    @Test
    void guardedDestruction() throws IOException {
        upload();
        Path file = Files.writeString(directory.resolve("file-key"), "example");
        List<Map<String, Object>> before = db.queryForList("select * from now_flm_file_item");
        ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext("r", "s", "other", "other"))
                .run(() -> assertThrows(CmException.class, () -> cleanup.expireBefore(System.currentTimeMillis(), 10)));
        ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext("r", "s", "company", "company"))
                .run(() -> {
                    mode = Mode.HOLD;
                    assertEquals(0, cleanup.expireBefore(System.currentTimeMillis(), 10));
                    mode = Mode.SCHEDULED;
                    scheduled = Long.MAX_VALUE;
                    assertEquals(0, cleanup.expireBefore(System.currentTimeMillis(), 10));
                    mode = Mode.DOUBLE;
                    approvers = List.of("one", "one");
                    assertEquals(0, cleanup.expireBefore(System.currentTimeMillis(), 10));
                    approvers = List.of("one", "two");
                    orders = List.of(new Hold("item", 0, null));
                    assertEquals(0, cleanup.expireBefore(System.currentTimeMillis(), 10));
                    orders = List.of();
                    revokeAt = checks + 2;
                    assertEquals(0, cleanup.expireBefore(System.currentTimeMillis(), 10));
                    assertTrue(Files.exists(file));
                    assertEquals(before, db.queryForList("select * from now_flm_file_item"));
                    List<Map<String, Object>> parents = db.queryForList("select * from now_flm_attach");
                    revokeAt = checks + 3;
                    assertEquals(0, cleanup.expireBefore(System.currentTimeMillis(), 10));
                    assertTrue(Files.exists(file));
                    assertEquals(before, db.queryForList("select * from now_flm_file_item"));
                    assertEquals(parents, db.queryForList("select * from now_flm_attach"));
                    assertTrue(audit.contains("BLOCKED"));
                    assertEquals(1, cleanup.expireBefore(System.currentTimeMillis(), 10));
                    assertFalse(Files.exists(file));
                    assertEquals("DESTROYED", audit.getLast());
                });
    }

    /** 저장소 장애 시 비활성 행으로 정리 의도를 유지하고 다음 실행에서 물리 파일을 한 번만 정리한다. */
    @Test
    void expiredUploadCanRetryPhysicalCleanup() throws IOException {
        ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext("r", "s", "company", "company"))
                .call(() -> {
                    upload();
                    Path file = Files.writeString(directory.resolve("file-key"), "example");
                    assertEquals(0, cleanup.expireBefore(1L, 10));
                    draftHeld = true;
                    assertEquals(0, cleanup.expireBefore(System.currentTimeMillis(), 10));
                    assertTrue(Files.exists(file));
                    assertEquals(1, attachments.activeItems("group").size());
                    draftHeld = false;
                    storageDown = true;
                    assertEquals(0, cleanup.expireBefore(System.currentTimeMillis(), 10));
                    assertTrue(Files.exists(file));
                    assertThrows(
                            IllegalArgumentException.class, () -> tx.execute(status -> content.add(post("actor"))));
                    assertUncommitted();
                    storageDown = false;
                    assertEquals(1, cleanup.expireBefore(System.currentTimeMillis(), 10));
                    assertFalse(Files.exists(file));
                    assertEquals(0, cleanup.expireBefore(System.currentTimeMillis(), 10));
                    return null;
                });
    }

    /** 확정 뒤 읽기는 허용하지만 취소는 막는다. 메뉴를 회수하거나 원문을 비활성화하면 이전 URL도 거부한다. */
    private void checkCurrentDownloadRights(String oid) throws IOException {
        LoggedInfoService logged = mock(LoggedInfoService.class);
        when(logged.loginUser())
                .thenReturn(CmUserInfo.builder().compOid("company").oid("actor").build());
        CmAccessChecker menus = mock(CmAccessChecker.class);
        when(menus.check("actor", "/adm/flm-attach")).thenReturn(true);
        when(menus.check("actor", "/adm/cms-content")).thenReturn(true);
        FileAccessChecker access = new AdminFileAccessChecker(
                logged,
                menus,
                mock(FlmFileService.class),
                mock(FlmFileFolderService.class),
                attachments,
                List.of((AttachmentReadAccess) content));
        Files.writeString(directory.resolve("file-key"), "original");
        assertTrue(ImageIO.write(
                new BufferedImage(3, 2, BufferedImage.TYPE_INT_RGB),
                "jpeg",
                directory.resolve("file-key_thumb.jpg").toFile()));
        DefaultFileDownloadController controller = new DefaultFileDownloadController(
                new DefaultFileUploadService(
                        new DefaultFlmFileInterService(mock(FlmFileService.class), attachments),
                        logged,
                        directory.toString()),
                access,
                new FileStreamActionRegistry(Map.of()),
                directory.toString(),
                Optional.of(new RtfDocumentConverter()));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addParameter("fileOid", "group");
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        Runnable download = () -> tx.executeWithoutResult(status -> {
            try {
                controller.downloadAttach("item", request).getBody().writeTo(output);
            } catch (IOException error) {
                throw new UncheckedIOException(error);
            }
        });
        List<org.junit.jupiter.api.function.Executable> readers = List.of(
                download::run,
                () -> assertEquals(
                        "item",
                        controller.listAttachments("group").getBody().getFirst().itemOid()),
                () -> assertEquals(
                        "/api/attach/download/item",
                        controller.shareAttachment("item", request).getBody().path()),
                () -> assertEquals(
                        8, controller.viewAttach("item", request).getHeaders().getContentLength()),
                () -> assertEquals(
                        3,
                        ImageIO.read(controller
                                        .thumbnailAttachment("item", request)
                                        .getBody()
                                        .getFile())
                                .getWidth()),
                () -> assertTrue(controller.convertAttachment("item", request).getBody().length > 8));
        assertAll(readers);
        assertEquals("original", output.toString(StandardCharsets.UTF_8));
        assertThrows(
                ResponseStatusException.class,
                () -> tx.execute(status ->
                        access.check(FileAccessChecker.removeType, Map.of("itemOid", "item", "fileOid", "group"))));
        when(menus.check("actor", "/adm/cms-content")).thenReturn(false);
        readers.forEach(reader -> assertThrows(ResponseStatusException.class, reader));
        when(menus.check("actor", "/adm/cms-content")).thenReturn(true);
        db.update("update now_cms_cnt set item_status='DISABLED' where oid=?", oid);
        readers.forEach(reader -> assertThrows(ResponseStatusException.class, reader));
    }
}
