package com.fresh.veggies.DTO;

import java.math.BigDecimal;

import lombok.Getter;

@Getter
public class CrateOptionDTO {

    private final String crateName;
    private final BigDecimal unitPrice;

    public CrateOptionDTO(String crateName, BigDecimal unitPrice) {
        this.crateName = crateName;
        this.unitPrice = unitPrice;
    }
}
