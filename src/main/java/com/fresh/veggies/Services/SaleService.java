package com.fresh.veggies.Services;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fresh.veggies.DTO.CrateResponseDTO;
import com.fresh.veggies.DTO.SaleItemRequest;
import com.fresh.veggies.DTO.SaleItemResDTO;
import com.fresh.veggies.DTO.SaleRequest;
import com.fresh.veggies.DTO.SaleResponseDTO;
import com.fresh.veggies.DTO.SaleResponseWithCrate;
import com.fresh.veggies.DTO.crateEntryData;
import com.fresh.veggies.DTO.crateRes;
import com.fresh.veggies.Entity.CrateDetails;
import com.fresh.veggies.Entity.CrateEntry;
import com.fresh.veggies.Entity.Customer;
import com.fresh.veggies.Entity.Sale;
import com.fresh.veggies.Entity.SaleItems;
import com.fresh.veggies.Entity.Vegetable;
import com.fresh.veggies.Exception.CustomerNotFoundException;
import com.fresh.veggies.Repository.CrateEntryRepo;
import com.fresh.veggies.Repository.CustomerRepo;
import com.fresh.veggies.Repository.SaleRepo;
import com.fresh.veggies.Repository.VegetableRepo;

@Service
public class SaleService {

    private final SaleRepo saleRepository;
    private final CustomerRepo customerRepository;
    private final VegetableRepo vegetableRepository;
    private final CrateEntryRepo crateEntryRepository;

    public SaleService(SaleRepo saleRepository,
                       CustomerRepo customerRepository,
                       VegetableRepo vegetableRepository,
                       CrateEntryRepo crateEntryRepository) {
        this.saleRepository = saleRepository;
        this.customerRepository = customerRepository;
        this.vegetableRepository = vegetableRepository;
        this.crateEntryRepository = crateEntryRepository;
    }

    // ===================== ADD =====================

    @Transactional
    public String addSale(SaleRequest request) {
        Customer customer = customerRepository.findById(request.getCustomerId())
                .orElseThrow(() -> new CustomerNotFoundException("Customer not found with id: " + request.getCustomerId()));

        Sale sale = new Sale();
        sale.setCustomer(customer);
        sale.setSaleDate(request.getSaleDate());

        BigDecimal totalAmount = BigDecimal.ZERO;

        for (SaleItemRequest itemRequest : request.getSaleItems()) {
            Vegetable vegetable = vegetableRepository.findById(itemRequest.getVegetableId())
                    .orElseThrow(() -> new RuntimeException("Vegetable not found with id: " + itemRequest.getVegetableId()));

            SaleItems saleItem = new SaleItems();
            saleItem.setSale(sale);
            saleItem.setVegitable(vegetable);
            saleItem.setKg(itemRequest.getKg());
            saleItem.setPocket(itemRequest.getPocket());
            saleItem.setUnits(itemRequest.getUnits());
            saleItem.setPrice(itemRequest.getSalePrice());

            BigDecimal itemTotal = itemRequest.getKg().multiply(itemRequest.getSalePrice());
            saleItem.setTotalunitprice(itemTotal);
            totalAmount = totalAmount.add(itemTotal);

            sale.getItems().add(saleItem);
        }

        sale.setTotalsaleamount(totalAmount);
        Sale savedSale = saleRepository.save(sale);

        // crateCount > 0 -> crate entry with its lines, otherwise a normal sale
        CrateEntry crateEntry = new CrateEntry();
        crateEntry.setSale(savedSale);
        if (fillCrateEntry(crateEntry, customer, request)) {
            crateEntryRepository.save(crateEntry);
        }

        return "Sale added successfully";
    }

    // ===================== UPDATE =====================

    @Transactional
    public Sale updateSale(Long id, SaleRequest request) {
        Sale existingSale = getSaleById(id);
        Customer customer = customerRepository.findById(request.getCustomerId())
                .orElseThrow(() -> new CustomerNotFoundException("Customer not found with id: " + request.getCustomerId()));

        existingSale.setCustomer(customer);
        existingSale.setSaleDate(request.getSaleDate());

        BigDecimal totalAmount = BigDecimal.ZERO;
        existingSale.getItems().clear();

        for (SaleItemRequest itemRequest : request.getSaleItems()) {
            Vegetable vegetable = vegetableRepository.findById(itemRequest.getVegetableId())
                    .orElseThrow(() -> new RuntimeException("Vegetable not found with id: " + itemRequest.getVegetableId()));

            SaleItems saleItem = new SaleItems();
            saleItem.setSale(existingSale);
            saleItem.setVegitable(vegetable);
            saleItem.setKg(itemRequest.getKg());
            saleItem.setPocket(itemRequest.getPocket());
            saleItem.setUnits(itemRequest.getUnits());
            saleItem.setPrice(itemRequest.getSalePrice());

            BigDecimal itemTotal = itemRequest.getKg().multiply(itemRequest.getSalePrice());
            saleItem.setTotalunitprice(itemTotal);
            totalAmount = totalAmount.add(itemTotal);

            existingSale.getItems().add(saleItem);
        }

        existingSale.setTotalsaleamount(totalAmount);
        updateSaleCrateEntry(existingSale, customer, request);
        return saleRepository.save(existingSale);
    }

    // ===================== DELETE =====================

    @Transactional
    public void deleteSale(Long id) {
        Sale sale = getSaleById(id);
        crateEntryRepository.findBySaleId(id).ifPresent(crateEntryRepository::delete);  // lines go with it (cascade)
        saleRepository.delete(sale);
    }

    // ===================== CRATE HELPERS =====================

    private void updateSaleCrateEntry(Sale sale, Customer customer, SaleRequest request) {
        CrateEntry crateEntry = crateEntryRepository.findBySaleId(sale.getId()).orElse(null);

        // old sale: only the crate count was saved (no lines) -> keep it as it is
        if (crateEntry != null
                && crateEntry.getCratedetails().isEmpty()
                && !hasCrateLines(request)
                && request.getCrateCount() != null
                && request.getCrateCount().signum() > 0) {
            crateEntry.setCustomer(customer);
            crateEntry.setEntryDate(request.getSaleDate());
            crateEntry.setQuantity(request.getCrateCount());
            crateEntryRepository.save(crateEntry);
            return;
        }

        boolean isNew = (crateEntry == null);
        if (isNew) {
            crateEntry = new CrateEntry();
            crateEntry.setSale(sale);
        }

        if (fillCrateEntry(crateEntry, customer, request)) {
            crateEntryRepository.save(crateEntry);
        } else if (!isNew) {
            crateEntryRepository.delete(crateEntry);   // crates removed from this sale
        }
    }

    private boolean hasCrateLines(SaleRequest request) {
        return request.getSaleItems().stream()
                .anyMatch(i -> i.getCrateEntryDetails() != null && !i.getCrateEntryDetails().isEmpty());
    }

    /**
     * Builds the crate lines from the request and validates the totals sent by the frontend.
     * Returns false when crateCount is 0 or null (normal sale, no crate entry).
     */
    private boolean fillCrateEntry(CrateEntry crateEntry, Customer customer, SaleRequest request) {
        if (request.getCrateCount() == null || request.getCrateCount().signum() <= 0) {
            return false;
        }

        crateEntry.getCratedetails().clear();   // orphanRemoval deletes the old lines on update

        BigDecimal sumQty = BigDecimal.ZERO;
        BigDecimal sumAmt = BigDecimal.ZERO;

        for (SaleItemRequest item : request.getSaleItems()) {
            if (item.getCrateEntryDetails() == null) continue;

            for (crateEntryData d : item.getCrateEntryDetails()) {
                BigDecimal lineTotal = d.getQuantity().multiply(d.getUnitPrice())
                        .setScale(2, RoundingMode.HALF_UP);
                if (!sameAmount(lineTotal, d.getTotal())) {
                    throw new IllegalArgumentException("Crate total mismatch for " + d.getCrateName());
                }

                CrateDetails details = new CrateDetails();
                details.setVegetable(vegetableRepository.getReferenceById(item.getVegetableId()));
                details.setCratename(d.getCrateName());          // uppercase applied in the entity setter
                details.setQuantity(d.getQuantity());
                details.setUnitprice(d.getUnitPrice());
                details.setTotalAmount(lineTotal);
                details.setCrateEntry(crateEntry);
                crateEntry.getCratedetails().add(details);

                sumQty = sumQty.add(d.getQuantity());
                sumAmt = sumAmt.add(lineTotal);
            }
        }

        if (crateEntry.getCratedetails().isEmpty()) {
            throw new IllegalArgumentException("Crate details are required when crate count is greater than zero");
        }
        if (sumQty.compareTo(request.getCrateCount()) != 0) {
            throw new IllegalArgumentException("Crate count does not match the crate lines");
        }

        crateEntry.setCustomer(customer);
        crateEntry.setEntryDate(request.getSaleDate());
        crateEntry.setQuantity(sumQty);
        crateEntry.setTotalAmount(sumAmt);
        return true;
    }

    // compares two money values after rounding both to 2 decimals
    private boolean sameAmount(BigDecimal a, BigDecimal b) {
        return a.setScale(2, RoundingMode.HALF_UP).compareTo(b.setScale(2, RoundingMode.HALF_UP)) == 0;
    }

    // ===================== READ =====================

    public List<Sale> getAllSales() {
        return saleRepository.findAll();
    }

    public Sale getSaleById(Long id) {
        return saleRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Sale not found with id: " + id));
    }

    public List<Sale> getSalesByCustomerId(Long customerId) {
        return saleRepository.findByCustomerId(customerId);
    }

    @Transactional(readOnly = true)
    public List<SaleResponseDTO> last3Sale(Long customerId) {
        List<Sale> sales = saleRepository.findTop3ByCustomerIdOrderBySaleDateDesc(customerId);
        return sales.stream().map(this::convertToResponseDTO).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Page<SaleResponseDTO> getdata(Long customerId, LocalDate startdate, LocalDate enddate, Pageable pageable) {
        return saleRepository.findByCustomerIdAndSaleDateBetweenOrderBySaleDateDesc(customerId, startdate, enddate, pageable)
                .map(this::convertToResponseDTO);
    }

    @Transactional(readOnly = true)
    public List<SaleResponseWithCrate> get30(Long customerId) {
        return saleRepository.findTop30ByCustomerIdOrderBySaleDateDesc(customerId)
                .stream().map(this::toResponseWithCrate).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public SaleResponseWithCrate getSaleByID(Long id) {
        Sale sale = saleRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Sale not found with id: " + id));
        return toResponseWithCrate(sale);
    }

    public List<CrateResponseDTO> getCrateDetailsByCustomerId(Long customerId) {
        return saleRepository.findCrateDetailsByCustomerId(customerId);
    }

    // ===================== RESPONSE BUILDERS =====================

    public SaleResponseDTO convertToResponseDTO(Sale sale) {
        CrateEntry crateEntry = crateEntryRepository.findBySaleId(sale.getId()).orElse(null);

        SaleResponseDTO responseDTO = new SaleResponseDTO();
        responseDTO.setSaleId(sale.getId());
        responseDTO.setCustomername(sale.getCustomer().getName());
        responseDTO.setSaleDate(sale.getSaleDate());
        responseDTO.setTotalsaleAmount(sale.getTotalsaleamount());
        responseDTO.setSaleItems(buildSaleItems(sale, crateEntry));
        responseDTO.setCrateCount(crateEntry != null ? crateEntry.getQuantity() : BigDecimal.ZERO);
        return responseDTO;
    }

    private SaleResponseWithCrate toResponseWithCrate(Sale sale) {
        CrateEntry crateEntry = crateEntryRepository.findBySaleId(sale.getId()).orElse(null);

        SaleResponseWithCrate responseDTO = new SaleResponseWithCrate();
        responseDTO.setSaleId(sale.getId());
        responseDTO.setCustomerId(sale.getCustomer().getId());
        responseDTO.setCustomername(sale.getCustomer().getName());
        responseDTO.setSaleDate(sale.getSaleDate());
        responseDTO.setTotalsaleAmount(sale.getTotalsaleamount());
        responseDTO.setSaleItems(buildSaleItems(sale, crateEntry));
        responseDTO.setCrateCount(crateEntry != null ? crateEntry.getQuantity() : BigDecimal.ZERO);
        return responseDTO;
    }

    // shared by every response: sale items, each with its crate lines (null when there are none)
    private List<SaleItemResDTO> buildSaleItems(Sale sale, CrateEntry crateEntry) {
        Map<Long, List<crateRes>> linesByVegetable = new HashMap<>();
        if (crateEntry != null) {
            for (CrateDetails d : crateEntry.getCratedetails()) {
                if (d.getVegetable() == null) continue;      // old rows have no vegetable link
                crateRes line = new crateRes();
                 line.setCrateName(d.getCratename());
                 line.setQuantity(d.getQuantity());
                 line.setUnitprice(d.getUnitprice());
                 line.setTotal(d.getTotalAmount());
                linesByVegetable
                        .computeIfAbsent(d.getVegetable().getId(), k -> new ArrayList<>())
                        .add(line);
            }
        }

        return sale.getItems().stream().map(item -> {
            SaleItemResDTO itemResDTO = new SaleItemResDTO();
            itemResDTO.setVegetableId(item.getVegitable().getId());
            itemResDTO.setVegetableName(item.getVegitable().getName());
            itemResDTO.setVegetableNameInOdia(item.getVegitable().getOdianame());
            itemResDTO.setKg(item.getKg());
            itemResDTO.setPocket(item.getPocket());
            itemResDTO.setUnits(item.getUnits());
            itemResDTO.setSalePrice(item.getPrice());
            itemResDTO.setTotalAmount(item.getTotalunitprice());
            itemResDTO.setCrateEntryDetails(linesByVegetable.get(item.getVegitable().getId()));  // null if none
            return itemResDTO;
        }).collect(Collectors.toList());
    }
}