package com.atm.cbs.customer.repository;

import com.atm.cbs.customer.domain.Customer;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface CustomerRepository extends JpaRepository<Customer, Long> {

    Optional<Customer> findByCifNumber(String cifNumber);

    List<Customer> findByHomeBranchId(Long homeBranchId);

    @Query("SELECT c FROM Customer c WHERE LOWER(c.firstName) LIKE LOWER(CONCAT('%', :query, '%')) "
            + "OR LOWER(c.lastName) LIKE LOWER(CONCAT('%', :query, '%')) "
            + "OR LOWER(c.businessLegalName) LIKE LOWER(CONCAT('%', :query, '%')) "
            + "OR c.cifNumber LIKE CONCAT('%', :query, '%')")
    List<Customer> searchCustomers(@Param("query") String query);
}
