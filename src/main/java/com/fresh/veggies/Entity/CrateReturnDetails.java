package com.fresh.veggies.Entity;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
public class CrateReturnDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long crid;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "crate_return_id", nullable = false)
    @JsonIgnore
    private CrateReturnEntry crateReturn;

    private String cratename;
    private BigDecimal quantity;
    private BigDecimal unitamount;
    private BigDecimal totalAmount;

    // always uppercase, same rule as CrateDetails
    public void setCratename(String cratename) {
        this.cratename = cratename == null ? null : cratename.trim().toUpperCase();
    }
}