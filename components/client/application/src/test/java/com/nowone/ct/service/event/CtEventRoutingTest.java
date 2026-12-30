package com.nowone.ct.service.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.nowone.cm.event.abst.AbstractEvent;
import com.nowone.ct.cmm.dto.CtClient;
import com.nowone.ct.cmm.dto.CtClientUri;
import com.nowone.ct.cmm.dto.CtClientUser;
import java.util.ArrayList;
import org.junit.jupiter.api.Test;

class CtEventRoutingTest {

    /** 등록·변경·삭제 이력은 원본 이벤트를 한 번씩만 받는다. */
    @Test
    void recordsOnlySupportedActions() {
        var events = new ArrayList<AbstractEvent<?>>();
        var client = new CtClientEventListener(events::add);
        var add = new CtClient.Event("ADD");
        var edit = new CtClientUri.Event("EDIT");
        var remove = new CtClientUser.Event("REMOVE");

        client.on(add);
        new CtClientUriEventListener(events::add).on(edit);
        new CtClientUserEventListener(events::add).on(remove);
        client.on(new CtClient.Event("UNKNOWN"));
        client.on(new CtClient.Event((String) null));

        assertThat(events).containsExactly(add, edit, remove);
        assertThatThrownBy(() -> client.on(null)).isInstanceOf(NullPointerException.class);
    }
}
