package com.fresh.veggies.Services;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.fresh.veggies.DTO.CustomerCrateBalanceDTO;
import com.fresh.veggies.DTO.crateEntryData;
import com.fresh.veggies.Entity.CrateDetails;
import com.fresh.veggies.Entity.CrateEntry;
import com.fresh.veggies.Entity.CrateReturnDetails;
import com.fresh.veggies.Entity.CrateReturnEntry;
import com.fresh.veggies.Exception.CustomerNotFoundException;
import com.fresh.veggies.Repository.CrateEntryRepo;
import com.fresh.veggies.Repository.CrateReturnEntryRepo;
import com.fresh.veggies.Repository.CustomerRepo;

@Service
public class CustomerCrateBalanceService {

    private static final BigDecimal ZERO = BigDecimal.ZERO;

    private final CrateEntryRepo crateEntryRepository;
    private final CrateReturnEntryRepo crateReturnEntryRepository;
    private final CustomerRepo customerRepository;

    public CustomerCrateBalanceService(
            CrateEntryRepo crateEntryRepository,
            CrateReturnEntryRepo crateReturnEntryRepository,
            CustomerRepo customerRepository) {
        this.crateEntryRepository = crateEntryRepository;
        this.crateReturnEntryRepository = crateReturnEntryRepository;
        this.customerRepository = customerRepository;
    }

    @Transactional(readOnly = true)
    public List<CustomerCrateBalanceDTO> getBalances(Long customerId) {
        return getBalances(customerId, null);
    }

    @Transactional(readOnly = true)
    public void validateReturnQuantities(
            Long customerId, List<crateEntryData> returnLines, Long excludedReturnEntryId) {
        Map<String, Balance> balances = calculateBalances(customerId, excludedReturnEntryId);
        Map<String, BigDecimal> requestedQuantities = new TreeMap<>();

        for (crateEntryData line : returnLines) {
            String crateName = normalizeCrateName(line.getCrateName());
            requestedQuantities.merge(crateName, line.getQuantity(), BigDecimal::add);
        }

        requestedQuantities.forEach((crateName, requestedQuantity) -> {
            Balance balance = balances.get(crateName);
            BigDecimal remaining = balance == null ? ZERO : balance.issued.subtract(balance.returned);
            if (requestedQuantity.compareTo(remaining) > 0) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Cannot return " + requestedQuantity + " " + crateName
                                + " crates; customer has " + remaining + " remaining");
            }
        });
    }

    private List<CustomerCrateBalanceDTO> getBalances(Long customerId, Long excludedReturnEntryId) {
        return calculateBalances(customerId, excludedReturnEntryId).entrySet().stream()
                .map(entry -> new CustomerCrateBalanceDTO(
                        entry.getKey(),
                        entry.getValue().unitPrice,
                        entry.getValue().issued,
                        entry.getValue().returned))
                .toList();
    }

    private Map<String, Balance> calculateBalances(Long customerId, Long excludedReturnEntryId) {
        if (!customerRepository.existsById(customerId)) {
            throw new CustomerNotFoundException("Customer not found with id: " + customerId);
        }

        Map<String, Balance> balances = new TreeMap<>();
        for (CrateEntry entry : crateEntryRepository.findByCustomerIdOrderByEntryDateAscIdAsc(customerId)) {
            if (entry.getCratedetails() == null || entry.getCratedetails().isEmpty()) {
                addIssued(balances, "CRATE", amountOrZero(entry.getQuantity()),
                        impliedUnitPrice(entry.getTotalAmount(), entry.getQuantity()));
            } else {
                for (CrateDetails detail : entry.getCratedetails()) {
                    addIssued(balances, detail.getCratename(), amountOrZero(detail.getQuantity()),
                            amountOrZero(detail.getUnitprice()));
                }
            }
        }

        for (CrateReturnEntry entry :
                crateReturnEntryRepository.findByCustomerIdOrderByReturnDateAscIdAsc(customerId)) {
            if (excludedReturnEntryId != null && excludedReturnEntryId.equals(entry.getId())) {
                continue;
            }
            if (entry.getCratereturndetails() == null || entry.getCratereturndetails().isEmpty()) {
                addReturned(balances, "CRATE", amountOrZero(entry.getQuantity()));
            } else {
                for (CrateReturnDetails detail : entry.getCratereturndetails()) {
                    addReturned(balances, detail.getCratename(), amountOrZero(detail.getQuantity()));
                }
            }
        }
        return balances;
    }

    private void addIssued(
            Map<String, Balance> balances, String crateName, BigDecimal quantity, BigDecimal unitPrice) {
        Balance balance = balances.computeIfAbsent(normalizeCrateName(crateName), ignored -> new Balance());
        balance.issued = balance.issued.add(quantity);
        balance.unitPrice = unitPrice;
    }

    private void addReturned(Map<String, Balance> balances, String crateName, BigDecimal quantity) {
        Balance balance = balances.computeIfAbsent(normalizeCrateName(crateName), ignored -> new Balance());
        balance.returned = balance.returned.add(quantity);
    }

    private String normalizeCrateName(String crateName) {
        return crateName == null || crateName.isBlank() ? "CRATE" : crateName.trim().toUpperCase();
    }

    private BigDecimal impliedUnitPrice(BigDecimal totalAmount, BigDecimal quantity) {
        BigDecimal safeQuantity = amountOrZero(quantity);
        return safeQuantity.signum() == 0
                ? ZERO
                : amountOrZero(totalAmount).divide(safeQuantity, 2, RoundingMode.HALF_UP);
    }

    private BigDecimal amountOrZero(BigDecimal amount) {
        return amount == null ? ZERO : amount;
    }

    private static class Balance {
        private BigDecimal issued = ZERO;
        private BigDecimal returned = ZERO;
        private BigDecimal unitPrice = ZERO;
    }
}
