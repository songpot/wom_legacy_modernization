package com.cat.wom.infrastructure.persistence.repo;

import com.cat.wom.infrastructure.persistence.entity.OrderStepEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderStepJpaRepository extends JpaRepository<OrderStepEntity, Long> {

    List<OrderStepEntity> findByOrderItemIdOrderBySequenceAsc(long orderItemId);
}
