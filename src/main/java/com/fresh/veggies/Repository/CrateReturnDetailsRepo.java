package com.fresh.veggies.Repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.fresh.veggies.Entity.CrateReturnDetails;

public interface CrateReturnDetailsRepo extends JpaRepository<CrateReturnDetails, Long> {
    List<CrateReturnDetails> findByCrateReturnId(Long crateReturnId);
}
