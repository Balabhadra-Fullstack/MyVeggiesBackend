package com.fresh.veggies.Controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.fresh.veggies.Services.SupplierLedgerService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;

@RestController
@RequestMapping("/api/ledger/suppliers")
@SecurityRequirement(name = "bearerAuth")
public class SupplierLedgerController {

    private final SupplierLedgerService supplierLedgerService;

    public SupplierLedgerController(SupplierLedgerService supplierLedgerService) {
        this.supplierLedgerService = supplierLedgerService;
    }

    @GetMapping("/{supplierId}/pdf")
    public ResponseEntity<byte[]> downloadSupplierLedger(
            @PathVariable Long supplierId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        validateDateRange(startDate, endDate);

        byte[] pdf = supplierLedgerService.generateSupplierLedgerPdf(supplierId, startDate, endDate);
        return pdfResponse(supplierId, "ledger", pdf);
    }

    @GetMapping("/{supplierId}/commission/pdf")
    public ResponseEntity<byte[]> downloadSupplierCommissionLedger(
            @PathVariable Long supplierId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        validateDateRange(startDate, endDate);

        byte[] pdf = supplierLedgerService.generateSupplierCommissionLedgerPdf(supplierId, startDate, endDate);
        return pdfResponse(supplierId, "commission-ledger", pdf);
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

    private ResponseEntity<byte[]> pdfResponse(Long supplierId, String statementName, byte[] pdf) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"supplier-" + supplierId + "-" + statementName + ".pdf\"")
                .body(pdf);
    }
}
