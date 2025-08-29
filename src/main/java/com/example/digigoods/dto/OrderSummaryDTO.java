package com.example.digigoods.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for order summary information in list views.
 * Contains essential order information without full details.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderSummaryDto {

  private Long orderId;
  private LocalDateTime orderDate;
  private BigDecimal originalSubtotal;
  private BigDecimal finalPrice;
  private Integer productCount;
  private Integer discountCount;
}
