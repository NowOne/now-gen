package com.nowone.notice.jdbc;

import com.nowone.cm.service.NoticeTemplates.*;
import com.nowone.notice.persistence.NoticeTemplateRepository;
import java.util.Optional;
import javax.sql.DataSource;
import org.springframework.jdbc.core.JdbcTemplate;

public final class JdbcNoticeTemplateRepository implements NoticeTemplateRepository {
    private static final String KEY = "company_oid=? AND event_type=? AND language_tag=? AND channel_name=?";
    private final JdbcTemplate jdbcTemplate;

    public JdbcNoticeTemplateRepository(DataSource dataSource) {
        jdbcTemplate = new JdbcTemplate(dataSource);
    }

    @Override
    public int latest(String company, Key key) {
        return jdbcTemplate.queryForObject(
                "SELECT COALESCE(MAX(revision),0) FROM now_notice_template WHERE " + KEY,
                Integer.class,
                company,
                key.event(),
                key.language(),
                key.channel());
    }

    @Override
    public Optional<Text> find(String company, Key key, int version) {
        return jdbcTemplate
                .query(
                        "SELECT title,body FROM now_notice_template WHERE " + KEY + " AND revision=?",
                        (rs, i) -> new Text(rs.getString(1), rs.getString(2)),
                        company,
                        key.event(),
                        key.language(),
                        key.channel(),
                        version)
                .stream()
                .findFirst();
    }

    @Override
    public void insert(String company, Key key, int version, Text text) {
        jdbcTemplate.update(
                "INSERT INTO now_notice_template(company_oid,event_type,language_tag,channel_name,revision,title,body) VALUES(?,?,?,?,?,?,?)",
                company,
                key.event(),
                key.language(),
                key.channel(),
                version,
                text.title(),
                text.body());
    }
}
