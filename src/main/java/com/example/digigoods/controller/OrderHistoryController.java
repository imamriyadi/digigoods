package com.example.digigoods.controller;

import com.example.digigoods.dto.OrderHistoryResponse;
import com.example.digigoods.dto.OrderSummaryDTO;
import com.example.digigoods.service.OrderHistoryService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controller for order history endpoints.
 * Provides REST API for users to access their order history.
 */
@RestController
@RequestMapping("/orders")
public class OrderHistoryController {

  private final OrderHistoryService orderHistoryService;

  public OrderHistoryController(OrderHistoryService orderHistoryService) {
    this.orderHistoryService = orderHistoryService;
  }

  /**
   * Get paginated order history for the authenticated user.
   *
   * @param page page number (0-based, default: 0)
   * @param size page size (default: 10)
   * @param status optional status filter
   * @param authentication the authenticated user
   * @return paginated list of order summaries
   */
  @GetMapping
  public ResponseEntity<Page<OrderSummaryDTO>> getUserOrders(
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "10") int size,
      @RequestParam(required = false) String status,
      Authentication authentication) {
    
    Long userId = extractUserIdFromAuthentication(authentication);
    Pageable pageable = PageRequest.of(page, size);
    
    Page<OrderSummaryDTO> orders;
    if (status != null && !status.trim().isEmpty()) {
      orders = orderHistoryService.getOrdersByStatus(userId, status, pageable);
    } else {
      orders = orderHistoryService.getUserOrders(userId, pageable);
    }
    
    return ResponseEntity.ok(orders);
  }

  /**
   * Get detailed information for a specific order.
   *
   * @param orderId the order ID
   * @param authentication the authenticated user
   * @return detailed order information
   */
  @GetMapping("/{orderId}")
  public ResponseEntity<OrderHistoryResponse> getOrderById(
      @PathVariable Long orderId,
      Authentication authentication) {
    
    Long userId = extractUserIdFromAuthentication(authentication);
    OrderHistoryResponse order = orderHistoryService.getOrderById(orderId, userId);
    
    return ResponseEntity.ok(order);
  }

  /**
   * Get total order count for the authenticated user.
   *
   * @param authentication the authenticated user
   * @return total order count
   */
  @GetMapping("/count")
  public ResponseEntity<Long> getTotalOrderCount(Authentication authentication) {
    Long userId = extractUserIdFromAuthentication(authentication);
    long count = orderHistoryService.getTotalOrderCount(userId);
    
    return ResponseEntity.ok(count);
  }

  /**
   * Extract user ID from Spring Security Authentication object.
   * This assumes the JWT token contains the user ID as a claim.
   */
  private Long extractUserIdFromAuthentication(Authentication authentication) {
    // In a real implementation, this would extract the user ID from the JWT token
    // For now, we'll use a simplified approach
    String username = authentication.getName();
    
    // This is a placeholder - in practice, you'd extract the user ID from JWT claims
    // or look it up from the database using the username
    return 1L; // Simplified for demo purposes
  }
}
