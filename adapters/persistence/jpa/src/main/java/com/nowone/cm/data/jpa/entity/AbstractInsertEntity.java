package com.nowone.cm.data.jpa.entity;

import com.nowone.cm.util.DateUtil;
import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import java.io.Serializable;

/**
 *
 * 모든 Entity가 상속 받는 추상 클래스
 *
 * @author nowone
 * @since 2019. 7. 01.
 * @version
 * @see
 *
 * [ Modification Information ]
 *
 */
@MappedSuperclass
public abstract class AbstractInsertEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 입력자 */
    @Column(name = "insert_user", length = 50)
    protected String insertUser;

    /** 생성 시간 */
    @Column(name = "insert_time")
    protected Long insertTime = DateUtil.currentTime();

    public String getInsertUser() {
        return insertUser;
    }

    public void setInsertUser(String insertUser) {
        this.insertUser = insertUser;
    }

    public Long getInsertTime() {
        return insertTime;
    }

    public void setInsertTime(Long insertTime) {
        this.insertTime = insertTime;
    }
}
