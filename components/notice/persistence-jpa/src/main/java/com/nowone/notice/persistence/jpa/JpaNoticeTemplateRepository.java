package com.nowone.notice.persistence.jpa;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.service.NoticeTemplates.*;
import com.nowone.notice.persistence.NoticeTemplateRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import java.util.Optional;

public class JpaNoticeTemplateRepository implements NoticeTemplateRepository {
    private final EntityManager entityManager;
    private final IdGenerator idGenerator;

    public JpaNoticeTemplateRepository(EntityManager entityManager, IdGenerator idGenerator) {
        this.entityManager = entityManager;
        this.idGenerator = idGenerator;
    }

    private TypedQuery<NoticeTemplateEntity> versions(String company, Key key, String suffix) {
        return entityManager
                .createQuery("""
            select t from NoticeTemplateEntity t where t.company=:company and t.eventType=:event
            and t.language=:language and t.channel=:channel
            """ + suffix, NoticeTemplateEntity.class)
                .setParameter("company", company)
                .setParameter("event", key.event())
                .setParameter("language", key.language())
                .setParameter("channel", key.channel());
    }

    @Override
    public int latest(String company, Key key) {
        NoticeTemplateEntity row = versions(company, key, "order by t.revision desc")
                .setMaxResults(1)
                .getSingleResultOrNull();
        return row == null ? 0 : row.revision;
    }

    @Override
    public Optional<Text> find(String company, Key key, int version) {
        return Optional.ofNullable(versions(company, key, "and t.revision=:version")
                        .setParameter("version", version)
                        .getSingleResultOrNull())
                .map(row -> new Text(row.title, row.body));
    }

    @Override
    public void insert(String company, Key key, int version, Text text) {
        NoticeTemplateEntity row = new NoticeTemplateEntity();
        row.oid = idGenerator.id();
        row.company = company;
        row.eventType = key.event();
        row.language = key.language();
        row.channel = key.channel();
        row.revision = version;
        row.title = text.title();
        row.body = text.body();
        entityManager.persist(row);
    }
}
