package com.nowone.cms.persistence.jpa;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.DateUtil;
import com.nowone.cms.persistence.CmsCommentRepository;
import com.nowone.cms.persistence.jpa.entity.CmsCommentEntity;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Repository;

@Repository
public class CmsCommentJPAdapterRepository implements CmsCommentRepository {
    private final EntityManager entityManager;
    private final IdGenerator idGenerator;

    public CmsCommentJPAdapterRepository(EntityManager entityManager, IdGenerator idGenerator) {
        this.entityManager = entityManager;
        this.idGenerator = idGenerator;
    }

    @Override
    public List<Row> list(String oid) {
        return entityManager.createQuery("""
                        select c from CmsCommentEntity c
                        where c.cntOid = :oid order by c.insertTime, c.oid
                        """, CmsCommentEntity.class).setParameter("oid", oid).getResultList().stream()
                .map(this::row)
                .toList();
    }

    private CmsCommentEntity lookup(String oid, String id) {
        return entityManager
                .createQuery(
                        "select c from CmsCommentEntity c where c.cntOid = :oid and c.oid = :id",
                        CmsCommentEntity.class)
                .setParameter("oid", oid)
                .setParameter("id", id)
                .getSingleResultOrNull();
    }

    private Row row(CmsCommentEntity entity) {
        return new Row(
                entity.getOid(),
                entity.getCntOid(),
                entity.getParentOid(),
                entity.getInsertUser(),
                entity.getBody(),
                Instant.ofEpochMilli(entity.getInsertTime()),
                !CmConst.ItemStatus.ENABLED.equals(entity.getItemStatus()));
    }

    @Override
    public Row find(String oid, String id) {
        CmsCommentEntity entity = lookup(oid, id);
        return entity == null ? null : row(entity);
    }

    @Override
    public String create(String oid, String parentId, String owner, String body) {
        CmsCommentEntity entity = new CmsCommentEntity();
        entity.setOid(idGenerator.id());
        entity.setCntOid(oid);
        entity.setParentOid(parentId);
        entity.setBody(body);
        entity.setInsertUser(owner);
        entity.setUpdateUser(owner);
        entityManager.persist(entity);
        return entity.getOid();
    }

    private CmsCommentEntity active(String oid, String id) {
        CmsCommentEntity entity = lookup(oid, id);
        if (entity == null || !CmConst.ItemStatus.ENABLED.equals(entity.getItemStatus())) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND);
        }
        return entity;
    }

    @Override
    public void edit(String oid, String id, String body) {
        active(oid, id).setBody(body);
    }

    @Override
    public void remove(String oid, String id) {
        CmsCommentEntity entity = active(oid, id);
        entity.setItemStatus(CmConst.ItemStatus.DELETED);
        entity.setDeleteUser(entity.getInsertUser());
        entity.setDeleteTime(DateUtil.currentTime());
    }
}
