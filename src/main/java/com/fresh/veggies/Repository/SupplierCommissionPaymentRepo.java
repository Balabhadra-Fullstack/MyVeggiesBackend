package com.fresh.veggies.Repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.fresh.veggies.Entity.SupplierCommissionPayment;

public interface SupplierCommissionPaymentRepo extends JpaRepository<SupplierCommissionPayment, Long> {
    List<SupplierCommissionPayment> findBySupplierId(Long supplierId);

    List<SupplierCommissionPayment> findTop3BySupplierIdOrderByPaymentDateTimeDesc(Long supplierId);

    Page<SupplierCommissionPayment> findAllByOrderByPaymentDateTimeDescIdDesc(Pageable pageable);

    Page<SupplierCommissionPayment> findBySupplierIdAndPaymentDateTimeBetweenOrderByPaymentDateTimeDesc(
            Long supplierId, LocalDate startDate, LocalDate endDate, Pageable pageable);
    List<SupplierCommissionPayment> findBySupplierIdAndPaymentDateTimeBeforeOrderByPaymentDateTimeAscIdAsc(
            Long supplierId, LocalDate paymentDateTime);
    List<SupplierCommissionPayment> findBySupplierIdAndPaymentDateTimeBetweenOrderByPaymentDateTimeAscIdAsc(
            Long supplierId, LocalDate startDate, LocalDate endDate);
    List<SupplierCommissionPayment> findBySupplierIdOrderByPaymentDateTimeAscIdAsc(Long supplierId);
}
