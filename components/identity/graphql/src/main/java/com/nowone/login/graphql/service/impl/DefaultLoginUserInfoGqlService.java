/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-09-16 10:43:25
 */

package com.nowone.login.graphql.service.impl;

import com.nowone.cm.action.CmDataMap;
import com.nowone.cm.action.InterAction;
import com.nowone.cm.action.InterActionParam;
import com.nowone.cm.dto.CharArrayTime;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.exception.ValidatorErrorCode;
import com.nowone.cm.graphql.service.abst.AbstractGqlService;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.cm.util.ClrUtil;
import com.nowone.cm.util.StringCheck;
import com.nowone.common.action.PasswordGenCmAction;
import com.nowone.common.inter.ConfigInterService;
import com.nowone.common.inter.CryptoUtilInterService;
import com.nowone.common.inter.PasswordInterService;
import com.nowone.login.cmm.dto.LoginUserInfo;
import com.nowone.login.graphql.service.LoginUserInfoGqlService;
import com.nowone.login.service.LoginUserInfoService;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

@Service("defaultLoginUserInfoGqlService")
public class DefaultLoginUserInfoGqlService extends AbstractGqlService<LoginUserInfo.DTO, String>
        implements LoginUserInfoGqlService {

    protected final LoginUserInfoService loginUserInfoService;

    protected final LoggedInfoService loggedInfoInterService;

    protected final PasswordInterService passwordService;

    protected final CryptoUtilInterService cryptoUtilService;

    protected final ConfigInterService configInterService;

    protected final PasswordGenCmAction passwordGenCmAction; // random, fixed일 경우 비밀번호 생성

    protected final InterAction changePwAfterAction; // 비밀번호 변경후 후처리

    public DefaultLoginUserInfoGqlService(
            LoginUserInfoService loginUserInfoService,
            LoggedInfoService loggedInfoInterService,
            PasswordInterService passwordService,
            CryptoUtilInterService cryptoUtilService,
            ConfigInterService configInterService,
            PasswordGenCmAction passwordGenCmAction,
            @Qualifier("adminChangePwAfterAction") InterAction changePwAfterAction) {
        super(loginUserInfoService);
        this.loginUserInfoService = loginUserInfoService;
        this.loggedInfoInterService = loggedInfoInterService;
        this.passwordService = passwordService;
        this.cryptoUtilService = cryptoUtilService;
        this.configInterService = configInterService;
        this.passwordGenCmAction = passwordGenCmAction;
        this.changePwAfterAction = changePwAfterAction;
    }

    // 소스 생성후 추가된 메소드  =========================================================

    protected CmUserInfo getLoginInfo() {
        return loggedInfoInterService.loginUser();
    }

    @Override
    public String unlock(String oid, String updateUser) {
        LoginUserInfo.DTO dto = loginUserInfoService.unlock(oid, updateUser);
        return dto.getOid();
    }

    @Override
    public String initPassword(String oid, String newPassword, String updateUser) {
        char[] newPasswordArray = null;
        char[] resultPasswordArray = null;
        try {

            CmUserInfo userInfo = getLoginInfo();
            String compOid = userInfo.getCompOid();

            if (updateUser == null) {
                updateUser = userInfo.getOid();
            }

            String inputType = configInterService.get("password.init.method", "random");
            if (StringCheck.isNotEmpty(newPassword) || "input".equals(inputType)) {

                // input 모드인데 비밀번호가 없으면 명확한 business 예외
                if (StringCheck.isEmpty(newPassword)) {
                    throw new CmException(
                            "password", ValidatorErrorCode.VALIDATOR_VALUE_IS_NULL, new String[] {"password"});
                }

                // 비밀번호를 보냈을 경우
                CharArrayTime cat = cryptoUtilService.decryptWebPki(compOid, newPassword);

                newPasswordArray = cat.data.clone();
                cat.clear();

                resultPasswordArray = passwordService.initPassword(oid, newPasswordArray, updateUser, true);

                inputType = "input";

            } else {
                String fixedValue = configInterService.get("password.init.method.fixed.value", "_");
                CmDataMap cmDataMap = CmDataMap.builder()
                        .attr("type", inputType)
                        .attr("oid", oid)
                        .attr("fixedValue", fixedValue)
                        .build();

                newPasswordArray = passwordGenCmAction.perform(cmDataMap);
                resultPasswordArray = passwordService.initPassword(oid, newPasswordArray, updateUser, false);
            }

            // 다음 로그인시 비밀번호 반드시 변경 설정 @TODO

            // 비밀번호 후처리
            // 메일발송, 로그 등등
            CmDataMap cmDataMap = CmDataMap.builder()
                    .attr("password", resultPasswordArray)
                    .attr("oid", oid)
                    .build();
            InterActionParam param = new InterActionParam(inputType, cmDataMap);

            changePwAfterAction.perform(param);

            // AuditLogContext.add(AuditLogEvent.USER_CHANGE_PW, dto.getUserId()  + "(" + oid + ")");

            return oid;
        } catch (CmException be) {
            // 감사 로그
            // AuditLogContext.add(AuditLogEvent.USER_CHANGE_PW, be, oid);

            throw be;
        } catch (Exception e) {

            CmException be = new CmException(CmErrorCode.COMMON_ERROR, e);
            // 감사 로그
            // AuditLogContext.add(AuditLogEvent.USER_CHANGE_PW, be, oid);

            throw be;
        } finally {
            ClrUtil.clear(newPasswordArray);
            ClrUtil.clear(resultPasswordArray);
        }
    }
}
