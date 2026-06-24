package com.caremate.notification.service;

/** SecurityContext에서 현재 로그인 memberId를 얻는 포트. */
public interface CurrentMemberProvider {

    Long currentMemberId();
}
