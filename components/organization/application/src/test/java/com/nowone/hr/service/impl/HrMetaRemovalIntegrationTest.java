package com.nowone.hr.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.exception.CmException;
import com.nowone.hr.cmm.dto.HrGroupMeta;
import com.nowone.hr.cmm.dto.HrUserMeta;
import com.nowone.hr.persistence.jpa.HrGroupMetaJPAdapterRepository;
import com.nowone.hr.persistence.jpa.HrUserMetaJPAdapterRepository;
import com.nowone.hr.persistence.jpa.entity.HrGroupMetaEntity;
import com.nowone.hr.persistence.jpa.entity.HrUserMetaEntity;
import com.nowone.hr.persistence.jpa.repository.HrGroupMetaJPARepository;
import com.nowone.hr.persistence.jpa.repository.HrUserMetaJPARepository;
import com.nowone.hr.service.validator.HrGroupMetaValidator;
import com.nowone.hr.service.validator.HrUserMetaValidator;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;
import org.springframework.data.jpa.repository.support.JpaRepositoryFactory;

class HrMetaRemovalIntegrationTest extends HrGroupUserIntegrationSupport {
    /** 실제 메타 저장소에서 권한을 철회한 뒤 기존 필드와 소유자가 유지되는지 확인한다. */
    @Test
    void fieldPolicy() {
        IdGenerator ids = () -> "custom";
        HrUserMetaJPAdapterRepository rows = new HrUserMetaJPAdapterRepository(
                new JpaRepositoryFactory(em).getRepository(HrUserMetaJPARepository.class), em, new ModelMapper(), ids);
        DefaultHrUserMetaService metas =
                new DefaultHrUserMetaService(ids, rows, publisher, new HrUserMetaValidator(groups));
        org.springframework.mock.env.MockEnvironment env = new org.springframework.mock.env.MockEnvironment()
                .withProperty("ssx.fields.c.schema", "s")
                .withProperty("ssx.fields.c.administrator", "a")
                .withProperty("ssx.fields.c.user.X_OFFICE.type", "TEXT");
        metas.fields(new HrFields(
                env,
                java.util.Optional.of(() -> com.nowone.cm.dto.CmUserInfo.builder()
                        .oid("a")
                        .compOid("c")
                        .build())));
        ScopedValue.where(
                        com.nowone.cm.context.CmScopedHelper.CTX,
                        new com.nowone.cm.context.CmRequestContext("r", "sid", "c", "s"))
                .run(() -> {
                    HrUserMeta.DTO row = HrUserMeta.DTO
                            .builder()
                            .userOid("u1")
                            .metaName("근무지")
                            .metaType("X_OFFICE")
                            .metaValue("서울")
                            .itemStatus("ENABLED")
                            .insertUser("a")
                            .build();
                    tx(() -> metas.add(row));
                    env.setProperty("ssx.fields.c.administrator", "b");
                    assertThrows(
                            CmException.class,
                            () -> tx(() -> metas.edit(row.toBuilder()
                                    .oid("custom")
                                    .metaValue("부산")
                                    .build())));
                    assertEquals("서울", tx(() -> rows.get("custom")).getMetaValue());
                    assertEquals("u1", tx(() -> rows.get("custom")).getUserOid());
                });
    }

    /** 사용자 메타의 두 직접 삭제 요청을 거부하고 서비스로 삭제할 때만 값과 소유자를 보존하며 비활성화한다. */
    @Test
    void preservesUserMetadata() {
        IdGenerator ids = () -> "test-id";
        HrUserMetaJPAdapterRepository rows = new HrUserMetaJPAdapterRepository(
                new JpaRepositoryFactory(em).getRepository(HrUserMetaJPARepository.class), em, new ModelMapper(), ids);
        tx(() -> {
            HrUserMetaEntity row = new HrUserMetaEntity();
            row.setOid("meta");
            row.setUserOid("u1");
            row.setMetaType("NOTE");
            row.setMetaName("note");
            row.setMetaValue("keep");
            row.setItemStatus("ENABLED");
            em.persist(row);
            return null;
        });
        HrUserMeta.DTO request = HrUserMeta.DTO
                .builder()
                .oid("meta")
                .metaValue("ignored")
                .updateUser("actor")
                .build();

        CmException byDto = assertThrows(CmException.class, () -> tx(() -> rows.remove(request)));
        CmException byOid = assertThrows(CmException.class, () -> tx(() -> rows.remove("meta")));
        assertEquals("hrUserMetaDeletionForbidden", byDto.getMsgNameId());
        assertEquals(byDto.getMsgNameId(), byOid.getMsgNameId());
        assertEquals("ENABLED", tx(() -> rows.get("meta")).getItemStatus());

        DefaultHrUserMetaService metas =
                new DefaultHrUserMetaService(ids, rows, publisher, new HrUserMetaValidator(groups));
        HrUserMeta.DTO result = tx(() -> metas.remove(request));
        HrUserMeta.DTO stored = tx(() -> rows.get("meta"));
        assertEquals("DISABLED", result.getItemStatus());
        assertEquals("DISABLED", stored.getItemStatus());
        assertEquals("actor", stored.getUpdateUser());
        assertEquals("u1", stored.getUserOid());
        assertEquals("NOTE", stored.getMetaType());
        assertEquals("keep", stored.getMetaValue());
    }

    /** 그룹 메타의 두 직접 삭제 요청을 거부하고 서비스로 삭제할 때만 값과 소유자를 보존하며 비활성화한다. */
    @Test
    void preservesGroupMetadata() {
        IdGenerator ids = () -> "test-id";
        HrGroupMetaJPAdapterRepository rows = new HrGroupMetaJPAdapterRepository(
                new JpaRepositoryFactory(em).getRepository(HrGroupMetaJPARepository.class), em, new ModelMapper(), ids);
        tx(() -> {
            HrGroupMetaEntity row = new HrGroupMetaEntity();
            row.setOid("meta");
            row.setGroupOid("A");
            row.setMetaType("NOTE");
            row.setMetaName("note");
            row.setMetaValue("keep");
            row.setItemStatus("ENABLED");
            em.persist(row);
            return null;
        });
        HrGroupMeta.DTO request = HrGroupMeta.DTO
                .builder()
                .oid("meta")
                .metaValue("ignored")
                .updateUser("actor")
                .build();

        CmException byDto = assertThrows(CmException.class, () -> tx(() -> rows.remove(request)));
        CmException byOid = assertThrows(CmException.class, () -> tx(() -> rows.remove("meta")));
        assertEquals("hrGroupMetaDeletionForbidden", byDto.getMsgNameId());
        assertEquals(byDto.getMsgNameId(), byOid.getMsgNameId());
        assertEquals("ENABLED", tx(() -> rows.get("meta")).getItemStatus());

        DefaultHrGroupMetaService metas =
                new DefaultHrGroupMetaService(ids, rows, publisher, new HrGroupMetaValidator(groups));
        HrGroupMeta.DTO result = tx(() -> metas.remove(request));
        HrGroupMeta.DTO stored = tx(() -> rows.get("meta"));
        assertEquals("DISABLED", result.getItemStatus());
        assertEquals("DISABLED", stored.getItemStatus());
        assertEquals("actor", stored.getUpdateUser());
        assertEquals("A", stored.getGroupOid());
        assertEquals("NOTE", stored.getMetaType());
        assertEquals("keep", stored.getMetaValue());
    }
}
