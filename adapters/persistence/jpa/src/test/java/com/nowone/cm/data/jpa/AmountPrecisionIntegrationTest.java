package com.nowone.cm.data.jpa;

import static org.junit.jupiter.api.Assertions.*;

import com.nowone.cm.data.decimal.DecimalPolicy;
import com.nowone.cm.data.decimal.DecimalPolicy.Scale;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** 대표 정산 금액을 두 회사의 같은 전표 번호로 저장한다. 권한은 실제 H2 연결 계정으로 분리한다. */
class AmountPrecisionIntegrationTest {
    private static final DecimalPolicy SETTLEMENT = new DecimalPolicy(
            new Scale(12, RoundingMode.HALF_UP),
            38,
            new Scale(8, RoundingMode.HALF_EVEN),
            new Scale(2, RoundingMode.HALF_UP));
    private final String url = "jdbc:h2:mem:" + UUID.randomUUID();
    private Connection owner;
    private JdbcTemplate editor;
    private JdbcTemplate reader;
    private JdbcTemplate other;

    private JdbcTemplate connect(String user) {
        return new JdbcTemplate(new DriverManagerDataSource(url, user, "test"));
    }

    /** 연결마다 DB가 사라지지 않도록 소유자 연결을 유지하고 각 회사의 편집자와 조회자를 구분한다. */
    @BeforeEach
    void open() throws SQLException {
        owner = java.sql.DriverManager.getConnection(url, "sa", "test");
        JdbcTemplate admin = connect("sa");
        for (String company : new String[] {"A", "B"}) {
            admin.execute("CREATE SCHEMA " + company);
            admin.execute("CREATE TABLE " + company + ".invoice (id INT PRIMARY KEY, amount DECIMAL(38,8) NOT NULL)");
            admin.execute("INSERT INTO " + company + ".invoice VALUES (1, 10.25)");
            admin.execute("CREATE USER writer_" + company + " PASSWORD 'test'");
            admin.execute("GRANT SELECT, UPDATE ON " + company + ".invoice TO writer_" + company);
        }
        admin.execute("CREATE USER viewer PASSWORD 'test'");
        admin.execute("GRANT SELECT ON A.invoice TO viewer");
        editor = connect("writer_A");
        reader = connect("viewer");
        other = connect("writer_B");
    }

    /** 마지막 연결을 닫아 다음 시험에 전표와 권한이 남지 않게 한다. */
    @AfterEach
    void close() throws SQLException {
        if (owner != null) owner.close();
    }

    private void save(JdbcTemplate user, BigDecimal calculated) {
        user.update("UPDATE A.invoice SET amount=? WHERE id=1", SETTLEMENT.forStorage(calculated));
    }

    private BigDecimal read(JdbcTemplate user) {
        return user.queryForObject("SELECT amount FROM A.invoice WHERE id=1", BigDecimal.class);
    }

    /** 큰 금액의 저장 경계에서 짝수 반올림을 적용하고 표시 자릿수를 바꿔도 원본을 보존한다. */
    @ParameterizedTest
    @ValueSource(strings = {"", "-"})
    void roundTripsAmount(String sign) {
        BigDecimal calculated = SETTLEMENT.divide(
                new BigDecimal(sign + "246913578024691357802469135780.24691357"), BigDecimal.valueOf(2));
        save(editor, calculated);
        BigDecimal stored = read(reader);
        assertEquals(new BigDecimal(sign + "123456789012345678901234567890.12345678"), stored);
        DecimalPolicy detailed = new DecimalPolicy(
                SETTLEMENT.calculation(), 38, SETTLEMENT.storage(), new Scale(10, RoundingMode.HALF_UP));
        assertEquals(sign + "123456789012345678901234567890.12", SETTLEMENT.format(stored));
        assertEquals(sign + "123456789012345678901234567890.1234567800", detailed.format(stored));
        assertEquals(stored, read(editor));
    }

    /** 반올림으로 정수부가 31자리가 되면 DB에 쓰기 전에 거부하고 기존 금액을 보존한다. */
    @Test
    void rejectsCarryOverflow() {
        BigDecimal before = read(editor);
        assertThrows(
                ArithmeticException.class,
                () -> save(editor, new BigDecimal("999999999999999999999999999999.999999995")));
        assertEquals(before, read(reader));
    }

    private void assertDenied(Executable access) {
        DataAccessException error = assertThrows(DataAccessException.class, access);
        SQLException cause = assertInstanceOf(SQLException.class, error.getMostSpecificCause());
        assertEquals(90096, cause.getErrorCode()); // H2 NOT_ENOUGH_RIGHTS_FOR_1
    }

    /** 타사 편집자는 조회와 수정을 모두 거부하고 같은 회사 조회자도 변경할 수 없다. */
    @Test
    void enforcesCompanyAndWriteGrants() {
        save(editor, new BigDecimal("25.50"));
        assertDenied(() -> read(other));
        assertDenied(() -> save(other, BigDecimal.ZERO));
        assertDenied(() -> save(reader, BigDecimal.ZERO));
        assertEquals(new BigDecimal("25.50000000"), read(reader));
        assertEquals(
                new BigDecimal("10.25000000"),
                other.queryForObject("SELECT amount FROM B.invoice WHERE id=1", BigDecimal.class));
    }
}
