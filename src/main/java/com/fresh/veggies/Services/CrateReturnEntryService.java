package com.fresh.veggies.Services;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fresh.veggies.DTO.crateEntryData;
import com.fresh.veggies.DTO.crateReturnRequestDTO;
import com.fresh.veggies.DTO.crateReturnResDTO;
import com.fresh.veggies.Entity.CrateReturnDetails;
import com.fresh.veggies.Entity.CrateReturnEntry;
import com.fresh.veggies.Entity.Customer;
import com.fresh.veggies.Repository.CrateReturnEntryRepo;
import com.fresh.veggies.Repository.CustomerRepo;

@Service
public class CrateReturnEntryService {

    private final CrateReturnEntryRepo crateReturnEntryRepository;
    private final CustomerRepo customerRepository;
    private final CustomerCrateBalanceService customerCrateBalanceService;

    public CrateReturnEntryService(
            CrateReturnEntryRepo crateReturnEntryRepository,
            CustomerRepo customerRepository,
            CustomerCrateBalanceService customerCrateBalanceService) {
        this.crateReturnEntryRepository = crateReturnEntryRepository;
        this.customerRepository = customerRepository;
        this.customerCrateBalanceService = customerCrateBalanceService;
    }


    @Transactional
    public crateReturnResDTO addCrateReturnEntry(crateReturnRequestDTO request) {
        Customer customer = customerRepository.findById(request.getCustomerId())
				.orElseThrow(() -> new RuntimeException("Customer not found with id: " +request.getCustomerId()));
        CrateReturnEntry entry = new CrateReturnEntry();
                fillReturn(entry, customer, request);
        return toResponse(crateReturnEntryRepository.save(entry));
    }

    @Transactional
    public crateReturnResDTO updateCrateReturnEntry(Long id, crateReturnRequestDTO request) {
        CrateReturnEntry entry = crateReturnEntryRepository.findById(id).orElseThrow(()-> new RuntimeException("No Return Crate Found"));
        Customer customer = customerRepository.findById(request.getCustomerId())
				.orElseThrow(() -> new RuntimeException("Customer not found with id: " +request.getCustomerId()));
        fillReturn(entry, customer, request);
        return toResponse(crateReturnEntryRepository.save(entry));
    }

  

    // builds the lines from the request and validates the totals sent by the frontend
    private void fillReturn(CrateReturnEntry entry, Customer customer, crateReturnRequestDTO request) {
        customerCrateBalanceService.validateReturnQuantities(
                customer.getId(), request.getList(), entry.getId());
        entry.getCratereturndetails().clear();     // orphanRemoval deletes the old lines on update

        BigDecimal sumQty = BigDecimal.ZERO;
        BigDecimal sumTotal = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        for (crateEntryData d : request.getList()) {
            BigDecimal lineTotal = d.getQuantity().multiply(d.getUnitPrice())
                    .setScale(2, RoundingMode.HALF_UP);
            if (!sameAmount(lineTotal, d.getTotal())) {
                throw new IllegalArgumentException("Crate total mismatch for " + d.getCrateName());
            }

            CrateReturnDetails data = new CrateReturnDetails();
            data.setCratename(d.getCrateName());        // uppercase applied in the entity setter
            data.setQuantity(d.getQuantity());
            data.setUnitamount(d.getUnitPrice());
            data.setTotalAmount(lineTotal);
            data.setCrateReturn(entry);                 // link to parent
            entry.getCratereturndetails().add(data);

            sumQty = sumQty.add(d.getQuantity());
            sumTotal = sumTotal.add(lineTotal);
        }

        if (entry.getCratereturndetails().isEmpty()) {
            throw new IllegalArgumentException("Crate details are required for a return");
        }
        if (sumQty.compareTo(request.getQuantity()) != 0) {
            throw new IllegalArgumentException("Return quantity does not match the crate lines");
        }

        entry.setCustomer(customer);
        entry.setReturnDate(request.getReturnDate());
        entry.setQuantity(sumQty);
        entry.setReturnTotal(sumTotal);
    }

    public List<CrateReturnEntry> getAllCrateReturnEntries() {
        return crateReturnEntryRepository.findAll();
    }

    public CrateReturnEntry getCrateReturnEntryById(Long id) {
        return crateReturnEntryRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Crate return entry not found with id: " + id));
    }

    public List<CrateReturnEntry> getCrateReturnEntriesByCustomerId(Long customerId) {
        return crateReturnEntryRepository.findByCustomerId(customerId);
    }

    @Transactional(readOnly = true)
    public Page<CrateReturnEntry> getCrateReturnEntriesBetweenDates(
            Long customerId, LocalDate startDate, LocalDate endDate, Pageable pageable) {
        return crateReturnEntryRepository.findByCustomerIdAndReturnDateBetweenOrderByReturnDateAscIdAsc(
                customerId, startDate, endDate, pageable);
    }



    public void deleteCrateReturnEntry(Long id) {
        CrateReturnEntry existing = getCrateReturnEntryById(id);
        crateReturnEntryRepository.delete(existing);
    }
       private boolean sameAmount(BigDecimal a, BigDecimal b) {
        return a.setScale(2, RoundingMode.HALF_UP).compareTo(b.setScale(2, RoundingMode.HALF_UP)) == 0;
    }
     private crateReturnResDTO toResponse(CrateReturnEntry entry) {
        crateReturnResDTO res = new crateReturnResDTO();
        res.setId(entry.getId());
        res.setCustomerId(entry.getCustomer().getId());
        res.setCustomerName(entry.getCustomer().getName());
        res.setReturnDate(entry.getReturnDate());
        res.setQuantity(entry.getQuantity());
        res.setTotalAmount(entry.getReturnTotal());

        if (entry.getCratereturndetails().isEmpty()) {
            res.setList(null);                          // old return: only the count was saved
        } else {
            List<crateEntryData> lines = new ArrayList<>();
            for (CrateReturnDetails d : entry.getCratereturndetails()) {
                crateEntryData line = new crateEntryData();
                line.setCrateName(d.getCratename());
                line.setQuantity(d.getQuantity());
                line.setUnitPrice(d.getUnitamount());
                line.setTotal(d.getTotalAmount());
                lines.add(line);
            }
            res.setList(lines);
        }
        return res;
     }
}

