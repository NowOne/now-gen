package com.nowone.hr.service;

/** 선택 설치하는 발송·본인 확인 제공자. 성공한 증명은 같은 트랜잭션의 assess에서 한 번만 사용한다. */
public interface HrContactVerification extends HrContactPolicy {
    /** 제한 횟수와 수신 주소를 검사하고 본인 확인 요청의 불투명한 참조를 반환한다. */
    String start(String company, String actor, Channel channel, String recipient);

    /** 요청을 해당 회사·계정·채널·주소에 대조하고 만료·재사용된 증명을 거부한다. */
    boolean confirm(String company, String actor, Channel channel, String recipient, String reference, String code);

    /** 해당 계정의 미사용 요청을 취소한다. */
    void cancel(String company, String actor, String reference);
}
