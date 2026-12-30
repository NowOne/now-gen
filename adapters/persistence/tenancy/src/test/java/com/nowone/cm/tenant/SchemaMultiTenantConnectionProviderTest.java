package com.nowone.cm.tenant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.nowone.cm.constant.CmConst;
import java.sql.Connection;
import java.sql.SQLException;
import javax.sql.DataSource;
import org.hibernate.engine.jdbc.connections.spi.MultiTenantConnectionProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InOrder;

class SchemaMultiTenantConnectionProviderTest {

    private static final String DEFAULT_SCHEMA = "PUBLIC";
    private static final String TENANT_SCHEMA = "tenant_schema";

    private final DataSource dataSource = mock(DataSource.class);
    private final Connection probe = mock(Connection.class);
    private final Connection connection = mock(Connection.class);

    @BeforeEach
    void stubProbeAndBorrowedConnection() throws SQLException {
        // 생성자에서 사용하는 탐색용 연결과 실제 획득·반납 대상 연결을 구분한다.
        when(dataSource.getConnection()).thenReturn(probe, connection);
        when(probe.getSchema()).thenReturn(DEFAULT_SCHEMA);
    }

    @Test
    void restoresDefaultSchemaBeforeClosingOnce() throws SQLException {
        SchemaMultiTenantConnectionProvider provider = new SchemaMultiTenantConnectionProvider(dataSource);

        provider.releaseConnection(TENANT_SCHEMA, connection);

        // 반납 전 탐색에서 얻은 기본 스키마로 원복하고, 그 뒤 닫기를 한 번만 시도한다.
        assertRestoredThenClosed(DEFAULT_SCHEMA);
        assertProbeClosed();
    }

    @Test
    void propagatesCloseFailureWhenRestoreSucceeds() throws SQLException {
        SchemaMultiTenantConnectionProvider provider = new SchemaMultiTenantConnectionProvider(dataSource);
        SQLException closeFailure = new SQLException("닫기 실패");
        doThrow(closeFailure).when(connection).close();

        SQLException thrown =
                assertThrows(SQLException.class, () -> provider.releaseConnection(TENANT_SCHEMA, connection));

        // 원복이 성공하면 닫기 예외가 손실되거나 포장되지 않아야 한다.
        assertSame(closeFailure, thrown);
        assertEquals(0, thrown.getSuppressed().length);
        assertRestoredThenClosed(DEFAULT_SCHEMA);
    }

    @Test
    void propagatesRestoreFailureAndStillCloses() throws SQLException {
        SchemaMultiTenantConnectionProvider provider = new SchemaMultiTenantConnectionProvider(dataSource);
        SQLException resetFailure = new SQLException("원복 실패");
        doThrow(resetFailure).when(connection).setSchema(DEFAULT_SCHEMA);

        SQLException thrown =
                assertThrows(SQLException.class, () -> provider.releaseConnection(TENANT_SCHEMA, connection));

        assertSame(resetFailure, thrown);
        assertEquals(0, thrown.getSuppressed().length);
        assertRestoredThenClosed(DEFAULT_SCHEMA);
    }

    @Test
    void retainsRestoreFailureAndSuppressesDistinctCloseFailure() throws SQLException {
        SchemaMultiTenantConnectionProvider provider = new SchemaMultiTenantConnectionProvider(dataSource);
        SQLException resetFailure = new SQLException("원복 실패");
        SQLException closeFailure = new SQLException("닫기 실패");
        doThrow(resetFailure).when(connection).setSchema(DEFAULT_SCHEMA);
        doThrow(closeFailure).when(connection).close();

        SQLException thrown =
                assertThrows(SQLException.class, () -> provider.releaseConnection(TENANT_SCHEMA, connection));

        // 호출자는 주 예외와 닫기 예외를 각각 원래 객체로 확인할 수 있어야 한다.
        assertSame(resetFailure, thrown);
        assertEquals(1, thrown.getSuppressed().length);
        assertSame(closeFailure, thrown.getSuppressed()[0]);
        assertRestoredThenClosed(DEFAULT_SCHEMA);
    }

    @Test
    void doesNotSuppressTheSameFailureInstance() throws SQLException {
        SchemaMultiTenantConnectionProvider provider = new SchemaMultiTenantConnectionProvider(dataSource);
        SQLException sharedFailure = new SQLException("재사용된 예외");
        doThrow(sharedFailure).when(connection).setSchema(DEFAULT_SCHEMA);
        doThrow(sharedFailure).when(connection).close();

        SQLException thrown =
                assertThrows(SQLException.class, () -> provider.releaseConnection(TENANT_SCHEMA, connection));

        // 드라이버가 같은 예외를 다시 던져도 자기 억제 오류로 원래 실패를 덮지 않는다.
        assertSame(sharedFailure, thrown);
        assertEquals(0, thrown.getSuppressed().length);
        assertRestoredThenClosed(DEFAULT_SCHEMA);
    }

    @Test
    void stillClosesWhenRestoreFailsWithUncheckedException() throws SQLException {
        SchemaMultiTenantConnectionProvider provider = new SchemaMultiTenantConnectionProvider(dataSource);
        IllegalStateException resetFailure = new IllegalStateException("원복 중 비검사 예외");
        SQLException closeFailure = new SQLException("닫기 실패");
        doThrow(resetFailure).when(connection).setSchema(DEFAULT_SCHEMA);
        doThrow(closeFailure).when(connection).close();

        IllegalStateException thrown =
                assertThrows(IllegalStateException.class, () -> provider.releaseConnection(TENANT_SCHEMA, connection));

        assertSame(resetFailure, thrown);
        assertEquals(1, thrown.getSuppressed().length);
        assertSame(closeFailure, thrown.getSuppressed()[0]);
        assertRestoredThenClosed(DEFAULT_SCHEMA);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" \t", CmConst.Tenant.NO_SCHEMA})
    void skipsSchemaSwitchAndRestoreForDefaultTenant(String tenantIdentifier) throws SQLException {
        SchemaMultiTenantConnectionProvider provider = new SchemaMultiTenantConnectionProvider(dataSource);

        // 기본 스키마 경로는 획득 시 전환도, 반납 시 원복도 하지 않는다.
        assertSame(connection, provider.getConnection(tenantIdentifier));
        provider.releaseConnection(tenantIdentifier, connection);

        verify(connection).close();
        verifyNoMoreInteractions(connection);
        assertProbeClosed();
    }

    @Test
    void closesProbeAndUsesSentinelWhenSchemaLookupFails() throws SQLException {
        when(probe.getSchema()).thenThrow(new SQLException("탐색 실패"));
        SchemaMultiTenantConnectionProvider provider = new SchemaMultiTenantConnectionProvider(dataSource);

        // 탐색 예외 후에도 탐색용 연결을 닫고, 현행 NO_SCHEMA 대체값을 보존한다.
        provider.releaseConnection(TENANT_SCHEMA, connection);

        assertProbeClosed();
        assertRestoredThenClosed(CmConst.Tenant.NO_SCHEMA);
    }

    @Test
    void borrowsAndReleasesAnyConnectionWithoutSchemaChanges() throws SQLException {
        SchemaMultiTenantConnectionProvider provider = new SchemaMultiTenantConnectionProvider(dataSource);

        Connection borrowed = provider.getAnyConnection();
        provider.releaseAnyConnection(borrowed);

        assertSame(connection, borrowed);
        verify(connection).close();
        verifyNoMoreInteractions(connection);
        assertProbeClosed();
    }

    @Test
    void unwrapsToCompatibleTypeButRejectsUnrelatedType() {
        SchemaMultiTenantConnectionProvider provider = new SchemaMultiTenantConnectionProvider(dataSource);

        assertTrue(provider.isUnwrappableAs(MultiTenantConnectionProvider.class));
        assertSame(provider, provider.unwrap(MultiTenantConnectionProvider.class));
        assertFalse(provider.isUnwrappableAs(DataSource.class));
        assertThrows(IllegalArgumentException.class, () -> provider.unwrap(DataSource.class));
    }

    @Test
    void doesNotAdvertiseAggressiveReleaseForAnArbitraryDataSource() {
        SchemaMultiTenantConnectionProvider provider = new SchemaMultiTenantConnectionProvider(dataSource);

        // 동일 물리 연결의 재획득을 보장하지 않는 일반 DataSource의 지원 선언을 고정한다.
        assertFalse(provider.supportsAggressiveRelease());
    }

    private void assertRestoredThenClosed(String schema) throws SQLException {
        InOrder order = inOrder(connection);
        order.verify(connection).setSchema(schema);
        order.verify(connection).close();
        verifyNoMoreInteractions(connection);
    }

    private void assertProbeClosed() throws SQLException {
        InOrder order = inOrder(probe);
        order.verify(probe).getSchema();
        order.verify(probe).close();
        verifyNoMoreInteractions(probe);
    }
}
