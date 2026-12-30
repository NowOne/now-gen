package com.nowone.cm.dto;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Singular;
import lombok.experimental.SuperBuilder;

/**
 * 사용자 상세 정보  읽기만 가능
 * @author nowone
 *
 */
@Getter
@SuperBuilder(toBuilder = true)
@NoArgsConstructor(access = AccessLevel.PUBLIC)
@AllArgsConstructor(access = AccessLevel.PUBLIC)
public class CmUserInfo implements Serializable {
    private static final long serialVersionUID = 1L;

    private String oid;
    private String compOid;
    private String userId;
    private String userName;
    private String deptId;
    private String familyName;
    private String givenName;
    private String userEmail;

    @Builder.Default
    private boolean emailVerified = false;

    private String handPhone;

    @Builder.Default
    private boolean phoneNumberVerified = false;

    private String userType;
    private String picture;
    private String status;
    private long startTime;
    private long endTime;
    private String division;
    private String gpkiId;
    private String gender;
    private String birthdate;

    @Builder.Default
    private boolean adminYn = false;

    @Singular("role")
    private List<String> roleList;

    @Builder.Default
    private long passwordChangedTime = 0;

    @Builder.Default
    private long preLoginTime = 0;

    // 생성 시간 (로그인 시간)
    private long loginTime;

    // 추가 정보
    private String customInfo;

    /** 사용자 로케일 */
    private String userLocale;

    /** custom 정보 */
    private String firstStr;

    /** custon 정보 */
    private String secondStr;

    /** 사용자 선택 정보 */
    private String userOpt;

    @Singular("param")
    private Map<String, String> params;

    public String getParam(String key) {
        if (params == null) {
            return null;
        }

        return params.get(key);
    }

    public Map<String, String> getParams() {

        if (params == null || params.isEmpty()) {
            return new HashMap<>();
        }

        return new HashMap<>(params);
    }

    /**
     * 사용자 상태를 변경 시킨다.
     * @param status
     */
    public void changeStatus(String status) {
        this.status = status;
    }

    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();

        map.put("oid", this.oid);
        map.put("compOid", this.compOid);
        map.put("userId", this.userId);
        map.put("userName", this.userName);
        map.put("deptId", this.deptId);
        map.put("familyName", this.familyName);
        map.put("givenName", this.givenName);
        map.put("userEmail", this.userEmail);
        map.put("emailVerified", this.emailVerified);
        map.put("handPhone", this.handPhone);
        map.put("phoneNumberVerified", this.phoneNumberVerified);
        map.put("userType", this.userType);
        map.put("picture", this.picture);
        map.put("status", this.status);
        map.put("startTime", this.startTime);
        map.put("endTime", this.endTime);
        map.put("division", this.division);
        map.put("gpkiId", this.gpkiId);
        map.put("gender", this.gender);
        map.put("birthdate", this.birthdate);
        map.put("adminYn", this.adminYn);
        map.put("roleList", this.roleList != null ? new ArrayList<>(this.roleList) : null);
        map.put("passwordChangedTime", this.passwordChangedTime);
        map.put("preLoginTime", this.preLoginTime);
        map.put("loginTime", this.loginTime);
        map.put("customInfo", this.customInfo);
        map.put("userLocale", this.userLocale);
        map.put("firstStr", this.firstStr);
        map.put("secondStr", this.secondStr);
        map.put("userOpt", this.userOpt);
        map.put("params", getParams());

        return map;
    }
}
