package dev.leli.reliability.order;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface OrderRepository extends JpaRepository<OrderEntity, String> {
    Optional<OrderEntity> findByTenantIdAndCustomerIdAndClientRequestId(
            String tenantId,
            String customerId,
            String clientRequestId
    );

    Optional<OrderEntity> findByTenantIdAndId(String tenantId, String id);
}

