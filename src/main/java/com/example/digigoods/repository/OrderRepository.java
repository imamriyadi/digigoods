package com.example.digigoods.repository;

import com.example.digigoods.model.Order;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Repository interface for Order entity.
 */
@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

  /**
   * Find orders by user ID ordered by order date descending.
   *
   * @param userId the user ID
   * @param pageable pagination parameters
   * @return paginated orders
   */
  Page<Order> findByUserIdOrderByOrderDateDesc(Long userId, Pageable pageable);

  /**
   * Count total orders for a user.
   *
   * @param userId the user ID
   * @return total order count
   */
  long countByUserId(Long userId);
}
