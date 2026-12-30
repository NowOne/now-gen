package com.nowone.cm.service;

import java.util.Map;

/**
 * error 메세지 처리를 위한 서비스
 *
 * @author nowone
 *
 */
public interface ErrorMsgService {

    /**
     * Msg Type이 simple 여부
     * @return
     */
    boolean isSimple();

    /**
     * errorId가 simple 인지 여부
     * @param code
     * @return
     */
    boolean isSimple(String errorId);

    /**
     * errorId가 simple 인지 여부
     * @param errorId
     * @param dataMap
     * @return
     */
    boolean isSimple(String errorId, Map<String, Object> dataMap);

    /**
     * error를 던질지 안던질지 여부
     * @param errorId
     * @return
     */
    boolean isThrow(String errorId);
}
