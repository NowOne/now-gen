package com.nowone.web.mvc.controller;

import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.service.CmAccessChecker;
import com.nowone.cm.service.JobScheduler;
import com.nowone.cm.service.LoggedInfoService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** 환경 설정 관리자가 로그인 회사에 등록된 작업만 조회하고 예약한다. */
@RestController
@ConditionalOnClass(name = "com.nowone.cm.scheduler.EmbeddedScheduler")
@ConditionalOnProperty(name = "now.scheduler.enabled", havingValue = "true")
@ConditionalOnProperty(name = "now.scheduler.company")
public class AdminScheduleController {
    private final LoggedInfoService loggedInfoService;
    private final CmAccessChecker cmAccessChecker;
    private final JobScheduler.Managed managed;

    public AdminScheduleController(
            @Qualifier("securityLoggedInfoService") LoggedInfoService loggedInfoService,
            CmAccessChecker cmAccessChecker,
            JobScheduler.Managed managed) {
        this.loggedInfoService = loggedInfoService;
        this.cmAccessChecker = cmAccessChecker;
        this.managed = managed;
    }

    private String company(HttpServletRequest request) {
        CmUserInfo actor = loggedInfoService.loginUser();
        if (actor == null || !StringUtils.hasText(actor.getOid()) || !StringUtils.hasText(actor.getCompOid()))
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        if (!request.isUserInRole("ADMIN") || !cmAccessChecker.check(actor.getOid(), "/adm/share-config"))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        return actor.getCompOid();
    }

    @GetMapping("/adm/api/scheduler/jobs")
    public ResponseEntity<List<JobScheduler.Entry>> list(HttpServletRequest request) {
        try {
            return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(managed.list(company(request)));
        } catch (SecurityException denied) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }

    @PutMapping("/adm/api/scheduler/jobs/{name}")
    public ResponseEntity<Void> schedule(
            HttpServletRequest request, @PathVariable("name") String name, @RequestBody Map<String, Object> input) {
        String company = company(request);
        // DTO 자동 변환이 미등록 속성을 버리거나 소수·문자열을 정수로 바꾸기 전에 원래 타입을 확인한다.
        if (!request.getParameterMap().isEmpty()
                || !input.keySet().equals(Set.of("delayMillis", "arguments"))
                || !(input.get("delayMillis") instanceof Integer delay)
                || !(input.get("arguments") instanceof Map<?, ?> arguments))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        Map<String, Integer> values = new HashMap<>();
        arguments.forEach((key, value) -> {
            if (!(key instanceof String field) || !(value instanceof Integer number))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
            values.put(field, number);
        });
        try {
            managed.schedule(company, name, new JobScheduler.Schedule(delay, values));
            return ResponseEntity.noContent().build();
        } catch (SecurityException denied) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        } catch (IllegalArgumentException invalid) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
    }
}
