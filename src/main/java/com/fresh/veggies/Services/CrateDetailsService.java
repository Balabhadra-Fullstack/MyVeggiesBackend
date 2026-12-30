package com.fresh.veggies.Services;

import java.math.RoundingMode;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fresh.veggies.Entity.CrateDetails;
import com.fresh.veggies.Entity.CrateEntry;
import com.fresh.veggies.Entity.Vegetable;
import com.fresh.veggies.Repository.CrateDetailsRepo;
import com.fresh.veggies.Repository.CrateEntryRepo;
import com.fresh.veggies.Repository.VegetableRepo;

@Service
public class CrateDetailsService {

    private final CrateDetailsRepo crateDetailsRepository;
    private final CrateEntryRepo crateEntryRepository;
    private final VegetableRepo vegetableRepository;

    public CrateDetailsService(
            CrateDetailsRepo crateDetailsRepository,
            CrateEntryRepo crateEntryRepository,
            VegetableRepo vegetableRepository) {
        this.crateDetailsRepository = crateDetailsRepository;
        this.crateEntryRepository = crateEntryRepository;
        this.vegetableRepository = vegetableRepository;
    }

    @Transactional
    public CrateDetails addCrateDetails(Long crateEntryId, Long vegetableId, CrateDetails details) {
        CrateEntry crateEntry = getCrateEntry(crateEntryId);
        details.setCrateEntry(crateEntry);
        details.setVegetable(getVegetableIfProvided(vegetableId));
        calculateTotal(details);
        return crateDetailsRepository.save(details);
    }

    public List<CrateDetails> getAllCrateDetails() {
        return crateDetailsRepository.findAll();
    }

    public CrateDetails getCrateDetailsById(Long id) {
        return crateDetailsRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Crate details not found with id: " + id));
    }

    public List<CrateDetails> getCrateDetailsByCrateEntryId(Long crateEntryId) {
        getCrateEntry(crateEntryId);
        return crateDetailsRepository.findByCrateEntryId(crateEntryId);
    }

    public List<CrateDetails> getCrateDetailsByVegetableId(Long vegetableId) {
        vegetableRepository.findById(vegetableId)
                .orElseThrow(() -> new RuntimeException("Vegetable not found with id: " + vegetableId));
        return crateDetailsRepository.findByVegetableId(vegetableId);
    }

    @Transactional
    public CrateDetails updateCrateDetails(
            Long id, Long crateEntryId, Long vegetableId, CrateDetails request) {
        CrateDetails existing = getCrateDetailsById(id);
        existing.setCrateEntry(getCrateEntry(crateEntryId));
        existing.setVegetable(getVegetableIfProvided(vegetableId));
        existing.setCratename(request.getCratename());
        existing.setQuantity(request.getQuantity());
        existing.setUnitprice(request.getUnitprice());
        calculateTotal(existing);
        return crateDetailsRepository.save(existing);
    }

    @Transactional
    public void deleteCrateDetails(Long id) {
        crateDetailsRepository.delete(getCrateDetailsById(id));
    }

    private CrateEntry getCrateEntry(Long crateEntryId) {
        return crateEntryRepository.findById(crateEntryId)
                .orElseThrow(() -> new RuntimeException("Crate entry not found with id: " + crateEntryId));
    }

    private Vegetable getVegetableIfProvided(Long vegetableId) {
        if (vegetableId == null) {
            return null;
        }
        return vegetableRepository.findById(vegetableId)
                .orElseThrow(() -> new RuntimeException("Vegetable not found with id: " + vegetableId));
    }

    private void calculateTotal(CrateDetails details) {
        if (details.getQuantity() != null && details.getUnitprice() != null) {
            details.setTotalAmount(details.getQuantity()
                    .multiply(details.getUnitprice())
                    .setScale(2, RoundingMode.HALF_UP));
        }
    }
}
