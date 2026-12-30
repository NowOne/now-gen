package com.nowone.common.service.impl;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.constant.EncodeType;
import com.nowone.cm.crypto.service.StaticKeyCryptor;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.Base64Util;
import com.nowone.cm.util.ClrUtil;
import com.nowone.cm.util.DateUtil;
import com.nowone.cm.util.StringCheck;
import com.nowone.common.dto.ClientCheck;
import com.nowone.common.inter.ClientCheckInterService;
import com.nowone.ct.cmm.dto.CtClient;
import com.nowone.ct.inter.CtInterService;
import com.nowone.ct.inter.CtModelInterService;
import java.util.Arrays;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service("defaultClientCheckInterService")
public class DefaultClientCheckInterService implements ClientCheckInterService {

    protected final CtModelInterService ctModelInterService;

    protected final CtInterService ctInterService;

    protected final StaticKeyCryptor staticKeyEncryptor;

    public DefaultClientCheckInterService(
            CtInterService ctInterService,
            CtModelInterService ctModelInterService,
            StaticKeyCryptor staticKeyEncryptor) {
        this.ctInterService = ctInterService;
        this.ctModelInterService = ctModelInterService;
        this.staticKeyEncryptor = staticKeyEncryptor;
    }

    protected byte[] decryptSecret(String encSecret) {
        return staticKeyEncryptor.decrypt(encSecret, EncodeType.BASE64URL);
    }

    /**
     * client 사용자를 검사한다.
     * @return
     */
    protected boolean checkUser(String clientOid, String userOid) {

        return ctInterService.isExistUser(clientOid, userOid);
    }

    /**
     * client 검사 @TODO 보강 필요
     * @param request
     * @param dto
     * @return
     */
    protected boolean checkClient(ClientCheck.Request request, CtClient.DTO dto) {

        if (dto == null) {
            throw CmException.builder()
                    .errorCode(CmErrorCode.DATA_NOT_FOUND)
                    // .msgArgs(new String[]{"test", "test111"})
                    .build();
        }

        if (CmConst.ItemStatus.DISABLED.equals(dto.getItemStatus())) {
            throw CmException.builder().errorCode(CmErrorCode.NOT_USED).build();
        }

        if (StringCheck.isNotEmpty(request.getClientSecret())) {

            byte[] reqSecret = Base64Util.decode(request.getClientSecret());
            byte[] savedSecret = this.decryptSecret(dto.getClientSecret()); // 삭제 여부 고민

            try {
                if (!Arrays.equals(reqSecret, savedSecret)) {
                    throw CmException.builder()
                            .errorCode(CmErrorCode.CLIENT_INVALID)
                            .build();
                }
            } finally {
                if (reqSecret != null) {
                    ClrUtil.clear(reqSecret);
                }
            }
        }

        if (StringCheck.isNotEmpty(request.getGrantType()) && StringCheck.isNotEmpty(dto.getGrantTypes())) {
            if (dto.getGrantTypes().indexOf(request.getGrantType()) == -1) {
                throw CmException.builder()
                        .errorCode(CmErrorCode.CLIENT_NOT_SUPPORTED_GRANT_TYPE)
                        .build();
            }
        }

        if (request.isCheckIp() || dto.isCheckIp()) {
            // ip 검사
        }

        if (request.isCheckUri() || dto.isCheckUri()) {
            // redirect Uri
        }

        long curTime = DateUtil.currentTime();
        if (0 < dto.getStartTime() && dto.getStartTime() > curTime) {
            throw CmException.builder()
                    .errorCode(CmErrorCode.START_TIME_NOT_PASSED)
                    .build();
        }

        if (0 < dto.getEndTime() && dto.getEndTime() < curTime) {
            throw CmException.builder().errorCode(CmErrorCode.END_TIME_PASSED).build();
        }

        return true;
    }

    protected boolean processCheck(ClientCheck.Request request, CtClient.DTO dto) {
        checkClient(request, dto);

        if (StringCheck.isNotEmpty(request.getUserOid()) && (request.isCheckUser() || dto.isCheckUser())) {
            // 사용자  검사
            return checkUser(dto.getOid(), request.getUserOid());
        }

        return true;
    }

    @Override
    public ClientCheck.Response checkAndInfo(ClientCheck.Request request) {
        CtClient.DTO clientDTO = null;
        Map<String, String> uriMap = null;
        if (request.getClientOid() != null) {
            clientDTO = ctModelInterService.getClient(request.getClientOid());
            uriMap = ctModelInterService.getUriMap(request.getClientOid());
        } else {
            throw CmException.builder().errorCode(CmErrorCode.DATA_NOT_FOUND).build();
        }

        processCheck(request, clientDTO);

        return ClientCheck.Response.builder()
                .valid(true)
                .client(clientDTO)
                .uriMap(uriMap)
                .build();
    }

    @Override
    public ClientCheck.Response validUser(ClientCheck.Request request) {

        String clientOid = request.getClientOid();
        String userOid = request.getUserOid();

        if (StringCheck.isEmpty(clientOid)) {
            // client oid 없음
            throw CmException.builder()
                    .errorCode(CmErrorCode.CLIENT_ID_IS_EMPTY)
                    .build();
        }

        if (StringCheck.isEmpty(userOid)) {
            // 사용자 없음
            throw CmException.builder().errorCode(CmErrorCode.USER_ID_IS_EMPTY).build();
        }

        boolean result = checkUser(clientOid, userOid);

        return ClientCheck.Response.builder().valid(result).build();
    }
}
