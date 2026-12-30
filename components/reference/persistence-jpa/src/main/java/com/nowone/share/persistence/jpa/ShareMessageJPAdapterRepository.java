package com.nowone.share.persistence.jpa;

import com.nowone.share.persistence.ShareMessageRepository;
import com.nowone.share.persistence.jpa.entity.ShareMessageEntity;
import jakarta.persistence.EntityManager;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Repository;

@Repository
public class ShareMessageJPAdapterRepository implements ShareMessageRepository {
    private final EntityManager entityManager;

    public ShareMessageJPAdapterRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public Map<String, String> overrides(String company, String language) {
        return entityManager
                .createQuery(
                        "select m from ShareMessageEntity m where m.company = :company and m.language = :language",
                        ShareMessageEntity.class)
                .setParameter("company", company)
                .setParameter("language", language)
                .getResultList()
                .stream()
                .collect(Collectors.toMap(ShareMessageEntity::getMessageKey, ShareMessageEntity::getMessageText));
    }

    @Override
    public void replace(String company, String language, String key, String value) {
        var id = new ShareMessageEntity.Key(company, language, key);
        var entity = entityManager.find(ShareMessageEntity.class, id);
        if (value == null) {
            if (entity != null) {
                entityManager.remove(entity);
            }
        } else if (entity == null) {
            entityManager.persist(new ShareMessageEntity(id, value));
        } else {
            entity.changeText(value);
        }
    }
}
