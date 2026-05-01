package com.property.management.repository;

import com.property.management.entity.Bill;
import com.property.management.entity.Owner;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface BillRepository extends JpaRepository<Bill, Long> {
    List<Bill> findByOwner(Owner owner);
    List<Bill> findByOwnerOrderByCreatedAtDesc(Owner owner);
    List<Bill> findByStatus(Bill.Status status);
    List<Bill> findByOwnerAndStatus(Owner owner, Bill.Status status);
}
