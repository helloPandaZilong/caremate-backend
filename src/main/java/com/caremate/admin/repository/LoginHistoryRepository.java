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

    /**
     * 특정 회원의 최근 접속 이력을 최대 20건 조회 (최신순).
     *
     * 관리자 마이페이지 보안 탭에서 "최근 접속 이력" 표시에 사용한다.
     *
     * @param memberId 조회할 회원 PK
     * @return 최근 20건의 접속 이력 (loginAt 내림차순)
     */
    List<LoginHistory> findTop20ByMemberIdOrderByLoginAtDesc(Long memberId);
}
