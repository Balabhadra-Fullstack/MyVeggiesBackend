package com.fresh.veggies.Controller;

import java.time.LocalDate;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.fresh.veggies.DTO.ApiResponse;
import com.fresh.veggies.DTO.supplierCommissionPaymentRequest;
import com.fresh.veggies.DTO.supplierCommissionPaymentResponse;
import com.fresh.veggies.Entity.SupplierCommissionPayment;
import com.fresh.veggies.Services.SupplierCommissionPaymentService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;

@RestController
@Validated
@RequestMapping("/api/supplier-commission-payments")
@SecurityRequirement(name = "bearerAuth")
public class SupplierCommissionPaymentController {

    private final SupplierCommissionPaymentService paymentService;

    public SupplierCommissionPaymentController(SupplierCommissionPaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/add")
    public ResponseEntity<ApiResponse<SupplierCommissionPayment>> addSupplierCommissionPayment(
            @Valid @RequestBody supplierCommissionPaymentRequest request) {
        SupplierCommissionPayment payment = paymentService.addSupplierCommissionPayment(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ApiResponse<>("Supplier commission payment added successfully", payment));
    }

    @GetMapping("/getall")
    public ResponseEntity<List<SupplierCommissionPayment>> getAllSupplierCommissionPayments() {
        return ResponseEntity.ok(paymentService.getAllSupplierCommissionPayments());
    }

    @GetMapping("/getall/paginated")
    public ResponseEntity<Page<supplierCommissionPaymentResponse>> getAllSupplierCommissionPaymentsPaginated(
            @Positive @RequestParam(defaultValue = "30") int size,
            @Min(0) @RequestParam(defaultValue = "0") int page) {
        Pageable pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(paymentService.getAllSupplierCommissionPayments(pageable));
    }

    @GetMapping("/get/{id}")
    public ResponseEntity<SupplierCommissionPayment> getSupplierCommissionPaymentById(@PathVariable Long id) {
        return ResponseEntity.ok(paymentService.getSupplierCommissionPaymentById(id));
    }

    @PutMapping("/update/{id}")
    public ResponseEntity<ApiResponse<supplierCommissionPaymentResponse>> updateSupplierCommissionPayment(
            @PathVariable Long id, @Valid @RequestBody supplierCommissionPaymentRequest request) {
        SupplierCommissionPayment payment = paymentService.updateSupplierCommissionPayment(id, request);
        return ResponseEntity.ok(new ApiResponse<>("Supplier commission payment updated successfully",
                paymentService.convertToDTO(payment)));
    }

    @DeleteMapping("/delete/{id}")
    public ResponseEntity<ApiResponse<String>> deleteSupplierCommissionPayment(@PathVariable Long id) {
        paymentService.deleteSupplierCommissionPayment(id);
        return ResponseEntity.ok(new ApiResponse<>("Supplier commission payment deleted successfully",
                "Supplier commission payment with id " + id + " has been deleted"));
    }

    @GetMapping("/last3/{supplierId}")
    public ResponseEntity<List<supplierCommissionPaymentResponse>> last3PaymentBySupplierId(
            @PathVariable Long supplierId) {
        return ResponseEntity.ok(paymentService.last3PaymentBySupplierId(supplierId));
    }

    @GetMapping("/getbysupplierid/{supplierId}")
    public ResponseEntity<Page<supplierCommissionPaymentResponse>> getSupplierCommissionPaymentsBySupplierId(
            @PathVariable Long supplierId,
            @RequestParam LocalDate startDate,
            @RequestParam LocalDate endDate,
            @Positive @RequestParam(defaultValue = "30") int size,
            @Min(0) @RequestParam(defaultValue = "0") int page) {
        Pageable pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(paymentService.getSupplierCommissionPaymentsBySupplierId(
                supplierId, pageable, startDate, endDate));
    }

    @GetMapping("/getbypaymentid/{paymentId}")
    public ResponseEntity<supplierCommissionPaymentResponse> getByPaymentId(@PathVariable Long paymentId) {
        return ResponseEntity.ok(paymentService.getByPaymentId(paymentId));
    }
}
