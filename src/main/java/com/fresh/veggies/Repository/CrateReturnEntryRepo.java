package com.fresh.veggies.Repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.fresh.veggies.Entity.CrateReturnEntry;

public interface CrateReturnEntryRepo extends JpaRepository<CrateReturnEntry, Long> {
    List<CrateReturnEntry> findByCustomerId(Long customerId);
    List<CrateReturnEntry> findByCustomerIdOrderByReturnDateAscIdAsc(Long customerId);
    List<CrateReturnEntry> findByCustomerIdAndReturnDateBeforeOrderByReturnDateAscIdAsc(
            Long customerId, LocalDate startDate);
    List<CrateReturnEntry> findByCustomerIdAndReturnDateBetweenOrderByReturnDateAscIdAsc(
            Long customerId, LocalDate startDate, LocalDate endDate);
    Page<CrateReturnEntry> findByCustomerIdAndReturnDateBetweenOrderByReturnDateAscIdAsc(
            Long customerId, LocalDate startDate, LocalDate endDate, Pageable pageable);
}
