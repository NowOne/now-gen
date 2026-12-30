package com.nowone.cm.data.jpa.entity;

import com.nowone.cm.constant.CmConst;
import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import jakarta.validation.constraints.NotNull;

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
public abstract class AbstractEntity extends AbstractEditEntity {

    private static final long serialVersionUID = 1L;

    /** 사용여부 */
    @NotNull
    @Column(name = "item_status", length = 20)
    protected String itemStatus = CmConst.ItemStatus.ENABLED;

    /** 삭제자  */
    @Column(name = "delete_user", length = 50)
    protected String deleteUser;

    /** 삭제 시간 */
    @Column(name = "delete_time")
    protected Long deleteTime;

    public String getItemStatus() {
        return itemStatus;
    }

    public void setItemStatus(String itemStatus) {
        if (CmConst.ItemStatus.isExist(itemStatus)) {
            this.itemStatus = itemStatus;
        }
    }

    public String getDeleteUser() {
        return deleteUser;
    }

    public void setDeleteUser(String deleteUser) {
        this.deleteUser = deleteUser;
    }

    public Long getDeleteTime() {
        return deleteTime;
    }

    public void setDeleteTime(Long deleteTime) {
        this.deleteTime = deleteTime;
    }
}
