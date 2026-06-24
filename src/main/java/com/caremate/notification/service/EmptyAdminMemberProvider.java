package com.caremate.notification.service;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@ConditionalOnMissingBean(AdminMemberProvider.class)
public class EmptyAdminMemberProvider implements AdminMemberProvider {

    @Override
    public List<Long> findActiveAdminMemberIds() {
        return List.of();
    }
}
