package com.nowone.web.mvc.spring.config;

import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.JdbcTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** E2eData가 소유한 H2에서만 합성 계정과 소속을 준비한다. */
final class Fixture {
    enum Account {
        ADMIN("sysuseroid"),
        MANAGER("e2eManager"),
        USER("e2eUser"),
        READ_ONLY("testoid"),
        DENIED("e2eDenied"),
        LOCKED("e2eLocked"),
        LEAVE("e2eLeave"),
        RETIRED("e2eOut"),
        EXPIRED("e2eExpired"),
        OTHER_COMPANY("e2eCompanyB");

        private final String oid;

        Account(String oid) {
            this.oid = oid;
        }
    }

    record User(String oid, String login, String company) {}

    private final E2eData data;
    private final JdbcTemplate jdbc;
    private final TransactionTemplate transaction;

    Fixture(E2eData data) {
        this.data = data;
        jdbc = data.jdbc();
        transaction = new TransactionTemplate(new JdbcTransactionManager(jdbc.getDataSource()));
    }

    /** 상태 계정용 SQL을 생략한 경우 다른 계정으로 대체하지 않는다. */
    User account(Account account) {
        if (account == Account.MANAGER || account == Account.USER) {
            if (jdbc.queryForObject("select count(*) from now_login_user_info where oid=?", Integer.class, account.oid)
                    == 0) {
                return user().as(account).build();
            }
        }
        return jdbc.queryForObject(
                "select oid,user_id,comp_oid from now_login_user_info where oid=?",
                (rs, i) -> new User(rs.getString(1), rs.getString(2), rs.getString(3)),
                account.oid);
    }

    /** 상태 검증용 계정은 비밀번호 초기화로 상태가 바뀌지 않게 한다. */
    String password(Account account) {
        return switch (account) {
            case LOCKED, EXPIRED, LEAVE, RETIRED -> throw new IllegalArgumentException("상태 계정 초기화 금지");
            default -> {
                User user = account(account);
                yield data.password(user.company(), user.oid());
            }
        };
    }

    UserBuilder user() {
        return new UserBuilder();
    }

    final class UserBuilder {
        private String id = "fx" + UUID.randomUUID().toString().replace("-", "").substring(0, 14);
        private String department;
        private String role;
        private boolean manager;

        private UserBuilder as(Account account) {
            id = account.oid;
            manager = account == Account.MANAGER;
            return this;
        }

        UserBuilder department(String oid) {
            department = oid;
            return this;
        }

        UserBuilder role(String roleId) {
            role = roleId;
            return this;
        }

        /** 잘못된 부서나 역할을 지정하면 계정과 HR 데이터도 함께 취소한다. */
        User build() {
            return transaction.execute(status -> {
                jdbc.update("""
                        insert into now_login_user_info
                            (oid,comp_oid,user_id,login_start_time,login_end_time,pass_word,password_salt,
                             login_status,locked_yn,logged_count,pass_changed_time,two_factor_yn,item_status,
                             insert_user,insert_time,update_user,update_time)
                        select ?,comp_oid,?,0,0,random_uuid(),random_uuid(),'ACTIVE','N',0,pass_changed_time,
                               'N','ENABLED',insert_user,insert_time,update_user,update_time
                        from now_login_user_info where oid='testoid'
                        """, id, id);
                int users = jdbc.update("""
                        insert into now_hr_user (oid,user_id,user_status,user_division,dept_oid,email_vf_yn,
                            user_name,phone_vf_yn,user_locale,item_status,insert_user,insert_time,update_user,update_time)
                        select ?,?,'ACTIVE','STAFF',?,'N',?,'N','ko','ENABLED',insert_user,insert_time,update_user,update_time
                        from now_hr_user where oid='testoid'
                        """, id, id, department, id);
                if (users != 1) throw new IllegalStateException("HR 시나리오가 필요합니다");
                if (department != null) {
                    int links = jdbc.update("""
                            insert into now_hr_group_user
                                (oid,group_oid,user_oid,job_oid,org_yn,sort_order,join_time,start_time,end_time,
                                 item_status,insert_user,insert_time,update_user,update_time)
                            select ?,oid,?,'joboid01','Y',0,1700000000000,1700000000000,4102441199000,
                                   'ENABLED',insert_user,insert_time,update_user,update_time
                            from now_hr_group where oid=? and group_type='DEPT' and item_status='ENABLED'
                            """, id, id, department);
                    if (links != 1) throw new IllegalArgumentException("사용 가능한 부서가 필요합니다");
                }
                if (role != null) {
                    int roles = jdbc.update("""
                            insert into now_am_role_subject
                                (oid,role_oid,subject_type,subject_oid,subject_name,start_time,end_time,
                                 insert_user,insert_time,update_user,update_time)
                            select ?,oid,'USER',?,?,0,4102441199000,insert_user,insert_time,update_user,update_time
                            from now_am_role where role_id=? and item_status='ENABLED'
                            """, id, id, id, role);
                    if (roles != 1) throw new IllegalArgumentException("사용 가능한 역할이 필요합니다");
                }
                if (manager) {
                    jdbc.update("""
                            insert into now_am_perm_subject
                                (oid,perm_oid,subject_type,effect_type,subject_oid,subject_name,cascade_yn,cond_count,
                                 start_time,end_time,insert_user,insert_time,update_user,update_time)
                            values (?, 'permoid_cms_screen','USER','ALLOW',?,'CMS 관리자','N',0,
                                    0,4102441199000,'sysuseroid',1700000000000,'sysuseroid',1700000000000)
                            """, id, id);
                }
                return new User(id, id, "corpcompany0001");
            });
        }
    }
}
