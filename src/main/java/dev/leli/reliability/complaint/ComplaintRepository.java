package dev.leli.reliability.complaint;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ComplaintRepository extends JpaRepository<ComplaintEntity, String> {
    Optional<ComplaintEntity> findByTenantIdAndOrderIdAndType(String tenantId, String orderId, String type);
}

