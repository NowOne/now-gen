-- 격리 H2에서만 실행한다. 비활성 대표와 일반 소속은 계산 결과가 NULL이다.
ALTER TABLE now_hr_group_user ADD COLUMN active_rep_user_oid VARCHAR(50)
    GENERATED ALWAYS AS (CASE WHEN org_yn = 'Y' AND item_status = 'ENABLED' THEN user_oid ELSE NULL END);
CREATE UNIQUE INDEX uk_now_hr_group_user_active_rep ON now_hr_group_user(active_rep_user_oid);
