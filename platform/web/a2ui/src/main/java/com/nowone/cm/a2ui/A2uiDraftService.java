package com.nowone.cm.a2ui;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/** 편집 중의 입력만 다룬다. 업무 원본 저장과 공개 작업은 원래 업무 서비스를 사용한다. */
public interface A2uiDraftService {
    record Owner(String company, String client, String user) {}

    record Target(String page, String model, String oid, String version, String schema) {}

    record Draft(String id, long revision, Target target, Map<String, String> values) {}

    List<Draft> all(Owner owner) throws IOException;

    List<Draft> list(Owner owner, Target target) throws IOException;

    Draft save(Owner owner, Target target, String id, long revision, Map<String, String> values) throws IOException;

    Draft restore(Owner owner, Target target, String id, long revision) throws IOException;
}
