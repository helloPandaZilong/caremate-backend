package com.caremate.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 관리자 기본 정보 수정 요청 DTO.
 *
 * 이메일은 로그인 식별자이므로 수정 불가.
 * 수정 가능한 항목: 이름, 전화번호.
 */
public record AdminProfileUpdateRequest(

        /** 변경할 이름 (1~50자) */
        @NotBlank(message = "이름은 필수입니다.")
        @Size(min = 1, max = 50, message = "이름은 1~50자 이내여야 합니다.")
        String name,

        /** 변경할 전화번호 — 형식: 010-0000-0000 또는 0N-000-0000 */
        @NotBlank(message = "전화번호는 필수입니다.")
        @Pattern(
                regexp = "^01[0-9]-?\\d{3,4}-?\\d{4}$|^0[2-9][0-9]?-?\\d{3,4}-?\\d{4}$",
                message = "올바른 전화번호 형식이 아닙니다."
        )
        String phoneNumber
) {}
