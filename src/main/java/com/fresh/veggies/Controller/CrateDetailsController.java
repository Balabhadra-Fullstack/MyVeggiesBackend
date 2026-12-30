package com.fresh.veggies.Controller;

import java.util.List;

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

import com.fresh.veggies.DTO.ApiResponse;
import com.fresh.veggies.Entity.CrateDetails;
import com.fresh.veggies.Services.CrateDetailsService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/crate-details")
@SecurityRequirement(name = "bearerAuth")
public class CrateDetailsController {

    private final CrateDetailsService crateDetailsService;

    public CrateDetailsController(CrateDetailsService crateDetailsService) {
        this.crateDetailsService = crateDetailsService;
    }

    @PostMapping("/add/{crateEntryId}")
    public ResponseEntity<ApiResponse<CrateDetails>> addCrateDetails(
            @PathVariable Long crateEntryId,
            @RequestParam(required = false) Long vegetableId,
            @Valid @RequestBody CrateDetails details) {
        CrateDetails saved = crateDetailsService.addCrateDetails(crateEntryId, vegetableId, details);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ApiResponse<>("Crate details added successfully", saved));
    }

    @GetMapping("/getall")
    public ResponseEntity<List<CrateDetails>> getAllCrateDetails() {
        return ResponseEntity.ok(crateDetailsService.getAllCrateDetails());
    }

    @GetMapping("/get/{id}")
    public ResponseEntity<CrateDetails> getCrateDetailsById(@PathVariable Long id) {
        return ResponseEntity.ok(crateDetailsService.getCrateDetailsById(id));
    }

    @GetMapping("/crate-entry/{crateEntryId}")
    public ResponseEntity<List<CrateDetails>> getCrateDetailsByCrateEntryId(
            @PathVariable Long crateEntryId) {
        return ResponseEntity.ok(crateDetailsService.getCrateDetailsByCrateEntryId(crateEntryId));
    }

    @GetMapping("/vegetable/{vegetableId}")
    public ResponseEntity<List<CrateDetails>> getCrateDetailsByVegetableId(
            @PathVariable Long vegetableId) {
        return ResponseEntity.ok(crateDetailsService.getCrateDetailsByVegetableId(vegetableId));
    }

    @PutMapping("/update/{id}")
    public ResponseEntity<ApiResponse<CrateDetails>> updateCrateDetails(
            @PathVariable Long id,
            @RequestParam Long crateEntryId,
            @RequestParam(required = false) Long vegetableId,
            @Valid @RequestBody CrateDetails details) {
        CrateDetails updated = crateDetailsService.updateCrateDetails(
                id, crateEntryId, vegetableId, details);
        return ResponseEntity.ok(new ApiResponse<>("Crate details updated successfully", updated));
    }

    @DeleteMapping("/delete/{id}")
    public ResponseEntity<ApiResponse<String>> deleteCrateDetails(@PathVariable Long id) {
        crateDetailsService.deleteCrateDetails(id);
        return ResponseEntity.ok(new ApiResponse<>(
                "Crate details deleted successfully",
                "Crate details with id " + id + " has been deleted"));
    }
}
