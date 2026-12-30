package com.fresh.veggies.DTO;

import java.math.BigDecimal;

import lombok.Getter;
import lombok.Setter;
@Getter 
@Setter 
public class crateRes {
    private String crateName;
    private BigDecimal quantity;
    private BigDecimal unitprice;
    private BigDecimal total;
}
