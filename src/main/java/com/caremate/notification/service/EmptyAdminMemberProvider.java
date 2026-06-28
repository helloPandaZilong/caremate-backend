package com.caremate.notification.service;

import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class EmptyAdminMemberProvider implements AdminMemberProvider {

    @Override
    public List<Long> findActiveAdminMemberIds() {
        return List.of();
    }
}
