package com.nowone.hr.service.impl;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.hr.cmm.dto.HrUser;
import com.nowone.hr.persistence.HrUserRepository;
import com.nowone.hr.service.HrContactPolicy.Channel;
import com.nowone.hr.service.HrContactVerification;
import com.nowone.hr.service.HrProfileApproval;
import com.nowone.hr.service.HrProfileService;
import com.nowone.hr.service.HrUserService;
import java.util.List;
import java.util.Optional;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 인증된 행위자와 잠긴 원본을 기준으로 허용 필드 및 승인 여부를 확인한다. */
@Service
public class DefaultHrProfileService implements HrProfileService {
    private static final List<String> PERSONAL =
            List.of("userName", "userAlias", "userLocale", "userPicture", "userEmail", "handPhone");
    private final HrUserRepository hrUserRepository;
    private final HrUserService hrUserService;
    private final Environment environment;
    private final Optional<HrProfileApproval> hrProfileApproval;
    private final Optional<HrContactVerification> hrContactVerification;

    public DefaultHrProfileService(
            HrUserRepository hrUserRepository,
            HrUserService hrUserService,
            Environment environment,
            Optional<HrProfileApproval> hrProfileApproval,
            Optional<HrContactVerification> hrContactVerification) {
        this.hrUserRepository = hrUserRepository;
        this.hrUserService = hrUserService;
        this.environment = environment;
        this.hrProfileApproval = hrProfileApproval;
        this.hrContactVerification = hrContactVerification;
    }

    private static CmException denied() {
        return new CmException(CmErrorCode.ACCESS_DENIED);
    }

    private void checkActor(CmUserInfo actor) {
        if (actor == null
                || actor.getOid() == null
                || actor.getOid().isBlank()
                || actor.getCompOid() == null
                || actor.getCompOid().isBlank()
                || (CmScopedHelper.ctx() != null
                        && !actor.getCompOid().equals(CmScopedHelper.ctx().getCompOid()))) throw denied();
    }

    private String prefix(CmUserInfo actor, String field) {
        return "ssx.profile." + actor.getCompOid() + "." + field + ".";
    }

    private boolean allows(CmUserInfo actor, String field, boolean administrator) {
        String fallback = switch (field) {
            case "userPicture", "userLocale" -> "SELF";
            case "userAlias", "userEmail", "handPhone" -> "BOTH";
            default -> "ADMIN";
        };
        return switch (environment.getProperty(prefix(actor, field) + "access", fallback)) {
            case "BOTH" -> true;
            case "SELF" -> !administrator;
            case "ADMIN" -> administrator;
            default -> false;
        };
    }

    private boolean required(CmUserInfo actor, String field) {
        return environment.getProperty(prefix(actor, field) + "required", Boolean.class, false);
    }

    @Override
    @Transactional(readOnly = true)
    public View current(CmUserInfo actor) {
        checkActor(actor);
        HrUser.DTO user = hrUserService.get(actor.getOid(), false);
        if (user == null || !user.getUserId().equals(actor.getUserId())) throw denied();
        List<String> required = List.of("userEmail", "handPhone").stream()
                .filter(field -> required(actor, field)
                        || CmConst.YES.equals(field.equals("userEmail") ? user.getEmailVfYn() : user.getPhoneVfYn()))
                .toList();
        return new View(
                user.getUserName(),
                user.getUserLocale(),
                user.getUserAlias(),
                user.getUserPicture(),
                user.getUserEmail(),
                user.getHandPhone(),
                PERSONAL.stream().filter(field -> allows(actor, field, false)).toList(),
                required,
                hrContactVerification.isPresent());
    }

    @Override
    @Transactional
    public HrUser.DTO change(CmUserInfo actor, HrUser.DTO input, boolean administrator) {
        return save(actor, input, administrator, null);
    }

    @Override
    @Transactional
    public HrUser.DTO confirm(CmUserInfo actor, Channel channel, String value, String reference, String code) {
        checkActor(actor);
        if (channel == null
                || value == null
                || value.isBlank()
                || reference == null
                || reference.isBlank()
                || code == null
                || code.isBlank()
                || !hrContactVerification
                        .orElseThrow(DefaultHrProfileService::denied)
                        .confirm(actor.getCompOid(), actor.getOid(), channel, value, reference, code)) throw denied();
        HrUser.DTO.DTOBuilder<?, ?> request = HrUser.DTO.builder().oid(actor.getOid());
        if (channel == Channel.EMAIL) request.userEmail(value);
        else request.handPhone(value);
        HrUser.DTO result = save(actor, request.build(), false, channel);
        if (!CmConst.YES.equals(channel == Channel.EMAIL ? result.getEmailVfYn() : result.getPhoneVfYn()))
            throw denied();
        return result;
    }

    private HrUser.DTO save(CmUserInfo actor, HrUser.DTO input, boolean administrator, Channel confirmed) {
        checkActor(actor);
        if (!administrator && !actor.getOid().equals(input.getOid())) throw denied();
        HrUser.DTO before = hrUserRepository.getForUpdate(input.getOid());
        if (before == null
                || (!administrator && !before.getUserId().equals(actor.getUserId()))
                || HrUserProfilePatch.changed(before.getUserId(), input.getUserId())
                || HrUserProfilePatch.changed(before.getDeptOid(), input.getDeptOid())) throw denied();
        validate(actor, administrator, before, "userName", before.getUserName(), input.getUserName());
        validate(actor, administrator, before, "userAlias", before.getUserAlias(), input.getUserAlias());
        validate(actor, administrator, before, "userPicture", before.getUserPicture(), input.getUserPicture());
        validate(actor, administrator, before, "userLocale", before.getUserLocale(), input.getUserLocale());
        validate(actor, administrator, before, "userStatus", before.getUserStatus(), input.getUserStatus());
        validate(actor, administrator, before, "positionOid", before.getPositionOid(), input.getPositionOid());
        validate(actor, administrator, before, "gradeOid", before.getGradeOid(), input.getGradeOid());
        validate(actor, administrator, before, "dutyOid", before.getDutyOid(), input.getDutyOid());
        validate(actor, administrator, before, "userEmail", before.getUserEmail(), input.getUserEmail());
        validate(actor, administrator, before, "handPhone", before.getHandPhone(), input.getHandPhone());
        validate(actor, administrator, before, "familyName", before.getFamilyName(), input.getFamilyName());
        validate(actor, administrator, before, "givenName", before.getGivenName(), input.getGivenName());
        validate(actor, administrator, before, "middleName", before.getMiddleName(), input.getMiddleName());
        validate(actor, administrator, before, "userGender", before.getUserGender(), input.getUserGender());
        validate(actor, administrator, before, "birthDay", before.getBirthDay(), input.getBirthDay());
        validate(actor, administrator, before, "personalEmail", before.getPersonalEmail(), input.getPersonalEmail());
        validate(actor, administrator, before, "homePhone", before.getHomePhone(), input.getHomePhone());
        validate(actor, administrator, before, "userNote", before.getUserNote(), input.getUserNote());
        validate(actor, administrator, before, "syncYn", before.getSyncYn(), input.getSyncYn());
        validate(actor, administrator, before, "syncSource", before.getSyncSource(), input.getSyncSource());
        validate(actor, administrator, before, "firstStr", before.getFirstStr(), input.getFirstStr());
        validate(actor, administrator, before, "secondStr", before.getSecondStr(), input.getSecondStr());
        validate(actor, administrator, before, "thirdStr", before.getThirdStr(), input.getThirdStr());
        if (confirmed != Channel.EMAIL
                && HrUserProfilePatch.changed(before.getUserEmail(), input.getUserEmail())
                && (required(actor, "userEmail") || CmConst.YES.equals(before.getEmailVfYn()))) throw denied();
        if (confirmed != Channel.MOBILE
                && HrUserProfilePatch.changed(before.getHandPhone(), input.getHandPhone())
                && (required(actor, "handPhone") || CmConst.YES.equals(before.getPhoneVfYn()))) throw denied();

        // 본인 수정에서는 허용한 프로필 값만 복사하고 감사 정보와 인증 여부를 받지 않는다.
        HrUser.DTO.DTOBuilder<?, ?> patch = administrator
                ? input.toBuilder()
                : HrUser.DTO
                        .builder()
                        .oid(actor.getOid())
                        .userName(input.getUserName())
                        .userAlias(input.getUserAlias())
                        .userLocale(input.getUserLocale())
                        .userPicture(input.getUserPicture())
                        .userEmail(input.getUserEmail())
                        .handPhone(input.getHandPhone());
        return hrUserService.edit(
                patch.updateUser(actor.getOid()).emailVfYn(null).phoneVfYn(null).build());
    }

    private void validate(
            CmUserInfo actor, boolean administrator, HrUser.DTO before, String field, String previous, String next) {
        if (!HrUserProfilePatch.changed(previous, next)) return;
        if (!allows(actor, field, administrator)) throw denied();
        if (environment.getProperty(prefix(actor, field) + "approval", Boolean.class, false)
                && !hrProfileApproval
                        .orElseThrow(DefaultHrProfileService::denied)
                        .approved(actor.getCompOid(), actor.getOid(), before.getOid(), field, next)) throw denied();
    }
}
