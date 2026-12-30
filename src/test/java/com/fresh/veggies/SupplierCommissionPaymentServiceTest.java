package com.fresh.veggies;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import com.fresh.veggies.DTO.supplierCommissionPaymentRequest;
import com.fresh.veggies.Entity.Supplier;
import com.fresh.veggies.Entity.SupplierCommissionPayment;
import com.fresh.veggies.Repository.SupplierCommissionPaymentRepo;
import com.fresh.veggies.Repository.SupplierRepo;
import com.fresh.veggies.Services.SupplierCommissionPaymentService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SupplierCommissionPaymentServiceTest {

    @Mock
    private SupplierCommissionPaymentRepo paymentRepository;

    @Mock
    private SupplierRepo supplierRepository;

    @InjectMocks
    private SupplierCommissionPaymentService paymentService;

    @Test
    void addSupplierCommissionPayment_savesSeparatePaymentLinkedToSupplier() {
        Supplier supplier = new Supplier();
        supplier.setId(7L);
        supplierCommissionPaymentRequest request = new supplierCommissionPaymentRequest();
        request.setId(7L);
        request.setPaymentamount(new BigDecimal("125.50"));
        request.setPaymentmethod("Cash");
        request.setPaymenttime(LocalDate.of(2026, 11, 26));

        when(supplierRepository.findById(7L)).thenReturn(Optional.of(supplier));
        when(paymentRepository.save(any(SupplierCommissionPayment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        paymentService.addSupplierCommissionPayment(request);

        ArgumentCaptor<SupplierCommissionPayment> paymentCaptor =
                ArgumentCaptor.forClass(SupplierCommissionPayment.class);
        verify(paymentRepository).save(paymentCaptor.capture());
        SupplierCommissionPayment savedPayment = paymentCaptor.getValue();
        assertSame(supplier, savedPayment.getSupplier());
        org.junit.jupiter.api.Assertions.assertEquals(new BigDecimal("125.50"), savedPayment.getPaymentAmount());
        org.junit.jupiter.api.Assertions.assertEquals("Cash", savedPayment.getPaymentMethod());
        org.junit.jupiter.api.Assertions.assertEquals(request.getPaymenttime(), savedPayment.getPaymentDateTime());
    }

    @Test
    void getAllSupplierCommissionPayments_returnsPagedResponses() {
        Supplier supplier = new Supplier();
        supplier.setId(7L);
        supplier.setName("Supplier One");
        SupplierCommissionPayment payment = new SupplierCommissionPayment(
                12L, supplier, new BigDecimal("125.50"), "Cash", LocalDate.of(2026, 11, 26));
        PageRequest pageable = PageRequest.of(0, 10);
        when(paymentRepository.findAllByOrderByPaymentDateTimeDescIdDesc(pageable))
                .thenReturn(new PageImpl<>(List.of(payment), pageable, 1));

        var result = paymentService.getAllSupplierCommissionPayments(pageable);

        org.junit.jupiter.api.Assertions.assertEquals(1, result.getTotalElements());
        org.junit.jupiter.api.Assertions.assertEquals(12L, result.getContent().get(0).getPaymentId());
        org.junit.jupiter.api.Assertions.assertEquals(7L, result.getContent().get(0).getSupplierId());
        org.junit.jupiter.api.Assertions.assertEquals("Supplier One", result.getContent().get(0).getSupplierName());
        org.junit.jupiter.api.Assertions.assertEquals(new BigDecimal("125.50"), result.getContent().get(0).getAmount());
        verify(paymentRepository).findAllByOrderByPaymentDateTimeDescIdDesc(pageable);
    }
}
