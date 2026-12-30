package com.fresh.veggies;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import com.fresh.veggies.DTO.PurchaseItemDTO;
import com.fresh.veggies.DTO.PurchaseRequestDTO;
import com.fresh.veggies.DTO.SaleItemRequest;
import com.fresh.veggies.DTO.SaleRequest;
import com.fresh.veggies.Entity.Customer;
import com.fresh.veggies.Entity.Purchase;
import com.fresh.veggies.Entity.PurchaseItems;
import com.fresh.veggies.Entity.Sale;
import com.fresh.veggies.Entity.SaleItems;
import com.fresh.veggies.Entity.Supplier;
import com.fresh.veggies.Entity.Vegetable;
import com.fresh.veggies.Repository.CrateEntryRepo;
import com.fresh.veggies.Repository.CustomerRepo;
import com.fresh.veggies.Repository.PurchaseRepo;
import com.fresh.veggies.Repository.SaleRepo;
import com.fresh.veggies.Repository.SupplierRepo;
import com.fresh.veggies.Repository.VegetableRepo;
import com.fresh.veggies.Services.PurchaseService;
import com.fresh.veggies.Services.SaleService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ItemUnitsMappingTest {

    @Mock
    private PurchaseRepo purchaseRepo;

    @Mock
    private SupplierRepo supplierRepo;

    @Mock
    private VegetableRepo vegetableRepo;

    @Mock
    private SaleRepo saleRepo;

    @Mock
    private CustomerRepo customerRepo;

    @Mock
    private CrateEntryRepo crateEntryRepo;

    @Test
    void addPurchase_shouldPersistAndReturnItemUnits() {
        Supplier supplier = new Supplier();
        Vegetable vegetable = new Vegetable();
        vegetable.setName("Carrot");
        PurchaseItemDTO item = new PurchaseItemDTO(1L, BigDecimal.TEN, BigDecimal.ONE, BigDecimal.valueOf(2));
        item.setUnits("crate");
        PurchaseRequestDTO request = new PurchaseRequestDTO(
                1L, "Truck", LocalDate.of(2026, 11, 26), BigDecimal.ONE, List.of(item));
        when(supplierRepo.findById(1L)).thenReturn(java.util.Optional.of(supplier));
        when(vegetableRepo.findById(1L)).thenReturn(java.util.Optional.of(vegetable));
        when(purchaseRepo.save(any(Purchase.class))).thenAnswer(invocation -> invocation.getArgument(0));
        PurchaseService service = new PurchaseService(purchaseRepo, supplierRepo, vegetableRepo);

        service.addPurchase(request);

        ArgumentCaptor<Purchase> purchaseCaptor = ArgumentCaptor.forClass(Purchase.class);
        org.mockito.Mockito.verify(purchaseRepo).save(purchaseCaptor.capture());
        Purchase savedPurchase = purchaseCaptor.getValue();
        PurchaseItems savedItem = savedPurchase.getPurchaseItems().get(0);
        assertEquals("crate", savedItem.getUnits());
        assertEquals("crate", service.convertDTO(savedPurchase).getPurchaseItems().get(0).getUnits());
    }

    @Test
    void addSale_shouldPersistAndReturnItemUnits() {
        Customer customer = new Customer();
        Vegetable vegetable = new Vegetable();
        vegetable.setName("Potato");
        SaleItemRequest item = new SaleItemRequest(1L, BigDecimal.TEN, BigDecimal.ONE, BigDecimal.valueOf(2));
        item.setUnits("bag");
        SaleRequest request = new SaleRequest(
                1L, LocalDate.of(2026, 11, 26), List.of(item), null);
        when(customerRepo.findById(1L)).thenReturn(java.util.Optional.of(customer));
        when(vegetableRepo.findById(1L)).thenReturn(java.util.Optional.of(vegetable));
        when(saleRepo.save(any(Sale.class))).thenAnswer(invocation -> invocation.getArgument(0));
        SaleService service = new SaleService(saleRepo, customerRepo, vegetableRepo, crateEntryRepo);

        service.addSale(request);

        ArgumentCaptor<Sale> saleCaptor = ArgumentCaptor.forClass(Sale.class);
        org.mockito.Mockito.verify(saleRepo).save(saleCaptor.capture());
        Sale savedSale = saleCaptor.getValue();
        SaleItems savedItem = savedSale.getItems().get(0);
        assertEquals("bag", savedItem.getUnits());
        assertEquals("bag", service.convertToResponseDTO(savedSale).getSaleItems().get(0).getUnits());
    }
}
