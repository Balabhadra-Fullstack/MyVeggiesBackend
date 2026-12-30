package com.fresh.veggies.Repository;


import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import com.fresh.veggies.Entity.Purchase;

public interface PurchaseRepo extends JpaRepository<Purchase, Long> {
    public List<Purchase> findBySupplierId(Long supplierId);
    List<Purchase> findTop3BySupplierIdOrderByEntryDateDesc(Long supplierId);

  List<Purchase> findTop30BySupplierIdOrderByEntryDateDesc(
        Long supplierId
    );
    Page<Purchase> findBySupplierIdAndEntryDateBetweenOrderByEntryDateDesc(Long supplierId,LocalDate satrtdate,LocalDate endate,Pageable pagebale);
     List<Purchase> findBySupplierIdAndEntryDateBetweenOrderByEntryDateDesc(Long supplierId,LocalDate satrtdate,LocalDate endate);
    List<Purchase> findBySupplierIdAndEntryDateBeforeOrderByEntryDateAscIdAsc(Long supplierId, LocalDate entryDate);
    List<Purchase> findBySupplierIdAndEntryDateBetweenOrderByEntryDateAscIdAsc(
            Long supplierId, LocalDate startDate, LocalDate endDate);
    List<Purchase> findBySupplierIdOrderByEntryDateAscIdAsc(Long supplierId);
}
