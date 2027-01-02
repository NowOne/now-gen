package com.nowone.solutions.desk;

import com.nowone.web.chat.ChatWeb;
import com.nowone.web.chat.EmployeeLookup;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import javax.sql.DataSource;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

@SpringBootApplication
@Import(ChatWeb.class)
public class DeskApplication {
    /** 호스트 계정은 직원 OID, 사번은 user_id로 연결한다. */
    @Bean
    @ConditionalOnProperty(name = "now.chat.hr", havingValue = "true")
    EmployeeLookup employeeLookup(DataSource dataSource) {
        return (company, viewer, query, exactId) -> {
            String sql = """
                    select u.oid,u.user_id,u.user_name,g.group_name
                    from now_hr_user u join now_hr_group g on u.dept_oid=g.oid
                    where u.item_status='ENABLED' and u.user_status='ACTIVE' and g.item_status='ENABLED'
                    and u.oid<>? and exists (select 1 from now_hr_user a where a.oid=?
                      and a.item_status='ENABLED' and a.user_status='ACTIVE')
                    """
                    + (exactId == null
                            ? " and (lower(u.user_id) like ? escape '!' or lower(u.user_name) like ? escape '!')"
                            : " and u.oid=?")
                    + " order by g.group_name,u.user_name,u.oid";
            try (Connection connection = dataSource.getConnection()) {
                String previous = connection.getSchema();
                try {
                    connection.setSchema(company);
                    try (PreparedStatement statement = connection.prepareStatement(sql)) {
                        statement.setString(1, viewer);
                        statement.setString(2, viewer);
                        if (exactId == null) {
                            String pattern = "%"
                                    + query.replace("!", "!!")
                                            .replace("%", "!%")
                                            .replace("_", "!_") + "%";
                            statement.setString(3, pattern);
                            statement.setString(4, pattern);
                        } else statement.setString(3, exactId);
                        List<EmployeeLookup.Person> people = new ArrayList<>();
                        try (ResultSet rows = statement.executeQuery()) {
                            while (rows.next())
                                people.add(new EmployeeLookup.Person(
                                        rows.getString(1), rows.getString(2), rows.getString(3), rows.getString(4)));
                        }
                        return people;
                    }
                } finally {
                    connection.setSchema(previous);
                }
            } catch (SQLException failure) {
                throw new IllegalStateException("조직 직원 조회 실패", failure);
            }
        };
    }

    public static void main(String[] args) {
        SpringApplication.run(DeskApplication.class, args);
    }
}
