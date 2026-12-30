package com.fresh.veggies.DTO;

import java.math.BigDecimal;

import lombok.Getter;
import lombok.Setter;
@Getter
@Setter
public class CrateResponseDTO {
    private String Customername;
    private BigDecimal CrateTaken;
    private BigDecimal CrateReturned;
    private BigDecimal CrateDue;
    private BigDecimal TotalCrateAmount;
    private BigDecimal TotalCrateReturnAmount;
    private BigDecimal CrateDueAmount;

    public CrateResponseDTO(
            String customername,
            BigDecimal crateTaken,
            BigDecimal crateReturned,
            BigDecimal crateDue,
            BigDecimal totalCrateAmount,
            BigDecimal totalCrateReturnAmount,
            BigDecimal crateDueAmount) {
        Customername = customername;
        CrateTaken = crateTaken;
        CrateReturned = crateReturned;
        CrateDue = crateDue;
        TotalCrateAmount = totalCrateAmount;
        TotalCrateReturnAmount = totalCrateReturnAmount;
        CrateDueAmount = crateDueAmount;
    }
    
}
