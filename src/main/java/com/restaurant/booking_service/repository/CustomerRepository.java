package com.restaurant.booking_service.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.restaurant.booking_service.model.entity.Customer;

public interface CustomerRepository extends JpaRepository<Customer, Integer> {

    Optional<Customer> findByPhone(String phone);
}
