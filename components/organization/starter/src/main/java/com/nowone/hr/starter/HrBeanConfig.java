package com.nowone.hr.starter;

import com.nowone.cm.cache.CmCache;
import com.nowone.cm.cache.CmSolidCache;
import com.nowone.cm.dto.validator.CmValidator;
import com.nowone.cm.dto.validator.ValidTarget;
import com.nowone.cm.event.EventHistoryService;
import com.nowone.cm.event.EventPublisher;
import com.nowone.hr.cmm.dto.HrGroup;
import com.nowone.hr.cmm.dto.HrGroupMeta;
import com.nowone.hr.cmm.dto.HrGroupUser;
import com.nowone.hr.cmm.dto.HrUser;
import com.nowone.hr.cmm.dto.HrUserMeta;
import com.nowone.hr.persistence.HrGroupRepository;
import com.nowone.hr.persistence.HrGroupUserRepository;
import com.nowone.hr.persistence.HrUserRepository;
import com.nowone.hr.service.HrGroupService;
import com.nowone.hr.service.event.HrGroupEventListener;
import com.nowone.hr.service.event.HrGroupMetaEventListener;
import com.nowone.hr.service.event.HrGroupUserEventListener;
import com.nowone.hr.service.event.HrGroupUserHistoryStore;
import com.nowone.hr.service.event.HrUserEventListener;
import com.nowone.hr.service.event.HrUserMetaEventListener;
import com.nowone.hr.service.validator.HrGroupMetaValidator;
import com.nowone.hr.service.validator.HrGroupUserValidator;
import com.nowone.hr.service.validator.HrGroupValidator;
import com.nowone.hr.service.validator.HrUserMetaValidator;
import com.nowone.hr.service.validator.HrUserValidator;
import com.nowone.share.inter.ShareEventHistoryInterService;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class HrBeanConfig {

    /** 소속 이력을 한 경로로만 예약하고, 저장과 확인은 별도 트랜잭션 빈에 맡긴다. */
    @Bean
    protected HrGroupUserEventListener hrGroupUserEventListener(HrGroupUserHistoryStore hrGroupUserHistoryStore) {
        return new HrGroupUserEventListener(hrGroupUserHistoryStore);
    }

    @Bean
    protected HrUserEventListener hrUserEventListener(
            EventHistoryService eventHistoryService,
            EventPublisher eventPublisher,
            HrUserRepository hrUserRepository,
            @Qualifier("hrUserSolidCache") CmCache<HrUser.DTO> hrUserCache,
            @Qualifier("idToOidCache") CmCache<String> idToOidCache) {
        return new HrUserEventListener(
                eventHistoryService, eventPublisher, hrUserRepository, hrUserCache, idToOidCache);
    }

    @Bean
    protected HrUserMetaEventListener hrUserMetaEventListener(
            ShareEventHistoryInterService eventHistoryService,
            @Qualifier("hrUserSolidCache") CmCache<HrUser.DTO> hrUserCache) {
        return new HrUserMetaEventListener(eventHistoryService, hrUserCache);
    }

    @Bean
    protected HrGroupEventListener hrGroupEventListener(
            HrGroupService hrGroupService,
            @Qualifier("stringSolidCache") CmSolidCache<String> stringSolidCache,
            ShareEventHistoryInterService eventHistoryService) {
        return new HrGroupEventListener(hrGroupService, stringSolidCache, eventHistoryService);
    }

    @Bean
    protected HrGroupMetaEventListener hrGroupMetaEventListener(
            HrGroupService hrGroupService,
            @Qualifier("stringSolidCache") CmSolidCache<String> stringSolidCache,
            ShareEventHistoryInterService eventHistoryService) {
        return new HrGroupMetaEventListener(hrGroupService, stringSolidCache, eventHistoryService);
    }

    @Bean
    protected CmValidator<ValidTarget<HrUser.DTO>> hrUserValidator() {
        return new HrUserValidator();
    }

    @Bean
    protected CmValidator<ValidTarget<HrGroup.DTO>> hrGroupValidator(
            HrGroupRepository groupRepository, HrGroupUserRepository groupUserRepository) {
        return new HrGroupValidator(groupRepository, groupUserRepository);
    }

    @Bean
    protected CmValidator<ValidTarget<HrUserMeta.DTO>> hrUserMetaValidator(HrGroupRepository hrGroupRepository) {
        return new HrUserMetaValidator(hrGroupRepository);
    }

    @Bean
    protected CmValidator<ValidTarget<HrGroupMeta.DTO>> hrGroupMetaValidator(HrGroupRepository hrGroupRepository) {
        return new HrGroupMetaValidator(hrGroupRepository);
    }

    @Bean
    protected CmValidator<ValidTarget<HrGroupUser.DTO>> hrGroupUserValidator(
            HrGroupRepository groupRepository, HrUserRepository userRepository) {
        return new HrGroupUserValidator(groupRepository, userRepository);
    }
}
