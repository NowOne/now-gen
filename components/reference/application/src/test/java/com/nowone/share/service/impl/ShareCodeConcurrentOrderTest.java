package com.nowone.share.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

import com.nowone.cm.batch.ChunkBatch;
import com.nowone.cm.constant.CmConst;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.BatchRunner;
import com.nowone.cm.service.BatchTransactions;
import com.nowone.cm.service.BatchTransactions.Outcome;
import com.nowone.cm.service.BulkWrite.Mode;
import com.nowone.cm.service.BulkWrite.Result;
import com.nowone.cm.service.JobRetry;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.share.cmm.dto.ShareCode;
import com.nowone.share.persistence.jpa.ShareCodeJPAdapterRepository;
import com.nowone.share.persistence.jpa.entity.ShareCodeEntity;
import com.nowone.share.persistence.jpa.repository.ShareCodeJPARepository;
import jakarta.persistence.EntityManager;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.modelmapper.ModelMapper;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.SharedEntityManagerCreator;
import org.springframework.orm.jpa.persistenceunit.PersistenceManagedTypes;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/** 실제 서비스와 JPA를 사용해 공통 코드 등록 시 반환한 순번과 커밋된 순번을 비교한다. */
class ShareCodeConcurrentOrderTest {
    private static final int WORKERS = 4;
    private final LocalContainerEntityManagerFactoryBean factory = new LocalContainerEntityManagerFactoryBean();
    private JdbcTemplate jdbc;
    private TransactionTemplate tx;
    private ShareCodeJPAdapterRepository repository;
    private DefaultShareCodeService service;
    private final EventPublisher publisher = mock(EventPublisher.class);
    private final CmRequestContext company = new CmRequestContext("request", "session", "A", "A");

    private DefaultShareCodeBatch batch(boolean allowed) {
        return batch(allowed, List.of("GQL:ShareCodeMutation.add"));
    }

    private DefaultShareCodeBatch batch(boolean allowed, List<String> paths) {
        LoggedInfoService login = mock(LoggedInfoService.class);
        when(login.isLogin()).thenReturn(true);
        when(login.loginUser())
                .thenReturn(CmUserInfo.builder().oid("actor").compOid("A").build());
        return new DefaultShareCodeBatch(
                tx.getTransactionManager(),
                service,
                Optional.of(login),
                Optional.of((actor, path) -> allowed && actor.equals("actor") && paths.contains(path)));
    }

    /** 테스트마다 별도 H2 테이블을 만들고 각 요청이 독립 트랜잭션을 사용하도록 구성한다. */
    @BeforeEach
    void setUp() {
        String url = "jdbc:h2:mem:code_order_" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1";
        DriverManagerDataSource dataSource = new DriverManagerDataSource(url, "sa", "");
        jdbc = new JdbcTemplate(dataSource);
        factory.setDataSource(dataSource);
        factory.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
        factory.setManagedTypes(PersistenceManagedTypes.of(ShareCodeEntity.class.getName()));
        factory.setJpaPropertyMap(Map.of("hibernate.hbm2ddl.auto", "create-drop"));
        factory.afterPropertiesSet();
        tx = new TransactionTemplate(new JpaTransactionManager(factory.getObject()));
        tx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        EntityManager em = SharedEntityManagerCreator.createSharedEntityManager(factory.getObject());
        ShareCodeJPARepository jpa = new JpaRepositoryFactory(em).getRepository(ShareCodeJPARepository.class);
        repository = new ShareCodeJPAdapterRepository(
                jpa, em, new ModelMapper(), () -> UUID.randomUUID().toString());
        service = new DefaultShareCodeService(() -> UUID.randomUUID().toString(), repository, publisher);
    }

    private ShareCode.DTO row(String type, String code) {
        return ShareCode.DTO
                .builder()
                .codeType(type)
                .code(code)
                .codeName(code)
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();
    }

    /** 긴 숫자와 쉼표, 줄바꿈을 원문으로 유지하고 사전 검사와 잘못된 행은 실제 테이블을 바꾸지 않는다. */
    @ParameterizedTest
    @ValueSource(strings = {"CSV", "TSV", "XLSX"})
    void fileRoundTrip(String format) {
        ScopedValue.where(CmScopedHelper.CTX, company).run(() -> {
            DefaultShareCodeBatch codes = batch(
                    true,
                    List.of("GQL:ShareCodeMutation.add", "GQL:ShareCodeMutation.edit", "GQL:ShareCodeQuery.list"));
            CodeSheet sheet = new CodeSheet(codes, service);
            CodeSheet.Format type = CodeSheet.Format.valueOf(format);
            String key = "000123456789123456789";
            List<String> fields = List.of("codeType", "code", "codeName", "sortOrder");
            List<String> row = List.of("A", key, "=text,\n\"이름\"", "9007199254740993");
            byte[] data = TabularFile.write(type, List.of(List.of(fields, row)));
            assertEquals(
                    List.of(Result.VALID),
                    sheet.read(type, data, Map.of(), Mode.VALIDATE_ONLY).results());
            assertTrue(stored().isEmpty());
            byte[] bad = TabularFile.write(type, List.of(List.of(fields, row, List.of("A", "b", "B", "1.2"))));
            assertEquals(
                    3,
                    sheet.read(type, bad, Map.of(), Mode.INSERT)
                            .errors()
                            .getFirst()
                            .row());
            assertTrue(stored().isEmpty());
            assertEquals(
                    List.of(Result.INSERTED),
                    sheet.read(type, data, Map.of(), Mode.INSERT).results());
            ShareCode.DTO item = service.list(com.nowone.cm.data.search.SearchParam.builder()
                            .addColumn("code", key)
                            .build())
                    .getFirst();
            assertEquals(9007199254740993L, item.getSortOrder());
            assertEquals(row.get(2), item.getCodeName());
            byte[] exported = sheet.export(type, List.of(item.getOid()));
            assertEquals(
                    List.of(Result.VALID),
                    sheet.read(type, exported, Map.of(), Mode.VALIDATE_ONLY).results());
            byte[] forbidden = TabularFile.write(type, List.of(List.of(List.of("compOid"), List.of("B"))));
            assertThrows(CmException.class, () -> sheet.read(type, forbidden, Map.of(), Mode.UPSERT));
            assertThrows(
                    CmException.class, () -> new CodeSheet(batch(false), service).export(type, List.of(item.getOid())));
            assertEquals(List.of(key), stored());
        });
    }

    /** 두 번째 시트에서 실패하면 첫 시트도 보존하고 작업 대기 중 철회된 권한으로는 등록하지 않는다. */
    @Test
    void mappedSheets() {
        ScopedValue.where(CmScopedHelper.CTX, company).run(() -> {
            List<String> paths = new ArrayList<>(List.of("GQL:ShareCodeMutation.add", "GQL:ShareCodeQuery.list"));
            CodeSheet sheet = new CodeSheet(batch(true, paths), service);
            CodeSheet.Format type = CodeSheet.Format.XLSX;
            List<String> header = List.of("유형", "code", "codeName");
            List<List<String>> first = List.of(header, List.of("A", "1", "가"));
            byte[] invalid = TabularFile.write(type, List.of(first, List.of(header, List.of("B", "2", ""))));
            Map<String, String> mapping = Map.of("유형", "codeType");
            CodeSheet.Report report = sheet.read(type, invalid, mapping, Mode.INSERT);
            assertEquals(List.of(Result.NOT_APPLIED, Result.INVALID), report.results());
            assertTrue(new String(report.csv(), java.nio.charset.StandardCharsets.UTF_8).contains("2,2,,invalid"));
            byte[] valid = TabularFile.write(type, List.of(first, List.of(header, List.of("B", "2", "나"))));
            List<Runnable> queue = new ArrayList<>();
            java.util.concurrent.CompletableFuture<CodeSheet.Report> pending =
                    sheet.submit(queue::add, type, valid, mapping, Mode.INSERT);
            paths.remove("GQL:ShareCodeMutation.add");
            queue.getFirst().run();
            assertThrows(java.util.concurrent.CompletionException.class, pending::join);
            assertTrue(stored().isEmpty());
            paths.add("GQL:ShareCodeMutation.add");
            assertEquals(
                    List.of(Result.INSERTED, Result.INSERTED),
                    sheet.submit(Runnable::run, type, valid, mapping, Mode.INSERT)
                            .join()
                            .results());
            assertEquals(List.of("1", "2"), stored());
        });
    }

    /** 배포 원본의 이름을 변경해도 운영 이름·확장 코드를 보존하고 시스템 코드만 갱신한다. */
    @Test
    void codeDeployment() {
        ScopedValue.where(CmScopedHelper.CTX, company).run(() -> {
            String json = """
            [{"type":"SYS","policy":"SYSTEM","code":"s","name":"first"},
            {"type":"FIX","policy":"STANDARD","code":"f","name":"first"},
            {"type":"EXT","policy":"EXTENDABLE","code":"e","name":"first"},
            {"type":"OWN","policy":"USER","code":"u","name":"first"}]
            """;
            service = new DefaultShareCodeService(
                    () -> UUID.randomUUID().toString(), repository, publisher, new CodeCatalog(List.of(json)));
            assertThrows(CmException.class, () -> new CodeDeployment(batch(false), service).deploy("A"));
            List<String> paths =
                    List.of("GQL:ShareCodeMutation.add", "GQL:ShareCodeMutation.edit", "GQL:ShareCodeQuery.list");
            assertThrows(CmException.class, () -> new CodeDeployment(batch(true, paths), service).deploy("B"));
            assertTrue(stored().isEmpty());
            assertEquals(
                    4,
                    tx.execute(s -> new CodeDeployment(batch(true, paths), service).deploy("A"))
                            .intValue());
            assertEquals(
                    0,
                    tx.execute(s -> new CodeDeployment(batch(true, paths), service).deploy("A"))
                            .intValue());
            for (String type : List.of("SYS", "FIX"))
                assertThrows(CmException.class, () -> tx.execute(s -> service.add(row(type, "x"))));
            tx.execute(s -> service.add(row("EXT", "x")));
            for (ShareCode.DTO item : service.list(
                    com.nowone.cm.data.search.SearchParam.builder().isAll(true).build())) {
                if (List.of("f", "e").contains(item.getCode()))
                    assertThrows(
                            CmException.class,
                            () -> tx.execute(s -> service.edit(
                                    item.toBuilder().itemStatus("DISABLED").build())));
                ShareCode.DTO edit = item.toBuilder().codeName("local").build();
                if ("SYS".equals(item.getCodeType()))
                    assertThrows(CmException.class, () -> tx.execute(s -> service.edit(edit)));
                else tx.execute(s -> service.edit(edit));
            }
            service = new DefaultShareCodeService(
                    () -> UUID.randomUUID().toString(),
                    repository,
                    publisher,
                    new CodeCatalog(List.of(json.replace("first", "second"))));
            assertEquals(
                    1,
                    tx.execute(s -> new CodeDeployment(batch(true, paths), service).deploy("A"))
                            .intValue());
            assertEquals(List.of("e", "f", "s", "u", "x"), stored());
            assertEquals(
                    List.of("local", "local", "second", "local", "local"),
                    jdbc.queryForList("SELECT code_name FROM now_share_code ORDER BY code", String.class));
        });
    }

    private List<String> stored() {
        return jdbc.queryForList("SELECT code FROM now_share_code ORDER BY code", String.class);
    }

    /** 같은 복합 키의 존재 여부만 바꿔 다섯 모드의 실제 저장과 요청 안 중복 거절을 대조한다. */
    @ParameterizedTest
    @org.junit.jupiter.params.provider.EnumSource(Mode.class)
    void bulkModes(Mode mode) {
        ScopedValue.where(CmScopedHelper.CTX, company).run(() -> {
            DefaultShareCodeBatch codes = batch(
                    true,
                    List.of("GQL:ShareCodeMutation.add", "GQL:ShareCodeMutation.edit", "GQL:ShareCodeQuery.list"));
            ShareCode.DTO existing = tx.execute(s -> service.add(row("A", "a")));
            ShareCode.DTO change = row("A", "a").toBuilder()
                    .updateTime(existing.getUpdateTime())
                    .codeName("new")
                    .build();
            ShareCode.DTO fresh = row("B", "a");
            assertEquals(
                    List.of(Result.INVALID, Result.INVALID),
                    codes.write(List.of(change, change.toBuilder().code(" a ").build()), mode));
            assertEquals(List.of(Result.INVALID, Result.INVALID), codes.write(List.of(fresh, fresh), mode));
            assertEquals(List.of(Result.INVALID), codes.write(List.of(row("", "x")), mode));
            assertThrows(CmException.class, () -> batch(false).write(List.of(change), mode));
            assertThrows(
                    CmException.class,
                    () -> codes.write(
                            List.of(change, fresh.toBuilder().compOid("B").build()), mode));
            assertEquals(List.of("a"), stored());
            assertEquals("a", service.get(existing.getOid()).getCodeName());
            Result expected = switch (mode) {
                case INSERT -> Result.INVALID;
                case INSERT_IGNORE -> Result.IGNORED;
                case UPDATE, UPSERT -> Result.UPDATED;
                case VALIDATE_ONLY -> Result.VALID;
            };
            assertEquals(List.of(expected), codes.write(List.of(change), mode));
            assertEquals(
                    expected == Result.UPDATED ? "new" : "a",
                    service.get(existing.getOid()).getCodeName());
            Result created =
                    mode == Mode.UPDATE ? Result.INVALID : mode == Mode.VALIDATE_ONLY ? Result.VALID : Result.INSERTED;
            assertEquals(List.of(created), codes.write(List.of(fresh), mode));
            assertEquals(created == Result.INSERTED ? 2 : 1, stored().size());
            verify(publisher, times(1 + (created == Result.INSERTED ? 1 : 0) + (expected == Result.UPDATED ? 1 : 0)))
                    .publish(any());
        });
    }

    /** OID와 업무 키가 충돌하거나 이전 버전을 다시 보내는 수정은 같은 요청의 신규 행까지 보존한다. */
    @Test
    void bulkIdentity() {
        ScopedValue.where(CmScopedHelper.CTX, company).run(() -> {
            DefaultShareCodeBatch codes = batch(
                    true,
                    List.of("GQL:ShareCodeMutation.add", "GQL:ShareCodeMutation.edit", "GQL:ShareCodeQuery.list"));
            ShareCode.DTO original = tx.execute(s -> service.add(row("A", "first")));
            ShareCode.DTO patch = ShareCode.DTO
                    .builder()
                    .oid(original.getOid())
                    .updateTime(original.getUpdateTime())
                    .codeName("next")
                    .build();
            assertEquals(
                    List.of(Result.INVALID),
                    codes.write(List.of(patch.toBuilder().code("other").build()), Mode.UPSERT));
            assertEquals(List.of(Result.INVALID), codes.write(List.of(row("A", "first")), Mode.UPDATE));
            assertThrows(
                    CmException.class,
                    () -> batch(true, List.of("GQL:ShareCodeQuery.list", "GQL:ShareCodeMutation.add"))
                            .write(List.of(patch), Mode.UPDATE));
            assertEquals(
                    List.of(Result.INVALID),
                    codes.write(List.of(patch.toBuilder().oid("missing").build()), Mode.UPSERT));
            assertEquals(
                    List.of(Result.INVALID, Result.INVALID),
                    codes.write(List.of(patch, original.toBuilder().oid(null).build()), Mode.UPDATE));
            assertEquals(List.of(Result.UPDATED), codes.write(List.of(patch), Mode.UPDATE));
            assertEquals(
                    List.of(Result.NOT_APPLIED, Result.INVALID),
                    codes.write(List.of(row("A", "second"), patch), Mode.UPSERT));
            assertEquals(List.of("first"), stored());
            assertEquals("next", service.get(original.getOid()).getCodeName());
        });
    }

    /** 홀수 행을 두 건씩 처리해 중단 직후 진행률과 다른 회사의 재개 거부, 마지막 단건 커밋을 확인한다. */
    @Test
    void resumeChunks() {
        List<ShareCode.DTO> rows = List.of(row("A", "a"), row("A", "b"), row("B", "c"), row("B", "d"), row("C", "e"));
        ChunkBatch runner = new ChunkBatch(2, 2, JobRetry.NONE);
        ScopedValue.where(CmScopedHelper.CTX, company).run(() -> {
            assertThrows(CmException.class, () -> batch(false).start(rows, runner));
            assertThrows(
                    CmException.class,
                    () -> batch(true)
                            .start(
                                    List.of(
                                            rows.getFirst(),
                                            row("A", "f").toBuilder()
                                                    .compOid("B")
                                                    .build()),
                                    runner));
            BatchRunner.Run run = batch(true).start(rows, runner);
            BatchRunner.Progress first = run.advance(1);
            assertEquals(2, first.saved());
            assertEquals(40, first.percent());
            assertEquals(List.of("a", "b"), stored());
            ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext("r", "s", "B", "B"))
                    .run(() -> assertThrows(CmException.class, () -> run.advance(2)));
            assertEquals(List.of("a", "b"), stored());
            BatchRunner.Progress done = run.advance(2);
            assertEquals(5, done.saved());
            assertEquals(100, done.percent());
            assertEquals(done, run.advance(1));
        });
        assertEquals(List.of("a", "b", "c", "d", "e"), stored());
        verify(publisher, times(5)).publish(any());
    }

    /** 세 건 중 둘째 행이 잘못된 전체 처리에서 첫 행도 남지 않아야 한다. */
    @Test
    void atomicBatch() {
        List<ShareCode.DTO> rows = List.of(row("A", "first"), row("A", " "), row("B", "last"));
        ScopedValue.where(CmScopedHelper.CTX, company)
                .run(() -> assertEquals(
                        List.of(Outcome.ROLLED_BACK, Outcome.INVALID, Outcome.NOT_APPLIED),
                        batch(true).add(rows, BatchTransactions.all())));
        assertEquals(List.of(), stored());
    }

    /** 둘째 행 실패와 떨어진 동일 유형을 함께 넣어 묶음·개별·유형·사용자 지정별 실제 커밋 행을 구분한다. */
    @ParameterizedTest
    @ValueSource(strings = {"chunk", "item", "group", "custom"})
    void batchUnits(String mode) {
        List<ShareCode.DTO> rows = List.of(row("A", "a"), row("B", " "), row("B", "c"), row("A", "d"));
        BatchTransactions<ShareCode.DTO> units = switch (mode) {
            case "chunk" -> BatchTransactions.chunk(2);
            case "item" -> BatchTransactions.item();
            case "group" -> BatchTransactions.group(ShareCode.DTO::getCodeType);
            default -> BatchTransactions.custom((index, row) -> index % 2);
        };
        List<String> expected = switch (mode) {
            case "chunk" -> List.of("c", "d");
            case "item" -> List.of("a", "c", "d");
            case "group" -> List.of("a", "d");
            default -> List.of("a", "c");
        };
        ScopedValue.where(CmScopedHelper.CTX, company).run(() -> {
            List<Outcome> results = batch(true).add(rows, units);
            assertEquals(Outcome.INVALID, results.get(1));
            assertEquals(
                    expected.size(),
                    results.stream().filter(result -> result == Outcome.SAVED).count());
        });
        assertEquals(expected, stored());
    }

    /** 넷째 행에서만 DB 제약을 위반하면 이전에 커밋된 전체 0건·두 행 묶음 2건·개별 3건만 남는다. */
    @ParameterizedTest
    @ValueSource(ints = {5, 2, 1})
    void databaseFailure(int size) {
        jdbc.execute("ALTER TABLE now_share_code ADD CONSTRAINT reject_fourth CHECK (code <> 'd')");
        List<ShareCode.DTO> rows = List.of(row("A", "a"), row("A", "b"), row("A", "c"), row("A", "d"), row("A", "e"));
        BatchTransactions<ShareCode.DTO> units = switch (size) {
            case 5 -> BatchTransactions.all();
            case 2 -> BatchTransactions.chunk(2);
            default -> BatchTransactions.item();
        };
        ScopedValue.where(CmScopedHelper.CTX, company).run(() -> {
            RuntimeException failure =
                    assertThrows(RuntimeException.class, () -> batch(true).add(rows, units));
            Throwable cause = failure;
            while (cause.getCause() != null) cause = cause.getCause();
            assertEquals(
                    "23513",
                    org.junit.jupiter.api.Assertions.assertInstanceOf(java.sql.SQLException.class, cause)
                            .getSQLState());
        });
        assertEquals(List.of("a", "b", "c").subList(0, 3 / size * size), stored());
    }

    /** 행 상한을 넘거나 새 등록에 기존 식별자를 보내면 검증·저장 모두 거절하고 이벤트도 발행하지 않는다. */
    @Test
    void rejectsInvalidBatchInput() {
        ScopedValue.where(CmScopedHelper.CTX, company).run(() -> {
            DefaultShareCodeBatch codes = batch(true);
            ShareCode.DTO value = row("A", "one");
            assertThrows(IllegalArgumentException.class, () -> BatchTransactions.chunk(0));
            assertThrows(CmException.class, () -> codes.validate(java.util.Collections.nCopies(101, value)));
            assertThrows(
                    CmException.class,
                    () -> codes.add(
                            List.of(value, value.toBuilder().oid("existing").build()), BatchTransactions.item()));
            verifyNoInteractions(publisher);
            assertEquals(List.of(), stored());
        });
    }

    /** 검증과 임시 적재 실패는 저장 함수와 이벤트를 호출하지 않으며 정상 적재만 전체 반영한다. */
    @Test
    void previewAndStage() {
        ScopedValue.where(CmScopedHelper.CTX, company).run(() -> {
            DefaultShareCodeBatch codes = batch(true);
            List<ShareCode.DTO> invalid = List.of(row("A", "a"), row("A", " "));
            assertEquals(List.of(Outcome.VALID, Outcome.INVALID), codes.validate(invalid));
            assertEquals(List.of(Outcome.NOT_APPLIED, Outcome.INVALID), codes.add(invalid, BatchTransactions.staged()));
            assertEquals(List.of(), stored());
            List<ShareCode.DTO> duplicates = List.of(row("A", "a"), row(" A ", " a "));
            assertEquals(List.of(Outcome.VALID, Outcome.INVALID), codes.validate(duplicates));
            assertEquals(
                    List.of(Outcome.NOT_APPLIED, Outcome.INVALID), codes.add(duplicates, BatchTransactions.staged()));
            verifyNoInteractions(publisher);
            assertEquals(
                    List.of(Outcome.SAVED, Outcome.SAVED),
                    codes.add(List.of(row("A", "a"), row("A", "b")), BatchTransactions.staged()));
            assertEquals(List.of("a", "b"), stored());
            assertEquals(List.of(Outcome.INVALID), codes.validate(List.of(row("A", " a "))));
            verify(publisher, times(2)).publish(any());
        });
    }

    /** 타사 행을 마지막에 넣거나 권한을 거부해도 기존 한 건과 설정을 보존하고 첫 행도 반영하지 않는다. */
    @Test
    void deniedBatch() {
        tx.executeWithoutResult(status -> service.add(row("A", "existing")));
        clearInvocations(publisher);
        service = spy(service);
        List<ShareCode.DTO> rows = List.of(
                row("A", "first"), row("A", "last").toBuilder().compOid("B").build());
        ScopedValue.where(CmScopedHelper.CTX, company).run(() -> {
            for (boolean allowed : List.of(false, true)) {
                DefaultShareCodeBatch codes = batch(allowed);
                List<ShareCode.DTO> input = allowed ? rows : rows.subList(0, 1);
                assertThrows(CmException.class, () -> codes.validate(input));
                assertThrows(CmException.class, () -> codes.add(input, BatchTransactions.item()));
            }
        });
        ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext("r", "s", "B", "B"))
                .run(() -> assertThrows(CmException.class, () -> batch(true).validate(rows.subList(0, 1))));
        verifyNoInteractions(service, publisher);
        assertEquals(List.of("existing"), stored());
    }

    /** 테스트 종료 시 영속성 팩토리와 인메모리 DB를 함께 해제한다. */
    @AfterEach
    void tearDown() {
        factory.destroy();
        jdbc.execute("SHUTDOWN");
    }

    /** 잠긴 코드의 이름과 비고를 버전 없이 함께 덮으려 하면 원래 이름이 유지된다. */
    @Test
    void preservesOriginalOnUntrustedEdit() {
        ShareCode.DTO saved = fixture();
        CmException error = assertThrows(
                CmException.class,
                () -> tx.execute(status -> service.edit(ShareCode.DTO
                        .builder()
                        .oid(saved.getOid())
                        .codeName("old")
                        .clearCodeNote(true)
                        .build())));
        assertEquals("UPDATE_CONFLICT", error.getErrorId());
        ShareCode.DTO current = tx.execute(status -> service.get(saved.getOid()));
        assertEquals(saved.getCodeName(), current.getCodeName());
        assertEquals(saved.getCodeNote(), current.getCodeNote());
        assertEquals(saved.getUpdateTime(), current.getUpdateTime());
    }

    /** 첫 등록과 기존 7번 이후의 동시 등록 모두 네 요청이 서로 다른 연속 순번을 받아야 한다. */
    @ParameterizedTest(name = "concurrentAddsReturnAndPersistDistinctOrders({index})")
    @ValueSource(longs = {0L, 7L})
    void concurrentAddsReturnAndPersistDistinctOrders(long previous) throws Exception {
        if (previous > 0) {
            tx.executeWithoutResult(status -> add("A", previous));
        }
        CountDownLatch ready = new CountDownLatch(WORKERS);
        List<Long> orders = new ArrayList<>();
        try (ExecutorService workers = Executors.newFixedThreadPool(WORKERS)) {
            List<Future<Long>> writes = new ArrayList<>();
            for (int i = 0; i < WORKERS; i++) {
                writes.add(workers.submit(() -> tx.execute(status -> {
                    ready.countDown();
                    try {
                        assertTrue(ready.await(15, TimeUnit.SECONDS));
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        throw new AssertionError(e);
                    }
                    return add("A", null);
                })));
            }
            for (Future<Long> write : writes) {
                orders.add(write.get(30, TimeUnit.SECONDS));
            }
        }
        List<Long> expected = List.of(previous + 1, previous + 2, previous + 3, previous + 4);
        assertEquals(expected, orders.stream().sorted().toList());
        assertEquals(
                expected,
                jdbc.queryForList(
                        "SELECT sort_order FROM now_share_code WHERE code_type = 'A' AND sort_order > ? ORDER BY sort_order",
                        Long.class,
                        previous));
    }

    /** 같은 유형의 외부 등록은 커밋까지 보호하고 다른 유형은 독립적으로 첫 순번을 사용한다. */
    @Test
    void holdsTypeThroughCommitAndPreservesExplicitOrder() {
        tx.executeWithoutResult(outer -> {
            assertEquals(8L, add("A", 8L));
            tx.executeWithoutResult(inner -> assertEquals(1L, add("B", null)));
            assertThrows(CannotAcquireLockException.class, () -> tx.executeWithoutResult(inner -> add("A", null)));
            assertEquals(9L, add("A", 0L));
            assertEquals(10L, add("A", -1L));
        });
        tx.executeWithoutResult(status -> assertEquals(11L, add("A", null)));
    }

    /** 취소한 첫 등록의 잠금과 순번을 다음 요청에서 다시 사용할 수 있어야 한다. */
    @Test
    void rollbackReleasesOrder() {
        tx.executeWithoutResult(status -> {
            assertEquals(1L, add("A", null));
            status.setRollbackOnly();
        });
        tx.executeWithoutResult(status -> assertEquals(1L, add("A", null)));
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM now_share_code", Integer.class));
    }

    /** 기존 행의 순번이 비어 있거나 음수만 있어도 자동 순번은 1부터 시작한다. */
    @Test
    void startsAtOneForMissingOrNegativeLegacyOrders() {
        jdbc.update("INSERT INTO now_share_code (oid, code_type, code, code_name, sort_order, item_status) "
                + "VALUES ('missing', 'A', 'missing', 'missing', NULL, 'ENABLED'), "
                + "('negative', 'B', 'negative', 'negative', -2, 'ENABLED')");
        tx.executeWithoutResult(status -> {
            assertEquals(1L, add("A", null));
            assertEquals(1L, add("B", null));
        });
    }

    /** 최대 순번을 초과하면 음수로 되돌아가지 않고 새 행을 저장하기 전에 중단한다. */
    @Test
    void rejectsOrderOverflow() {
        tx.executeWithoutResult(status -> add("A", Long.MAX_VALUE));
        assertThrows(ArithmeticException.class, () -> tx.executeWithoutResult(status -> add("A", null)));
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM now_share_code", Integer.class));
    }

    private ShareCode.DTO fixture() {
        return tx.execute(status -> service.add(ShareCode.DTO
                .builder()
                .codeType("TYPE")
                .code(" A ")
                .codeName(" 표시명 ")
                .codeNote("설명")
                .sortOrder(7L)
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build()));
    }

    /** 빈 문자열은 이전값을 유지하고 명시한 변경만 저장한다. */
    @Test
    void preservesBlankFieldsAndChecksLength() {
        ShareCode.DTO code = fixture();
        assertEquals("A", code.getCode());
        assertEquals("표시명", code.getCodeName());
        tx.executeWithoutResult(status -> service.edit(ShareCode.Input.builder()
                .oid(code.getOid())
                .updateTime(code.getUpdateTime())
                .codeNote("")
                .codeName(" ")
                .build()
                .toDTO()));
        ShareCode.DTO saved = tx.execute(status -> service.get(code.getOid()));
        assertEquals("표시명", saved.getCodeName());
        assertEquals("설명", saved.getCodeNote());
        for (ShareCode.DTO invalid : List.of(
                code.toBuilder().codeType("x".repeat(21)).build(),
                code.toBuilder().code("x".repeat(201)).build(),
                code.toBuilder().codeName("x".repeat(201)).build(),
                code.toBuilder().codeNote("x".repeat(2001)).build())) {
            CmException error = assertThrows(
                    CmException.class,
                    () -> tx.executeWithoutResult(status -> service.edit(invalid.toBuilder()
                            .updateTime(saved.getUpdateTime())
                            .build())));
            assertEquals("DATA_VALIDATE_ERROR", error.getErrorId());
        }
    }

    /** 두 사용자가 본 버전이 같을 때 나중 저장은 충돌이며 첫 결과를 유지한다. */
    @Test
    void rejectsStaleVersionAndDoesNotOverwrite() {
        ShareCode.DTO code = fixture();
        ShareCode.DTO edited = tx.execute(
                status -> service.edit(code.toBuilder().codeName("첫 저장").build()));
        assertTrue(edited.getUpdateTime() > code.getUpdateTime());
        CmException error = assertThrows(
                CmException.class,
                () -> tx.executeWithoutResult(status ->
                        service.edit(code.toBuilder().codeName("늦은 저장").build())));
        assertEquals(409, error.getStatusCode());
        assertEquals("UPDATE_CONFLICT", error.getErrorId());
        assertEquals(edited.getUpdateTime().toString(), error.getData("currentUpdateTime"));
        assertEquals("첫 저장", tx.execute(status -> service.get(code.getOid())).getCodeName());
    }

    /** 설정·제거·기본값 복귀를 구분하고 상충하는 명령은 거부한다. */
    @Test
    void appliesClearAndDefaultOnlyToAllowedFields() {
        ShareCode.DTO code = fixture();
        ShareCode.Input patch = ShareCode.Input.builder().oid(code.getOid()).build();
        tx.executeWithoutResult(status -> service.edit(patch.toBuilder()
                .updateTime(code.getUpdateTime())
                .codeNote("교체")
                .sortOrder(2L)
                .build()
                .toDTO()));
        ShareCode.DTO set = tx.execute(status -> service.get(code.getOid()));
        assertEquals("교체", set.getCodeNote());
        assertEquals(2L, set.getSortOrder());
        assertThrows(
                CmException.class,
                () -> tx.executeWithoutResult(status -> service.edit(patch.toBuilder()
                        .updateTime(set.getUpdateTime())
                        .codeNote("상충")
                        .clearCodeNote(true)
                        .build()
                        .toDTO())));
        assertThrows(
                CmException.class,
                () -> tx.executeWithoutResult(status -> service.edit(patch.toBuilder()
                        .updateTime(set.getUpdateTime())
                        .sortOrder(9L)
                        .defaultSortOrder(true)
                        .build()
                        .toDTO())));
        tx.executeWithoutResult(status -> service.edit(patch.toBuilder()
                .updateTime(set.getUpdateTime())
                .clearCodeNote(true)
                .defaultSortOrder(true)
                .build()
                .toDTO()));
        ShareCode.DTO reset = tx.execute(status -> service.get(code.getOid()));
        org.junit.jupiter.api.Assertions.assertNull(reset.getCodeNote());
        assertEquals(0L, reset.getSortOrder());
        assertEquals("표시명", reset.getCodeName());
    }

    /** 코드 값은 서로 다르게 만들어 순번 경합만 검증한다. */
    private long add(String type, Long order) {
        String code = UUID.randomUUID().toString().substring(0, 12);
        return service.add(ShareCode.DTO
                        .builder()
                        .codeType(type)
                        .code(code)
                        .codeName(code)
                        .itemStatus(CmConst.ItemStatus.ENABLED)
                        .sortOrder(order)
                        .build())
                .getSortOrder();
    }
}
