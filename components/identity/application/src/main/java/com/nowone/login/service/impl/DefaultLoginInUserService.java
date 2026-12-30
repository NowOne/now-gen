/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-09-16 11:45:01
 */

package com.nowone.login.service.impl;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.search.OpType;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.data.search.SortOrderType;
import com.nowone.cm.service.abst.AbstractCmService;
import com.nowone.cm.util.DateUtil;
import com.nowone.cm.util.StringCheck;
import com.nowone.login.cmm.dto.LoginInUser;
import com.nowone.login.persistence.LoginInUserRepository;
import com.nowone.login.service.LoginInUserService;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("defaultLoginInUserService")
public class DefaultLoginInUserService extends AbstractCmService<LoginInUser.DTO, String, LoginInUserRepository>
        implements LoginInUserService {

    public DefaultLoginInUserService(IdGenerator idGenerator, LoginInUserRepository loginInUserRepository) {
        super(idGenerator, loginInUserRepository);
    }

    @Override
    @Transactional
    public LoginInUser.DTO add(LoginInUser.DTO dto) {
        if (StringCheck.isEmpty(dto.getOid(), true)) {
            dto = dto.toBuilder().oid(newOid()).build();
        }

        return repository.add(dto);
    }

    @Override
    public String changeNextExpiredTime(String oid, Long nextExpiredTime) {
        long curTime = DateUtil.currentTime();

        LoginInUser.DTO dto = LoginInUser.DTO
                .builder()
                .oid(oid)
                .nextExpiredTime(nextExpiredTime)
                .lastConnTime(curTime)
                .updateTime(curTime)
                .build();

        edit(dto);

        return oid;
    }

    @Override
    @Transactional
    public String expire(String oid, String expiredCause, String updateUser) {
        LoginInUser.DTO session = get(oid);
        if (session == null) {
            return null;
        }

        int expired = repository.expireActive(
                session.getCompOid(), session.getUserOid(), oid, expiredCause, updateUser, DateUtil.currentTime());
        return expired == 1 ? oid : null;
    }

    @Override
    @Transactional
    public int expireAll(String compOid, String userOid, String cause, String actor) {
        return repository.expireActive(compOid, userOid, null, cause, actor, DateUtil.currentTime());
    }

    @Override
    public List<LoginInUser.DTO> listValid(String userOid, String loginDevice) {
        long curTime = DateUtil.currentTime();

        SearchParam.Builder builder = SearchParam.builder()
                .addColumn("userOid", userOid)
                .addColumn("maxExpiredTime", String.valueOf(curTime), OpType.GT)
                .addColumn("nextExpiredTime", String.valueOf(curTime), OpType.GT)
                .addColumn("itemStatus", CmConst.ItemStatus.ENABLED)
                .addColumn("expiredYn", CmConst.NO, OpType.EQUAL)
                .addSort("insertTime", SortOrderType.ASC);

        if (StringCheck.isNotEmpty(loginDevice, true)) {
            builder.addColumn("loginDevice", loginDevice, OpType.EQUAL);
        }

        return list(builder.build());
    }
}
