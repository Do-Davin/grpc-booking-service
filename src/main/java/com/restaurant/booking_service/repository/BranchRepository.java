package com.restaurant.booking_service.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.restaurant.booking_service.model.entity.Branch;

public interface BranchRepository extends JpaRepository<Branch, Integer> {

}
