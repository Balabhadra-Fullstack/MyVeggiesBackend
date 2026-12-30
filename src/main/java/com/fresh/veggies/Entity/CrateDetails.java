package com.fresh.veggies.Entity;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
public class CrateDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long cid;

    @ManyToOne
    @JoinColumn(name = "c_id", nullable = false)
    @JsonIgnore
    private CrateEntry crateEntry;

    // which vegetable this crate line belongs to (nullable so old rows stay valid)
    @ManyToOne
    @JoinColumn(name = "vegetable_id")
    @JsonIgnore
    private Vegetable vegetable;

    @NotBlank(message = "Crate name is required")
    private String cratename;

    @NotNull
    @Positive
    private BigDecimal quantity;

    @NotNull
    @PositiveOrZero
    private BigDecimal unitprice;

    private BigDecimal totalAmount;

    // always stored in uppercase so NCM / ncm / " ncm " are the same crate
    public void setCratename(String cratename) {
        this.cratename = cratename == null ? null : cratename.trim().toUpperCase();
    }
}