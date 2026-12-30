package com.fresh.veggies.Services;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fresh.veggies.Entity.CrateReturnDetails;
import com.fresh.veggies.Entity.CrateReturnEntry;
import com.fresh.veggies.Repository.CrateReturnDetailsRepo;
import com.fresh.veggies.Repository.CrateReturnEntryRepo;

@Service
public class CrateReturnDetailsService {

    private final CrateReturnDetailsRepo crateReturnDetailsRepository;
    private final CrateReturnEntryRepo crateReturnEntryRepository;

    public CrateReturnDetailsService(
            CrateReturnDetailsRepo crateReturnDetailsRepository,
            CrateReturnEntryRepo crateReturnEntryRepository) {
        this.crateReturnDetailsRepository = crateReturnDetailsRepository;
        this.crateReturnEntryRepository = crateReturnEntryRepository;
    }

    @Transactional
    public CrateReturnDetails addCrateReturnDetails(
            Long crateReturnId, CrateReturnDetails details) {
        CrateReturnEntry crateReturn = getCrateReturnEntry(crateReturnId);
        details.setCrateReturn(crateReturn);
        calculateTotal(details);
        CrateReturnDetails saved = crateReturnDetailsRepository.save(details);
        recalculateReturnTotal(crateReturn);
        return saved;
    }

    public List<CrateReturnDetails> getAllCrateReturnDetails() {
        return crateReturnDetailsRepository.findAll();
    }

    public CrateReturnDetails getCrateReturnDetailsById(Long id) {
        return crateReturnDetailsRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Crate return details not found with id: " + id));
    }

    public List<CrateReturnDetails> getCrateReturnDetailsByCrateReturnId(Long crateReturnId) {
        getCrateReturnEntry(crateReturnId);
        return crateReturnDetailsRepository.findByCrateReturnId(crateReturnId);
    }

    @Transactional
    public CrateReturnDetails updateCrateReturnDetails(
            Long id, Long crateReturnId, CrateReturnDetails request) {
        CrateReturnDetails existing = getCrateReturnDetailsById(id);
        CrateReturnEntry previousCrateReturn = existing.getCrateReturn();
        CrateReturnEntry crateReturn = getCrateReturnEntry(crateReturnId);
        existing.setCrateReturn(crateReturn);
        existing.setCratename(request.getCratename());
        existing.setQuantity(request.getQuantity());
        existing.setUnitamount(request.getUnitamount());
        calculateTotal(existing);
        CrateReturnDetails updated = crateReturnDetailsRepository.save(existing);
        recalculateReturnTotal(crateReturn);
        if (previousCrateReturn != null
                && !previousCrateReturn.getId().equals(crateReturn.getId())) {
            recalculateReturnTotal(previousCrateReturn);
        }
        return updated;
    }

    @Transactional
    public void deleteCrateReturnDetails(Long id) {
        CrateReturnDetails existing = getCrateReturnDetailsById(id);
        CrateReturnEntry crateReturn = existing.getCrateReturn();
        crateReturnDetailsRepository.delete(existing);
        crateReturnDetailsRepository.flush();
        recalculateReturnTotal(crateReturn);
    }

    private CrateReturnEntry getCrateReturnEntry(Long crateReturnId) {
        return crateReturnEntryRepository.findById(crateReturnId)
                .orElseThrow(() -> new RuntimeException(
                        "Crate return entry not found with id: " + crateReturnId));
    }

    private void calculateTotal(CrateReturnDetails details) {
        if (details.getQuantity() != null && details.getUnitamount() != null) {
            details.setTotalAmount(details.getQuantity()
                    .multiply(details.getUnitamount())
                    .setScale(2, RoundingMode.HALF_UP));
        }
    }

    private void recalculateReturnTotal(CrateReturnEntry crateReturn) {
        BigDecimal total = crateReturnDetailsRepository
                .findByCrateReturnId(crateReturn.getId())
                .stream()
                .map(CrateReturnDetails::getTotalAmount)
                .filter(amount -> amount != null)
                .reduce(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                        (sum, amount) -> sum.add(amount).setScale(2, RoundingMode.HALF_UP));
        crateReturn.setReturnTotal(total);
        crateReturnEntryRepository.save(crateReturn);
    }
}
