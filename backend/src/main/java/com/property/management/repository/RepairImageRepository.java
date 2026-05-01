package com.property.management.repository;

import com.property.management.entity.RepairImage;
import com.property.management.entity.RepairOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface RepairImageRepository extends JpaRepository<RepairImage, Long> {
    List<RepairImage> findByRepairOrder(RepairOrder repairOrder);
}
