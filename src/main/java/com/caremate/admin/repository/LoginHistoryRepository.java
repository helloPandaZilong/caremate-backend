package com.caremate.admin.repository;

import com.caremate.admin.entity.LoginHistory;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

/**
 * LoginHistory MongoDB 리포지토리.
 *
 * MongoRepository를 상속하므로 별도 구현 없이
 * Spring Data가 런타임에 프록시 객체를 자동 생성한다.
 */
public interface LoginHistoryRepository extends MongoRepository<LoginHistory, String> {

    // 관리자 계정 접근 이력 조회
    List<LoginHistory> findTop10ByMemberIdOrderByLoginAtDesc(Long memberId);
}
