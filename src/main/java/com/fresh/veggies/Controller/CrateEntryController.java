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

import com.fresh.veggies.DTO.CrateOptionDTO;
import com.fresh.veggies.Entity.CrateEntry;
import com.fresh.veggies.Services.CrateEntryService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;

@RestController
@Validated
@RequestMapping("/api/crate-entry")
@SecurityRequirement(name = "bearerAuth")
public class CrateEntryController {

    private final CrateEntryService crateEntryService;

    public CrateEntryController(CrateEntryService crateEntryService) {
        this.crateEntryService = crateEntryService;
    }

    @PostMapping("/add")
    public ResponseEntity<CrateEntry> addCrateEntry(@Valid @RequestBody CrateEntry crateEntry) {
        return ResponseEntity.status(HttpStatus.CREATED).body(crateEntryService.addCrateEntry(crateEntry));
    }

    @GetMapping("/getall")
    public ResponseEntity<List<CrateEntry>> getAllCrateEntries() {
        return ResponseEntity.ok(crateEntryService.getAllCrateEntries());
    }

    @GetMapping("/get/{id}")
    public ResponseEntity<CrateEntry> getCrateEntryById(@PathVariable Long id) {
        return ResponseEntity.ok(crateEntryService.getCrateEntryById(id));
    }

    @GetMapping("/customer/{customerId}")
    public ResponseEntity<List<CrateEntry>> getCrateEntriesByCustomerId(@PathVariable Long customerId) {
        return ResponseEntity.ok(crateEntryService.getCrateEntriesByCustomerId(customerId));
    }

    @GetMapping("/customer/{customerId}/date-range")
    public ResponseEntity<Page<CrateEntry>> getCrateEntriesBetweenDates(
            @PathVariable Long customerId,
            @RequestParam LocalDate startDate,
            @RequestParam LocalDate endDate,
            @Min(0) @RequestParam(defaultValue = "0") int page,
            @Positive @RequestParam(defaultValue = "30") int size) {
        Pageable pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(
                crateEntryService.getCrateEntriesBetweenDates(customerId, startDate, endDate, pageable));
    }

    @GetMapping("/customer/{customerId}/crate-options")
    public ResponseEntity<List<CrateOptionDTO>> getIssuedCrateOptionsByCustomerId(
            @PathVariable Long customerId) {
        return ResponseEntity.ok(crateEntryService.getIssuedCrateOptionsByCustomerId(customerId));
    }

    @PutMapping("/update/{id}")
    public ResponseEntity<CrateEntry> updateCrateEntry(@PathVariable Long id, @Valid @RequestBody CrateEntry crateEntry) {
        return ResponseEntity.ok(crateEntryService.updateCrateEntry(id, crateEntry));
    }

    @DeleteMapping("/delete/{id}")
    public ResponseEntity<String> deleteCrateEntry(@PathVariable Long id) {
        crateEntryService.deleteCrateEntry(id);
        return ResponseEntity.ok("Crate entry deleted successfully");
    }
}
