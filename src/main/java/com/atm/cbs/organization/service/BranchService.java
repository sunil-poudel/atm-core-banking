package com.atm.cbs.organization.service;

import com.atm.cbs.common.exception.ResourceNotFoundException;
import com.atm.cbs.organization.domain.Branch;
import com.atm.cbs.organization.repository.BranchRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BranchService {

    private final BranchRepository branchRepository;

    public BranchService(BranchRepository branchRepository) {
        this.branchRepository = branchRepository;
    }

    public List<Branch> getAllBranches() {
        return branchRepository.findAll();
    }

    public Branch getBranchById(Long id) {
        return branchRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Branch", id));
    }

    public Branch getBranchByCode(String code) {
        return branchRepository.findByBranchCode(code).orElseThrow(() -> new ResourceNotFoundException("Branch", code));
    }

    @Transactional
    public Branch createBranch(Branch branch) {
        return branchRepository.save(branch);
    }
}
