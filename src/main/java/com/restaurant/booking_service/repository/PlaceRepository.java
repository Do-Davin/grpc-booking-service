package com.restaurant.booking_service.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.restaurant.booking_service.model.entity.Place;

public interface PlaceRepository extends JpaRepository<Place, Integer> {

    List<Place> findByBranchIdAndActiveTrueOrderByTypeAscIdAsc(Integer branchId);
}
