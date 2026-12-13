package com.smartbuildpc.backend.modules.address.service;

import com.smartbuildpc.backend.common.exception.BusinessException;
import com.smartbuildpc.backend.common.exception.ErrorCode;
import com.smartbuildpc.backend.modules.address.dto.AddressRequest;
import com.smartbuildpc.backend.modules.address.dto.AddressResponse;
import com.smartbuildpc.backend.modules.address.repository.AddressRepository;
import com.smartbuildpc.backend.modules.auth.entity.Address;
import com.smartbuildpc.backend.modules.auth.entity.User;
import com.smartbuildpc.backend.modules.auth.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class AddressServiceTest {

    @Mock
    private AddressRepository addressRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private AddressService addressService;

    @Test
    @DisplayName("Tạo địa chỉ mặc định mới sẽ bỏ mặc định các địa chỉ cũ của user")
    void createAddress_withIsDefaultTrue_clearsExistingDefaults() {
        User user = User.builder().id(1L).fullName("Thiên").build();
        AddressRequest request = AddressRequest.builder()
                .recipientName("Trần Hồng Thiên")
                .phone("0912345678")
                .street("227 Nguyễn Văn Cừ")
                .ward("Phường 4")
                .district("Quận 5")
                .city("TP. Hồ Chí Minh")
                .isDefault(true)
                .build();

        given(userRepository.findById(1L)).willReturn(Optional.of(user));
        given(addressRepository.save(any(Address.class))).willAnswer(inv -> {
            Address a = inv.getArgument(0);
            a.setId(10L);
            return a;
        });

        AddressResponse response = addressService.createAddress(1L, request);

        verify(addressRepository).clearDefaultByUserId(1L);
        assertThat(response.getId()).isEqualTo(10L);
        assertThat(response.getIsDefault()).isTrue();
    }

    @Test
    @DisplayName("Đặt địa chỉ mặc định của user khác ném 403 FORBIDDEN")
    void setDefaultAddress_otherUserAddress_throwsForbidden() {
        User otherUser = User.builder().id(2L).build();
        Address address = Address.builder().id(50L).user(otherUser).isDefault(false).build();
        given(addressRepository.findById(50L)).willReturn(Optional.of(address));

        assertThatThrownBy(() -> addressService.setDefaultAddress(1L, 50L))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo(ErrorCode.FORBIDDEN));

        verify(addressRepository, never()).clearDefaultByUserId(any());
        verify(addressRepository, never()).save(any());
    }

    @Test
    @DisplayName("Xóa địa chỉ của user khác ném 403 FORBIDDEN")
    void deleteAddress_otherUserAddress_throwsForbidden() {
        User otherUser = User.builder().id(2L).build();
        Address address = Address.builder().id(50L).user(otherUser).build();
        given(addressRepository.findById(50L)).willReturn(Optional.of(address));

        assertThatThrownBy(() -> addressService.deleteAddress(1L, 50L))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode()).isEqualTo(ErrorCode.FORBIDDEN));

        verify(addressRepository, never()).delete(any());
    }
}
