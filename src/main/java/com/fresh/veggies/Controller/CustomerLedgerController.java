package com.fresh.veggies.Controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.fresh.veggies.Services.CustomerLedgerService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;

@RestController
@RequestMapping("/api/ledger/customers")
@SecurityRequirement(name = "bearerAuth")
public class CustomerLedgerController {

    private final CustomerLedgerService customerLedgerService;

    public CustomerLedgerController(CustomerLedgerService customerLedgerService) {
        this.customerLedgerService = customerLedgerService;
    }

    @GetMapping("/{customerId}/pdf")
    public ResponseEntity<byte[]> downloadCustomerLedger(
            @PathVariable Long customerId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        validateDateRange(startDate, endDate);

        byte[] pdf = customerLedgerService.generateCustomerLedgerPdf(customerId, startDate, endDate);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"customer-" + customerId + "-ledger.pdf\"")
                .body(pdf);
    }

    @GetMapping("/{customerId}/crates/pdf")
    public ResponseEntity<byte[]> downloadCustomerCrateLedger(
            @PathVariable Long customerId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        validateDateRange(startDate, endDate);

        byte[] pdf = customerLedgerService.generateCustomerCrateLedgerPdf(customerId, startDate, endDate);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"customer-" + customerId + "-crate-ledger.pdf\"")
                .body(pdf);
    }

    private void validateDateRange(LocalDate startDate, LocalDate endDate) {
        if ((startDate == null) != (endDate == null)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "startDate and endDate must be provided together");
        }
        if (startDate != null && startDate.isAfter(endDate)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "startDate must be on or before endDate");
        }
    }
}
