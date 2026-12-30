package com.fresh.veggies.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.fresh.veggies.DTO.CrateOptionDTO;
import com.fresh.veggies.Entity.CrateEntry;

public interface CrateEntryRepo extends JpaRepository<CrateEntry, Long> {
    List<CrateEntry> findByCustomerId(Long customerId);
    List<CrateEntry> findByCustomerIdOrderByEntryDateAscIdAsc(Long customerId);
    List<CrateEntry> findByCustomerIdAndEntryDateBeforeOrderByEntryDateAscIdAsc(
            Long customerId, LocalDate startDate);
    List<CrateEntry> findByCustomerIdAndEntryDateBetweenOrderByEntryDateAscIdAsc(
            Long customerId, LocalDate startDate, LocalDate endDate);
    Page<CrateEntry> findByCustomerIdAndEntryDateBetweenOrderByEntryDateAscIdAsc(
            Long customerId, LocalDate startDate, LocalDate endDate, Pageable pageable);
    Optional<CrateEntry> findBySaleId(Long saleId);

    @Query("""
            select new com.fresh.veggies.DTO.CrateOptionDTO(d.cratename, d.unitprice)
            from CrateEntry e join e.cratedetails d
            where e.customer.id = :customerId
            group by d.cratename, d.unitprice
            order by d.cratename, d.unitprice
            """)
    List<CrateOptionDTO> findIssuedCrateOptionsByCustomerId(@Param("customerId") Long customerId);
}
