package com.property.management.repository;

import com.property.management.entity.WorkOrder;
import com.property.management.entity.Staff;
import com.property.management.entity.RepairOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface WorkOrderRepository extends JpaRepository<WorkOrder, Long> {
    Optional<WorkOrder> findByRepairOrder(RepairOrder repairOrder);
    List<WorkOrder> findByAssignedTo(Staff staff);
    List<WorkOrder> findByStatus(WorkOrder.Status status);
    List<WorkOrder> findByAssignedToOrderByCreatedAtDesc(Staff staff);
}
