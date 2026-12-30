package com.fresh.veggies.Controller;

import java.time.LocalDate;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.validation.annotation.Validated;

import com.fresh.veggies.DTO.ApiResponse;
import com.fresh.veggies.DTO.CustomerCrateBalanceDTO;
import com.fresh.veggies.DTO.crateReturnRequestDTO;
import com.fresh.veggies.DTO.crateReturnResDTO;
import com.fresh.veggies.Entity.CrateReturnEntry;
import com.fresh.veggies.Services.CustomerCrateBalanceService;
import com.fresh.veggies.Services.CrateReturnEntryService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;

@RestController
@Validated
@RequestMapping("/api/crate-return")
@SecurityRequirement(name = "bearerAuth")
public class CrateReturnEntryController {

    private final CrateReturnEntryService crateReturnEntryService;
    private final CustomerCrateBalanceService customerCrateBalanceService;

    public CrateReturnEntryController(
            CrateReturnEntryService crateReturnEntryService,
            CustomerCrateBalanceService customerCrateBalanceService) {
        this.crateReturnEntryService = crateReturnEntryService;
        this.customerCrateBalanceService = customerCrateBalanceService;
    }

    @PostMapping("/add")
    public ResponseEntity<ApiResponse<crateReturnResDTO>> addCrateReturnEntry(@Valid @RequestBody crateReturnRequestDTO crateReturnEntry) {
       crateReturnResDTO savedEntry = crateReturnEntryService.addCrateReturnEntry(crateReturnEntry);
                           if(savedEntry==null){
                               ApiResponse<crateReturnResDTO> response=new ApiResponse<>(); 
                               response.setSuccess(false);
                               response.setMessage("Failed to add crate return entry");
                               return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
                           }
                        ApiResponse<crateReturnResDTO> response=new ApiResponse<>(); 
                        response.setSuccess(true);
                        response.setMessage("Crate return entry added successfully");
                        response.setData(savedEntry);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/getall")
    public ResponseEntity<List<CrateReturnEntry>> getAllCrateReturnEntries() {
        return ResponseEntity.ok(crateReturnEntryService.getAllCrateReturnEntries());
    }

    @GetMapping("/get/{id}")
    public ResponseEntity<CrateReturnEntry> getCrateReturnEntryById(@PathVariable Long id) {
        return ResponseEntity.ok(crateReturnEntryService.getCrateReturnEntryById(id));
    }

    @GetMapping("/customer/{customerId}")
    public ResponseEntity<List<CrateReturnEntry>> getCrateReturnEntriesByCustomerId(@PathVariable Long customerId) {
        return ResponseEntity.ok(crateReturnEntryService.getCrateReturnEntriesByCustomerId(customerId));
    }

    @GetMapping("/customer/{customerId}/crate-balances")
    public ResponseEntity<List<CustomerCrateBalanceDTO>> getCustomerCrateBalances(
            @PathVariable Long customerId) {
        return ResponseEntity.ok(customerCrateBalanceService.getBalances(customerId));
    }

    @GetMapping("/customer/{customerId}/date-range")
    public ResponseEntity<Page<CrateReturnEntry>> getCrateReturnEntriesBetweenDates(
            @PathVariable Long customerId,
            @RequestParam LocalDate startDate,
            @RequestParam LocalDate endDate,
            @Min(0) @RequestParam(defaultValue = "0") int page,
            @Positive @RequestParam(defaultValue = "30") int size) {
        Pageable pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(crateReturnEntryService.getCrateReturnEntriesBetweenDates(
                customerId, startDate, endDate, pageable));
    }

    @PutMapping("/update/{id}")
    public ResponseEntity<crateReturnResDTO> updateCrateReturnEntry(@PathVariable Long id, @Valid @RequestBody crateReturnRequestDTO crateReturnEntry) {
        return ResponseEntity.ok(crateReturnEntryService.updateCrateReturnEntry(id, crateReturnEntry));
    }

    @DeleteMapping("/delete/{id}")
    public ResponseEntity<String> deleteCrateReturnEntry(@PathVariable Long id) {
        crateReturnEntryService.deleteCrateReturnEntry(id);
        return ResponseEntity.ok("Crate return entry deleted successfully");
    }
}
