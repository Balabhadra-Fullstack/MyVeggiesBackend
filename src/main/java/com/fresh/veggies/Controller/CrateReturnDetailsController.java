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
import com.fresh.veggies.Entity.CrateReturnDetails;
import com.fresh.veggies.Services.CrateReturnDetailsService;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/crate-return-details")
@SecurityRequirement(name = "bearerAuth")
public class CrateReturnDetailsController {

    private final CrateReturnDetailsService crateReturnDetailsService;

    public CrateReturnDetailsController(CrateReturnDetailsService crateReturnDetailsService) {
        this.crateReturnDetailsService = crateReturnDetailsService;
    }

    @PostMapping("/add/{crateReturnId}")
    public ResponseEntity<ApiResponse<CrateReturnDetails>> addCrateReturnDetails(
            @PathVariable Long crateReturnId,
            @Valid @RequestBody CrateReturnDetails details) {
        CrateReturnDetails saved = crateReturnDetailsService.addCrateReturnDetails(
                crateReturnId, details);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new ApiResponse<>("Crate return details added successfully", saved));
    }

    @GetMapping("/getall")
    public ResponseEntity<List<CrateReturnDetails>> getAllCrateReturnDetails() {
        return ResponseEntity.ok(crateReturnDetailsService.getAllCrateReturnDetails());
    }

    @GetMapping("/get/{id}")
    public ResponseEntity<CrateReturnDetails> getCrateReturnDetailsById(@PathVariable Long id) {
        return ResponseEntity.ok(crateReturnDetailsService.getCrateReturnDetailsById(id));
    }

    @GetMapping("/crate-return/{crateReturnId}")
    public ResponseEntity<List<CrateReturnDetails>> getCrateReturnDetailsByCrateReturnId(
            @PathVariable Long crateReturnId) {
        return ResponseEntity.ok(
                crateReturnDetailsService.getCrateReturnDetailsByCrateReturnId(crateReturnId));
    }

    @PutMapping("/update/{id}")
    public ResponseEntity<ApiResponse<CrateReturnDetails>> updateCrateReturnDetails(
            @PathVariable Long id,
            @RequestParam Long crateReturnId,
            @Valid @RequestBody CrateReturnDetails details) {
        CrateReturnDetails updated = crateReturnDetailsService.updateCrateReturnDetails(
                id, crateReturnId, details);
        return ResponseEntity.ok(
                new ApiResponse<>("Crate return details updated successfully", updated));
    }

    @DeleteMapping("/delete/{id}")
    public ResponseEntity<ApiResponse<String>> deleteCrateReturnDetails(@PathVariable Long id) {
        crateReturnDetailsService.deleteCrateReturnDetails(id);
        return ResponseEntity.ok(new ApiResponse<>(
                "Crate return details deleted successfully",
                "Crate return details with id " + id + " has been deleted"));
    }
}
