package com.nowone.cm.event.impl;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.service.NoticeAudience;
import com.nowone.cm.service.NoticeCenter;
import com.nowone.cm.service.NoticeCenter.Level;
import com.nowone.cm.service.NoticeTemplates;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import javax.sql.DataSource;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("notice-jdbc")
public class JdbcNoticeTemplates implements NoticeTemplates {
    private static final String KEY = "company_oid=? AND event_type=? AND language_tag=? AND channel_name=?";
    private final JdbcTemplate jdbc;
    private final NoticeCenter noticeCenter;
    private final NoticeAudience noticeAudience;
    private final Optional<Access> access;
    private final Map<Key, Text> defaults;

    public JdbcNoticeTemplates(
            DataSource dataSource,
            NoticeCenter noticeCenter,
            NoticeAudience noticeAudience,
            List<Defaults> definitions,
            Optional<Access> access) {
        this.jdbc = new JdbcTemplate(dataSource);
        this.noticeCenter = noticeCenter;
        this.noticeAudience = noticeAudience;
        this.access = access;
        Map<Key, Text> modules = new HashMap<>();
        Map<Key, Text> solutions = new HashMap<>();
        for (Defaults d : definitions) {
            if ((d.solution() ? solutions : modules).putIfAbsent(d.key(), d.text()) != null)
                throw new IllegalArgumentException("중복 알림 양식입니다.");
        }
        solutions.forEach((key, text) -> {
            validate(modules.get(key), text);
            modules.put(key, text);
        });
        defaults = Map.copyOf(modules);
    }

    private static void validate(Text base, Text text) {
        if (base == null || !base.variables().equals(text.variables()))
            throw new IllegalArgumentException("등록된 양식과 변수를 확인하세요.");
    }

    private void require(String company, Key key, Action action) {
        CmRequestContext context = CmScopedHelper.ctx();
        if (context == null
                || context.getSchemaId().isBlank()
                || company == null
                || company.isBlank()
                || company.length() > 50
                || !company.equals(context.getCompOid())
                || access.isEmpty()
                || !access.get().allowed(company, action)) throw new SecurityException("알림 접근 거부");
        if (!defaults.containsKey(key)) throw new IllegalArgumentException("등록되지 않은 양식입니다.");
    }

    private int latest(String company, Key key) {
        return jdbc.queryForObject(
                "SELECT COALESCE(MAX(revision),0) FROM now_notice_template WHERE " + KEY,
                Integer.class,
                company,
                key.event(),
                key.language(),
                key.channel());
    }

    private Text read(String company, Key key, int version) {
        if (version == 0) return defaults.get(key);
        List<Text> results = jdbc.query(
                "SELECT title,body FROM now_notice_template WHERE " + KEY + " AND revision=?",
                (rs, i) -> new Text(rs.getString(1), rs.getString(2)),
                company,
                key.event(),
                key.language(),
                key.channel(),
                version);
        if (results.isEmpty()) throw new IllegalArgumentException("버전을 확인하세요.");
        Text text = results.getFirst();
        validate(defaults.get(key), text);
        return text;
    }

    @Override
    @Transactional
    public int save(String company, Key key, Text text) {
        require(company, key, Action.MANAGE);
        validate(defaults.get(key), text);
        int next = Math.incrementExact(latest(company, key));
        jdbc.update(
                "INSERT INTO now_notice_template(company_oid,event_type,language_tag,channel_name,revision,title,body) VALUES(?,?,?,?,?,?,?)",
                company,
                key.event(),
                key.language(),
                key.channel(),
                next,
                text.title(),
                text.body());
        return next;
    }

    @Override
    @Transactional
    public int restore(String company, Key key, int version) {
        require(company, key, Action.MANAGE);
        return save(company, key, read(company, key, version));
    }

    @Override
    public void test(String company, Key key, Map<String, String> values, String recipient) {
        require(company, key, Action.TEST);
        String id = "test:" + UUID.randomUUID();
        if (!noticeAudience.eligible(company, recipient, id)) throw new SecurityException("시험 수신자 확인 필요");
        noticeCenter.enqueue(
                read(company, key, latest(company, key)).render(company, id, Level.NORMAL, values), List.of(recipient));
    }

    @Override
    public void send(
            String company,
            Key key,
            Map<String, String> values,
            String id,
            Level level,
            Collection<String> recipients) {
        require(company, key, Action.SEND);
        if (id == null || id.isBlank()) throw new IllegalArgumentException("발송 식별자가 필요합니다.");
        String eventId = "tpl:" + key.event() + ":" + key.language() + ":" + key.channel() + ":" + id;
        noticeCenter.enqueue(
                read(company, key, latest(company, key)).render(company, eventId, level, values), recipients);
    }
}
