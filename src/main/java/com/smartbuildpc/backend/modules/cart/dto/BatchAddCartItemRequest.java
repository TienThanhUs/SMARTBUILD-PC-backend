package com.smartbuildpc.backend.modules.cart.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class BatchAddCartItemRequest {

    @NotEmpty(message = "Danh sách linh kiện không được để trống")
    @Size(max = 20, message = "Tối đa 20 sản phẩm mỗi lần thêm")
    private List<@Valid AddCartItemRequest> items;
}
