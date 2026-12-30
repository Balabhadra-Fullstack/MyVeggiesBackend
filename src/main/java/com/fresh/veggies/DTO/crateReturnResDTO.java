package com.fresh.veggies.DTO;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import lombok.Getter;
import lombok.Setter;

/**
 * crateReturnResDTO
 */
@Getter 
@Setter 
public class crateReturnResDTO {
 private Long id;
    private Long customerId;
    private String customerName;
    private LocalDate returnDate;
    private BigDecimal quantity;
    private List<crateEntryData> list; 
    private BigDecimal totalAmount;
}
