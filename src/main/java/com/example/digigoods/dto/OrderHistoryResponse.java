package com.example.digigoods.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for detailed order history response.
 * Contains complete order information including products and discounts.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderHistoryResponse {

  private Long orderId;
  private LocalDateTime orderDate;
  private BigDecimal originalSubtotal;
  private BigDecimal finalPrice;
  private List<String> products;
  private List<String> appliedDiscounts;
}
