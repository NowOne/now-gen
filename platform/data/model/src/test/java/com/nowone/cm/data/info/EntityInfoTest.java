package com.nowone.cm.data.info;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** 생성 시점의 필드 순서와 조회 인덱스, 복합키 판정이 동일한 목록을 기준으로 유지되는지 검증한다. */
class EntityInfoTest {

    /** 필드명과 다른 필드의 컬럼명이 겹치면 정확한 필드명을 우선하고 대소문자가 다르면 컬럼명으로 찾는다. */
    @Test
    void prefersExactFieldNameOverMatchingColumnName() {
        FieldInfo code = new FieldInfo("code", "ITEM_CODE", "String");
        FieldInfo legacyCode = new FieldInfo("legacyCode", "CODE", "Long");
        EntityInfo entityInfo = new EntityInfo("Sample", "SAMPLE", List.of(code, legacyCode));

        assertSame(code, entityInfo.getFieldInfo("code"));
        assertSame(legacyCode, entityInfo.getFieldInfo("Code"));
    }

    @Test
    void addingSecondKeyToInputPreservesSnapshotAndIndexes() {
        // 하나의 키와 일반 필드를 가진 가변 목록으로 메타데이터를 먼저 생성한다.
        FieldInfo primaryKey = new FieldInfo("primaryKey", "PRIMARY_KEY", "Long", true);
        FieldInfo displayName = new FieldInfo("displayName", "DISPLAY_NAME", "String");
        List<FieldInfo> fields = new ArrayList<>(List.of(primaryKey, displayName));
        EntityInfo entityInfo = new EntityInfo("Sample", "SAMPLE", fields);

        // 생성 후 두 번째 키를 추가해도 목록과 인덱스, 단일 키 판정은 생성 시점 그대로여야 한다.
        fields.add(new FieldInfo("secondaryKey", "SECONDARY_KEY", "Long", true));

        assertEquals(List.of(primaryKey, displayName), entityInfo.getFieldList());
        assertSame(primaryKey, entityInfo.getFieldInfo("primaryKey"));
        assertSame(primaryKey, entityInfo.getFieldInfo("PRIMARY_KEY"));
        assertSame(displayName, entityInfo.getFieldInfo("displayName"));
        assertSame(displayName, entityInfo.getFieldInfo("display_name"));
        assertNull(entityInfo.getFieldInfo("secondaryKey"));
        assertNull(entityInfo.getFieldInfo("SECONDARY_KEY"));
        assertFalse(entityInfo.isCompositeKey());
    }

    @Test
    void removingInputFieldPreservesOrderAndIndexes() {
        // 키와 일반 필드 순서로 생성한 뒤 호출자가 원본 목록에서 첫 원소를 제거한다.
        FieldInfo primaryKey = new FieldInfo("primaryKey", "PRIMARY_KEY", "Long", true);
        FieldInfo displayName = new FieldInfo("displayName", "DISPLAY_NAME", "String");
        List<FieldInfo> fields = new ArrayList<>(List.of(primaryKey, displayName));
        EntityInfo entityInfo = new EntityInfo("Sample", "SAMPLE", fields);

        fields.remove(primaryKey);

        // 제거된 필드도 스냅샷과 두 조회 인덱스에 남아 있고 키 판정도 바뀌지 않는다.
        assertEquals(List.of(primaryKey, displayName), entityInfo.getFieldList());
        assertSame(primaryKey, entityInfo.getFieldInfo("primaryKey"));
        assertSame(primaryKey, entityInfo.getFieldInfo("primary_key"));
        assertSame(displayName, entityInfo.getFieldInfo("displayName"));
        assertSame(displayName, entityInfo.getFieldInfo("DISPLAY_NAME"));
        assertFalse(entityInfo.isCompositeKey());
    }

    @Test
    void initialTwoKeysRemainCompositeAfterInputIsCleared() {
        // 네 인자 생성자에서도 생성 시점의 두 키를 기준으로 복합키를 판정한다.
        FieldInfo primaryKey = new FieldInfo("primaryKey", "PRIMARY_KEY", "Long", true);
        FieldInfo secondaryKey = new FieldInfo("secondaryKey", "SECONDARY_KEY", "Long", true);
        List<FieldInfo> fields = new ArrayList<>(List.of(primaryKey, secondaryKey));
        EntityInfo entityInfo = new EntityInfo("Sample", "SAMPLE", fields, EntityInfo.TREE_TYPE);

        fields.clear();

        assertEquals(List.of(primaryKey, secondaryKey), entityInfo.getFieldList());
        assertSame(primaryKey, entityInfo.getFieldInfo("primaryKey"));
        assertSame(primaryKey, entityInfo.getFieldInfo("PRIMARY_KEY"));
        assertSame(secondaryKey, entityInfo.getFieldInfo("secondaryKey"));
        assertSame(secondaryKey, entityInfo.getFieldInfo("secondary_key"));
        assertTrue(entityInfo.isCompositeKey());
        assertTrue(entityInfo.isTree());
        assertEquals("Sample", entityInfo.getEntityName());
        assertEquals("SAMPLE", entityInfo.getTableName());
    }

    @Test
    void returnedListRejectsStructuralChanges() {
        // 반환 목록의 추가·삭제·교체·정렬을 각각 거부하고 원래 필드 객체 참조를 유지한다.
        FieldInfo primaryKey = new FieldInfo("primaryKey", "PRIMARY_KEY", "Long", true);
        FieldInfo displayName = new FieldInfo("displayName", "DISPLAY_NAME", "String");
        EntityInfo entityInfo = new EntityInfo("Sample", "SAMPLE", List.of(primaryKey, displayName));
        List<FieldInfo> snapshot = entityInfo.getFieldList();

        assertThrows(UnsupportedOperationException.class, () -> snapshot.add(displayName));
        assertThrows(UnsupportedOperationException.class, () -> snapshot.remove(primaryKey));
        assertThrows(UnsupportedOperationException.class, () -> snapshot.set(0, displayName));
        assertThrows(
                UnsupportedOperationException.class,
                () -> snapshot.sort((first, second) -> first.getFieldName().compareTo(second.getFieldName())));
        assertEquals(List.of(primaryKey, displayName), snapshot);
        assertSame(primaryKey, snapshot.getFirst());
        assertFalse(entityInfo.isCompositeKey());
    }

    @Test
    void emptyInputRemainsEmptyAfterAKeyIsAdded() {
        // 빈 입력도 스냅샷으로 보관하므로 나중에 추가한 키가 목록이나 인덱스에 나타나지 않는다.
        List<FieldInfo> fields = new ArrayList<>();
        EntityInfo entityInfo = new EntityInfo("Sample", "SAMPLE", fields, null);

        fields.add(new FieldInfo("primaryKey", "PRIMARY_KEY", "Long", true));

        assertEquals(List.of(), entityInfo.getFieldList());
        assertNull(entityInfo.getFieldInfo("primaryKey"));
        assertNull(entityInfo.getFieldInfo("PRIMARY_KEY"));
        assertFalse(entityInfo.isCompositeKey());
        assertTrue(entityInfo.isNormal());
        assertThrows(
                UnsupportedOperationException.class,
                () -> entityInfo.getFieldList().add(fields.getFirst()));
    }

    @Test
    void nullInputPreservesNullListAndEmptyIndexes() {
        // 기존 null 계약을 유지하며 필드명·컬럼명·null 조회와 필드 타입 조회가 모두 비어 있다.
        EntityInfo entityInfo = new EntityInfo("Sample", "SAMPLE", null);

        assertNull(entityInfo.getFieldList());
        assertNull(entityInfo.getFieldInfo("primaryKey"));
        assertNull(entityInfo.getFieldInfo("PRIMARY_KEY"));
        assertNull(entityInfo.getFieldInfo(null));
        assertNull(entityInfo.getFieldType("primaryKey"));
        assertFalse(entityInfo.isCompositeKey());
        assertTrue(entityInfo.isNormal());
    }

    @Test
    void nullElementIsRejected() {
        // 기존 순회에서도 실패하던 null 원소는 스냅샷 생성 단계에서도 허용하지 않는다.
        List<FieldInfo> fields = new ArrayList<>();
        fields.add(null);

        assertThrows(NullPointerException.class, () -> new EntityInfo("Sample", "SAMPLE", fields));
    }
}
