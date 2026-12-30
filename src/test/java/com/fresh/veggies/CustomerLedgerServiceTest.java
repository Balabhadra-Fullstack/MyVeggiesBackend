package com.fresh.veggies;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

import com.fresh.veggies.Entity.CrateDetails;
import com.fresh.veggies.Entity.CrateEntry;
import com.fresh.veggies.Entity.CrateReturnDetails;
import com.fresh.veggies.Entity.CrateReturnEntry;
import com.fresh.veggies.Entity.Customer;
import com.fresh.veggies.Entity.CustomerPayment;
import com.fresh.veggies.Entity.Sale;
import com.fresh.veggies.Entity.SaleItems;
import com.fresh.veggies.Entity.Vegetable;
import com.fresh.veggies.Repository.CrateEntryRepo;
import com.fresh.veggies.Repository.CrateReturnEntryRepo;
import com.fresh.veggies.Repository.CustomerPaymentRepo;
import com.fresh.veggies.Repository.CustomerRepo;
import com.fresh.veggies.Repository.SaleRepo;
import com.fresh.veggies.Services.CustomerLedgerService;

class CustomerLedgerServiceTest {

    @Test
    void pdfCreditsCrateReturnsAndPaymentsFromCustomerBalance() throws Exception {
        SaleRepo saleRepository = mock(SaleRepo.class);
        CrateEntryRepo crateEntryRepository = mock(CrateEntryRepo.class);
        CrateReturnEntryRepo crateReturnEntryRepository = mock(CrateReturnEntryRepo.class);
        CustomerPaymentRepo paymentRepository = mock(CustomerPaymentRepo.class);
        CustomerRepo customerRepository = mock(CustomerRepo.class);
        CustomerLedgerService ledgerService = new CustomerLedgerService(
                saleRepository, crateEntryRepository, crateReturnEntryRepository,
                paymentRepository, customerRepository);

        LocalDate periodStart = LocalDate.of(2026, 2, 1);
        LocalDate periodEnd = LocalDate.of(2026, 2, 28);
        Customer customer = new Customer(7L, "Fresh Customer", null, null);
        when(customerRepository.findById(7L)).thenReturn(Optional.of(customer));

        Sale openingSale = sale(1L, LocalDate.of(2026, 1, 1), "50");
        CrateEntry openingCrate = crateEntry(1L, LocalDate.of(2026, 1, 2), "20");
        CrateReturnEntry openingCrateReturn = crateReturnWithCrate(
                1L, LocalDate.of(2026, 1, 3), "NCM", "1", "5");
        CustomerPayment openingPayment = payment(1L, LocalDate.of(2026, 1, 4), "15");
        when(saleRepository.findByCustomerIdAndSaleDateBeforeOrderBySaleDateAscIdAsc(
                7L, periodStart)).thenReturn(List.of(openingSale));
        when(crateEntryRepository.findByCustomerIdAndEntryDateBeforeOrderByEntryDateAscIdAsc(
                7L, periodStart)).thenReturn(List.of(openingCrate));
        when(crateReturnEntryRepository
                .findByCustomerIdAndReturnDateBeforeOrderByReturnDateAscIdAsc(7L, periodStart))
                .thenReturn(List.of(openingCrateReturn));
        when(paymentRepository.findByCustomerIdAndPaymentDateTimeBeforeOrderByPaymentDateTimeAscIdAsc(
                7L, periodStart)).thenReturn(List.of(openingPayment));

        Sale periodSale = sale(2L, LocalDate.of(2026, 2, 1), "100");
        Vegetable cabbage = new Vegetable();
        cabbage.setName("CABBAGE");
        SaleItems saleItem = new SaleItems();
        saleItem.setVegitable(cabbage);
        saleItem.setKg(new BigDecimal("5"));
        saleItem.setPocket(new BigDecimal("2"));
        saleItem.setUnits("KG");
        saleItem.setPrice(new BigDecimal("20"));
        saleItem.setTotalunitprice(new BigDecimal("100"));
        periodSale.setItems(List.of(saleItem));
        CrateEntry periodCrate = crateEntry(2L, LocalDate.of(2026, 2, 1), "40");
        CrateReturnEntry periodCrateReturn = crateReturnWithCrate(
                2L, LocalDate.of(2026, 2, 1), "NCM", "2", "4");
        CustomerPayment periodPayment = payment(2L, LocalDate.of(2026, 2, 1), "30");
        when(saleRepository.findByCustomerIdAndSaleDateBetweenOrderBySaleDateAscIdAsc(
                7L, periodStart, periodEnd)).thenReturn(List.of(periodSale));
        when(crateEntryRepository.findByCustomerIdAndEntryDateBetweenOrderByEntryDateAscIdAsc(
                7L, periodStart, periodEnd)).thenReturn(List.of(periodCrate));
        when(crateReturnEntryRepository
                .findByCustomerIdAndReturnDateBetweenOrderByReturnDateAscIdAsc(
                        7L, periodStart, periodEnd))
                .thenReturn(List.of(periodCrateReturn));
        when(paymentRepository
                .findByCustomerIdAndPaymentDateTimeBetweenOrderByPaymentDateTimeAscIdAsc(
                        7L, periodStart, periodEnd))
                .thenReturn(List.of(periodPayment));

        byte[] pdf = ledgerService.generateCustomerLedgerPdf(7L, periodStart, periodEnd);
        String text;
        try (PDDocument document = Loader.loadPDF(pdf)) {
            text = new PDFTextStripper().getText(document).replaceAll("\\s+", " ");
        }

        assertTrue(text.contains("Opening Balance"));
        assertTrue(text.contains("50.00 Dr."));
        assertTrue(text.contains("Sale"));
        assertTrue(text.contains("Crate"));
        assertTrue(text.contains("Crate Return"));
        assertTrue(text.contains("Payment"));
        assertFalse(text.contains("Sale #2"));
        assertFalse(text.contains("Crate #2"));
        assertFalse(text.contains("Payment #2"));
        assertTrue(text.contains("CABBAGE (2 pockets, 5 KG @ 20.00/KG = 100.00)"));
        assertTrue(text.contains("40.00"));
        assertTrue(text.contains("NCM (2 @ 4.00 = 8.00)"));
        assertTrue(text.contains("TOTAL"));
        assertTrue(text.contains("CLOSING BALANCE 152.00 Dr."));
    }

    @Test
    void crateLedgerTracksIssueAndReturnBalancesByCrateType() throws Exception {
        SaleRepo saleRepository = mock(SaleRepo.class);
        CrateEntryRepo crateEntryRepository = mock(CrateEntryRepo.class);
        CrateReturnEntryRepo crateReturnEntryRepository = mock(CrateReturnEntryRepo.class);
        CustomerPaymentRepo paymentRepository = mock(CustomerPaymentRepo.class);
        CustomerRepo customerRepository = mock(CustomerRepo.class);
        CustomerLedgerService ledgerService = new CustomerLedgerService(
                saleRepository, crateEntryRepository, crateReturnEntryRepository,
                paymentRepository, customerRepository);

        LocalDate periodStart = LocalDate.of(2026, 2, 1);
        LocalDate periodEnd = LocalDate.of(2026, 2, 28);
        when(customerRepository.findById(7L))
                .thenReturn(Optional.of(new Customer(7L, "Fresh Customer", null, null)));

        when(crateEntryRepository.findByCustomerIdAndEntryDateBeforeOrderByEntryDateAscIdAsc(
                7L, periodStart)).thenReturn(List.of(crateEntryWithCrate(
                        1L, LocalDate.of(2026, 1, 1), "NCM", "10", "2")));
        when(crateReturnEntryRepository.findByCustomerIdAndReturnDateBeforeOrderByReturnDateAscIdAsc(
                7L, periodStart)).thenReturn(List.of(crateReturnWithCrate(
                        1L, LocalDate.of(2026, 1, 2), "NCM", "3", "2")));

        when(crateEntryRepository.findByCustomerIdAndEntryDateBetweenOrderByEntryDateAscIdAsc(
                7L, periodStart, periodEnd)).thenReturn(List.of(
                        crateEntryWithCrate(2L, periodStart, "NCM", "5", "2"),
                        crateEntryWithCrate(3L, periodStart, "Small", "2", "3")));
        when(crateReturnEntryRepository.findByCustomerIdAndReturnDateBetweenOrderByReturnDateAscIdAsc(
                7L, periodStart, periodEnd)).thenReturn(List.of(
                        crateReturnWithCrate(2L, periodStart, "NCM", "4", "2")));

        byte[] pdf = ledgerService.generateCustomerCrateLedgerPdf(7L, periodStart, periodEnd);
        String text;
        try (PDDocument document = Loader.loadPDF(pdf)) {
            text = new PDFTextStripper().getText(document).replaceAll("\\s+", " ");
        }

        assertTrue(text.contains("Opening"));
        assertTrue(text.contains("NCM"));
        assertTrue(text.contains("Entry"));
        assertTrue(text.contains("Return"));
        assertTrue(text.contains("SMALL"));
        assertTrue(text.contains("ISSUED RS"));
        assertTrue(text.contains("RETURN RS"));
        assertTrue(text.contains("14.00"));
        assertTrue(text.contains("10.00"));
        assertTrue(text.contains("8.00"));
        assertTrue(text.contains("NCM (7 @ 2.00 = 14.00)"));
        assertTrue(text.contains("NCM (5 @ 2.00 = 10.00)"));
        assertTrue(text.contains("NCM (4 @ 2.00 = 8.00)"));
        assertTrue(text.contains("CLOSING BALANCE 22.00"));
    }

    private Sale sale(Long id, LocalDate date, String amount) {
        Sale sale = new Sale();
        sale.setId(id);
        sale.setSaleDate(date);
        sale.setTotalsaleamount(new BigDecimal(amount));
        sale.setItems(List.of());
        return sale;
    }

    private CrateEntry crateEntry(Long id, LocalDate date, String amount) {
        CrateEntry entry = new CrateEntry();
        entry.setId(id);
        entry.setEntryDate(date);
        entry.setQuantity(BigDecimal.ONE);
        entry.setTotalAmount(new BigDecimal(amount));
        CrateDetails details = new CrateDetails();
        details.setCratename("NCM");
        details.setQuantity(BigDecimal.ONE);
        details.setUnitprice(new BigDecimal(amount));
        details.setTotalAmount(new BigDecimal(amount));
        details.setCrateEntry(entry);
        entry.setCratedetails(List.of(details));
        return entry;
    }

    private CrateEntry crateEntryWithCrate(
            Long id, LocalDate date, String crateName, String quantity, String unitPrice) {
        CrateEntry entry = new CrateEntry();
        entry.setId(id);
        entry.setEntryDate(date);
        entry.setQuantity(new BigDecimal(quantity));
        entry.setTotalAmount(new BigDecimal(quantity).multiply(new BigDecimal(unitPrice)));
        CrateDetails details = new CrateDetails();
        details.setCratename(crateName);
        details.setQuantity(new BigDecimal(quantity));
        details.setUnitprice(new BigDecimal(unitPrice));
        details.setTotalAmount(entry.getTotalAmount());
        details.setCrateEntry(entry);
        entry.setCratedetails(List.of(details));
        return entry;
    }

    private CrateReturnEntry crateReturnWithCrate(
            Long id, LocalDate date, String crateName, String quantity, String unitAmount) {
        CrateReturnEntry entry = new CrateReturnEntry();
        entry.setId(id);
        entry.setReturnDate(date);
        entry.setQuantity(new BigDecimal(quantity));
        entry.setReturnTotal(new BigDecimal(quantity).multiply(new BigDecimal(unitAmount)));
        CrateReturnDetails details = new CrateReturnDetails();
        details.setCratename(crateName);
        details.setQuantity(new BigDecimal(quantity));
        details.setUnitamount(new BigDecimal(unitAmount));
        details.setTotalAmount(entry.getReturnTotal());
        details.setCrateReturn(entry);
        entry.setCratereturndetails(List.of(details));
        return entry;
    }

    private CustomerPayment payment(Long id, LocalDate date, String amount) {
        CustomerPayment payment = new CustomerPayment();
        payment.setId(id);
        payment.setPaymentDateTime(date);
        payment.setPaymentAmount(new BigDecimal(amount));
        payment.setPaymentMethod("Cash");
        return payment;
    }
}
