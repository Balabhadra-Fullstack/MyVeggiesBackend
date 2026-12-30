package com.fresh.veggies.DTO;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
@Getter
@Setter
@NoArgsConstructor
public class SaleItemRequest {
    @NotNull(message = "Vegetable id is required")
    @Positive(message = "Vegetable id must be positive")
    private Long vegetableId;

    @NotNull(message = "Sale quantity is required")
    @Positive(message = "Sale quantity must be greater than zero")
    private BigDecimal kg;

    @PositiveOrZero(message = "Pocket must be zero or greater")
    private BigDecimal pocket;
     @NotNull (message = "Sale Unit is required")
    private String units;
    @Valid 
   private List<crateEntryData> crateEntryDetails= new ArrayList<>();
    @NotNull(message = "Sale price is required")
    @Positive(message = "Sale price must be greater than zero")
    private BigDecimal salePrice;

    public SaleItemRequest(Long vegetableId, BigDecimal kg, BigDecimal pocket, BigDecimal salePrice) {
        this.vegetableId = vegetableId;
        this.kg = kg;
        this.pocket = pocket;
        this.salePrice = salePrice;
    }
}
