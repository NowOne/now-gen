package com.nowone.web.mvc.spring.config;

import static org.junit.jupiter.api.Assertions.*;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.exception.CmException;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.service.CmsContentBoardService;
import com.nowone.cms.service.CmsContentService;
import com.nowone.flm.cmm.dto.FlmFileItem;
import com.nowone.flm.service.FlmAttachService;
import com.nowone.web.mvc.upload.FileUploadInfo;
import java.io.*;
import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** 시험 전용 DB와 업로드 폴더를 같은 정지 시점에 복사한다. */
class CmsFileRecoveryTest {
    private static final String COMPANY = "corpcompany0001";
    private static final String USER = "sysuseroid";
    private static final String URL = "/site/notices/e2e/notice";
    private static final byte[] BYTES = "original".getBytes(StandardCharsets.UTF_8);
    private final List<String> evidence = new ArrayList<>(List.of("요청ID\t시작UTC\t확인UTC\t경과ms\t전후값·방문자"));
    private final String run = UUID.randomUUID().toString();
    private final HttpClient client = HttpClient.newHttpClient();

    /** 같은 초안을 읽은 두 편집 요청과 부분 업로드·연결·커밋 장애를 재현한다. 복구 후 공개 URL과 공유 파일, 비공개 예약과 이력이 원래대로여야 한다. */
    @Test
    void restoreTogether(@TempDir Path dir) throws Exception {
        Path source = Files.createDirectory(dir.resolve("source"));
        Path backup = Files.createDirectory(dir.resolve("backup"));
        Path restored = Files.createDirectory(dir.resolve("restored"));
        try (client) {
            try (E2eData data = E2eData.cmsSnapshot(source, false)) {
                step("upload", () -> upload(data, Files.createDirectories(source.resolve("uploads"))));
                step("attach", () -> attach(data));
                step("conflict", () -> conflict(data));
                step("commit", () -> publish(data));
                step("backup", () -> prepare(data));
            }
            step("restore", () -> {
                CmsInstallAcceptanceTest.snapshot(source, backup, dir);
                // 백업 이후 원본 손실을 모의하고 다른 디렉터리에서 백업만 연다.
                Files.writeString(source.resolve("uploads/payload"), "damaged");
                CmsInstallAcceptanceTest.snapshot(backup, restored, dir);
                try (E2eData data = E2eData.cmsSnapshot(restored, true)) {
                    verify(data);
                    String other = otherFile(data.jdbc());
                    data.jdbc().update("update now_cms_cnt set item_status='DELETED' where oid='e2eNotice'");
                    get(data, URL, 404);
                    assertArrayEquals(BYTES, get(data, other, 200));
                    return "복구 후 작성자만 업무 첨부 읽기, URL 200, 비공개 404, 예약 1건. 원글 삭제 후 404, 다른 글 파일 200 및 원본 일치";
                }
            });
        } finally {
            Path out = Files.createDirectories(Path.of("../../build/accept13"));
            Files.write(out.resolve("media.tsv"), evidence);
        }
    }

    private void step(String name, java.util.concurrent.Callable<String> work) throws Exception {
        String id = name + "-" + run;
        Instant start = Instant.now();
        long before = System.nanoTime();
        String result = ScopedValue.where(
                        CmScopedHelper.CTX, new CmRequestContext(id, "test", COMPANY, CmConst.Tenant.NO_SCHEMA))
                .call(work::call);
        evidence.add(id + "\t" + start + "\t" + Instant.now() + "\t" + (System.nanoTime() - before) / 1_000_000 + "\t"
                + result);
    }

    private String upload(E2eData data, Path root) throws Exception {
        Path target = root.resolve("payload");
        IOException cut = new IOException("부분 수신 후 연결 중단");
        MockMultipartFile broken = new MockMultipartFile("file", "test.txt", "text/plain", BYTES) {
            @Override
            public InputStream getInputStream() {
                return new FilterInputStream(new ByteArrayInputStream(BYTES)) {
                    private boolean partial;

                    @Override
                    public int read(byte[] bytes, int offset, int length) throws IOException {
                        if (partial) throw cut;
                        partial = true;
                        return super.read(bytes, offset, Math.min(4, length));
                    }
                };
            }
        };
        assertSame(
                cut, assertThrows(IOException.class, () -> FileUploadInfo.from(broken, Map.of(), root, target, 2, 2)));
        try (java.util.stream.Stream<Path> files = Files.list(root)) {
            assertTrue(files.findAny().isEmpty());
        }
        original(data);
        FileUploadInfo.from(
                new MockMultipartFile("file", "test.txt", "text/plain", BYTES), Map.of(), root, target, 2, 2);
        assertArrayEquals(BYTES, Files.readAllBytes(target));
        data.bean(FlmAttachService.class)
                .saveItem(FlmFileItem.DTO
                        .builder()
                        .compOid(COMPANY)
                        .oid("payloadItem")
                        .fileOid("payloadGroup")
                        .itemName("test.txt")
                        .insertUser(USER)
                        .updateUser(USER)
                        .itemStatus("ENABLED")
                        .versionNo(1)
                        .fileSize((long) BYTES.length)
                        .sourceType("UPLOAD")
                        .storageKey("payload")
                        .parseStatus("SKIPPED")
                        .build());
        return "4/8 바이트 중단 후 잔여 0, 종전 공개본 200, 재시도 8바이트";
    }

    private CmsContent.DTO edit(String title, String attachment) {
        return CmsContent.Input.builder()
                .oid("e2eNotice")
                .compOid(COMPANY)
                .ownerUserOid(USER)
                .cntType("POST")
                .cntTitle(title)
                .cntBody("교체 본문")
                .draftRevOid("e2eDraft")
                .attachmentOid(attachment)
                .build()
                .toDTO();
    }

    private String attach(E2eData data) throws Exception {
        JdbcTemplate db = data.jdbc();
        db.execute("alter table now_flm_attach add constraint stop_link check (biz_type <> 'CMS')");
        CmsContentService service = data.bean(CmsContentService.class);
        CmsContent.DTO draft = edit("수정 공지", "payloadGroup");
        Throwable problem = assertThrows(RuntimeException.class, () -> service.edit(draft));
        while (problem.getCause() != null) problem = problem.getCause();
        assertTrue(problem.getMessage().toUpperCase(Locale.ROOT).contains("STOP_LINK"), problem.toString());
        db.execute("alter table now_flm_attach drop constraint stop_link");
        assertEquals(
                "TEMP",
                db.queryForObject("select biz_type from now_flm_attach where oid='payloadGroup'", String.class));
        assertEquals("e2eDraft", draft(db));
        count(db, 3, 1);
        original(data);
        service.edit(draft);
        assertEquals(
                "e2eNotice",
                db.queryForObject(
                        "select biz_oid from now_flm_attach where oid='payloadGroup' and biz_type='CMS'",
                        String.class));
        count(db, 4, 1);
        return "연결 거부 TEMP, 이력 3/1 유지, 종전 공개본 200, 재시도 CMS/e2eNotice 4/1";
    }

    private String conflict(E2eData data) throws Exception {
        CmsContent.DTO stale = edit("다른 담당자 입력", null);
        String expected = draft(data.jdbc());
        assertNotEquals("e2eDraft", expected);
        assertThrows(CmException.class, () -> data.bean(CmsContentService.class).edit(stale));
        assertEquals("다른 담당자 입력", stale.getCntTitle());
        assertEquals("교체 본문", stale.getCntBody());
        assertEquals(expected, draft(data.jdbc()));
        count(data.jdbc(), 4, 1);
        original(data);
        return "동일 기초 버전 e2eDraft 수정 충돌, 입력 보존, 이력 4/1, 종전 공개본 200";
    }

    private String publish(E2eData data) throws Exception {
        JdbcTemplate db = data.jdbc();
        CmsContentService service = data.bean(CmsContentService.class);
        String revision = draft(db);
        TransactionTemplate tx = new TransactionTemplate(data.bean(PlatformTransactionManager.class));
        IllegalStateException fault = new IllegalStateException("커밋 전 중단");
        assertSame(
                fault,
                assertThrows(
                        IllegalStateException.class,
                        () -> tx.executeWithoutResult(status -> {
                            service.publishImmediately("e2eNotice", USER, revision);
                            assertEquals(revision, live(db));
                            count(db, 4, 2);
                            throw fault;
                        })));
        count(db, 4, 1);
        original(data);
        service.publishImmediately("e2eNotice", USER, revision);
        assertEquals(revision, live(db));
        count(db, 4, 2);
        assertTrue(new String(get(data, URL, 200), StandardCharsets.UTF_8).contains("교체 본문"));
        return "공개 포인터 교체 직후 롤백 e2eLive 4/1, 기존 본문 200, 재시도 " + revision + " 4/2, 교체 본문 200";
    }

    private String prepare(E2eData data) throws Exception {
        JdbcTemplate db = data.jdbc();
        String shared = data.bean(CmsContentBoardService.class)
                .createPost(
                        CmsContent.Input.builder()
                                .compOid(COMPANY)
                                .cntType("POST")
                                .cntTitle("공유 자료")
                                .cntBody("공유 파일")
                                .build()
                                .toDTO(),
                        "notice",
                        "Y",
                        USER)
                .getCntOid();
        // 게시판 서비스는 게시판 연결만 만든다. 공개 사이트의 두 번째 글도 대표 주소를 따로 갖는다.
        db.update("""
                insert into now_cms_route(oid,cnt_locale,cnt_path,cnt_oid,primary_yn,item_status,insert_user,update_user,insert_time,update_time)
                values ('sharedRoute','ko','/e2e/shared',?,'Y','ENABLED','sysuseroid','sysuseroid',1,1)
                """, shared);
        for (String content : List.of("e2eNotice", shared)) {
            db.update("""
                insert into now_cms_cnt_media_ref(oid,cnt_oid,rev_oid,field_key,media_oid,sort_order,item_status,insert_user,update_user,insert_time,update_time)
                select ?,oid,live_rev_oid,'editor_public_file','payloadGroup',0,'ENABLED','sysuseroid','sysuseroid',1,1
                from now_cms_cnt where oid=?
                """, UUID.randomUUID().toString(), content);
        }
        db.update("""
                insert into now_cms_cnt_rev(oid,cnt_oid,version_no,cnt_title,body_format,cnt_body,item_status,insert_user,update_user,insert_time,update_time)
                values ('reserved','e2eNotice',5,'예약 전용','HTML','예약 본문','ENABLED','sysuseroid','sysuseroid',1,1)
                """);
        db.update("update now_cms_cnt set cnt_status='DRAFT',draft_rev_oid='reserved' where oid='e2eNotice'");
        db.update("""
                insert into now_cms_cnt_pub_evt(oid,cnt_oid,rev_oid,pub_status,scheduled_time,retry_count,sched_key,item_status,insert_user,update_user,insert_time,update_time)
                values ('waiting','e2eNotice','reserved','SCHEDULED',?,0,'pending','ENABLED','sysuseroid','sysuseroid',1,1)
                """, System.currentTimeMillis() + 3600000L);
        verify(data);
        return "백업 전 URL 200, 비공개 404, 예약 1건, 두 공개 파일 바이트 일치";
    }

    private void verify(E2eData data) throws Exception {
        JdbcTemplate db = data.jdbc();
        String page = new String(get(data, URL, 200), StandardCharsets.UTF_8);
        assertTrue(page.contains("교체 본문"));
        assertFalse(page.contains("예약 전용"));
        com.nowone.cm.service.AttachmentReadAccess access =
                (com.nowone.cm.service.AttachmentReadAccess) data.bean(CmsContentService.class);
        assertTrue(access.mayReadAttachment("CMS", "e2eNotice", USER));
        assertFalse(access.mayReadAttachment("CMS", "e2eNotice", "otherAuthor"));
        assertEquals("reserved", draft(db));
        assertEquals(
                4, db.queryForObject("select version_no from now_cms_cnt_rev where oid=?", Integer.class, live(db)));
        assertEquals(
                1,
                db.queryForObject(
                        "select count(*) from now_cms_cnt_pub_evt where cnt_oid='e2eNotice' and rev_oid='reserved' and pub_status='SCHEDULED' and scheduled_time>?",
                        Integer.class,
                        System.currentTimeMillis()));
        count(db, 5, 3);
        assertArrayEquals(BYTES, get(data, URL + "?revision=" + live(db) + "&media=payloadGroup", 200));
        assertArrayEquals(BYTES, get(data, otherFile(db), 200));
        get(data, URL + "?revision=reserved&media=payloadGroup", 404);
        get(data, "/site/news/e2e/notice", 404);
    }

    private String otherFile(JdbcTemplate db) {
        return "/site/notices/e2e/shared?revision="
                + db.queryForObject(
                        "select rev_oid from now_cms_cnt_media_ref where cnt_oid <> 'e2eNotice' and media_oid='payloadGroup'",
                        String.class)
                + "&media=payloadGroup";
    }

    private void count(JdbcTemplate db, int versions, int events) {
        assertEquals(
                versions,
                db.queryForObject("select count(*) from now_cms_cnt_rev where cnt_oid='e2eNotice'", Integer.class));
        assertEquals(
                events,
                db.queryForObject("select count(*) from now_cms_cnt_pub_evt where cnt_oid='e2eNotice'", Integer.class));
    }

    private String live(JdbcTemplate db) {
        return db.queryForObject("select live_rev_oid from now_cms_cnt where oid='e2eNotice'", String.class);
    }

    private String draft(JdbcTemplate db) {
        return db.queryForObject("select draft_rev_oid from now_cms_cnt where oid='e2eNotice'", String.class);
    }

    private void original(E2eData data) throws Exception {
        assertEquals("e2eLive", live(data.jdbc()));
        String page = new String(get(data, URL, 200), StandardCharsets.UTF_8);
        assertTrue(page.contains("공개 본문"));
        assertFalse(page.contains("교체 본문"));
    }

    private byte[] get(E2eData data, String path, int expected) throws Exception {
        URI uri = URI.create("http://127.0.0.1:" + data.port() + path);
        HttpResponse<byte[]> result = client.send(
                HttpRequest.newBuilder(uri)
                        .header("X-Request-ID", CmScopedHelper.ctx().getRequestId())
                        .build(),
                HttpResponse.BodyHandlers.ofByteArray());
        assertEquals(expected, result.statusCode(), path);
        return result.body();
    }
}
