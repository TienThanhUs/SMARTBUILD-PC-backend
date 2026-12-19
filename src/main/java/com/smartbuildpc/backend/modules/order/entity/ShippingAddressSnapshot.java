package com.smartbuildpc.backend.modules.order.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.smartbuildpc.backend.modules.auth.entity.Address;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class ShippingAddressSnapshot implements Serializable {

    private String recipientName;
    private String phone;
    private String street;
    private String ward;
    private String district;
    private String city;

    public static ShippingAddressSnapshot from(Address address) {
        if (address == null) {
            return null;
        }
        return ShippingAddressSnapshot.builder()
                .recipientName(address.getRecipientName())
                .phone(address.getPhone())
                .street(address.getStreet())
                .ward(address.getWard())
                .district(address.getDistrict())
                .city(address.getCity())
                .build();
    }
}
