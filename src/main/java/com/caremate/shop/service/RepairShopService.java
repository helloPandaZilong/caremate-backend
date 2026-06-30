package com.caremate.shop.service;

import com.caremate.global.exception.BusinessException;
import com.caremate.global.exception.ErrorCode;
import com.caremate.shop.dto.OperatingHoursResponse;
import com.caremate.shop.dto.RepairShopResponse;
import com.caremate.shop.entity.RepairShop;
import com.caremate.shop.entity.ShopOperatingHours;
import com.caremate.shop.repository.RepairShopRepository;
import com.caremate.shop.repository.ShopOperatingHoursRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RepairShopService {

    private final RepairShopRepository repairShopRepository;
    private final ShopOperatingHoursRepository operatingHoursRepository;

    public List<RepairShopResponse> findAllActive() {
        return repairShopRepository.findAllByStatus(RepairShop.ShopStatus.ACTIVE).stream()
                .map(RepairShopResponse::from)
                .toList();
    }

    public RepairShopResponse findById(Long shopId) {
        RepairShop shop = getActiveShopOrThrow(shopId);
        return RepairShopResponse.from(shop);
    }

    public OperatingHoursResponse findOperatingHours(Long shopId) {
        getActiveShopOrThrow(shopId); // 존재 검증
        List<ShopOperatingHours> hours = operatingHoursRepository.findByRepairShopIdOrderByDayOfWeek(shopId);
        List<OperatingHoursResponse.OperatingHourItem> items = hours.stream()
                .map(h -> new OperatingHoursResponse.OperatingHourItem(
                        h.getDayOfWeek(),
                        h.getOpenTime() == null ? null : h.getOpenTime().toString(),
                        h.getCloseTime() == null ? null : h.getCloseTime().toString(),
                        Boolean.TRUE.equals(h.getIsClosed())
                ))
                .toList();
        return new OperatingHoursResponse(items);
    }

    /**
     * 방문 일시가 운영시간 내인지 검증 (접수 API에서 사용).
     */
    public void validateVisitTimeWithinOperatingHours(Long shopId, LocalDateTime visitAt) {
        // Java DayOfWeek: MON=1 ~ SUN=7, DB: 일=0 ~ 토=6
        DayOfWeek dow = visitAt.getDayOfWeek();
        int dbDayOfWeek = dow == DayOfWeek.SUNDAY ? 0 : dow.getValue();

        List<ShopOperatingHours> allHours = operatingHoursRepository.findByRepairShopIdOrderByDayOfWeek(shopId);
        ShopOperatingHours hours = allHours.stream()
                .filter(h -> h.getDayOfWeek() != null && h.getDayOfWeek() == dbDayOfWeek)
                .findFirst()
                .orElseThrow(() -> new BusinessException(ErrorCode.VALIDATION_ERROR,
                        "해당 요일의 운영시간이 정의되어 있지 않습니다: shopId=" + shopId + ", day=" + dbDayOfWeek));

        if (Boolean.TRUE.equals(hours.getIsClosed())) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR,
                    "선택하신 요일에는 영업하지 않습니다.");
        }
        LocalTime visit = visitAt.toLocalTime();
        if (hours.getOpenTime() == null || hours.getCloseTime() == null
                || visit.isBefore(hours.getOpenTime()) || !visit.isBefore(hours.getCloseTime())) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR,
                    "방문 시각이 운영시간[" + hours.getOpenTime() + " ~ " + hours.getCloseTime() + ")을 벗어났습니다.");
        }
    }

    public RepairShop getActiveShopOrThrow(Long shopId) {
        RepairShop shop = repairShopRepository.findById(shopId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND,
                        "수리점을 찾을 수 없습니다: " + shopId));
        if (!shop.isActive()) {
            throw new BusinessException(ErrorCode.RESOURCE_NOT_FOUND,
                    "활성 상태의 수리점이 아닙니다: " + shopId);
        }
        return shop;
    }
}
