package com.smartbuildpc.backend.modules.aibuilder.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.List;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CheckCompatibilityResponse {

    @JsonProperty("isCompatible")
    private boolean isCompatible;
    private List<String> warnings;
    private int totalWattage;
}
