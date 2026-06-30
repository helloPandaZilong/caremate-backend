package com.caremate.customer.dto;

import com.caremate.member.entity.Member;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CustomerProfileResponse {
    private Long id;
    private String email;
    private String name;
    private String phoneNumber;

    public static CustomerProfileResponse from(Member m) {
        return CustomerProfileResponse.builder()
                .id(m.getId())
                .email(m.getEmail())
                .name(m.getName())
                .phoneNumber(m.getPhoneNumber())
                .build();
    }
}
