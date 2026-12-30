package com.fresh.veggies.DTO;

import java.math.BigDecimal;
import java.util.List;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
@Getter
@Setter
@NoArgsConstructor
public class SaleItemResDTO {
   private Long vegetableId;
   private String vegetableName;
   private String vegetableNameInOdia;
private BigDecimal kg;
private BigDecimal pocket;
private String units;
private BigDecimal salePrice;
private BigDecimal totalAmount;
private List<crateRes> crateEntryDetails;     // null when this vegetable has no crates

   public SaleItemResDTO(Long vegetableId, String vegetableName, BigDecimal kg, BigDecimal pocket, BigDecimal salePrice, BigDecimal totalAmount,String vegetableNameInOdia,String units) {
      this.vegetableId = vegetableId;
      this.vegetableName = vegetableName;
      this.vegetableNameInOdia= vegetableNameInOdia;
      this.kg = kg;
      this.pocket = pocket;
      this.salePrice = salePrice;
      this.totalAmount = totalAmount;
      this.units=units;
   }
}
