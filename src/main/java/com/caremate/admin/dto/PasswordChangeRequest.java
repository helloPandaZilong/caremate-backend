package com.caremate.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 비밀번호 변경 요청 DTO.
 *
 * 현재 비밀번호 확인 → 새 비밀번호 설정의 2단계 검증을 거친다.
 * 새 비밀번호와 확인 비밀번호 일치 여부는 서비스 레이어에서 검증한다.
 */
public record PasswordChangeRequest(

        /** 현재 비밀번호 — BCrypt 대조에 사용 */
        @NotBlank(message = "현재 비밀번호를 입력해주세요.")
        String currentPassword,

        /** 새 비밀번호 (8~64자) */
        @NotBlank(message = "새 비밀번호를 입력해주세요.")
        @Size(min = 8, max = 64, message = "비밀번호는 8~64자여야 합니다.")
        String newPassword,

        /** 새 비밀번호 확인 — newPassword와 반드시 일치해야 함 */
        @NotBlank(message = "비밀번호 확인을 입력해주세요.")
        @Size(min=8, max=64)
        String newPasswordConfirm
) {}
