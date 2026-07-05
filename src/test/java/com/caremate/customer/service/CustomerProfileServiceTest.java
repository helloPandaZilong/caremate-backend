package com.caremate.customer.service;

import com.caremate.customer.dto.CustomerProfileResponse;
import com.caremate.customer.dto.CustomerProfileUpdateRequest;
import com.caremate.member.entity.Member;
import com.caremate.member.repository.MemberRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

@ExtendWith(MockitoExtension.class)
class CustomerProfileServiceTest {

    @InjectMocks
    private CustomerProfileService customerProfileService;

    @Mock
    private MemberRepository memberRepository;

    @Test
    @DisplayName("소셜 가입자 온보딩 — 빈 전화번호가 실제 값으로 저장된다")
    void updateProfile_fillsEmptyPhoneNumber() throws Exception {
        // [Given] Google 소셜 가입 직후처럼 phoneNumber가 빈 문자열인 실제 Member 인스턴스
        Member member = Member.createGoogleCustomer(
                "customer@gmail.com", "encodedPw", "홍길동", "google-sub-123");
        setId(member, 1L);

        given(memberRepository.findById(1L)).willReturn(Optional.of(member));

        CustomerProfileUpdateRequest req = new CustomerProfileUpdateRequest();
        setField(req, "name", "홍길동");
        setField(req, "phoneNumber", "010-1234-5678");

        // [When]
        CustomerProfileResponse response = customerProfileService.updateProfile(1L, req);

        // [Then] 엔티티의 실제 상태가 변경되었고, 응답 DTO에도 반영된다
        assertThat(member.getPhoneNumber()).isEqualTo("010-1234-5678");
        assertThat(response.getPhoneNumber()).isEqualTo("010-1234-5678");
    }

    private void setId(Member member, Long id) throws Exception {
        Field field = Member.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(member, id);
    }

    private void setField(Object target, String fieldName, String value) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }
}
