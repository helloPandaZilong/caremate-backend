package com.caremate.auth.controller;

import com.caremate.auth.dto.AddressResult;
import com.caremate.auth.service.AddressService;
import com.caremate.global.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 주소 검색 프록시 컨트롤러.
 *
 * 프론트엔드에서 카카오 Local REST API를 직접 호출하면 API 키가 브라우저에 노출되므로,
 * 백엔드가 중간에서 카카오 API를 호출하고 결과를 전달하는 프록시 역할을 한다.
 *
 * 회원가입 플로우에서 사용하므로 SecurityConfig에 /api/address/** 공개 허용 필요.
 */
@RestController
@RequestMapping("/api/address")
@RequiredArgsConstructor
public class AddressController {

    private final AddressService addressService;

    /**
     * GET /api/address/search?q=서울시 강남구 테헤란로 123
     * 카카오 Local 주소 검색 API 결과를 반환한다.
     */
    @GetMapping("/search")
    public ResponseEntity<ApiResponse<List<AddressResult>>> searchAddress(
            @RequestParam String q) {
        List<AddressResult> results = addressService.search(q);
        return ResponseEntity.ok(ApiResponse.success(results));
    }
}
