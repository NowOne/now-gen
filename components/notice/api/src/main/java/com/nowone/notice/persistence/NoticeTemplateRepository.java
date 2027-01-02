package com.nowone.notice.persistence;

import com.nowone.cm.service.NoticeTemplates.*;
import java.util.Optional;

public interface NoticeTemplateRepository {
    /** 저장한 회사 양식이 없으면 0을 반환한다. */
    int latest(String company, Key key);
    /** 해당 회사와 양식 키에 속한 한 버전만 조회한다. */
    Optional<Text> find(String company, Key key, int version);
    /** 기존 버전을 보존하고 새 버전만 추가한다. */
    void insert(String company, Key key, int version, Text text);
}
