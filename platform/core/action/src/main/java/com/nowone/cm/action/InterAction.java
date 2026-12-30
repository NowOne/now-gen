package com.nowone.cm.action;

/**
 * 인터페이스 서비스 Action 계약.
 *
 * <p>{@link InterActionParam}을 입력으로 받아 {@link CmDataMap} 결과를 반환하는
 * {@link CmAction} specialization입니다. 허용되는 파라미터·{@code null} 처리·예외 코드 및
 * 반환값 정책은 구현체 계약을 따릅니다.</p>
 */
public interface InterAction extends CmAction<InterActionParam, CmDataMap> {}
