package com.nowone.web.mvc.spring.config;

import com.google.gson.Gson;
import com.nowone.approval.inter.ApprovalPlan;
import com.nowone.approval.inter.ApprovalService.*;
import com.nowone.cm.dto.CmUserInfo;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;

/** 브라우저 전용 H2 업무다. 별도 업무 모듈 없이 원본, 결정, 실행을 함께 확인한다. */
final class ApprovalBrowserTestAction implements Action<String> {
    private final JdbcTemplate jdbcTemplate;

    ApprovalBrowserTestAction(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    void seed() {
        Gson gson = new Gson();
        jdbcTemplate.update("""
                insert into now_corp_schema (oid,comp_oid,schema_id,schema_title,sort_order,item_status,insert_user,insert_time,update_user,update_time)
                values ('approvalSchema','corpcompany0001','PUBLIC','결재 시험',1,'ENABLED','sysuseroid',1,'sysuseroid',1)
                """);
        jdbcTemplate.execute("create table sample_document (applied int not null)");
        jdbcTemplate.update("insert into sample_document values (0)");
        jdbcTemplate.update("""
                insert into now_approval_request (oid,action_name,target_oid,base_version,active_slot,original_reviewer,edit_locked,
                rule_snapshot,rule_version,requester_oid,request_key,requested_at,approval_status,request_version)
                values ('sampleApproval','TEST.DOCUMENT','doc','1','OPEN:','sysuseroid',true,?,'1','testoid','req',1,'PENDING',0)
                """, gson.toJson(ApprovalPlan.single("sysuseroid")));
        jdbcTemplate.update("""
                insert into now_approval_step(oid,request_oid,step_no,approval_rule,required_count,rejection_rule,step_status)
                values ('step1','sampleApproval',1,'ONE',1,'ONE','PENDING')
                """);
        jdbcTemplate.update("""
                insert into now_approval_reviewer(oid,step_oid,user_oid,assignment_status,assigned_at,candidate_sources)
                values ('reviewer1','step1','sysuseroid','PENDING',1,?)
                """, gson.toJson(List.of(ApprovalPlan.Candidate.user("sysuseroid"))));
        jdbcTemplate.update("""
                insert into now_approval_history(oid,request_oid,event_no,event_type,actor_oid,occurred_at,next_state)
                values ('history1','sampleApproval',1,'REQUESTED','testoid',1,'PENDING')
                """);
    }

    public ApprovalPlan defaults(String company) {
        return ApprovalPlan.single("sysuseroid");
    }

    public String name() {
        return "TEST.DOCUMENT";
    }

    public void checkScope(String company, String schema) {
        if (!"corpcompany0001".equals(company) || !"PUBLIC".equals(schema)) throw new SecurityException();
    }

    public Subject prepare(CmUserInfo actor, String oid, String input) {
        throw new UnsupportedOperationException();
    }

    public boolean matches(String oid, String input) {
        return false;
    }

    public boolean canReview(String company, String reviewer) {
        return "sysuseroid".equals(reviewer);
    }

    public Preview preview(CmUserInfo actor, Reference ref) {
        return new Preview("문서 검토 요청", "시험 문서", null);
    }

    public void apply(String company, String requester, String oid, Subject subject) {
        if (!"sampleApproval".equals(oid) || !"testoid".equals(requester) || !"doc".equals(subject.target()))
            throw new SecurityException();
        jdbcTemplate.update("update sample_document set applied=applied+1");
    }
}
