package com.restaurant.booking_service.service;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.restaurant.booking_service.model.entity.Branch;
import com.restaurant.booking_service.repository.BranchRepository;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class BranchService {

    private final BranchRepository branchRepository;
    private final Validator validator;

    public Branch createBranch(String name, String address, String phone) {
        Branch branch = Branch.builder()
                .name(strip(name))
                .address(blankToNull(address))
                .phone(blankToNull(phone))
                .build();
        validate(branch);
        return branchRepository.save(branch);
    }

    public Branch updateBranch(Integer id, String name, String address, String phone, Boolean active) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("Branch id must be a positive number");
        }
        Branch branch = branchRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Branch " + id + " does not exist"));

        branch.setName(strip(name));
        if (address != null) {
            branch.setAddress(blankToNull(address));
        }
        if (phone != null) {
            branch.setPhone(blankToNull(phone));
        }
        if (active != null) {
            branch.setActive(active);
        }
        validate(branch);
        return branchRepository.saveAndFlush(branch);
    }

    @Transactional(readOnly = true)
    public List<Branch> listBranches() {
        return branchRepository.findAll(Sort.by("id"));
    }

    private void validate(Branch branch) {
        Set<ConstraintViolation<Branch>> violations = validator.validate(branch);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
    }

    private static String strip(String value) {
        return value == null ? null : value.strip();
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}
