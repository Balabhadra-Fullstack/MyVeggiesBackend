package com.fresh.veggies.DTO;

import java.math.BigDecimal;

import lombok.Getter;

@Getter
public class CustomerCrateBalanceDTO {

    private final String crateName;
    private final BigDecimal unitPrice;
    private final BigDecimal issuedQuantity;
    private final BigDecimal returnedQuantity;
    private final BigDecimal remainingQuantity;

    public CustomerCrateBalanceDTO(
            String crateName,
            BigDecimal unitPrice,
            BigDecimal issuedQuantity,
            BigDecimal returnedQuantity) {
        this.crateName = crateName;
        this.unitPrice = unitPrice;
        this.issuedQuantity = issuedQuantity;
        this.returnedQuantity = returnedQuantity;
        this.remainingQuantity = issuedQuantity.subtract(returnedQuantity);
    }
}
