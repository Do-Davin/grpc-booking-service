package com.restaurant.booking_service.service;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.restaurant.booking_service.model.entity.Place;
import com.restaurant.booking_service.repository.PlaceRepository;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PlaceService {

    private final PlaceRepository placeRepository;

    @Transactional(readOnly = true)
    public List<Place> listPlaces(Integer branchId) {
        return placeRepository.findByBranchIdAndActiveTrueOrderByTypeAscIdAsc(branchId);
    }
}
