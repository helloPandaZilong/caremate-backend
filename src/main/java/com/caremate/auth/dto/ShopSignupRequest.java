package com.caremate.auth.dto;

import jakarta.validation.constraints.*;
import lombok.Getter;

@Getter
public class ShopSignupRequest {

    @NotBlank
    @Email
    @Size(max = 100)
    private String email;

    @NotBlank
    @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{8,64}$",
            message = "비밀번호 형식이 올바르지 않습니다.")
    private String password;

    @NotBlank @Size(max = 50)
    private String name; //수리점명

    @NotBlank
    @Pattern(regexp = "^0\\d{1,2}-?\\d{3,4}-?\\d{4}$", message = "연락처 형식이 올바르지 않습니다.")
    private String phone;

    @NotBlank
    @Pattern(regexp = "^\\d{3}-\\d{2}-\\d{5}$", message = "사업자번호 형식은 000-00-00000 입니다.")
    private String businessNumber;

    @NotBlank @Size(max = 100)
    private String shopName;

    @NotBlank @Size(max = 255)
    private String address;

    @NotNull
    private Double latitude;

    @NotNull
    private Double longitude;

}
