package com.smartbuildpc.backend.modules.auth.service;

import com.smartbuildpc.backend.common.exception.BusinessException;
import com.smartbuildpc.backend.common.exception.ErrorCode;
import com.smartbuildpc.backend.modules.auth.dto.UserProfileResponse;
import com.smartbuildpc.backend.modules.auth.entity.Address;
import com.smartbuildpc.backend.modules.auth.entity.Role;
import com.smartbuildpc.backend.modules.auth.entity.User;
import com.smartbuildpc.backend.modules.auth.repository.AddressRepository;
import com.smartbuildpc.backend.modules.auth.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private AddressRepository addressRepository;

    @InjectMocks
    private UserService userService;

    @Test
    @DisplayName("Happy: Lấy hồ sơ người dùng kèm danh sách địa chỉ thành công")
    void given_existingUser_whenGetProfile_thenReturnsProfileAndAddresses() {
        User user = User.builder()
                .id(1L)
                .fullName("Nguyễn Văn A")
                .email("user.a@example.com")
                .phone("0912345678")
                .role(Role.CUSTOMER)
                .isActive(true)
                .build();

        Address address = Address.builder()
                .id(10L)
                .user(user)
                .recipientName("Nguyễn Văn A")
                .phone("0912345678")
                .street("123 Nguyễn Văn Cừ")
                .ward("Phường 4")
                .district("Quận 5")
                .city("TP.HCM")
                .isDefault(true)
                .build();

        given(userRepository.findById(1L)).willReturn(Optional.of(user));
        given(addressRepository.findByUserIdOrderByIsDefaultDescIdAsc(1L)).willReturn(List.of(address));

        UserProfileResponse response = userService.getProfile(1L);

        assertThat(response.getUserProfile().getId()).isEqualTo(1L);
        assertThat(response.getUserProfile().getEmail()).isEqualTo("user.a@example.com");
        assertThat(response.getUserProfile().getRole()).isEqualTo("CUSTOMER");
        assertThat(response.getAddressList()).hasSize(1);
        assertThat(response.getAddressList().get(0).getCity()).isEqualTo("TP.HCM");
        assertThat(response.getAddressList().get(0).getIsDefault()).isTrue();
    }

    @Test
    @DisplayName("Lỗi: User không tồn tại trả về 404 RESOURCE_NOT_FOUND")
    void given_missingUser_whenGetProfile_thenThrowsNotFound() {
        given(userRepository.findById(999L)).willReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getProfile(999L))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo(ErrorCode.RESOURCE_NOT_FOUND));
    }
}
