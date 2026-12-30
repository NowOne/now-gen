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
import com.nowone.cm.util.StringCheck;

public class BandiLicense {

    /** 암호화 서비스 */
    private LicenseSign licenseSign;

    /** 원본 소스 */
    private String source;

    /** 발급한 라이센스 data 문자열 */
    private String licenseSource;

    /** 공개키 문자열 */
    private String publicKeyStr;

    /** licenseData를 검사 해서 유효한지 여부 */
    private boolean isValid = false;

    public static class Builder {

        private LicenseSign licenseSign;

        private String source;

        private String licenseSource;

        private String publicKeyStr;

        public Builder(LicenseSign licenseSign) {
            this.licenseSign = licenseSign;
        }

        public Builder licenseSign(LicenseSign licenseSign) {
            this.licenseSign = licenseSign;

            return this;
        }

        public Builder source(String source) {
            this.source = source;

            return this;
        }

        public Builder LicenseData(LicenseData licenseData) {
            this.source = licenseData.toString();

            return this;
        }

        public Builder licenseSource(String licenseSource) {
            this.licenseSource = licenseSource;

            return this;
        }

        public Builder publicKeyStr(String publicKeyStr) {
            this.publicKeyStr = publicKeyStr;

            return this;
        }

        public BandiLicense build() {
            return new BandiLicense(this);
        }
    }

    private BandiLicense(Builder builder) {
        this.licenseSign = builder.licenseSign;
        this.source = builder.source;
        this.licenseSource = builder.licenseSource;
        this.publicKeyStr = builder.publicKeyStr;
    }

    public static Builder builder(LicenseSign licenseSign) {
        return new Builder(licenseSign);
    }

    public boolean isValid() {
        return isValid;
    }

    public String getSource() {
        if (isValid) {
            // 유효 하면
            return this.source;
        }

        boolean result = validate();

        if (result) {
            return this.source;
        }

        return null;
    }

    public LicenseData getLicenseData() {
        if (isValid) {
            // 유효 하면
            return LicenseData.builder().source(this.source).build();
        }

        boolean result = validate();

        if (result) {
            return LicenseData.builder().source(this.source).build();
        }

        // license 파일이 유효하지 않습니다.
        throw new CmException(CmErrorCode.LICENSE_INVALID);
    }

    public String getLicenseSource() {
        return licenseSource;
    }

    public String generate() {
        if (StringCheck.isEmpty(source) || licenseSign == null) {
            return null;
        }

        return licenseSign.sign(source);
    }

    public boolean validate() {

        if (StringCheck.isEmpty(licenseSource) || licenseSign == null) {
            this.isValid = false;
            return false;
        }

        String[] values = licenseSource.split("[.]"); /* . 정규시 예약어 \\. */

        if (values == null || values.length != 3) {
            return false;
        }

        boolean result = licenseSign.verify(licenseSource, publicKeyStr);

        if (result) {
            this.isValid = true;
            this.source = Base64Util.base64ToString(values[0]);
        }

        return result;
    }
}
