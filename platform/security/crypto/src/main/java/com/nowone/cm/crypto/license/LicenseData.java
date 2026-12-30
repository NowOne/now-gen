/*
 * Copyright 2022 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2022-05-08 17:08:11
 */
package com.nowone.cm.crypto.license;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.Base64Util;
import com.nowone.cm.util.DateUtil;
import com.nowone.cm.util.StringCheck;
import com.nowone.cm.util.json.JsonUtil;
import java.util.ArrayList;
import java.util.List;

public class LicenseData {

    /** license  정보 */
    private String oid;

    /** 고유 아이디 */
    private String companyOid;

    /** 회사 이름 */
    private String companyName;

    /** 사용자 수 제한 */
    private int userCount = 0;

    /**  사용자 수가 %이상이면 경고(%) */
    private int userCountWarn = 90;

    /** 사용자 초과 허용 범위 */
    private int userCountAllow = 110;

    /** SSO, IM, EAM */
    private String app;

    /** ip 목록 */
    private List<String> ipList;

    /** client 목록 */
    private List<String> clientList;

    /** 시작 시간 */
    private long startTime;

    /** 끝나는 시간 */
    private long endTime;

    /** 기간 제한 없음 */
    private boolean unLimited = false;

    public static class Builder {
        private String oid;

        private String app;

        /** 고유 아이디 */
        private String companyOid;

        /** 회사 이름 */
        private String companyName;

        /** 사용자 수 제한 */
        private int userCount = 0;

        private int userCountWarn = 90;

        private int userCountAllow = 110;

        /** ip 목록 */
        private List<String> ipList;

        private List<String> clientList;

        private long startTime;

        private long endTime;

        private boolean unLimited = false;

        public Builder oid(String oid) {
            this.oid = oid;

            return this;
        }

        public Builder app(String app) {
            this.app = app;

            return this;
        }

        public Builder ipList(List<String> list) {

            if (list == null || list.isEmpty()) {
                // 목록이 없으면
                return this;
            }

            ipList = new ArrayList<String>();

            for (String value : list) {
                ipList.add(value);
            }

            return this;
        }

        public Builder clientList(List<String> list) {

            if (list == null || list.isEmpty()) {
                // 목록이 없으면
                return this;
            }

            clientList = new ArrayList<String>();

            for (String value : list) {
                clientList.add(value);
            }

            return this;
        }

        public Builder startTime(long startTime) {
            this.startTime = startTime;

            return this;
        }

        public Builder endTime(long endTime) {
            this.endTime = endTime;

            return this;
        }

        public Builder unLimited(boolean unLimited) {
            this.unLimited = unLimited;

            return this;
        }

        public Builder companyOid(String companyOid) {
            this.companyOid = companyOid;

            return this;
        }

        public Builder companyName(String companyName) {
            this.companyName = companyName;

            return this;
        }

        public Builder userCount(int userCount) {
            this.userCount = userCount;

            return this;
        }

        public Builder userCountWarn(int userCountWarn) {
            this.userCountWarn = userCountWarn;

            return this;
        }

        public Builder userCountAllow(int userCountAllow) {
            this.userCountAllow = userCountAllow;

            return this;
        }

        /**
         * 원본 json string
         * @param source
         * @return
         */
        public Builder source(String source) {

            LicenseData licenseData = JsonUtil.stringToObject(source, LicenseData.class);

            this.oid = licenseData.oid;
            this.app = licenseData.app;
            this.ipList = licenseData.ipList;
            this.clientList = licenseData.clientList;
            this.startTime = licenseData.startTime;
            this.endTime = licenseData.endTime;

            this.unLimited = licenseData.unLimited;
            this.companyOid = licenseData.companyOid;
            this.companyName = licenseData.companyName;
            this.userCount = licenseData.userCount;
            this.userCountWarn = licenseData.userCountWarn;
            this.userCountAllow = licenseData.userCountAllow;

            return this;
        }

        /**
         * base64로 인코딩된 license source
         * @param licenseSource
         * @return
         */
        public Builder licenseSource(String licenseSource) {
            String[] values = licenseSource.split("[.]");

            if (values == null) {
                return this;
            }

            String originSource = Base64Util.base64ToString(values[0]);

            return source(originSource);
        }

        public LicenseData build() {
            return new LicenseData(this);
        }
    }

    public LicenseData(Builder builder) {
        this.oid = builder.oid;
        this.app = builder.app;
        this.ipList = builder.ipList;
        this.clientList = builder.clientList;
        this.startTime = builder.startTime;
        this.endTime = builder.endTime;
        this.unLimited = builder.unLimited;
        this.companyOid = builder.companyOid;
        this.companyName = builder.companyName;
        this.userCount = builder.userCount;
        this.userCountWarn = builder.userCountWarn;
        this.userCountAllow = builder.userCountAllow;
    }

    public static Builder builder() {
        return new Builder();
    }

    public String getOid() {
        return oid;
    }

    public String getApp() {
        return app;
    }

    public List<String> getIpList() {

        if (ipList == null || ipList.isEmpty()) {
            // client 목록이 없으면
            return new ArrayList<String>();
        }

        List<String> list = new ArrayList<String>();

        for (String value : ipList) {
            list.add(value);
        }

        return list;
    }

    public List<String> getClientList() {

        if (clientList == null || clientList.isEmpty()) {
            // client 목록이 없으면
            return new ArrayList<String>();
        }

        List<String> list = new ArrayList<String>();

        for (String value : clientList) {
            list.add(value);
        }

        return list;
    }

    public long getStartTime() {
        return startTime;
    }

    public long getEndTime() {
        return endTime;
    }

    public boolean isUnLimited() {
        return unLimited;
    }

    public String getCompanyOid() {
        return companyOid;
    }

    public String getCompanyName() {
        return companyName;
    }

    public int getUserCount() {
        return userCount;
    }

    public int getUserCountWarn() {
        return userCountWarn;
    }

    public int getUserCountAllow() {
        return userCountAllow;
    }

    private boolean validateCommon() {
        if (oid == null || app == null) {
            throw new CmException(CmErrorCode.LICENSE_INVALID);
        }

        return true;
    }

    private boolean validateByIp(String ip) {

        validateCommon();

        if (ipList == null || ipList.isEmpty()) {
            // ip 목록이 없으면
            return true;
        }

        if (StringCheck.isEmpty(ip)) {
            throw new CmException(CmErrorCode.LICENSE_IP_INVALID);
        }

        boolean isValid = ipList.indexOf(ip.trim()) != -1;

        if (!isValid) {
            throw new CmException(CmErrorCode.LICENSE_IP_INVALID);
        }

        return isValid;
    }

    private boolean validateByIp(List<String> checkIpList) {

        validateCommon();

        if (ipList == null || ipList.isEmpty()) {
            // ip 목록이 없으면
            return true;
        }

        if (checkIpList == null || checkIpList.isEmpty()) {
            // ip 목록이 없으면
            throw new CmException(CmErrorCode.LICENSE_IP_INVALID);
        }

        boolean isValid = false;
        for (String ip : checkIpList) {
            if (validateByIp(ip)) {
                isValid = true;
                break;
            }
        }

        if (!isValid) {
            throw new CmException(CmErrorCode.LICENSE_IP_INVALID);
        }

        return isValid;
    }

    private boolean validateByClient(String clientId) {

        validateCommon();

        if (clientList == null || clientList.isEmpty()) {
            // client 목록이 없으면
            return true;
        }

        if (StringCheck.isEmpty(clientId)) {
            throw new CmException(CmErrorCode.LICENSE_CLIENT_NOT_ALLOWED);
        }

        boolean isValid = clientList.indexOf(clientId.trim()) != -1;

        if (!isValid) {
            throw new CmException(CmErrorCode.LICENSE_CLIENT_NOT_ALLOWED);
        }

        return isValid;
    }

    /**
     * 라이센스 시간 만료 여부
     * @return
     */
    public boolean isExpired() {

        validateCommon();

        if (this.isUnLimited()) {
            // 무제한 이면
            return false;
        }

        long curTime = DateUtil.currentTime();

        if (startTime <= curTime && curTime <= endTime) {
            // 시간 안에 있으면
            return false;
        }

        throw new CmException(CmErrorCode.LICENSE_EXPIRED);
    }

    /**
     * App 유효성을 검사 한다.
     * @param app
     * @return
     */
    public boolean validateApp(String app) {
        validateCommon();

        boolean isValid = app.equals(this.app);

        if (!isValid) {
            throw new CmException(CmErrorCode.LICENSE_INVALID);
        }

        return isValid;
    }

    /**
     * ip 유효성을 검사 한다.
     * @param checkIpList
     * @return
     */
    public boolean validateIp(List<String> checkIpList) {
        return this.validateByIp(checkIpList);
    }

    /**
     * client 유효성을 검사 한다.
     * @param ip
     * @param clientId
     * @return
     */
    public boolean validateClient(String clientId) {

        if (!StringCheck.isEmpty(clientId)) {
            return this.validateByClient(clientId);
        }

        return true;
    }

    /**
     * 회사 oid 유효성을 검사 한다.
     * @param oid
     * @return
     */
    public boolean validateCompanyOid(String oid) {

        if (!StringCheck.isEmpty(oid)) {
            if (!oid.trim().equals(companyOid)) {
                throw new CmException(CmErrorCode.LICENSE_INVALID);
            }
        }

        return true;
    }

    @Override
    public String toString() {
        return JsonUtil.objectToString(this);
    }
}
