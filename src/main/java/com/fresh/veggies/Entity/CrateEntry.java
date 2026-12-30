package com.fresh.veggies.Entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
public class CrateEntry {
    @Id
    @GeneratedValue(strategy=GenerationType.IDENTITY)
 private Long id;
 @Valid
@OneToMany(mappedBy = "crateEntry", cascade = CascadeType.ALL, orphanRemoval = true)
 private  List<CrateDetails> cratedetails=new ArrayList<>();
 @NotNull(message = "Crate quantity is required")
 @Positive(message = "Crate quantity must be greater than zero")
 private BigDecimal quantity;
 @NotNull(message = "Entry date is required")
 private LocalDate entryDate;
 
 private BigDecimal totalAmount;
 @ManyToOne
 @JoinColumn(name= "customer_id", nullable = false)
 @NotNull(message = "Customer is required")
 private Customer customer;
 @OneToOne
 @JoinColumn(name = "sale_id", unique = true)
 @JsonIgnore
 private Sale sale;
}
