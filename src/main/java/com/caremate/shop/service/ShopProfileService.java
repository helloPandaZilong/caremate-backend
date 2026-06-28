package com.caremate.shop.service;

import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.global.security.AuthUtil;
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
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ShopProfileService {

    private final RepairShopRepository repairShopRepository;
    private final ShopOperatingHoursRepository operatingHoursRepository;
    private final AuthUtil authUtil;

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

        BigDecimal lat = request.latitude() != null ? BigDecimal.valueOf(request.latitude()) : shop.getLatitude();
        BigDecimal lng = request.longitude() != null ? BigDecimal.valueOf(request.longitude()) : shop.getLongitude();

        shop.updateProfile(request.shopName(), request.address(), lat, lng, request.phone());

        RepairShop saved = repairShopRepository.save(shop);
        return toProfileResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<OperatingHoursResponse> getOperatingHours() {
        RepairShop shop = getCurrentShop();
        List<ShopOperatingHours> hours =
                operatingHoursRepository.findAllByRepairShopIdOrderByDayOfWeekAsc(shop.getId());
        return hours.stream()
                .map(OperatingHoursResponse::from)
                .collect(Collectors.toList());
    }

    @Transactional
    public List<OperatingHoursResponse> updateOperatingHours(OperatingHoursUpdateRequest request) {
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
        return saved.stream()
                .map(OperatingHoursResponse::from)
                .collect(Collectors.toList());
    }

    private LocalTime parseTimeOrNull(boolean isClosed, String value) {
        if (isClosed || value == null || value.isBlank()) {
            return null;
        }
        return LocalTime.parse(value);
    }

    private ShopProfileResponse toProfileResponse(RepairShop shop) {
        return new ShopProfileResponse(
                shop.getId(),
                shop.getBusinessNumber(),
                shop.getShopName(),
                shop.getAddress(),
                shop.getLatitude(),
                shop.getLongitude(),
                shop.getPhone(),
                shop.getStatus()
        );
    }
}
