package com.fresh.veggies.DTO;

import java.math.BigDecimal;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PurcahseItemResDTO {
    private String vegetableName;
    private String vegetableNameInOdia;
private BigDecimal kg;
private BigDecimal pocket;
private String units;
private BigDecimal purchasePrice;
private BigDecimal totalAmount;
}
