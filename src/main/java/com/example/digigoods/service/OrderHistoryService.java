package com.example.digigoods.service;

import com.example.digigoods.dto.OrderHistoryResponse;
import com.example.digigoods.dto.OrderSummaryDTO;
import com.example.digigoods.exception.UnauthorizedAccessException;
import com.example.digigoods.model.Order;
import com.example.digigoods.repository.OrderRepository;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

/**
 * Service for order history operations.
 * Handles retrieval of user order history with proper authorization checks.
 */
@Service
public class OrderHistoryService {

  private final OrderRepository orderRepository;

  public OrderHistoryService(OrderRepository orderRepository) {
    this.orderRepository = orderRepository;
  }

  /**
   * Get paginated order history for a user.
   *
   * @param userId the user ID to get orders for
   * @param pageable pagination parameters
   * @return paginated list of order summaries
   */
  public Page<OrderSummaryDTO> getUserOrders(Long userId, Pageable pageable) {
    if (userId == null) {
      throw new IllegalArgumentException("User ID cannot be null");
    }

    Page<Order> orders = orderRepository.findByUserIdOrderByOrderDateDesc(userId, pageable);
    return orders.map(this::convertToOrderSummary);
  }

  /**
   * Get detailed information for a specific order.
   * Includes authorization check to ensure user can only access their own orders.
   *
   * @param orderId the order ID to retrieve
   * @param authenticatedUserId the ID of the authenticated user
   * @return detailed order information
   * @throws UnauthorizedAccessException if user tries to access another user's order
   * @throws RuntimeException if order is not found
   */
  public OrderHistoryResponse getOrderById(Long orderId, Long authenticatedUserId) {
    if (orderId == null || authenticatedUserId == null) {
      throw new IllegalArgumentException("Order ID and authenticated user ID cannot be null");
    }

    Order order = orderRepository.findById(orderId)
        .orElseThrow(() -> new RuntimeException("Order not found with ID: " + orderId));

    // Authorization check: users can only access their own orders
    if (!order.getUser().getId().equals(authenticatedUserId)) {
      throw new UnauthorizedAccessException("User cannot access another user's order");
    }

    return convertToOrderHistoryResponse(order);
  }

  /**
   * Get orders filtered by status for a specific user.
   *
   * @param userId the user ID
   * @param status the order status to filter by (can be null for all statuses)
   * @param pageable pagination parameters
   * @return paginated list of filtered orders
   */
  public Page<OrderSummaryDTO> getOrdersByStatus(Long userId, String status, Pageable pageable) {
    if (userId == null) {
      throw new IllegalArgumentException("User ID cannot be null");
    }

    Page<Order> orders;
    if (status == null || status.trim().isEmpty()) {
      // If no status specified, return all orders
      orders = orderRepository.findByUserIdOrderByOrderDateDesc(userId, pageable);
    } else {
      // Filter by status - for now we'll use a simple approach
      // In a real application, you might have an OrderStatus enum
      orders = orderRepository.findByUserIdOrderByOrderDateDesc(userId, pageable);
      // Note: This is a simplified implementation. In practice, you'd have proper status filtering
    }

    return orders.map(this::convertToOrderSummary);
  }

  /**
   * Get total number of orders for a user.
   *
   * @param userId the user ID
   * @return total count of orders
   */
  public long getTotalOrderCount(Long userId) {
    if (userId == null) {
      throw new IllegalArgumentException("User ID cannot be null");
    }
    return orderRepository.countByUserId(userId);
  }

  /**
   * Convert Order entity to OrderSummaryDTO for list views.
   */
  private OrderSummaryDTO convertToOrderSummary(Order order) {
    OrderSummaryDTO summary = new OrderSummaryDTO();
    summary.setOrderId(order.getId());
    summary.setOrderDate(order.getOrderDate());
    summary.setOriginalSubtotal(order.getOriginalSubtotal());
    summary.setFinalPrice(order.getFinalPrice());
    summary.setProductCount(order.getProducts().size());
    summary.setDiscountCount(order.getAppliedDiscounts().size());
    return summary;
  }

  /**
   * Convert Order entity to detailed OrderHistoryResponse.
   */
  private OrderHistoryResponse convertToOrderHistoryResponse(Order order) {
    OrderHistoryResponse response = new OrderHistoryResponse();
    response.setOrderId(order.getId());
    response.setOrderDate(order.getOrderDate());
    response.setOriginalSubtotal(order.getOriginalSubtotal());
    response.setFinalPrice(order.getFinalPrice());
    
    // Convert products to simple list for response
    response.setProducts(order.getProducts().stream()
        .map(product -> product.getName() + " ($" + product.getPrice() + ")")
        .collect(Collectors.toList()));
    
    // Convert discounts to simple list for response  
    response.setAppliedDiscounts(order.getAppliedDiscounts().stream()
        .map(discount -> discount.getCode() + " (" + discount.getPercentage() + "%)")
        .collect(Collectors.toList()));
    
    return response;
  }
}
