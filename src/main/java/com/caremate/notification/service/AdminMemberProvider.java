package com.caremate.notification.service;

import java.util.List;

/** 관리자 알림 수신자 조회 포트. 1번 관리자 파트에서 실제 구현체를 제공한다. */
public interface AdminMemberProvider {

    List<Long> findActiveAdminMemberIds();
}
