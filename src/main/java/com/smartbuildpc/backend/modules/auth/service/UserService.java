package com.smartbuildpc.backend.modules.auth.service;

import com.smartbuildpc.backend.common.exception.BusinessException;
import com.smartbuildpc.backend.common.exception.ErrorCode;
import com.smartbuildpc.backend.modules.auth.dto.AddressDto;
import com.smartbuildpc.backend.modules.auth.dto.UserInfoDto;
import com.smartbuildpc.backend.modules.auth.dto.UserProfileResponse;
import com.smartbuildpc.backend.modules.auth.entity.User;
import com.smartbuildpc.backend.modules.auth.repository.AddressRepository;
import com.smartbuildpc.backend.modules.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final AddressRepository addressRepository;

    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy người dùng"));

        List<AddressDto> addressList = addressRepository.findByUserIdOrderByIsDefaultDescIdAsc(userId).stream()
                .map(AddressDto::from)
                .toList();

        return UserProfileResponse.builder()
                .userProfile(UserInfoDto.from(user))
                .addressList(addressList)
                .build();
    }
}
