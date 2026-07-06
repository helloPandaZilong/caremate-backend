package com.caremate.shop.service;

import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.global.security.AuthUtil;
import com.caremate.member.entity.Member;
import com.caremate.member.repository.MemberRepository;
import com.caremate.shop.dto.OperatingHoursResponse;
import com.caremate.shop.dto.OperatingHoursUpdateRequest;
import com.caremate.shop.dto.ShopProfileResponse;
import com.caremate.shop.dto.ShopProfileUpdateRequest;
import com.caremate.shop.entity.RepairShop;
import com.caremate.shop.entity.ShopOperatingHours;
import com.caremate.shop.repository.RepairShopRepository;
import com.caremate.shop.repository.ShopOperatingHoursRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ShopProfileService {

    private final RepairShopRepository repairShopRepository;
    private final ShopOperatingHoursRepository operatingHoursRepository;
    private final MemberRepository memberRepository;
    private final AuthUtil authUtil;

    /** 현재 로그인한 수리점 계정의 RepairShop 엔티티 조회 (자점 데이터 접근 원칙의 기준점) */
    @Transactional(readOnly = true)
    public RepairShop getCurrentShop() {
        Long memberId = authUtil.getCurrentMemberId();
        return repairShopRepository.findByMemberId(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "수리점 정보를 찾을 수 없습니다."));
    }

    @Transactional(readOnly = true)
    public ShopProfileResponse getProfile() {
        return toProfileResponse(getCurrentShop());
    }

    @Transactional
    public ShopProfileResponse updateProfile(ShopProfileUpdateRequest request) {
        RepairShop shop = getCurrentShop();

        shop.updateProfile(
                request.shopName(),
                request.address(),
                request.latitude() != null ? BigDecimal.valueOf(request.latitude()) : shop.getLatitude(),
                request.longitude() != null ? BigDecimal.valueOf(request.longitude()) : shop.getLongitude(),
                request.phone(),
                request.brands()
        );

        // 대표자명(ownerName) → Member.name 업데이트
        if (request.ownerName() != null && !request.ownerName().isBlank()) {
            memberRepository.findById(shop.getMemberId()).ifPresent(member ->
                    member.updateProfile(request.ownerName(), member.getPhoneNumber())
            );
        }

        RepairShop saved = repairShopRepository.save(shop);
        return toProfileResponse(saved);
    }

    @Transactional(readOnly = true)
    public OperatingHoursResponse getOperatingHours() {
        RepairShop shop = getCurrentShop();
        List<ShopOperatingHours> hours =
                operatingHoursRepository.findByRepairShopIdOrderByDayOfWeek(shop.getId());
        return toOperatingHoursResponse(hours);
    }

    /**
     * 운영시간 전체 upsert.
     * UNIQUE(repair_shop_id, day_of_week) 제약 때문에 기존 행을 모두 삭제하고
     * 요청받은 7개 요일을 재삽입하는 방식으로 처리한다(요일 단위 부분 수정 X, 전체 교체).
     */
    @Transactional
    public OperatingHoursResponse updateOperatingHours(OperatingHoursUpdateRequest request) {
        RepairShop shop = getCurrentShop();

        operatingHoursRepository.deleteByRepairShopId(shop.getId());

        List<ShopOperatingHours> entities = request.hours().stream()
                .map(item -> ShopOperatingHours.builder()
                        .repairShopId(shop.getId())
                        .dayOfWeek(item.dayOfWeek())
                        .openTime(parseTimeOrNull(item.isClosed(), item.openTime()))
                        .closeTime(parseTimeOrNull(item.isClosed(), item.closeTime()))
                        .isClosed(item.isClosed())
                        .build())
                .sorted(Comparator.comparing(ShopOperatingHours::getDayOfWeek))
                .collect(Collectors.toList());

        List<ShopOperatingHours> saved = operatingHoursRepository.saveAll(entities);
        return toOperatingHoursResponse(saved);
    }

    private LocalTime parseTimeOrNull(boolean isClosed, String value) {
        if (isClosed || value == null || value.isBlank()) {
            return null;
        }
        return LocalTime.parse(value);
    }

    private ShopProfileResponse toProfileResponse(RepairShop shop) {
        Member member = memberRepository.findById(shop.getMemberId()).orElse(null);
        LocalDate joinedAt = member != null ? member.getCreatedAt().toLocalDate() : null;
        String email = member != null ? member.getEmail() : null;
        String ownerName = member != null ? member.getName() : null;
        return new ShopProfileResponse(
                shop.getId(),
                shop.getBusinessNumber(),
                shop.getShopName(),
                shop.getAddress(),
                shop.getLatitude(),
                shop.getLongitude(),
                shop.getPhone(),
                shop.getStatus().name(),
                joinedAt,
                email,
                ownerName,
                shop.getBrands()
        );
    }

    private OperatingHoursResponse toOperatingHoursResponse(List<ShopOperatingHours> hours) {
        List<OperatingHoursResponse.OperatingHourItem> items = hours.stream()
                .sorted(Comparator.comparing(ShopOperatingHours::getDayOfWeek))
                .map(h -> new OperatingHoursResponse.OperatingHourItem(
                        h.getDayOfWeek(),
                        h.getOpenTime() == null ? null : h.getOpenTime().toString(),
                        h.getCloseTime() == null ? null : h.getCloseTime().toString(),
                        Boolean.TRUE.equals(h.getIsClosed())
                ))
                .collect(Collectors.toList());
        return new OperatingHoursResponse(items);
    }
}
