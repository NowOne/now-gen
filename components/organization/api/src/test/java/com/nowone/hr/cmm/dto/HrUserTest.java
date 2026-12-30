package com.nowone.hr.cmm.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class HrUserTest {

    @Test
    void inputToDto_shouldPreserveSensitiveUserFieldsAsGiven() {
        HrUser.Input input = HrUser.Input.builder()
                .oid("user-oid-1")
                .userId("user-1")
                .userName("홍길동")
                .userEmail("hong@example.com")
                .userEmailEnc("enc-user-email")
                .handPhone("010-1234-5678")
                .handPhoneEnc("enc-hand-phone")
                .personalEmail("personal@example.com")
                .personalEmailEnc("enc-personal-email")
                .homePhone("02-1234-5678")
                .homePhoneEnc("enc-home-phone")
                .build();

        HrUser.DTO dto = input.toDTO();

        assertEquals("user-oid-1", dto.getOid());
        assertEquals("user-1", dto.getUserId());
        assertEquals("홍길동", dto.getUserName());
        assertEquals("hong@example.com", dto.getUserEmail());
        assertEquals("enc-user-email", dto.getUserEmailEnc());
        assertEquals("010-1234-5678", dto.getHandPhone());
        assertEquals("enc-hand-phone", dto.getHandPhoneEnc());
        assertEquals("personal@example.com", dto.getPersonalEmail());
        assertEquals("enc-personal-email", dto.getPersonalEmailEnc());
        assertEquals("02-1234-5678", dto.getHomePhone());
        assertEquals("enc-home-phone", dto.getHomePhoneEnc());
    }
}
