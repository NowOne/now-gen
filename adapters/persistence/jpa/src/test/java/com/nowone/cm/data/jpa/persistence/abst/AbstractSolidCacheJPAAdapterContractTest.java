package com.nowone.cm.data.jpa.persistence.abst;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.entity.AbstractSolidCacheEntity;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.dto.SolidCache;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import jakarta.persistence.EntityManager;
import java.nio.ByteBuffer;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.modelmapper.ModelMapper;

/** 실제 두 어댑터의 삭제 경로에서 식별자 선택과 삭제 결과 전달을 검증한다. */
class AbstractSolidCacheJPAAdapterContractTest {

    private static final UUID OID = UUID.fromString("0194a3b2-c1d0-7123-8567-89abcdef0123");
    private static final UUID CACHE_ID = UUID.fromString("0194a3b2-c1d0-7456-89ab-cdef01234567");

    private final RecordingAdapter recordingAdapter = new RecordingAdapter();

    /** 두 식별자가 서로 다른 행을 가리켜도 명시적으로 전달한 바이너리 키만 삭제에 사용한다. */
    @Test
    void prefersCacheIdOverDifferentOid() {
        byte[] cacheId = uuidBytes(CACHE_ID);
        SolidCache.DTO request =
                SolidCache.DTO.builder().cacheId(cacheId).oid(OID.toString()).build();

        assertRemoval(request, uuidBytes(CACHE_ID));
    }

    /** 기존 호출자는 문자열 OID를 함께 제공하지 않아도 바이너리 키만으로 삭제할 수 있다. */
    @Test
    void acceptsCacheIdWithoutOid() {
        byte[] cacheId = uuidBytes(CACHE_ID);
        SolidCache.DTO request = SolidCache.DTO.builder().cacheId(cacheId).build();

        assertRemoval(request, uuidBytes(CACHE_ID));
    }

    /** 바이너리 키를 생략하면 OID를 16바이트 UUID 키로 변환해 부모 삭제 경로로 전달한다. */
    @Test
    void convertsOidWhenCacheIdIsAbsent() {
        SolidCache.DTO request = SolidCache.DTO.builder().oid(OID.toString()).build();

        assertRemoval(request, uuidBytes(OID));
    }

    /** 두 식별자 모두 누락되면 OID 필드를 가리키는 검증 오류를 내고 삭제는 호출하지 않는다. */
    @Test
    void rejectsMissingIdsBeforeDeletion() {
        SolidCache.DTO request = SolidCache.DTO.builder().build();

        CmException exception = assertThrows(CmException.class, () -> recordingAdapter.remove(request));

        assertThat(exception.getErrorId()).isEqualTo(CmErrorCode.NULL_ERROR.getErrorId());
        assertThat(exception.getMsgArgs()).containsExactly("oid");
        assertThat(recordingAdapter.deleteCalls).isZero();
    }

    /** OID 파싱 오류는 도메인 오류로 감싸지 않고 전파하며 삭제도 호출하지 않는다. */
    @Test
    void propagatesMalformedOidBeforeDeletion() {
        SolidCache.DTO request = SolidCache.DTO.builder().oid("not-a-uuid").build();

        assertThatThrownBy(() -> recordingAdapter.remove(request))
                .isExactlyInstanceOf(IllegalArgumentException.class)
                .hasNoCause();
        assertThat(recordingAdapter.deleteCalls).isZero();
    }

    /** 부모가 선택 키로 한 번 삭제하고, 삭제 엔티티를 변환한 DTO 인스턴스를 그대로 반환해야 한다. */
    private void assertRemoval(SolidCache.DTO request, byte[] expectedId) {
        SolidCache.DTO removed = recordingAdapter.remove(request);

        assertThat(recordingAdapter.deleteCalls).isEqualTo(1);
        assertThat(recordingAdapter.deletedId).containsExactly(expectedId);
        assertThat(recordingAdapter.convertedEntity).isSameAs(recordingAdapter.deletedEntity);
        assertThat(removed).isSameAs(recordingAdapter.convertedDto);
    }

    /** 운영 UUID 변환기에 의존하지 않고 상위·하위 64비트 순서로 기대 키를 구성한다. */
    private static byte[] uuidBytes(UUID uuid) {
        return ByteBuffer.allocate(2 * Long.BYTES)
                .putLong(uuid.getMostSignificantBits())
                .putLong(uuid.getLeastSignificantBits())
                .array();
    }

    /** 실제 영속성 컨텍스트에 등록하지 않는 삭제 결과용 엔티티다. */
    private static final class TestEntity extends AbstractSolidCacheEntity {
        private static final long serialVersionUID = 1L;
    }

    /** 두 remove 메서드는 상속하고 DB 삭제와 DTO 변환 경계만 기록용으로 대체한다. */
    private static final class RecordingAdapter extends AbstractSolidCacheJPAAdapter<SolidCache.DTO, TestEntity> {

        private final TestEntity deletedEntity = new TestEntity();
        private final SolidCache.DTO convertedDto = SolidCache.DTO.builder().build();
        private int deleteCalls;
        private byte[] deletedId;
        private TestEntity convertedEntity;

        private RecordingAdapter() {
            super(
                    SolidCache.DTO.class,
                    TestEntity.class,
                    mock(EntityManager.class),
                    mock(ModelMapper.class),
                    mock(IdGenerator.class),
                    "select cache_id from [solid_cache_name]");
        }

        /** DTO 식별자 삭제에는 논리 키로 캐시 값을 조회할 필요가 없으므로 호출 시 실패한다. */
        @Override
        public byte[] getValueByKey(String key) {
            throw new UnsupportedOperationException("삭제 계약에서는 논리 키로 캐시 값을 조회하지 않는다.");
        }

        /** 삭제 ID는 DTO의 cacheId 또는 OID에서만 결정하므로 논리 키 조회를 허용하지 않는다. */
        @Override
        public byte[] getIdByKey(String key) {
            throw new UnsupportedOperationException("삭제 계약에서는 논리 키로 캐시 ID를 조회하지 않는다.");
        }

        /** 논리 키 삭제는 DTO 식별자 삭제와 별도 경로이므로 이 대역에서 지원하지 않는다. */
        @Override
        public void removeByKey(String key) {
            throw new UnsupportedOperationException("삭제 계약에서는 논리 키로 삭제하지 않는다.");
        }

        /** 단일 DTO 식별자 삭제가 그룹 단위 삭제로 위임되는 경우 즉시 실패한다. */
        @Override
        public void removeByGroup(String group) {
            throw new UnsupportedOperationException("삭제 계약에서는 그룹 단위로 삭제하지 않는다.");
        }

        /** 저장 순서에 따른 일괄 퇴출은 단일 식별자 삭제의 검증 대상이 아니다. */
        @Override
        public int removeOldest(int limit) {
            throw new UnsupportedOperationException("삭제 계약에서는 오래된 캐시를 일괄 삭제하지 않는다.");
        }

        /** 만료 시각을 기준으로 대상을 고르는 정리 경로에는 진입하지 않아야 한다. */
        @Override
        public int removeExpiresAt(int limit) {
            throw new UnsupportedOperationException("삭제 계약에서는 만료 캐시를 일괄 삭제하지 않는다.");
        }

        /** 생성자의 템플릿 치환에서만 사용하는 고정 테이블 이름이다. */
        @Override
        protected String getTableName() {
            return "test_solid_cache";
        }

        /** 저장 경로는 이 삭제 픽스처에서 사용하지 않는다. */
        @Override
        protected TestEntity toEntity(
                byte[] cacheId, Long keyHash, byte[] keyBytes, byte[] valueBytes, Long ttlMillis, String group) {
            throw new UnsupportedOperationException("삭제 계약에서는 저장 엔티티를 생성하지 않는다.");
        }

        /** 테스트가 DB 경계를 우회해 실제 저장소를 사용하면 즉시 실패한다. */
        @Override
        protected SearchableJpaRepository<TestEntity, byte[]> getJPARepository() {
            throw new UnsupportedOperationException("삭제 계약에서는 JPA 저장소에 접근하지 않는다.");
        }

        /** 부모 remove가 전달한 키를 기록하고 삭제된 엔티티 역할을 하는 객체를 반환한다. */
        @Override
        protected TestEntity delete(byte[] id) {
            deleteCalls++;
            deletedId = id.clone();
            return deletedEntity;
        }

        /** 부모 remove가 삭제 결과를 변환에 넘겼는지 기록하고 별도의 DTO 인스턴스를 반환한다. */
        @Override
        protected SolidCache.DTO convertToDTO(TestEntity entity) {
            convertedEntity = entity;
            return convertedDto;
        }
    }
}
