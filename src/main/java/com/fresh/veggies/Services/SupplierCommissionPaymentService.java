package com.fresh.veggies.Services;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.fresh.veggies.DTO.supplierCommissionPaymentRequest;
import com.fresh.veggies.DTO.supplierCommissionPaymentResponse;
import com.fresh.veggies.Entity.Supplier;
import com.fresh.veggies.Entity.SupplierCommissionPayment;
import com.fresh.veggies.Exception.SupplierNotFoundException;
import com.fresh.veggies.Repository.SupplierCommissionPaymentRepo;
import com.fresh.veggies.Repository.SupplierRepo;

import jakarta.transaction.Transactional;

@Service
public class SupplierCommissionPaymentService {

    private final SupplierCommissionPaymentRepo paymentRepository;
    private final SupplierRepo supplierRepository;

    public SupplierCommissionPaymentService(
            SupplierCommissionPaymentRepo paymentRepository, SupplierRepo supplierRepository) {
        this.paymentRepository = paymentRepository;
        this.supplierRepository = supplierRepository;
    }

    @Transactional
    public SupplierCommissionPayment addSupplierCommissionPayment(supplierCommissionPaymentRequest request) {
        Supplier supplier = getSupplier(request.getId());
        SupplierCommissionPayment payment = new SupplierCommissionPayment();
        payment.setSupplier(supplier);
        payment.setPaymentAmount(request.getPaymentamount());
        payment.setPaymentMethod(request.getPaymentmethod());
        payment.setPaymentDateTime(request.getPaymenttime());
        return paymentRepository.save(payment);
    }

    public List<SupplierCommissionPayment> getAllSupplierCommissionPayments() {
        return paymentRepository.findAll();
    }

    public Page<supplierCommissionPaymentResponse> getAllSupplierCommissionPayments(Pageable pageable) {
        return paymentRepository.findAllByOrderByPaymentDateTimeDescIdDesc(pageable)
                .map(this::convertToDTO);
    }

    public SupplierCommissionPayment getSupplierCommissionPaymentById(Long id) {
        return paymentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Supplier commission payment not found with id: " + id));
    }

    public SupplierCommissionPayment updateSupplierCommissionPayment(
            Long paymentId, supplierCommissionPaymentRequest request) {
        SupplierCommissionPayment existingPayment = getSupplierCommissionPaymentById(paymentId);
        existingPayment.setSupplier(getSupplier(request.getId()));
        existingPayment.setPaymentAmount(request.getPaymentamount());
        existingPayment.setPaymentMethod(request.getPaymentmethod());
        existingPayment.setPaymentDateTime(request.getPaymenttime());
        return paymentRepository.save(existingPayment);
    }

    public void deleteSupplierCommissionPayment(Long id) {
        paymentRepository.delete(getSupplierCommissionPaymentById(id));
    }

    public List<supplierCommissionPaymentResponse> last3PaymentBySupplierId(Long supplierId) {
        return paymentRepository.findTop3BySupplierIdOrderByPaymentDateTimeDesc(supplierId)
                .stream().map(this::convertToDTO).toList();
    }

    public Page<supplierCommissionPaymentResponse> getSupplierCommissionPaymentsBySupplierId(
            Long supplierId, Pageable pageable, LocalDate startDate, LocalDate endDate) {
        return paymentRepository
                .findBySupplierIdAndPaymentDateTimeBetweenOrderByPaymentDateTimeDesc(
                        supplierId, startDate, endDate, pageable)
                .map(this::convertToDTO);
    }

    public supplierCommissionPaymentResponse convertToDTO(SupplierCommissionPayment payment) {
        supplierCommissionPaymentResponse dto = new supplierCommissionPaymentResponse();
        dto.setPaymentId(payment.getId());
        dto.setSupplierId(payment.getSupplier().getId());
        dto.setSupplierName(payment.getSupplier().getName());
        dto.setAmount(payment.getPaymentAmount());
        dto.setMethod(payment.getPaymentMethod());
        dto.setDateTime(payment.getPaymentDateTime());
        return dto;
    }

    public supplierCommissionPaymentResponse getByPaymentId(Long paymentId) {
        return convertToDTO(getSupplierCommissionPaymentById(paymentId));
    }

    private Supplier getSupplier(Long supplierId) {
        return supplierRepository.findById(supplierId)
                .orElseThrow(() -> new SupplierNotFoundException(
                        "Supplier Not Found With This Id" + supplierId));
    }
}
