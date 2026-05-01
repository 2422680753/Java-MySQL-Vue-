package com.property.management.repository;

import com.property.management.entity.WorkOrderProgress;
import com.property.management.entity.WorkOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface WorkOrderProgressRepository extends JpaRepository<WorkOrderProgress, Long> {
    List<WorkOrderProgress> findByWorkOrderOrderByCreatedAtAsc(WorkOrder workOrder);
}
