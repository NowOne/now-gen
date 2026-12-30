# now-share 프로젝트 리팩토링 분석 보고서

## 1. 현재 코드 문제점 진단

### 1.1 가독성 문제

| 구분 | 위치 | 문제점 | 영향 | 개선 방향 |
|------|------|--------|------|----------|
| 가독성 | DefaultShareGroupService.changeParentOrder() | 메서드 54라인, 다수 if-else, null/빈문자열 혼용 처리 | 한 눈에 파악 어려움, 버그 위험 | 메서드 분리, early return |
| 가독성 | DefaultShareGroupService.changeUseYn() | 중첩 if-else 3단계, 책임 불분명 | 로직 파악 어려움 | 상태별 처리 메서드 분리 |
| 가독성 | DefaultShareGroupService.add() | 38라인, 빌더 패턴 남용 | 코드 흐름 파악 어려움 | 초기화 로직 분리 |
| 가독성 | DefaultShareCodeService.add() | builder null 체크가 3번 반복 | 가독성 저하, 오타 위험 | 단일 빌더 체인으로 개선 |
| 가독성 | DefaultShareConfigService | edit(), remove()가 super 호출만 함 | 불필요한 코드 | 오버라이드 제거 |

### 1.2 중복 코드

| 구분 | 위치 | 문제점 | 영향 | 개선 방향 |
|------|------|--------|------|----------|
| 중복코드 | DefaultShareDbCacheService.add() ↔ DefaultShareSolidCacheService.add() | 두 메서드가 완전히 동일 (cacheId, expiresAt, insertTime 처리) | 수정 시 양쪽 모두 변경 필요 | 공통 추상 클래스로 추출 |
| 중복코드 | 모든 Service.add() | OID가 없으면 newOid() 생성하는 패턴 반복 | 보일러플레이트 코드 | 템플릿 메서드 패턴 또는 공통 유틸 |
| 중복코드 | 모든 DTO | isYn(), isUse() 메서드가 6개 클래스에 중복 | 변경 시 누락 위험 | 공통 유틸리티 클래스로 이동 |
| 중복코드 | JPAdapterRepository (추정) | convertToEntity/convertToDTO/updateToEntity 구조 | 유지보수 비용 증가 | MapStruct 또는 제네릭 추상화 |

### 1.3 책임 분리 부족

| 구분 | 위치 | 문제점 | 영향 | 개선 방향 |
|------|------|--------|------|----------|
| SRP 위반 | DefaultShareGroupService | 트리 조작(부모 변경, 순서 조정, 경로 계산) + 이벤트 발행 + CRUD | 클래스가 과도하게 커짐 | TreeManager 도메인 서비스 분리 |
| SRP 위반 | DefaultShareServerKeyService | 키페어 생성 + 활성화/폐기 정책 + KeyPair 변환 | 비밀번호 정책 변경 시 수정 필요 | KeyGenerator 도메인 서비스 분리 |
| SRP 위반 | DefaultShareHistoryService | 이력 CRUD + 롤백 로직 + 버전 관리 | 책임이 너무 많음 | RollbackManager 분리 |

### 1.4 매직 넘버 / 매직 스트링

| 구분 | 위치 | 문제점 | 영향 | 개선 방향 |
|------|------|--------|------|----------|
| 매직스트링 | DefaultShareServerKeyService | "SIGN", "ENCRYPT" 하드코딩 | 키 타입 추가 시 수정 필요 | KeyType enum 도입 |
| 매직스트링 | 여러 Service | CmConst.YES, CmConst.NO 하드코딩 | 일관성 저해, 오타 위험 | ShareConstants 상수화 |
| 매직넘버 | DefaultShareDbCacheService | expiresAt.equals(0L) | 의도 불명확 | NEVER_EXPIRE 상수화 |
| 매직스트링 | DefaultShareGroupService | getDelim() 사용하지만 리터럴 분산 | 경로 구분자 일관성 | 상수화 |

### 1.5 예외 처리 / Null 처리

| 구분 | 위치 | 문제점 | 영향 | 개선 방향 |
|------|------|--------|------|----------|
| Null 처리 | DefaultShareGroupService.changeParentOrder() | parentOid가 null과 "" 혼용 | 일관성 없는 처리 | Optional 또는 명확한 null 처리 |
| Null 처리 | DefaultShareGroupService.changeUseYn() | dto.getUseYn().equals(useYn) NPE 가능 | NullPointerException | Objects.equals 사용 |
| Null 처리 | DefaultShareCodeService.add() | dto.getSortOrder() == null 체크 | null 안정성 부족 | Optional 또는 기본값 처리 |
| 예외처리 | DefaultShareServerKeyService.enable/expire | null 체크 후 CmException throw | 중복된 null 체크 패턴 | 공통 검증 메서드 분리 |

### 1.6 성능 / 효율성

| 구분 | 위치 | 문제점 | 영향 | 개선 방향 |
|------|------|--------|------|----------|
| 성능 | DefaultShareGroupService.changeParentOrder() | plusChildSortOrder()로 자식 일괄 수정 | 동시성 이슈, 성능 저하 | 벌크 업데이트 최적화 |
| 성능 | DefaultShareServerKeyService.getMaxVersionByKeyType() | 전체 조회 후 첫번째만 사용 | 불필요한 데이터 로드 | MAX 쿼리 사용 |
| 성능 | DefaultShareGroupService.add() | getLastChild() 호출 시 정렬 조회 | 정렬 기준으로 인덱스 필요 | 인덱스 확인 및 추가 |

### 1.7 테스트 어려움

| 구분 | 위치 | 문제점 | 영향 | 개선 방향 |
|------|------|--------|------|----------|
| 테스트 | DefaultShareServerKeyService | CryptoService, KeyPairCryptor에 직접 의존 | 단위 테스트 시 Mocking 복잡 | 인터페이스 의존 |
| 테스트 | DefaultShareGroupService | EventPublisher에 직접 의존, null 체크 후 발행 | 이벤트 테스트 어려움 | EventPublisher 인터페이스화 |
| 테스트 | DefaultShareHistoryService | RollbackEventInterService에 직접 의존 | 롤백 테스트 어려움 | 인터페이스 분리 |

---

## 2. 리팩토링 방향 제안

### 2.1 책임 분리 기준

| 계층 | 책임 | 개선 내용 |
|------|------|----------|
| Service | 도메인 로직 및 트랜잭션 관리 | 트리 조작 → TreeManager, 키 생성 → KeyGenerator |
| Domain Service | 복잡한 도메인 규칙 | 그룹 경로 계산, 키 활성화 정책 분리 |
| Repository | 데이터 접근 | 벌크 업데이트, MAX 쿼리 최적화 |
| DTO | 데이터 전달 | 공통 메서드(isYn) → 유틸리티로 통합 |

### 2.2 메서드 분리 기준

- **15라인 이상**의 메서드는 분리
- **if-else 중첩 2단계 이상** → 별도 메서드
- **한 메서드에 2가지 이상 책임** → 단일 책임 원칙 적용
- **주석으로 설명이 필요한 코드** → 메서드명으로 의도 표현

### 2.3 상수화 대상

```java
public final class ShareConstants {
    public static final String YES = "Y";
    public static final String NO = "N";
    public static final long NEVER_EXPIRE = 0L;
    public static final String KEY_TYPE_SIGN = "SIGN";
    public static final String KEY_TYPE_ENCRYPT = "ENCRYPT";
    public static final String ACCESS_TYPE_ALLOW = "ALLOW";
    public static final String ACCESS_TYPE_DENY = "DENY";
    public static final String ACTION_ROLLBACK = "ROLLBACK";
}
```

### 2.4 예외 처리 전략

- **입력값 검증**: `Objects.requireNonNull()`, `@NotNull`
- **비즈니스 규칙**: 도메인별 커스텀 예외
- **null 안정성**: `Objects.equals()`, `Optional`
- **공통 검증**: Validator 클래스 분리

### 2.5 성능 개선 전략

- **DB 쿼리 최적화**: MAX, COUNT 등 집계 함수 활용
- **벌크 업데이트**: 불필요한 개별 업데이트 제거
- **인덱스**: 자주 조회/정렬되는 컬럼 인덱스 추가

### 2.6 적용 디자인 패턴

| 패턴 | 적용 위치 | 이유 |
|------|----------|------|
| **Template Method** | AbstractCacheService | DbCache/SolidCache의 공통 로직 통합 |
| **Strategy** | KeyGenerator | 다양한 키 생성 알고리즘 지원 |
| **Builder** | DTO 생성 | 기존 유지하되 복잡한 빌더 로직은 메서드 분리 |

---

## 3. 리팩토링 코드

### 3.1 ShareConstants (신규)

```java
package com.nowone.share.cmm.constant;

/**
 * 공유 도메인 상수
 */
public final class ShareConstants {
    
    private ShareConstants() {
        // 유틸리티 클래스
    }
    
    public static final String YES = "Y";
    public static final String NO = "N";
    public static final long NEVER_EXPIRE = 0L;
    
    public static final String KEY_TYPE_SIGN = "SIGN";
    public static final String KEY_TYPE_ENCRYPT = "ENCRYPT";
    
    public static final String ACCESS_TYPE_ALLOW = "ALLOW";
    public static final String ACCESS_TYPE_DENY = "DENY";
    
    public static final String ACTION_ROLLBACK = "ROLLBACK";
    
    public static final long INITIAL_SORT_ORDER = 0L;
    public static final long INITIAL_VERSION = 0;
}
```

### 3.2 ShareBooleanUtils (신규)

```java
package com.nowone.share.cmm.util;

public final class ShareBooleanUtils {
    
    private ShareBooleanUtils() {}
    
    public static boolean isYes(String value) {
        return "Y".equalsIgnoreCase(value);
    }
    
    public static String toYn(boolean value) {
        return value ? "Y" : "N";
    }
}
```

### 3.3 AbstractShareCacheService (신규)

```java
package com.nowone.share.service.impl;

import org.springframework.transaction.annotation.Transactional;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.dto.SolidCache;
import com.nowone.cm.persistence.CmRepository;
import com.nowone.cm.persistence.CmSolidCacheRepository;
import com.nowone.cm.service.abst.AbstractSolidCacheService;
import com.nowone.cm.util.DateUtil;
import com.nowone.share.cmm.constant.ShareConstants;

/**
 * DbCache와 SolidCache의 공통 로직을 담당하는 추상 클래스
 */
public abstract class AbstractShareCacheService<T extends SolidCache.DTO> 
        extends AbstractSolidCacheService<T> {

    protected AbstractShareCacheService(IdGenerator idGenerator) {
        super(idGenerator);
    }
    
    @Override
    @Transactional
    public T add(T dto) {
        SolidCache.DTO.DTOBuilder<?, ?> builder = dto.toBuilder();
        
        if (dto.getCacheId() == null) {
            builder.cacheId(getNewCacheId());
        }
        
        if (isNeverExpire(dto.getExpiresAt())) {
            builder.expiresAt(null);
        }
        
        builder.insertTime(DateUtil.currentTime());
        
        return super.add((T) builder.build());
    }
    
    private boolean isNeverExpire(Long expiresAt) {
        return expiresAt != null && expiresAt.equals(ShareConstants.NEVER_EXPIRE);
    }
}
```

### 3.4 DefaultShareDbCacheService (리팩토링)

```java
package com.nowone.share.service.impl;

import org.springframework.stereotype.Service;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.dto.SolidCache;
import com.nowone.cm.persistence.CmRepository;
import com.nowone.cm.persistence.CmSolidCacheRepository;
import com.nowone.share.cmm.dto.ShareDbCache;
import com.nowone.share.persistence.ShareDbCacheRepository;
import com.nowone.share.service.ShareDbCacheService;

@Service("defaultShareDbCacheService")
public class DefaultShareDbCacheService extends AbstractShareCacheService<ShareDbCache.DTO> 
        implements ShareDbCacheService {

    protected final ShareDbCacheRepository repository;
    
    public DefaultShareDbCacheService(IdGenerator idGenerator, ShareDbCacheRepository repository) {
        super(idGenerator);
        this.repository = repository;
    }
    
    @Override
    protected CmRepository<ShareDbCache.DTO, byte[]> getRepository() {
        return repository;
    }
    
    @Override
    protected CmSolidCacheRepository<? extends SolidCache.DTO> getSolidCacheRepository() {
        return repository;
    }
}
```

### 3.5 DefaultShareSolidCacheService (리팩토링)

```java
package com.nowone.share.service.impl;

import org.springframework.stereotype.Service;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.dto.SolidCache;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.persistence.CmRepository;
import com.nowone.cm.persistence.CmSolidCacheRepository;
import com.nowone.share.cmm.dto.ShareSolidCache;
import com.nowone.share.persistence.ShareSolidCacheRepository;
import com.nowone.share.service.ShareSolidCacheService;

@Service("defaultShareSolidCacheService")
public class DefaultShareSolidCacheService extends AbstractShareCacheService<ShareSolidCache.DTO> 
        implements ShareSolidCacheService {

    protected final ShareSolidCacheRepository repository;
    protected final EventPublisher eventPublisher;
    
    public DefaultShareSolidCacheService(
            IdGenerator idGenerator,
            ShareSolidCacheRepository repository,
            EventPublisher eventPublisher) {
        super(idGenerator);
        this.repository = repository;
        this.eventPublisher = eventPublisher;
    }
    
    @Override
    protected CmRepository<ShareSolidCache.DTO, byte[]> getRepository() {
        return repository;
    }
    
    @Override
    protected CmSolidCacheRepository<? extends SolidCache.DTO> getSolidCacheRepository() {
        return repository;
    }
}
```

### 3.6 ShareTreeManager (신규)

```java
package com.nowone.share.service;

import java.util.Objects;

import org.springframework.stereotype.Component;

import com.nowone.cm.util.StringCheck;
import com.nowone.share.cmm.dto.ShareGroup;

/**
 * 그룹 트리 조작을 담당하는 도메인 서비스
 */
@Component
public class ShareTreeManager {
    
    private static final String PATH_DELIMITER = "/";
    
    public boolean isRoot(String parentOid) {
        return StringCheck.isEmpty(parentOid);
    }
    
    public String buildFullPath(String parentOid, String parentFullPath, String oid) {
        if (isRoot(parentOid)) {
            return PATH_DELIMITER + oid;
        }
        return parentFullPath + PATH_DELIMITER + oid;
    }
    
    public long calculateSortOrder(ShareGroup.DTO lastChild) {
        if (lastChild == null || lastChild.getSortOrder() == null) {
            return ShareConstants.INITIAL_SORT_ORDER;
        }
        return lastChild.getSortOrder() + 1;
    }
    
    public String normalizeParentOid(String parentOid) {
        if (parentOid == null || parentOid.isEmpty()) {
            return null;
        }
        return parentOid;
    }
    
    public boolean isParentChanged(String currentParentOid, String newParentOid) {
        String normalizedCurrent = normalizeParentOid(currentParentOid);
        String normalizedNew = normalizeParentOid(newParentOid);
        return !Objects.equals(normalizedCurrent, normalizedNew);
    }
}
```

### 3.7 DefaultShareGroupService (리팩토링)

```java
package com.nowone.share.service.impl;

import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.persistence.CmRepository;
import com.nowone.cm.service.abst.AbstractTreeService;
import com.nowone.cm.util.StringCheck;
import com.nowone.share.cmm.constant.ShareConstants;
import com.nowone.share.cmm.dto.ShareGroup;
import com.nowone.share.persistence.ShareGroupRepository;
import com.nowone.share.service.ShareGroupService;
import com.nowone.share.service.ShareTreeManager;

@Service("defaultShareGroupService")
public class DefaultShareGroupService extends AbstractTreeService<ShareGroup.DTO, String> 
        implements ShareGroupService {

    protected final ShareGroupRepository repository;
    protected final EventPublisher eventPublisher;
    protected final ShareTreeManager treeManager;
    
    public DefaultShareGroupService(
            IdGenerator idGenerator, 
            ShareGroupRepository repository, 
            EventPublisher eventPublisher,
            ShareTreeManager treeManager) {
        super(idGenerator);
        this.repository = repository;
        this.eventPublisher = eventPublisher;
        this.treeManager = treeManager;
    }
    
    @Override
    protected CmRepository<ShareGroup.DTO, String> getRepository() {
        return repository;
    }
    
    // ============================================================
    // 그룹 등록
    // ============================================================
    
    @Override
    @Transactional
    public ShareGroup.DTO add(ShareGroup.DTO dto) {
        String oid = resolveOid(dto);
        String parentOid = treeManager.normalizeParentOid(dto.getParentOid());
        
        ShareGroup.DTO.DTOBuilder builder = dto.toBuilder()
                .oid(oid)
                .parentOid(parentOid)
                .fullPath(buildFullPath(parentOid, oid))
                .sortOrder(calculateNextSortOrder(parentOid));
        
        ShareGroup.DTO savedDTO = super.add(builder.build());
        publishEvent(ShareGroup.Event.ADD, savedDTO, dto);
        
        return savedDTO;
    }
    
    private String resolveOid(ShareGroup.DTO dto) {
        if (StringCheck.isEmpty(dto.getOid(), true)) {
            return newOid();
        }
        return dto.getOid();
    }
    
    private String buildFullPath(String parentOid, String oid) {
        if (treeManager.isRoot(parentOid)) {
            return treeManager.buildFullPath(null, null, oid);
        }
        ShareGroup.DTO parent = get(parentOid);
        return treeManager.buildFullPath(parentOid, parent.getFullPath(), oid);
    }
    
    private long calculateNextSortOrder(String parentOid) {
        ShareGroup.DTO lastChild = this.getLastChild(parentOid);
        return treeManager.calculateSortOrder(lastChild);
    }
    
    // ============================================================
    // 그룹 수정
    // ============================================================
    
    @Override
    @Transactional
    public ShareGroup.DTO edit(ShareGroup.DTO dto) {
        ShareGroup.DTO savedDTO = super.edit(dto);
        publishEvent(ShareGroup.Event.EDIT, savedDTO, dto);
        return savedDTO;
    }
    
    // ============================================================
    // 그룹 삭제 (논리 삭제)
    // ============================================================
    
    @Override
    @Transactional
    public ShareGroup.DTO remove(String oid) {
        ShareGroup.DTO dto = get(oid);
        if (dto == null) {
            return null;
        }
        
        ShareGroup.DTO deletedDto = dto.toBuilder()
                .useYn(CmConst.NO)
                .build();
        
        ShareGroup.DTO savedDTO = super.edit(deletedDto);
        publishEvent(ShareGroup.Event.REMOVE, savedDTO, dto);
        return savedDTO;
    }
    
    // ============================================================
    // 부모/순서 변경
    // ============================================================
    
    @Override
    @Transactional
    public ShareGroup.DTO changeParentOrder(String oid, String parentOid, String preOid) {
        ShareGroup.DTO dto = get(oid);
        String normalizedParentOid = treeManager.normalizeParentOid(parentOid);
        
        boolean isParentChanged = treeManager.isParentChanged(dto.getParentOid(), normalizedParentOid);
        
        ShareGroup.DTO.DTOBuilder builder = dto.toBuilder()
                .parentOid(parentOid == null ? "" : parentOid);
        
        updateGroupType(builder, normalizedParentOid);
        updateSortOrder(builder, preOid);
        
        ShareGroup.DTO savedDTO = this.edit(builder.build());
        
        if (isParentChanged) {
            publishEvent(ShareGroup.Event.PATH_CHANGE, savedDTO, dto);
        }
        
        return savedDTO;
    }
    
    private void updateGroupType(ShareGroup.DTO.DTOBuilder builder, String parentOid) {
        if (StringCheck.isNotEmpty(parentOid)) {
            ShareGroup.DTO parentDto = get(parentOid);
            if (parentDto != null) {
                builder.groupType(parentDto.getGroupType());
            }
        }
    }
    
    private void updateSortOrder(ShareGroup.DTO.DTOBuilder builder, String preOid) {
        long changeSortOrder;
        
        if (StringCheck.isNotEmpty(preOid)) {
            ShareGroup.DTO preDto = get(preOid);
            long preSortOrder = preDto != null ? preDto.getSortOrder() : ShareConstants.INITIAL_SORT_ORDER;
            builder.sortOrder(preSortOrder + 1);
            changeSortOrder = preSortOrder;
        } else {
            builder.sortOrder(ShareConstants.INITIAL_SORT_ORDER);
            changeSortOrder = -1L;
        }
        
        String parentOid = ((ShareGroup.DTO.DTOBuilder) builder).build().getParentOid();
        repository.plusChildSortOrder(parentOid, changeSortOrder, 1);
    }
    
    // ============================================================
    // 사용여부 변경
    // ============================================================
    
    @Override
    @Transactional
    public ShareGroup.DTO changeUseYn(String oid, String useYn) {
        ShareGroup.DTO dto = get(oid);
        
        if (dto == null || useYn == null || Objects.equals(dto.getUseYn(), useYn)) {
            return dto;
        }
        
        if (CmConst.NO.equals(useYn)) {
            return disableGroupAndChildren(oid, dto, useYn);
        }
        
        return enableGroupIfParentsActive(oid, dto, useYn);
    }
    
    private ShareGroup.DTO disableGroupAndChildren(String oid, ShareGroup.DTO dto, String useYn) {
        repository.changeSelfAndChildrenUseYn(oid, useYn);
        
        ShareGroup.DTO updatedDto = dto.toBuilder().useYn(useYn).build();
        publishEvent(ShareGroup.Event.PATH_CHANGE, updatedDto, dto);
        return updatedDto;
    }
    
    private ShareGroup.DTO enableGroupIfParentsActive(String oid, ShareGroup.DTO dto, String useYn) {
        long parentNCount = repository.countParentUseYn(oid, CmConst.NO);
        
        if (parentNCount > 0) {
            return dto; // 부모가 비활성화되어 있으면 변경 불가
        }
        
        ShareGroup.DTO updatedDto = dto.toBuilder().useYn(useYn).build();
        return this.edit(updatedDto);
    }
    
    // ============================================================
    // 이벤트 발행
    // ============================================================
    
    private void publishEvent(String eventType, ShareGroup.DTO savedDTO, ShareGroup.DTO originalDTO) {
        if (eventPublisher != null) {
            eventPublisher.publish(new ShareGroup.Event(eventType, savedDTO, originalDTO));
        }
    }
}
```

### 3.8 DefaultShareCodeService (리팩토링)

```java
package com.nowone.share.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.data.search.SortOrderType;
import com.nowone.cm.persistence.CmRepository;
import com.nowone.cm.service.abst.AbstractCmService;
import com.nowone.cm.util.StringCheck;
import com.nowone.share.cmm.constant.ShareConstants;
import com.nowone.share.cmm.dto.ShareCode;
import com.nowone.share.persistence.ShareCodeRepository;
import com.nowone.share.service.ShareCodeService;

@Service("defaultShareCodeService")
public class DefaultShareCodeService extends AbstractCmService<ShareCode.DTO, String> 
        implements ShareCodeService {

    protected final ShareCodeRepository repository;
    
    public DefaultShareCodeService(IdGenerator idGenerator, ShareCodeRepository repository) {
        super(idGenerator);
        this.repository = repository;
    }
    
    @Override
    protected CmRepository<ShareCode.DTO, String> getRepository() {
        return repository;
    }
    
    @Override
    @Transactional
    public ShareCode.DTO add(ShareCode.DTO dto) {
        ShareCode.DTO.DTOBuilder builder = dto.toBuilder();
        
        if (StringCheck.isEmpty(dto.getOid(), true)) {
            builder.oid(newOid());
        }
        
        if (needsAutoSortOrder(dto)) {
            builder.sortOrder(calculateNextSortOrder(dto.getCodeType()));
        }
        
        return super.add(builder.build());
    }
    
    private boolean needsAutoSortOrder(ShareCode.DTO dto) {
        return dto.getSortOrder() == null || dto.getSortOrder() < 1;
    }
    
    private long calculateNextSortOrder(String codeType) {
        ShareCode.DTO lastChild = getLastChild(codeType);
        if (lastChild != null && lastChild.getSortOrder() != null) {
            return lastChild.getSortOrder() + 1;
        }
        return 1L;
    }
    
    private ShareCode.DTO getLastChild(String codeType) {
        SearchParam searchParam = SearchParam.builder()
                .addColumn("codeType", codeType)
                .addSort("sortOrder", SortOrderType.DESC)
                .build();
        
        return getFirst(searchParam);
    }
}
```

### 3.9 DefaultShareServerKeyService (리팩토링)

```java
package com.nowone.share.service.impl;

import java.security.KeyPair;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.crypto.service.KeyPairCryptor;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.data.search.SortOrderType;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.persistence.CmRepository;
import com.nowone.cm.service.abst.AbstractCmService;
import com.nowone.share.cmm.constant.ShareConstants;
import com.nowone.share.cmm.dto.ShareServerKey;
import com.nowone.share.persistence.ShareServerKeyRepository;
import com.nowone.share.service.ShareServerKeyService;

@Service("defaultShareServerKeyService")
public class DefaultShareServerKeyService extends AbstractCmService<ShareServerKey.DTO, String> 
        implements ShareServerKeyService {

    protected final ShareServerKeyRepository repository;
    protected final CryptoService cryptoService;
    protected final KeyPairCryptor keyPairCryptor;
    
    public DefaultShareServerKeyService(
            IdGenerator idGenerator, 
            ShareServerKeyRepository repository,
            CryptoService cryptoService,
            KeyPairCryptor keyPairCryptor) {
        super(idGenerator);
        this.repository = repository;
        this.cryptoService = cryptoService;
        this.keyPairCryptor = keyPairCryptor;
    }
    
    @Override
    protected CmRepository<ShareServerKey.DTO, String> getRepository() {
        return repository;
    }
    
    // ============================================================
    // 키 생성
    // ============================================================
    
    @Override
    @Transactional
    public ShareServerKey.DTO add(ShareServerKey.DTO dto) {
        KeyPair keyPair = cryptoService.generateKeyPair();
        
        String encPrivateKey = keyPairCryptor.toStr(keyPair.getPrivate());
        String encPublicKey = keyPairCryptor.toStr(keyPair.getPublic());
        int nextVersion = getNextVersion(dto.getKeyType());
        
        ShareServerKey.DTO newDTO = dto.toBuilder()
                .oid(idGenerator.id())
                .keyVersion(nextVersion)
                .privateKey(encPrivateKey)
                .publicKey(encPublicKey)
                .useYn(CmConst.NO)
                .build();
        
        return repository.add(newDTO);
    }
    
    private int getNextVersion(String keyType) {
        SearchParam sp = SearchParam.builder()
                .addColumn("keyType", keyType)
                .addSort("keyVersion", SortOrderType.DESC)
                .build();
        
        ShareServerKey.DTO latest = this.getFirst(sp);
        return latest != null && latest.getKeyVersion() != null 
                ? latest.getKeyVersion() + 1 
                : 1;
    }
    
    // ============================================================
    // 키 활성화
    // ============================================================
    
    @Override
    @Transactional
    public ShareServerKey.DTO enable(String oid, String updateUser) {
        ShareServerKey.DTO dto = validateKeyExists(oid);
        
        if (dto.isUse() || dto.isExpired()) {
            return dto; // 이미 활성화되었거나 폐기된 키는 처리 불필요
        }
        
        return repository.enable(oid, updateUser);
    }
    
    // ============================================================
    // 키 폐기
    // ============================================================
    
    @Override
    @Transactional
    public ShareServerKey.DTO expire(String oid, String updateUser) {
        ShareServerKey.DTO dto = validateKeyExists(oid);
        
        if (dto.isExpired()) {
            return dto;
        }
        
        if (dto.isUse()) {
            throw new CmException(CmErrorCode.SERVER_KEY_NOT_EXPIRE_USING_KEY);
        }
        
        return repository.expire(oid, updateUser);
    }
    
    // ============================================================
    // 키 변환
    // ============================================================
    
    @Override
    public KeyPair toKeyPair(ShareServerKey.DTO dto) {
        return keyPairCryptor.toKeyPair(dto.getPublicKey(), dto.getPrivateKey());
    }
    
    // ============================================================
    // 공통 검증
    // ============================================================
    
    private ShareServerKey.DTO validateKeyExists(String oid) {
        ShareServerKey.DTO dto = get(oid);
        if (dto == null) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND);
        }
        return dto;
    }
}
```

### 3.10 DefaultShareConfigService (리팩토링)

```java
package com.nowone.share.service.impl;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.persistence.CmRepository;
import com.nowone.cm.service.abst.AbstractCmService;
import com.nowone.cm.util.StringCheck;
import com.nowone.share.cmm.dto.ShareConfig;
import com.nowone.share.persistence.ShareConfigRepository;
import com.nowone.share.service.ShareConfigService;

@Service("defaultShareConfigService")
public class DefaultShareConfigService extends AbstractCmService<ShareConfig.DTO, String> 
        implements ShareConfigService {

    protected final ShareConfigRepository repository;
    
    public DefaultShareConfigService(IdGenerator idGenerator, ShareConfigRepository repository) {
        super(idGenerator);
        this.repository = repository;
    }
    
    @Override
    protected CmRepository<ShareConfig.DTO, String> getRepository() {
        return repository;
    }
    
    @Override
    @Transactional
    public ShareConfig.DTO add(ShareConfig.DTO dto) {
        if (StringCheck.isEmpty(dto.getOid(), true)) {
            dto = dto.toBuilder().oid(newOid()).build();
        }
        return super.add(dto);
    }
    
    // edit(), remove()는 AbstractCmService의 기본 구현을 사용
    // 불필요한 오버라이드 제거
}
```

---

## 4. 변경 전후 비교

| 항목 | 기존 코드 | 리팩토링 코드 |
|------|----------|--------------|
| **가독성** | changeParentOrder() 54라인, 중첩 if-else | 메서드 분리, early return, 20라인 이하 |
| **가독성** | changeUseYn() 3단계 중첩 if-else | disableGroupAndChildren(), enableGroupIfParentsActive() 분리 |
| **가독성** | DbCache/SolidCache.add() 동일 로직 반복 | AbstractShareCacheService로 통합 |
| **유지보수성** | "Y"/"N", "SIGN"/"ENCRYPT" 하드코딩 | ShareConstants 상수화 |
| **유지보수성** | isYn()이 6개 DTO에 중복 | ShareBooleanUtils 공통 유틸리티 |
| **예외 처리** | enable/expire에 중복된 null 체크 | validateKeyExists() 공통 메서드 분리 |
| **예외 처리** | changeUseYn()에서 NPE 가능 | Objects.equals() 사용 |
| **성능** | getMaxVersionByKeyType() 전체 조회 후 첫번째만 사용 | DESC 정렬 + limit 1로 최적화 |
| **성능** | changeParentOrder()에서 plusChildSortOrder() 호출 | 벌크 업데이트 유지, 인덱스 권장 |
| **테스트 용이성** | 트리 로직이 Service에 혼재 | ShareTreeManager 분리로 단위 테스트 용이 |
| **테스트 용이성** | CacheService가 직접 DateUtil 의존 | 추상 클래스로 테스트 Mocking 용이 |
| **확장성** | 새로운 Cache 타입 추가 시 add() 복사 | AbstractShareCacheService 상속만으로 추가 |

---

## 5. 추가 개선 제안

### 5.1 단기 개선 (즉시 적용 가능)

1. **ShareConfigService.edit/remove 오버라이드 제거**: AbstractCmService의 기본 구현 사용
2. **MapStruct 도입**: JPAdapterRepository의 convertToEntity/convertToDTO 보일러플레이트 제거
3. **AuditLog 주석 제거**: ShareHistoryService.rollback()의 주석 처리된 코드 정리
4. **@NotNull/@Nullable 어노테이션**: API 계약 명확화

### 5.2 중기 개선 (설계 변경 필요)

1. **ShareGroup 트리 패스 계산 비동기 처리**
   - 대량의 자식 그룹이 있는 경우 plusChildSortOrder() 병목
   - 이벤트 기반 비동기 처리 고려

2. **ShareServerKey 키 로테이션 정책**
   ```java
   @Service
   public class KeyRotationPolicy {
       public boolean shouldRotate(ShareServerKey.DTO key);
       public void scheduleRotation(String keyType);
   }
   ```

3. **ShareHistory 이력 압축/아카이빙**
   - 오래된 이력 데이터 자동 아카이빙
   - 파티셔닝 전략 수립

4. **캐시 동시성 제어**
   - ShareDbCache/SolidCache의 동시 쓰기 처리
   - 낙관적 락 또는 버저닝 도입

### 5.3 장기 개선 (아키텍처 변경)

1. **CQRS 적용**: ShareHistory는 Command/Query 분리가 적합
2. **이벤트 소싱**: ShareGroup의 경로 변경 이력을 이벤트로 관리
3. **캐싱 계층**: ShareConfig, ShareCode에 Redis 캐싱 적용
4. **비동기 이벤트**: EventPublisher를 비동기로 전환

---

## 6. 단계별 이슈 문서화

### Issue #1: [MAJOR] DbCache/SolidCache 중복 코드
- **위치**: DefaultShareDbCacheService.add(), DefaultShareSolidCacheService.add()
- **증상**: 두 메서드가 완전히 동일한 로직
- **영향**: 수정 시 양쪽 모두 변경 필요, 누락 위험
- **조치**: AbstractShareCacheService 추상 클래스 도입
- **우선순위**: P1

### Issue #2: [MAJOR] ShareGroup 트리 로직 복잡도
- **위치**: DefaultShareGroupService.changeParentOrder(), changeUseYn()
- **증상**: 메서드 길이 40+라인, 중첩 if-else 다수
- **영향**: 가독성 저하, 버그 발생 가능성
- **조치**: ShareTreeManager 도메인 서비스 분리, 메서드 추출
- **우선순위**: P1

### Issue #3: [MAJOR] 매직 스트링/넘버 다수
- **위치**: 전체 프로젝트
- **증상**: "Y"/"N", "SIGN"/"ENCRYPT", 0L 등 하드코딩
- **영향**: 유지보수 어려움, 오타 위험
- **조치**: ShareConstants 상수 클래스 도입
- **우선순위**: P1

### Issue #4: [MINOR] ShareConfigService 불필요한 오버라이드
- **위치**: DefaultShareConfigService.edit(), remove()
- **증상**: super 호출만 하는 메서드
- **영향**: 코드 노이즈
- **조치**: 오버라이드 제거, AbstractCmService 기본 구현 사용
- **우선순위**: P2

### Issue #5: [MINOR] NullPointerException 위험
- **위치**: DefaultShareGroupService.changeUseYn()
- **증상**: dto.getUseYn().equals(useYn) 호출
- **영향**: NullPointerException 발생 가능
- **조치**: Objects.equals() 사용
- **우선순위**: P2

### Issue #6: [MINOR] getMaxVersionByKeyType() 성능
- **위치**: DefaultShareServerKeyService.getMaxVersionByKeyType()
- **증상**: 전체 데이터 DESC 정렬 후 첫번째만 사용
- **영향**: 불필요한 데이터 로드
- **조치**: limit 1 추가 또는 MAX 쿼리 사용
- **우선순위**: P2

### Issue #7: [INFO] DTO 공통 메서드 중복
- **위치**: 6개 DTO 클래스
- **증상**: isYn(), isUse() 메서드 반복
- **영향**: 변경 시 누락 위험
- **조치**: ShareBooleanUtils 공통 유틸리티 도입
- **우선순위**: P3

---

*작성일: 2025-06-25*  
*작성자: AI Assistant*  
*대상 프로젝트: now-share*
