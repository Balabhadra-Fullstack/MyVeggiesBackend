package com.fresh.veggies.Repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.fresh.veggies.Entity.CrateDetails;

public interface CrateDetailsRepo extends JpaRepository<CrateDetails, Long> {
    List<CrateDetails> findByCrateEntryId(Long crateEntryId);

    List<CrateDetails> findByVegetableId(Long vegetableId);
}
