
package com.fresh.veggies.DTO;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class crateEntryData {

    @NotBlank(message = "Crate name is required")
    private String crateName;

    @NotNull(message = "Crate quantity is required")
    @Positive(message = "Crate quantity must be greater than zero")
    private BigDecimal quantity;

    @NotNull(message = "Crate unit price is required")
    @DecimalMin(value = "0.00", message = "Crate unit price cannot be negative")
    private BigDecimal unitPrice;

    @NotNull(message = "Crate total is required")
    @DecimalMin(value = "0.00", message = "Crate total cannot be negative")
    private BigDecimal total;
}
