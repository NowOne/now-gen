package com.nowone.cm.action;

/**
 * {@link InterAction} 실행에 전달되는 입력 파라미터 모델입니다.
 *
 * <p>인터페이스 구분 이름({@code type})과 속성 맵({@code dataMap})을 보관하며,
 * 생성자에서 {@code null} 값을 별도로 거부하지 않으므로 허용 이름 및 {@code null} 필드
 * 검증·예외 코드 처리는 호출자 또는 {@link InterAction} 구현체 계약에 따릅니다.</p>
 */
public class InterActionParam {

    private final String type;

    private final CmDataMap dataMap;

    /**
     * 인터페이스 구분 이름과 속성 맵으로 {@code InterActionParam}을 생성한다.
     *
     * @param type 인터페이스 유형/이름({@code null} 또는 빈 문자열 허용 여부는 호출자·구현체 계약 따름)
     * @param dataMap 액션 처리에 사용할 속성 맵({@code null} 또는 빈 {@link CmDataMap} 가능)
     */
    public InterActionParam(String type, CmDataMap dataMap) {

        this.type = type;
        this.dataMap = dataMap;
    }

    /**
     * 설정된 인터페이스 유형/이름을 반환한다.
     *
     * @return 생성 시 전달된 {@code type} 값({@code null} 가능)
     */
    public String getType() {
        return this.type;
    }

    /**
     * 설정된 속성 맵을 반환한다.
     *
     * @return 생성 시 전달된 {@link CmDataMap} 인스턴스({@code null} 가능)
     */
    public CmDataMap getDataMap() {
        return this.dataMap;
    }
}
