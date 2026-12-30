/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-09-12 19:17:10
 */

package com.nowone.hr.service.impl;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.constant.UserDivisionType;
import com.nowone.cm.constant.UserStatusType;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.dto.validator.CmValidator;
import com.nowone.cm.dto.validator.ValidTarget;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.abst.AbstractCmService;
import com.nowone.cm.util.DateUtil;
import com.nowone.cm.util.StringCheck;
import com.nowone.hr.cmm.constant.HrConst;
import com.nowone.hr.cmm.dto.HrGroupUser;
import com.nowone.hr.cmm.dto.HrUser;
import com.nowone.hr.cmm.dto.HrUser.DTO;
import com.nowone.hr.persistence.HrUserRepository;
import com.nowone.hr.service.HrContactPolicy;
import com.nowone.hr.service.HrGroupUserService;
import com.nowone.hr.service.HrUserService;
import com.nowone.share.inter.ShareCodeInterService;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("defaultHrUserService")
public class DefaultHrUserService extends AbstractCmService<HrUser.DTO, String, HrUserRepository>
        implements HrUserService {

    private static final Logger log = LoggerFactory.getLogger(DefaultHrUserService.class);

    protected final EventPublisher eventPublisher;

    protected final CmValidator<ValidTarget<HrUser.DTO>> hrUserValidator;

    protected final HrGroupUserService hrGroupUserService;

    private final HrContactPolicy hrContactPolicy;

    private final Optional<ShareCodeInterService> codes;

    public DefaultHrUserService(
            IdGenerator idGenerator,
            HrUserRepository hrUserRepository,
            EventPublisher eventPublisher,
            CmValidator<ValidTarget<HrUser.DTO>> hrUserValidator,
            HrGroupUserService hrGroupUserService) {
        this(idGenerator, hrUserRepository, eventPublisher, hrUserValidator, hrGroupUserService, Optional.empty());
    }

    public DefaultHrUserService(
            IdGenerator idGenerator,
            HrUserRepository hrUserRepository,
            EventPublisher eventPublisher,
            CmValidator<ValidTarget<HrUser.DTO>> hrUserValidator,
            HrGroupUserService hrGroupUserService,
            Optional<HrContactPolicy> hrContactPolicy) {
        this(
                idGenerator,
                hrUserRepository,
                eventPublisher,
                hrUserValidator,
                hrGroupUserService,
                hrContactPolicy,
                Optional.empty());
    }

    @Autowired
    public DefaultHrUserService(
            IdGenerator idGenerator,
            HrUserRepository hrUserRepository,
            EventPublisher eventPublisher,
            CmValidator<ValidTarget<HrUser.DTO>> hrUserValidator,
            HrGroupUserService hrGroupUserService,
            Optional<HrContactPolicy> hrContactPolicy,
            Optional<ShareCodeInterService> codes) {
        super(idGenerator, hrUserRepository);
        this.codes = codes;
        this.hrContactPolicy = hrContactPolicy.orElse((oid, channel, value, verified) ->
                verified ? HrContactPolicy.Decision.REJECT : HrContactPolicy.Decision.UNVERIFIED);

        this.eventPublisher = eventPublisher;
        this.hrUserValidator = hrUserValidator;
        this.hrGroupUserService = hrGroupUserService;
    }

    protected boolean isSystemUser(HrUser.DTO dto) {
        return dto != null && UserDivisionType.SYSTEM.isEquals(dto.getDivision());
    }

    protected String systemDeptOid(HrUser.DTO dto) {
        return StringCheck.isEmpty(dto.getDeptOid(), true) ? HrConst.Group.SYSTEM_DEPT : dto.getDeptOid();
    }

    protected void addSystemDeptRelation(HrUser.DTO savedDTO) {
        if (!isSystemUser(savedDTO) || hrGroupUserService == null) {
            return;
        }

        hrGroupUserService.add(HrGroupUser.DTO
                .builder()
                .userOid(savedDTO.getOid())
                .groupOid(systemDeptOid(savedDTO))
                .orgYn(CmConst.NO)
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .startTime(DateUtil.currentTime())
                .endTime(null)
                .build());
    }

    @Override
    public HrUser.DTO get(String oid) {
        return get(oid, false);
    }

    @Override
    public HrUser.DTO get(String oid, boolean isOrigin) {
        return repository.get(oid, isOrigin);
    }

    @Override
    public DTO getByUserId(String userId) {
        return getByUserId(userId, false);
    }

    @Override
    public HrUser.DTO getByUserId(String userId, boolean isOrigin) {

        String oid = getOid(userId);

        if (oid == null) {
            return null;
        }

        return get(oid, isOrigin);
    }

    @Override
    @Transactional
    public HrUser.DTO add(HrUser.DTO dto) {
        hrUserValidator.validate(new ValidTarget<>(dto), "add");

        UserStatusType status = HrUserTransitionPolicy.initial(dto.getDivision(), dto.getUserStatus());
        // 퇴사 이력을 포함해 기존 OID와 사용자 ID의 재사용을 거부한다. 동시 등록 차단에는 DBML의 고유 키가 필요하다.
        if ((StringCheck.isNotEmpty(dto.getOid()) && repository.get(dto.getOid(), false) != null)
                || (StringCheck.isNotEmpty(dto.getUserId()) && repository.getOid(dto.getUserId()) != null)) {
            throw new CmException("userId", CmErrorCode.DATA_VALIDATE_ERROR);
        }
        // 등록 시각은 저장소가 부여한다. 입사 전 대표 부서는 예정 부서 메타로만 지정한다.
        HrUser.DTO.DTOBuilder<?, ?> builder = dto.toBuilder()
                .userStatus(status.name())
                .itemStatus(HrUserTransitionPolicy.itemStatus(status))
                .insertUser(dto.getInsertUser() == null ? dto.getUpdateUser() : dto.getInsertUser())
                .insertTime(null)
                .updateTime(null);
        if (status == UserStatusType.INIT) {
            builder.deptOid(null);
        }

        if (StringCheck.isEmpty(dto.getOid())) {
            builder.oid(newOid());
        }

        HrCodeReferences.validateUser(codes, null, dto);
        dto = applyVerification(null, builder.build());

        HrUser.DTO savedDTO = super.add(dto);
        addSystemDeptRelation(savedDTO);

        if (eventPublisher != null) {
            eventPublisher.publish(new HrUser.Event(HrUser.Event.ADD, savedDTO, dto));
        }

        return savedDTO;
    }

    @Override
    @Transactional
    public HrUser.DTO edit(HrUser.DTO dto) {
        hrUserValidator.validate(new ValidTarget<>(dto), "edit");

        HrUser.DTO beforeDTO = repository.getForUpdate(dto.getOid());
        HrUserTransitionPolicy.validateEdit(beforeDTO, dto);
        validateUserIdChange(beforeDTO, dto);
        HrCodeReferences.validateUser(codes, beforeDTO, dto);

        // 잠긴 행과 일치하는 연락처는 프로필 차이를 계산하기 전에 제외한다.
        if (HrUserProfilePatch.hasContactInput(dto)) {
            dto = repository.omitUnchangedContacts(dto);
        }
        dto = applyVerification(beforeDTO, dto);
        boolean transition = HrUserProfilePatch.changed(beforeDTO.getUserStatus(), dto.getUserStatus());
        boolean profileChanged = HrUserProfilePatch.hasProfileChanges(beforeDTO, dto);
        if (!transition && !profileChanged) {
            return beforeDTO;
        }

        // 상태만 바뀌면 필수 입력으로 반복된 프로필을 다시 쓰지 않는다.
        HrUser.DTO.DTOBuilder<?, ?> patch = profileChanged
                ? HrUserProfilePatch.builder(dto)
                : HrUser.DTO.builder().oid(dto.getOid()).updateUser(dto.getUpdateUser());
        if (transition) {
            UserStatusType status = prepareTransition(beforeDTO, dto);
            patch.userStatus(status.name()).itemStatus(HrUserTransitionPolicy.itemStatus(status));
        }
        HrUser.DTO savedDTO = super.edit(patch.build());

        if (eventPublisher != null) {
            eventPublisher.publish(new HrUser.Event(HrUser.Event.EDIT, savedDTO, beforeDTO));
        }

        return savedDTO;
    }

    /** 인증 플래그는 일반 입력에서 받지 않는다. 같은 연락처를 다시 보낸 경우 기존 인증 상태를 건드리지 않는다. */
    private HrUser.DTO applyVerification(HrUser.DTO before, HrUser.DTO dto) {
        String email = verifiedFlag(
                dto.getOid(),
                HrContactPolicy.Channel.EMAIL,
                dto.getUserEmail(),
                before != null && CmConst.YES.equals(before.getEmailVfYn()),
                before == null);
        String phone = verifiedFlag(
                dto.getOid(),
                HrContactPolicy.Channel.MOBILE,
                dto.getHandPhone(),
                before != null && CmConst.YES.equals(before.getPhoneVfYn()),
                before == null);
        return dto.toBuilder().emailVfYn(email).phoneVfYn(phone).build();
    }

    private String verifiedFlag(
            String oid, HrContactPolicy.Channel channel, String value, boolean previouslyVerified, boolean adding) {
        if (value == null) return adding ? CmConst.NO : null;
        return switch (hrContactPolicy.assess(oid, channel, value, previouslyVerified)) {
            case VERIFIED -> CmConst.YES;
            case UNVERIFIED -> CmConst.NO;
            case REJECT ->
                throw new CmException(
                        channel == HrContactPolicy.Channel.EMAIL ? "userEmail" : "handPhone",
                        CmErrorCode.DATA_VALIDATE_ERROR);
        };
    }

    private void validateUserIdChange(HrUser.DTO before, HrUser.DTO request) {
        if (!HrUserProfilePatch.changed(before.getUserId(), request.getUserId())) {
            return;
        }
        // 퇴사자의 기존 식별자는 이력에 남기고 중복을 막는다.
        if (UserStatusType.OUT.isEquals(before.getUserStatus())
                || UserStatusType.OUT.isEquals(request.getUserStatus())
                || repository.getOid(request.getUserId()) != null) {
            throw new CmException("userId", CmErrorCode.DATA_VALIDATE_ERROR);
        }
    }

    /** 사용자 잠금을 보유한 상태에서 복직 자격을 검사하거나 한 시각으로 소속을 정리한다. */
    private UserStatusType prepareTransition(HrUser.DTO before, HrUser.DTO request) {
        UserStatusType status = UserStatusType.toType(request.getUserStatus());
        if (status == UserStatusType.ACTIVE && UserDivisionType.EMPLOYEE.isEquals(before.getDivision())) {
            hrGroupUserService.validateRepresentativeDept(request.getOid());
        }
        if (status == UserStatusType.OUT) {
            hrGroupUserService.cleanupForOut(request.getOid(), DateUtil.currentTime(), request.getUpdateUser());
        }
        return status;
    }

    /** 참조 여부와 관계없이 삭제를 차단한다. 거부 기록은 롤백되는 변경 이벤트와 분리한다. */
    @Override
    public HrUser.DTO remove(HrUser.DTO dto) {
        log.warn(
                "업무 사용자 삭제 거부 reason=physicalDeletionForbidden targetOid={} actorOid={} time={}",
                auditOid(dto == null ? null : dto.getOid()),
                auditOid(dto == null ? null : dto.getUpdateUser()),
                DateUtil.currentTime());
        throw new CmException("hrUserDeletionForbidden", CmErrorCode.ACCESS_DENIED);
    }

    private String auditOid(String oid) {
        return oid == null || oid.isBlank() ? "UNKNOWN" : oid.replaceAll("[\\p{Cntrl}\\p{Zl}\\p{Zp}]", "_");
    }

    @Override
    @Transactional
    public void releaseRetiredUserId(String oid, String expectedId, String archivedId) {
        HrUser.DTO retired = repository.getForUpdate(oid);
        if (!UserStatusType.OUT.isEquals(retired.getUserStatus())
                || !retired.getUserId().equals(expectedId)) {
            throw new CmException(CmErrorCode.INVALID_STATUS);
        }
        HrUser.DTO archived = repository.edit(HrUser.DTO
                .builder()
                .oid(oid)
                .userId(archivedId)
                .delUserId(expectedId)
                .build());
        if (eventPublisher != null) {
            eventPublisher.publish(new HrUser.Event(HrUser.Event.ID_RELEASED, archived, retired));
        }
    }

    @Override
    public String getOid(String userId) {
        return repository.getOid(userId);
    }
}
