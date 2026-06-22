package com.caremate.order.repository;

import com.caremate.order.entity.RepairOrder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RepairOrderRepository extends JpaRepository<RepairOrder, Long> {

    Page<RepairOrder> findAllByMemberIdOrderByCreatedAtDesc(Long memberId, Pageable pageable);

    Optional<RepairOrder> findByIdAndMemberId(Long id, Long memberId);

    /**
     * 보험 삭제 검증용 - 해당 회원의 "진행 중" 상태 주문 전부 조회.
     * insurance_snapshot JSON 내 policyId 포함 여부는 서비스에서 파싱하여 검사.
     */
    @Query("select o from RepairOrder o where o.memberId = :memberId and o.status in :statuses")
    List<RepairOrder> findInProgressByMember(@Param("memberId") Long memberId,
                                             @Param("statuses") java.util.Collection<String> statuses);

    boolean existsByOrderNo(String orderNo);
}
