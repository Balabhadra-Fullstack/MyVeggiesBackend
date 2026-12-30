package com.fresh.veggies;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import com.fresh.veggies.DTO.CustomerCrateBalanceDTO;
import com.fresh.veggies.DTO.crateEntryData;
import com.fresh.veggies.Entity.CrateDetails;
import com.fresh.veggies.Entity.CrateEntry;
import com.fresh.veggies.Entity.CrateReturnDetails;
import com.fresh.veggies.Entity.CrateReturnEntry;
import com.fresh.veggies.Repository.CrateEntryRepo;
import com.fresh.veggies.Repository.CrateReturnEntryRepo;
import com.fresh.veggies.Repository.CustomerRepo;
import com.fresh.veggies.Services.CustomerCrateBalanceService;

class CustomerCrateBalanceServiceTest {

    @Test
    void balancesIssuedAndReturnedCratesByCustomerAndRejectsExcessReturns() {
        CrateEntryRepo crateEntryRepository = mock(CrateEntryRepo.class);
        CrateReturnEntryRepo crateReturnEntryRepository = mock(CrateReturnEntryRepo.class);
        CustomerRepo customerRepository = mock(CustomerRepo.class);
        CustomerCrateBalanceService service = new CustomerCrateBalanceService(
                crateEntryRepository, crateReturnEntryRepository, customerRepository);

        CrateEntry issued = new CrateEntry();
        issued.setId(1L);
        issued.setEntryDate(LocalDate.of(2026, 2, 1));
        issued.setCratedetails(List.of(
                crateDetail(issued, "NCM", "10", "2.00"),
                crateDetail(issued, "Small", "3", "4.00")));

        CrateReturnEntry returned = new CrateReturnEntry();
        returned.setId(2L);
        returned.setReturnDate(LocalDate.of(2026, 2, 2));
        CrateReturnDetails returnDetail = new CrateReturnDetails();
        returnDetail.setCrateReturn(returned);
        returnDetail.setCratename("ncm");
        returnDetail.setQuantity(new BigDecimal("4"));
        returnDetail.setUnitamount(new BigDecimal("2.00"));
        returned.setCratereturndetails(List.of(returnDetail));

        when(customerRepository.existsById(7L)).thenReturn(true);
        when(crateEntryRepository.findByCustomerIdOrderByEntryDateAscIdAsc(7L))
                .thenReturn(List.of(issued));
        when(crateReturnEntryRepository.findByCustomerIdOrderByReturnDateAscIdAsc(7L))
                .thenReturn(List.of(returned));

        List<CustomerCrateBalanceDTO> balances = service.getBalances(7L);

        assertEquals(2, balances.size());
        assertBalance(balances.get(0), "NCM", "2.00", "10", "4", "6");
        assertBalance(balances.get(1), "SMALL", "4.00", "3", "0", "3");

        crateEntryData excessReturn = new crateEntryData();
        excessReturn.setCrateName("ncm");
        excessReturn.setQuantity(new BigDecimal("7"));
        assertThrows(ResponseStatusException.class,
                () -> service.validateReturnQuantities(7L, List.of(excessReturn), null));
    }

    private CrateDetails crateDetail(
            CrateEntry entry, String name, String quantity, String unitPrice) {
        CrateDetails detail = new CrateDetails();
        detail.setCrateEntry(entry);
        detail.setCratename(name);
        detail.setQuantity(new BigDecimal(quantity));
        detail.setUnitprice(new BigDecimal(unitPrice));
        return detail;
    }

    private void assertBalance(
            CustomerCrateBalanceDTO balance,
            String name,
            String unitPrice,
            String issued,
            String returned,
            String remaining) {
        assertEquals(name, balance.getCrateName());
        assertEquals(0, new BigDecimal(unitPrice).compareTo(balance.getUnitPrice()));
        assertEquals(0, new BigDecimal(issued).compareTo(balance.getIssuedQuantity()));
        assertEquals(0, new BigDecimal(returned).compareTo(balance.getReturnedQuantity()));
        assertEquals(0, new BigDecimal(remaining).compareTo(balance.getRemainingQuantity()));
    }
}
