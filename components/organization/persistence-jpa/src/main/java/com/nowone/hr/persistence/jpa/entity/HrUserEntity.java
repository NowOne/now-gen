/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-11-04 13:19:37
 */

package com.nowone.hr.persistence.jpa.entity;

import com.nowone.cm.data.jpa.entity.AbstractEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;

@Getter
@Setter
@EqualsAndHashCode(
        of = {"oid"},
        callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "now_hr_user")
@DynamicUpdate
public class HrUserEntity extends AbstractEntity {
    private static final long serialVersionUID = 1L;

    @Id
    @Size(min = 1, max = 50)
    @Column(name = "oid", length = 50, nullable = false)
    private String oid;

    @NotNull
    @Size(min = 1, max = 50)
    @Column(name = "user_id", length = 50, nullable = false)
    private String userId;

    @NotNull
    @Size(min = 1, max = 20)
    @Column(name = "user_status", length = 20, nullable = false)
    private String userStatus;

    @NotNull
    @Size(min = 1, max = 20)
    @Column(name = "user_division", length = 20, nullable = false)
    private String division;

    @Size(min = 0, max = 50)
    @Column(name = "dept_oid", length = 50, nullable = true)
    private String deptOid;

    @NotNull
    @Size(min = 1, max = 200)
    @Column(name = "user_name", length = 200, nullable = false)
    private String userName;

    @Size(min = 1, max = 30)
    @Column(name = "family_name", length = 30, nullable = true)
    private String familyName;

    @Size(min = 1, max = 30)
    @Column(name = "given_name", length = 30, nullable = true)
    private String givenName;

    @Size(min = 1, max = 30)
    @Column(name = "middle_name", length = 30, nullable = true)
    private String middleName;

    @Size(min = 1, max = 200)
    @Column(name = "user_alias", length = 200, nullable = true)
    private String userAlias;

    @Size(min = 1, max = 200)
    @Column(name = "user_email", length = 200, nullable = true)
    private String userEmail;

    @Size(min = 0, max = 500)
    @Column(name = "user_email_enc", length = 500, nullable = true)
    private String userEmailEnc;

    @Size(min = 0, max = 64)
    @Column(name = "user_email_hash", length = 65, nullable = true)
    private String userEmailHash;

    @NotNull
    @Size(min = 1, max = 1)
    @Column(name = "email_vf_yn", length = 1, nullable = false)
    private String emailVfYn;

    @Size(min = 0, max = 20)
    @Column(name = "hand_phone", length = 20, nullable = true)
    private String handPhone;

    @Size(min = 0, max = 100)
    @Column(name = "hand_phone_enc", length = 100, nullable = true)
    private String handPhoneEnc;

    @Size(min = 0, max = 64)
    @Column(name = "hand_phone_hash", length = 65, nullable = true)
    private String handPhoneHash;

    @NotNull
    @Size(min = 1, max = 1)
    @Column(name = "phone_vf_yn", length = 1, nullable = false)
    private String phoneVfYn;

    @Size(min = 1, max = 1)
    @Column(name = "user_gender", length = 1, nullable = true)
    private String userGender;

    @Size(max = 30)
    @Column(name = "birth_day", length = 30, nullable = true)
    private String birthDay;

    @Size(max = 200)
    @Column(name = "personal_email", length = 200, nullable = true)
    private String personalEmail;

    @Size(min = 0, max = 500)
    @Column(name = "personal_email_enc", length = 500, nullable = true)
    private String personalEmailEnc;

    @Size(min = 0, max = 64)
    @Column(name = "personal_email_hash", length = 65, nullable = true)
    private String personalEmailHash;

    @Size(max = 20)
    @Column(name = "home_phone", length = 20, nullable = true)
    private String homePhone;

    @Size(min = 0, max = 100)
    @Column(name = "home_phone_enc", length = 100, nullable = true)
    private String homePhoneEnc;

    @Size(min = 0, max = 64)
    @Column(name = "home_phone_hash", length = 65, nullable = true)
    private String homePhoneHash;

    @Size(min = 0, max = 50)
    @Column(name = "position_oid", length = 50, nullable = true)
    private String positionOid;

    @Size(min = 0, max = 50)
    @Column(name = "grade_oid", length = 50, nullable = true)
    private String gradeOid;

    @Size(min = 0, max = 50)
    @Column(name = "duty_oid", length = 50, nullable = true)
    private String dutyOid;

    @Size(max = 250)
    @Column(name = "user_picture", length = 250, nullable = true)
    private String userPicture;

    @Size(min = 1, max = 10)
    @Column(name = "user_locale", length = 10, nullable = true)
    private String userLocale;

    @Size(max = 250)
    @Column(name = "user_note", length = 250, nullable = true)
    private String userNote;

    @Size(min = 1, max = 1)
    @Column(name = "sync_yn", length = 1, nullable = true)
    private String syncYn;

    @Size(min = 0, max = 20)
    @Column(name = "sync_source", length = 20, nullable = true)
    private String syncSource;

    @Size(min = 0, max = 50)
    @Column(name = "del_user_id", length = 50, nullable = true)
    private String delUserId;

    @Size(min = 0, max = 250)
    @Column(name = "first_str", length = 250, nullable = true)
    private String firstStr;

    @Size(min = 0, max = 250)
    @Column(name = "second_str", length = 250, nullable = true)
    private String secondStr;

    @Size(min = 0, max = 250)
    @Column(name = "third_str", length = 250, nullable = true)
    private String thirdStr;

    /** 같은 시각에 연이어 저장해도 앞선 원본으로 다음 변경을 승인하지 않는다. */
    @PreUpdate
    @Override
    public void preUpdate() {
        Long previous = getUpdateTime();
        super.preUpdate();
        if (previous != null && getUpdateTime() <= previous) setUpdateTime(Math.incrementExact(previous));
    }
}
