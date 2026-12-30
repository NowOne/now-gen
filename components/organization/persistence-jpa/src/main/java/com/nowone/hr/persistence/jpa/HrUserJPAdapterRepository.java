/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-11-04 13:21:44
 */

package com.nowone.hr.persistence.jpa;

import com.nowone.cm.constant.EncodeType;
import com.nowone.cm.constant.FieldGrade;
import com.nowone.cm.constant.UserStatusType;
import com.nowone.cm.crypto.constant.CryptoEnum;
import com.nowone.cm.crypto.param.CryptoResult;
import com.nowone.cm.crypto.param.HashCryptoParam;
import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.crypto.service.StaticKeyCryptor;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapter;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.data.search.OpType;
import com.nowone.cm.data.search.SearchColumn;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.DataNormUtil;
import com.nowone.cm.util.DateUtil;
import com.nowone.cm.util.MaskingUtil;
import com.nowone.cm.util.StringByteUtil;
import com.nowone.cm.util.StringCheck;
import com.nowone.hr.cmm.dto.HrUser;
import com.nowone.hr.persistence.HrUserRepository;
import com.nowone.hr.persistence.jpa.entity.HrUserEntity;
import com.nowone.hr.persistence.jpa.repository.HrUserJPARepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.function.UnaryOperator;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository("hrUserJPAdapterRepository")
public class HrUserJPAdapterRepository extends AbstractJPAAdapter<HrUser.DTO, HrUserEntity, String>
        implements HrUserRepository {

    protected final HrUserJPARepository hrUserJPARepository;

    protected final StaticKeyCryptor staticKeyCryptor;

    protected final CryptoService cryptoService;

    public HrUserJPAdapterRepository(
            HrUserJPARepository hrUserJPARepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator,
            StaticKeyCryptor staticKeyCryptor,
            CryptoService cryptoService) {
        super(HrUser.DTO.class, HrUserEntity.class, entityManager, modelMapper, idGenerator);

        this.hrUserJPARepository = hrUserJPARepository;
        this.staticKeyCryptor = staticKeyCryptor;
        this.cryptoService = cryptoService;
    }

    @Override
    protected SearchableJpaRepository<HrUserEntity, String> getJPARepository() {
        return hrUserJPARepository;
    }

    @Override
    protected HrUserEntity convertToEntity(HrUser.DTO dto) {
        if (dto == null) {
            return null;
        }

        HrUserEntity entity = new HrUserEntity();
        entity.setOid(dto.getOid());
        entity.setUserId(dto.getUserId());
        entity.setUserStatus(dto.getUserStatus());
        entity.setDivision(dto.getDivision());
        entity.setDeptOid(dto.getDeptOid());
        entity.setUserName(dto.getUserName());
        entity.setFamilyName(dto.getFamilyName());
        entity.setGivenName(dto.getGivenName());
        entity.setMiddleName(dto.getMiddleName());
        entity.setUserAlias(dto.getUserAlias());
        // entity.setUserEmail(dto.getUserEmail());
        entity.setEmailVfYn(dto.getEmailVfYn());
        // entity.setHandPhone(dto.getHandPhone());
        entity.setPhoneVfYn(dto.getPhoneVfYn());
        entity.setUserGender(dto.getUserGender());
        entity.setBirthDay(dto.getBirthDay());
        // entity.setPersonalEmail(dto.getPersonalEmail());
        // entity.setHomePhone(dto.getHomePhone());
        entity.setPositionOid(dto.getPositionOid());
        entity.setGradeOid(dto.getGradeOid());
        entity.setDutyOid(dto.getDutyOid());
        entity.setUserPicture(dto.getUserPicture());
        entity.setUserLocale(dto.getUserLocale());
        entity.setUserNote(dto.getUserNote());
        entity.setSyncYn(dto.getSyncYn());
        entity.setSyncSource(dto.getSyncSource());
        entity.setDelUserId(dto.getDelUserId());
        entity.setFirstStr(dto.getFirstStr());
        entity.setSecondStr(dto.getSecondStr());
        entity.setThirdStr(dto.getThirdStr());
        entity.setItemStatus(dto.getItemStatus());
        entity.setInsertUser(dto.getInsertUser());
        entity.setInsertTime(dto.getInsertTime());
        entity.setUpdateUser(dto.getUpdateUser());
        entity.setUpdateTime(dto.getUpdateTime());

        // 암호화
        if (dto.getUserEmail() != null) {
            entity.setUserEmail(dto.getUserEmail());

            String userEmailNorm = DataNormUtil.normalizeEmail(dto.getUserEmail());
            String userEmailMask = MaskingUtil.maskEmail(userEmailNorm);
            entity.setUserEmail(userEmailMask);

            entity.setUserEmailEnc(encryptData(userEmailNorm));
            entity.setUserEmailHash(hashData(userEmailNorm));
        }

        if (dto.getHandPhone() != null) {
            String handPhoneNum = DataNormUtil.normalizPhone(dto.getHandPhone());
            String handPhoneMask = MaskingUtil.maskPhone(handPhoneNum);
            entity.setHandPhone(handPhoneMask);

            entity.setHandPhoneEnc(encryptData(handPhoneNum));
            entity.setHandPhoneHash(hashData(handPhoneNum));
        }

        if (dto.getPersonalEmail() != null) {
            entity.setPersonalEmail(dto.getPersonalEmail());

            String personalEmailNorm = DataNormUtil.normalizeEmail(dto.getPersonalEmail());
            String personalEmailMask = MaskingUtil.maskEmail(personalEmailNorm);
            entity.setPersonalEmail(personalEmailMask);

            entity.setPersonalEmailEnc(encryptData(personalEmailNorm));
            entity.setPersonalEmailHash(hashData(personalEmailNorm));
        }

        if (dto.getHomePhone() != null) {
            String homePhoneNum = DataNormUtil.normalizPhone(dto.getHomePhone());
            String homePhoneMask = MaskingUtil.maskPhone(homePhoneNum);
            entity.setHomePhone(homePhoneMask);

            entity.setHomePhoneEnc(encryptData(homePhoneNum));
            entity.setHomePhoneHash(hashData(homePhoneNum));
        }

        return entity;
    }

    /** 원문 요청에서 복호화한 경우 암호문을 함께 반환하지 않는다. */
    @Override
    protected HrUser.DTO convertToDTO(HrUserEntity entity, boolean isOrigin) {
        if (entity == null) {
            return null;
        }

        String handPhone = entity.getHandPhone();
        String handPhoneEnc = null;
        if (isOrigin && StringCheck.isNotEmpty(entity.getHandPhoneEnc())) {
            handPhone = decryptData(entity.getHandPhoneEnc());
        } else if (!isOrigin) {
            handPhoneEnc = entity.getHandPhoneEnc();
        }

        String homePhone = entity.getHomePhone();
        String homePhoneEnc = null;
        if (isOrigin && StringCheck.isNotEmpty(entity.getHomePhoneEnc())) {
            homePhone = decryptData(entity.getHomePhoneEnc());
        } else if (!isOrigin) {
            homePhoneEnc = entity.getHomePhoneEnc();
        }

        String userEmail = entity.getUserEmail();
        String userEmailEnc = null;
        if (isOrigin && StringCheck.isNotEmpty(entity.getUserEmailEnc())) {
            userEmail = decryptData(entity.getUserEmailEnc());
        } else if (!isOrigin) {
            userEmailEnc = entity.getUserEmailEnc();
        }

        String personalEmail = entity.getPersonalEmail();
        String personalEmailEnc = null;
        if (isOrigin && StringCheck.isNotEmpty(entity.getPersonalEmailEnc())) {
            personalEmail = decryptData(entity.getPersonalEmailEnc());
        } else if (!isOrigin) {
            personalEmailEnc = entity.getPersonalEmailEnc();
        }

        return HrDtoMapper.userFields(entity)
                .userEmail(userEmail)
                .userEmailEnc(userEmailEnc)
                .handPhone(handPhone)
                .handPhoneEnc(handPhoneEnc)
                .personalEmail(personalEmail)
                .personalEmailEnc(personalEmailEnc)
                .homePhone(homePhone)
                .homePhoneEnc(homePhoneEnc)
                .build();
    }

    protected String encryptData(String value) {
        return FieldGrade.PERSONAL.protect(
                value, plain -> staticKeyCryptor.encrypt(StringByteUtil.toBytes(plain), EncodeType.BASE64URL));
    }

    protected String decryptData(String encValue) {

        byte[] decBytes = staticKeyCryptor.decrypt(encValue, EncodeType.BASE64URL);

        return StringByteUtil.toStr(decBytes);
    }

    protected String hashData(String value) {
        byte[] valueBytes = StringByteUtil.toBytes(value);

        HashCryptoParam hashParam = new HashCryptoParam(valueBytes, CryptoEnum.MD_SHA256);

        CryptoResult cryptoResult = cryptoService.digestMsg(hashParam);
        return cryptoResult.toStr(EncodeType.BASE64URL);
    }

    protected HrUserEntity updateToEntity(HrUserEntity entity, HrUser.DTO dto) {

        if (dto.getUserId() != null) {
            entity.setUserId(dto.getUserId());
        }

        if (dto.getUserStatus() != null) {
            entity.setUserStatus(dto.getUserStatus());
        }

        if (dto.getDivision() != null) {
            entity.setDivision(dto.getDivision());
        }

        // 일반 부분 수정의 null은 생략이지만 퇴사 후에는 대표 부서가 남으면 안 된다.
        if (UserStatusType.OUT.isEquals(dto.getUserStatus())) {
            entity.setDeptOid(null);
        } else if (dto.getDeptOid() != null) {
            entity.setDeptOid(dto.getDeptOid());
        }

        if (dto.getUserName() != null) {
            entity.setUserName(dto.getUserName());
        }

        if (dto.getFamilyName() != null) {
            entity.setFamilyName(dto.getFamilyName());
        }

        if (dto.getGivenName() != null) {
            entity.setGivenName(dto.getGivenName());
        }

        if (dto.getMiddleName() != null) {
            entity.setMiddleName(dto.getMiddleName());
        }

        if (dto.getUserAlias() != null) {
            entity.setUserAlias(dto.getUserAlias());
        }

        if (dto.getUserEmail() != null) {

            String userEmailNorm = DataNormUtil.normalizeEmail(dto.getUserEmail());
            String userEmailMask = MaskingUtil.maskEmail(userEmailNorm);
            entity.setUserEmail(userEmailMask);

            entity.setUserEmailEnc(encryptData(userEmailNorm));
            entity.setUserEmailHash(hashData(userEmailNorm));
        }

        if (dto.getEmailVfYn() != null) {
            entity.setEmailVfYn(dto.getEmailVfYn());
        }

        if (dto.getHandPhone() != null) {
            String handPhoneNum = DataNormUtil.normalizPhone(dto.getHandPhone());
            String handPhoneMask = MaskingUtil.maskPhone(handPhoneNum);
            entity.setHandPhone(handPhoneMask);

            entity.setHandPhoneEnc(encryptData(handPhoneNum));
            entity.setHandPhoneHash(hashData(handPhoneNum));
        }

        if (dto.getPhoneVfYn() != null) {
            entity.setPhoneVfYn(dto.getPhoneVfYn());
        }

        if (dto.getUserGender() != null) {
            entity.setUserGender(dto.getUserGender());
        }

        if (dto.getBirthDay() != null) {
            entity.setBirthDay(dto.getBirthDay());
        }

        if (dto.getPersonalEmail() != null) {
            // 업무 메일은 부분 수정에서 생략될 수 있으므로 개인 메일의 원본만 사용한다.
            String personalEmailNorm = DataNormUtil.normalizeEmail(dto.getPersonalEmail());
            String personalEmailMask = MaskingUtil.maskEmail(personalEmailNorm);
            entity.setPersonalEmail(personalEmailMask);

            entity.setPersonalEmailEnc(encryptData(personalEmailNorm));
            entity.setPersonalEmailHash(hashData(personalEmailNorm));
        }

        if (dto.getHomePhone() != null) {
            String homePhoneNum = DataNormUtil.normalizPhone(dto.getHomePhone());
            String homePhoneMask = MaskingUtil.maskPhone(homePhoneNum);
            entity.setHomePhone(homePhoneMask);

            entity.setHomePhoneEnc(encryptData(homePhoneNum));
            entity.setHomePhoneHash(hashData(homePhoneNum));
        }

        if (dto.getPositionOid() != null) {
            entity.setPositionOid(dto.getPositionOid());
        }

        if (dto.getGradeOid() != null) {
            entity.setGradeOid(dto.getGradeOid());
        }

        if (dto.getDutyOid() != null) {
            entity.setDutyOid(dto.getDutyOid());
        }

        if (dto.getUserPicture() != null) {
            entity.setUserPicture(dto.getUserPicture());
        }

        if (dto.getUserLocale() != null) {
            entity.setUserLocale(dto.getUserLocale());
        }

        if (dto.getUserNote() != null) {
            entity.setUserNote(dto.getUserNote());
        }

        if (dto.getSyncYn() != null) {
            entity.setSyncYn(dto.getSyncYn());
        }

        if (dto.getSyncSource() != null) {
            entity.setSyncSource(dto.getSyncSource());
        }

        if (dto.getDelUserId() != null) {
            entity.setDelUserId(dto.getDelUserId());
        }

        if (dto.getFirstStr() != null) {
            entity.setFirstStr(dto.getFirstStr());
        }

        if (dto.getSecondStr() != null) {
            entity.setSecondStr(dto.getSecondStr());
        }

        if (dto.getThirdStr() != null) {
            entity.setThirdStr(dto.getThirdStr());
        }

        if (dto.getItemStatus() != null) {
            entity.setItemStatus(dto.getItemStatus());
        }

        if (dto.getUpdateUser() != null) {
            entity.setUpdateUser(dto.getUpdateUser());
        }

        long curTime = DateUtil.currentTime();
        entity.setUpdateTime(curTime);

        return entity;
    }

    @Override
    @Transactional
    public HrUser.DTO edit(HrUser.DTO dto) {
        HrUserEntity entity = this.getEntity(dto.getOid());

        if (entity == null) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND);
        }

        updateToEntity(entity, dto);
        // 갱신 콜백이 부여한 실제 감사 시각을 반환값과 이벤트에 반영한다.
        entityManager.flush();

        return convertToDTO(entity);
    }

    /** 직접 저장소를 호출해도 업무 사용자의 물리 삭제를 허용하지 않는다. */
    @Override
    public HrUser.DTO remove(HrUser.DTO dto) {
        return remove(dto == null ? null : dto.getOid());
    }

    /** 공통 어댑터의 식별자 삭제로 우회하는 경로도 같은 업무 오류로 차단한다. */
    @Override
    public HrUser.DTO remove(String oid) {
        throw new CmException("hrUserDeletionForbidden", CmErrorCode.ACCESS_DENIED);
    }

    /** 연락처 동등 검색은 저장할 때와 같은 방식으로 정규화한 뒤 검색용 해시와 비교한다. */
    @Override
    protected SearchColumn transformSearchColumn(SearchColumn sc) {
        String column = sc.getColumn();
        FieldGrade.Search search = FieldGrade.of(column).search();
        if (search == FieldGrade.Search.FORBIDDEN
                || (search == FieldGrade.Search.EXACT_HASH && sc.getOpType() != OpType.EQUAL)) {
            throw new CmException(CmErrorCode.ACCESS_DENIED);
        }
        if (search == FieldGrade.Search.NORMAL) return sc;
        String keyword = String.valueOf(sc.getKeyword());
        String normalized = switch (column) {
            case "userEmail", "personalEmail" -> DataNormUtil.normalizeEmail(keyword);
            case "handPhone", "homePhone" -> DataNormUtil.normalizPhone(keyword);
            default -> null;
        };
        if (normalized == null) {
            return sc;
        }
        return new SearchColumn(column + "Hash", hashData(normalized.isEmpty() ? keyword : normalized), sc.getOpType());
    }

    @Override
    public String getOid(String userId) {

        return hrUserJPARepository.findOidByUserId(userId).orElse(null);
    }

    /** 이미 조회한 사용자가 잠금 대기 중 변경됐을 수도 있으므로 관리 중인 엔티티도 다시 읽는다. */
    @Override
    public HrUser.DTO getForUpdate(String oid) {
        Optional<HrUserEntity> locked = hrUserJPARepository.findByOidForUpdate(oid);
        HrUserEntity user = locked.orElseThrow(() -> new CmException(CmErrorCode.DATA_NOT_FOUND));
        entityManager.refresh(user, LockModeType.PESSIMISTIC_WRITE);
        return convertToDTO(user, false);
    }

    /** 같은 트랜잭션에서 잠근 엔티티의 검색용 해시를 사용해 원문과 해시를 서비스에 노출하지 않는다. */
    @Override
    public HrUser.DTO omitUnchangedContacts(HrUser.DTO request) {
        HrUserEntity user = getEntity(request.getOid());
        return request.toBuilder()
                .userEmail(changedContact(
                        request.getUserEmail(),
                        user.getUserEmail(),
                        user.getUserEmailHash(),
                        DataNormUtil::normalizeEmail))
                .personalEmail(changedContact(
                        request.getPersonalEmail(),
                        user.getPersonalEmail(),
                        user.getPersonalEmailHash(),
                        DataNormUtil::normalizeEmail))
                .handPhone(changedContact(
                        request.getHandPhone(),
                        user.getHandPhone(),
                        user.getHandPhoneHash(),
                        DataNormUtil::normalizPhone))
                .homePhone(changedContact(
                        request.getHomePhone(),
                        user.getHomePhone(),
                        user.getHomePhoneHash(),
                        DataNormUtil::normalizPhone))
                .build();
    }

    private String changedContact(String input, String display, String storedHash, UnaryOperator<String> normalize) {
        // 조회한 마스킹 값을 그대로 보낸 경우만 표시값으로 판정한다. 서로 다른 원문도 같은 마스크가 될 수 있다.
        if (input == null || input.equals(display)) {
            return null;
        }
        return storedHash != null && storedHash.equals(hashData(normalize.apply(input))) ? null : input;
    }

    @Override
    public HrUser.DTO get(String oid, boolean isOrigin) {
        HrUserEntity entity = this.getEntity(oid);

        return convertToDTO(entity, isOrigin);
    }
}
