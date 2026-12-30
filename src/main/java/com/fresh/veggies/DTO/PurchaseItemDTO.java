package com.fresh.veggies.DTO;

import lombok.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
public class PurchaseItemDTO {

    @NotNull(message = "Vegetable id is required")
    @Positive(message = "Vegetable id must be positive")
    private Long vegetableId;

    @NotNull(message = "Purchase quantity is required")
    @Positive(message = "Purchase quantity must be greater than zero")
    private BigDecimal kg;
    @PositiveOrZero(message = "Pocket must be zero or greater")
     private BigDecimal pocket;
    private String units;

    @NotNull(message = "Purchase price is required")
    @Positive(message = "Purchase price must be greater than zero")
    private BigDecimal purchasePrice;

    public PurchaseItemDTO(Long vegetableId, BigDecimal kg, BigDecimal pocket, BigDecimal purchasePrice) {
        this.vegetableId = vegetableId;
        this.kg = kg;
        this.pocket = pocket;
        this.purchasePrice = purchasePrice;
    }
}