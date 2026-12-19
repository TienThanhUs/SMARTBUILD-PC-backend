package com.smartbuildpc.backend.modules.address.controller;

import com.smartbuildpc.backend.modules.address.dto.AddressRequest;
import com.smartbuildpc.backend.modules.address.dto.AddressResponse;
import com.smartbuildpc.backend.modules.address.service.AddressService;
import com.smartbuildpc.backend.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/addresses")
@RequiredArgsConstructor
@Tag(name = "Address Book", description = "API sổ địa chỉ giao hàng của người dùng")
public class AddressController {

    private final AddressService addressService;

    @GetMapping
    @Operation(summary = "Lấy danh sách địa chỉ của người dùng hiện tại")
    public ResponseEntity<List<AddressResponse>> getMyAddresses(
            @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(addressService.getMyAddresses(principal.getId()));
    }

    @PostMapping
    @Operation(summary = "Thêm địa chỉ giao hàng mới")
    public ResponseEntity<AddressResponse> createAddress(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody AddressRequest request
    ) {
        AddressResponse created = addressService.createAddress(principal.getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Cập nhật thông tin địa chỉ giao hàng")
    public ResponseEntity<AddressResponse> updateAddress(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody AddressRequest request
    ) {
        return ResponseEntity.ok(addressService.updateAddress(principal.getId(), id, request));
    }

    @PutMapping("/{id}/default")
    @Operation(summary = "Đặt địa chỉ làm mặc định (tối đa 1 địa chỉ mặc định/user)")
    public ResponseEntity<AddressResponse> setDefaultAddress(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(addressService.setDefaultAddress(principal.getId(), id));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Xóa địa chỉ giao hàng")
    public ResponseEntity<Void> deleteAddress(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id
    ) {
        addressService.deleteAddress(principal.getId(), id);
        return ResponseEntity.noContent().build();
    }
}
