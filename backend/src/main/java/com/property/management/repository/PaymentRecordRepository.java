package com.property.management.repository;

import com.property.management.entity.PaymentRecord;
import com.property.management.entity.Owner;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface PaymentRecordRepository extends JpaRepository<PaymentRecord, Long> {
    List<PaymentRecord> findByOwnerOrderByPaidAtDesc(Owner owner);
}
