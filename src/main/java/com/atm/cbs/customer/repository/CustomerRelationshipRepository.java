package com.atm.cbs.customer.repository;

import com.atm.cbs.customer.domain.CustomerRelationship;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CustomerRelationshipRepository extends JpaRepository<CustomerRelationship, Long> {

    List<CustomerRelationship> findByCustomerId(Long customerId);
}
