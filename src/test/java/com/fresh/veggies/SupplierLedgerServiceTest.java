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

import com.fresh.veggies.Entity.Purchase;
import com.fresh.veggies.Entity.PurchaseItems;
import com.fresh.veggies.Entity.CommissionPurchase;
import com.fresh.veggies.Entity.CommissionPurchaseItems;
import com.fresh.veggies.Entity.Supplier;
import com.fresh.veggies.Entity.SupplierCommissionPayment;
import com.fresh.veggies.Entity.SupplierPayment;
import com.fresh.veggies.Entity.Vegetable;
import com.fresh.veggies.Repository.CommissionPurchaseRepo;
import com.fresh.veggies.Repository.PurchaseRepo;
import com.fresh.veggies.Repository.SupplierCommissionPaymentRepo;
import com.fresh.veggies.Repository.SupplierPaymentRepo;
import com.fresh.veggies.Repository.SupplierRepo;
import com.fresh.veggies.Services.SupplierLedgerService;

class SupplierLedgerServiceTest {

    @Test
    void pdfCombinesPurchasesPaymentsAndCarriesOpeningBalance() throws Exception {
        PurchaseRepo purchaseRepository = mock(PurchaseRepo.class);
        SupplierPaymentRepo paymentRepository = mock(SupplierPaymentRepo.class);
        CommissionPurchaseRepo commissionPurchaseRepository = mock(CommissionPurchaseRepo.class);
        SupplierCommissionPaymentRepo commissionPaymentRepository =
                mock(SupplierCommissionPaymentRepo.class);
        SupplierRepo supplierRepository = mock(SupplierRepo.class);
        SupplierLedgerService ledgerService = new SupplierLedgerService(
                purchaseRepository, paymentRepository, commissionPurchaseRepository,
                commissionPaymentRepository, supplierRepository);

        Supplier supplier = new Supplier();
        supplier.setId(7L);
        supplier.setName("Fresh Supplier");

        Purchase openingPurchase = purchase(1L, LocalDate.of(2026, 1, 1), "50");
        SupplierPayment openingPayment = payment(1L, LocalDate.of(2026, 1, 2), "20");
        CommissionPurchase openingCommissionPurchase =
                commissionPurchase(1L, LocalDate.of(2026, 1, 3), "40");
        SupplierCommissionPayment openingCommissionPayment =
                commissionPayment(1L, LocalDate.of(2026, 1, 4), "10");
        Purchase periodPurchase = purchase(2L, LocalDate.of(2026, 2, 1), "100");
        CommissionPurchase periodCommissionPurchase =
                commissionPurchase(2L, LocalDate.of(2026, 2, 2), "80");
        Vegetable cabbage = new Vegetable();
        cabbage.setName("CABBAGE");
        PurchaseItems purchaseItem = new PurchaseItems();
        purchaseItem.setVegetable(cabbage);
        purchaseItem.setKg(new BigDecimal("5"));
        purchaseItem.setPocket(new BigDecimal("2"));
        purchaseItem.setUnits("KG");
        purchaseItem.setPurchasePrice(new BigDecimal("20"));
        purchaseItem.setTotalAmount(new BigDecimal("100"));
        periodPurchase.setPurchaseItems(List.of(purchaseItem));
        CommissionPurchaseItems commissionPurchaseItem = new CommissionPurchaseItems();
        commissionPurchaseItem.setVegetable(cabbage);
        commissionPurchaseItem.setQuantity(new BigDecimal("4"));
        commissionPurchaseItem.setPocket(new BigDecimal("1"));
        commissionPurchaseItem.setUnits("KG");
        commissionPurchaseItem.setRate(new BigDecimal("20"));
        commissionPurchaseItem.setAmount(new BigDecimal("80"));
        periodCommissionPurchase.setItems(List.of(commissionPurchaseItem));
        SupplierPayment periodPayment = payment(2L, LocalDate.of(2026, 2, 3), "30");
        SupplierCommissionPayment periodCommissionPayment =
                commissionPayment(2L, LocalDate.of(2026, 2, 4), "20");

        when(supplierRepository.findById(7L)).thenReturn(Optional.of(supplier));
        when(purchaseRepository.findBySupplierIdAndEntryDateBeforeOrderByEntryDateAscIdAsc(
                7L, LocalDate.of(2026, 2, 1))).thenReturn(List.of(openingPurchase));
        when(paymentRepository.findBySupplierIdAndPaymentDateTimeBeforeOrderByPaymentDateTimeAscIdAsc(
                7L, LocalDate.of(2026, 2, 1))).thenReturn(List.of(openingPayment));
        when(commissionPurchaseRepository.findBySupplierIdAndPurchaseDateBeforeOrderByPurchaseDateAscIdAsc(
                7L, LocalDate.of(2026, 2, 1))).thenReturn(List.of(openingCommissionPurchase));
        when(commissionPaymentRepository
                .findBySupplierIdAndPaymentDateTimeBeforeOrderByPaymentDateTimeAscIdAsc(
                        7L, LocalDate.of(2026, 2, 1)))
                .thenReturn(List.of(openingCommissionPayment));
        when(purchaseRepository.findBySupplierIdAndEntryDateBetweenOrderByEntryDateAscIdAsc(
                7L, LocalDate.of(2026, 2, 1), LocalDate.of(2026, 2, 28)))
                .thenReturn(List.of(periodPurchase));
        when(paymentRepository.findBySupplierIdAndPaymentDateTimeBetweenOrderByPaymentDateTimeAscIdAsc(
                7L, LocalDate.of(2026, 2, 1), LocalDate.of(2026, 2, 28)))
                .thenReturn(List.of(periodPayment));
        when(commissionPurchaseRepository
                .findBySupplierIdAndPurchaseDateBetweenOrderByPurchaseDateAscIdAsc(
                        7L, LocalDate.of(2026, 2, 1), LocalDate.of(2026, 2, 28)))
                .thenReturn(List.of(periodCommissionPurchase));
        when(commissionPaymentRepository
                .findBySupplierIdAndPaymentDateTimeBetweenOrderByPaymentDateTimeAscIdAsc(
                        7L, LocalDate.of(2026, 2, 1), LocalDate.of(2026, 2, 28)))
                .thenReturn(List.of(periodCommissionPayment));

        byte[] supplierPdf = ledgerService.generateSupplierLedgerPdf(
                7L, LocalDate.of(2026, 2, 1), LocalDate.of(2026, 2, 28));
        byte[] commissionPdf = ledgerService.generateSupplierCommissionLedgerPdf(
                7L, LocalDate.of(2026, 2, 1), LocalDate.of(2026, 2, 28));
        String supplierText;
        try (PDDocument document = Loader.loadPDF(supplierPdf)) {
            supplierText = new PDFTextStripper().getText(document);
        }
        String commissionText;
        try (PDDocument document = Loader.loadPDF(commissionPdf)) {
            commissionText = new PDFTextStripper().getText(document);
        }

        assertTrue(supplierText.contains("Opening Balance"));
        assertTrue(supplierText.contains("30.00 Cr."));
        assertTrue(supplierText.contains("CABBAGE"));
        assertTrue(supplierText.contains("2 pockets"));
        assertTrue(supplierText.replaceAll("\\s+", " ")
                .contains("CABBAGE (2 pockets, 5 KG @ 20.00/KG = 100.00)"));
        assertTrue(supplierText.contains("Payment #2"));
        assertTrue(supplierText.contains("Method: Cash"));
        assertFalse(supplierText.contains("Commission Purchase"));
        assertFalse(supplierText.contains("Commission Payment"));
        assertTrue(supplierText.contains("TOTAL"));
        assertTrue(supplierText.contains("CLOSING BALANCE"));
        assertTrue(supplierText.replaceAll("\\s+", " ")
                .contains("100.00 30.00"));
        assertTrue(supplierText.replaceAll("\\s+", " ")
                .contains("CLOSING BALANCE 100.00 Cr."));

        assertTrue(commissionText.contains("Opening Balance"));
        assertTrue(commissionText.contains("30.00 Cr."));
        assertFalse(commissionText.contains("Purchase #"));
        assertTrue(commissionText.contains("Commission Purchase"));
        assertTrue(commissionText.contains("Commission Payment #2"));
        assertTrue(commissionText.contains("Method: Bank"));
        assertTrue(commissionText.contains("Vegetables: 80.00"));
        assertTrue(commissionText.replaceAll("\\s+", " ")
                .contains("CABBAGE (1 pockets, 4 KG @ 20.00/KG = 80.00)"));
        assertFalse(commissionText.contains("Method: Cash"));
        assertTrue(commissionText.contains("TOTAL"));
        assertTrue(commissionText.contains("CLOSING BALANCE"));
        String normalizedCommissionText = commissionText.replaceAll("\\s+", " ");
        assertTrue(normalizedCommissionText.contains("80.00 20.00"));
        assertTrue(normalizedCommissionText.contains("CLOSING BALANCE 90.00 Cr."));
    }

    private Purchase purchase(Long id, LocalDate date, String amount) {
        Purchase purchase = new Purchase();
        purchase.setId(id);
        purchase.setEntryDate(date);
        purchase.setNetAmount(new BigDecimal(amount));
        return purchase;
    }

    private SupplierPayment payment(Long id, LocalDate date, String amount) {
        SupplierPayment payment = new SupplierPayment();
        payment.setId(id);
        payment.setPaymentDateTime(date);
        payment.setPaymentAmount(new BigDecimal(amount));
        payment.setPaymentMethod("Cash");
        return payment;
    }

    private CommissionPurchase commissionPurchase(Long id, LocalDate date, String amount) {
        CommissionPurchase purchase = new CommissionPurchase();
        purchase.setId(id);
        purchase.setPurchaseDate(date);
        purchase.setSupplierpayableAmount(new BigDecimal(amount));
        purchase.setTotalVegetableAmount(new BigDecimal(amount));
        purchase.setCommissionRate(new BigDecimal("10"));
        purchase.setItems(List.of());
        return purchase;
    }

    private SupplierCommissionPayment commissionPayment(Long id, LocalDate date, String amount) {
        SupplierCommissionPayment payment = new SupplierCommissionPayment();
        payment.setId(id);
        payment.setPaymentDateTime(date);
        payment.setPaymentAmount(new BigDecimal(amount));
        payment.setPaymentMethod("Bank");
        return payment;
    }
}
