package com.smartbuildpc.backend.modules.address.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class AddressRequest {

    @NotBlank(message = "Tên người nhận không được để trống")
    @Size(max = 100, message = "Tên người nhận tối đa 100 ký tự")
    private String recipientName;

    @NotBlank(message = "Số điện thoại không được để trống")
    @Pattern(regexp = "^(0|\\+84)[0-9]{9}$", message = "Số điện thoại không hợp lệ (phải bắt đầu bằng 0 hoặc +84 và gồm 10 số)")
    private String phone;

    @NotBlank(message = "Địa chỉ đường/số nhà không được để trống")
    @Size(max = 255, message = "Địa chỉ đường/số nhà tối đa 255 ký tự")
    private String street;

    @Size(max = 100, message = "Phường/Xã tối đa 100 ký tự")
    private String ward;

    @Size(max = 100, message = "Quận/Huyện tối đa 100 ký tự")
    private String district;

    @NotBlank(message = "Tỉnh/Thành phố không được để trống")
    @Size(max = 100, message = "Tỉnh/Thành phố tối đa 100 ký tự")
    private String city;

    private Boolean isDefault;

    public void setRecipientName(String recipientName) {
        this.recipientName = recipientName != null ? recipientName.trim() : null;
    }

    public void setPhone(String phone) {
        this.phone = phone != null ? phone.trim() : null;
    }

    public void setStreet(String street) {
        this.street = street != null ? street.trim() : null;
    }

    public void setWard(String ward) {
        this.ward = ward != null && !ward.isBlank() ? ward.trim() : null;
    }

    public void setDistrict(String district) {
        this.district = district != null && !district.isBlank() ? district.trim() : null;
    }

    public void setCity(String city) {
        this.city = city != null ? city.trim() : null;
    }
}
