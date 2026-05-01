package com.property.management.repository;

import com.property.management.entity.RepairOrder;
import com.property.management.entity.Owner;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface RepairOrderRepository extends JpaRepository<RepairOrder, Long> {
    List<RepairOrder> findByOwner(Owner owner);
    List<RepairOrder> findByStatus(RepairOrder.Status status);
    List<RepairOrder> findByOwnerOrderByCreatedAtDesc(Owner owner);
}
