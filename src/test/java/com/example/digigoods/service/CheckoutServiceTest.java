package com.example.digigoods.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.digigoods.dto.CheckoutRequest;
import com.example.digigoods.dto.OrderResponse;
import com.example.digigoods.exception.ExcessiveDiscountException;
import com.example.digigoods.exception.UnauthorizedAccessException;
import com.example.digigoods.model.Discount;
import com.example.digigoods.model.DiscountType;
import com.example.digigoods.model.Order;
import com.example.digigoods.model.Product;
import com.example.digigoods.model.User;
import com.example.digigoods.repository.OrderRepository;
import com.example.digigoods.repository.UserRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Comprehensive unit tests for CheckoutService.
 * Tests all public methods, edge cases, exception scenarios, and business logic branches.
 */
@ExtendWith(MockitoExtension.class)
class CheckoutServiceTest {

  @Mock
  private ProductService productService;

  @Mock
  private DiscountService discountService;

  @Mock
  private OrderRepository orderRepository;

  @Mock
  private UserRepository userRepository;

  @InjectMocks
  private CheckoutService checkoutService;

  private CheckoutRequest validCheckoutRequest;
  private User testUser;
  private Product product1;
  private Product product2;
  private Discount generalDiscount;
  private Discount productSpecificDiscount;

  @BeforeEach
  void setUp() {
    // Arrange - Set up test data
    testUser = new User(1L, "testuser", "password");

    product1 = new Product(1L, "Product 1", new BigDecimal("100.00"), 10);
    product2 = new Product(2L, "Product 2", new BigDecimal("50.00"), 5);

    generalDiscount = new Discount();
    generalDiscount.setId(1L);
    generalDiscount.setCode("GENERAL20");
    generalDiscount.setPercentage(new BigDecimal("20.00"));
    generalDiscount.setType(DiscountType.GENERAL);
    generalDiscount.setValidFrom(LocalDate.now().minusDays(1));
    generalDiscount.setValidUntil(LocalDate.now().plusDays(30));
    generalDiscount.setRemainingUses(10);

    productSpecificDiscount = new Discount();
    productSpecificDiscount.setId(2L);
    productSpecificDiscount.setCode("PRODUCT10");
    productSpecificDiscount.setPercentage(new BigDecimal("10.00"));
    productSpecificDiscount.setType(DiscountType.PRODUCT_SPECIFIC);
    productSpecificDiscount.setValidFrom(LocalDate.now().minusDays(1));
    productSpecificDiscount.setValidUntil(LocalDate.now().plusDays(30));
    productSpecificDiscount.setRemainingUses(5);
    productSpecificDiscount.setApplicableProducts(Set.of(product1));

    validCheckoutRequest = new CheckoutRequest();
    validCheckoutRequest.setUserId(1L);
    validCheckoutRequest.setProductIds(Arrays.asList(1L, 2L));
    validCheckoutRequest.setDiscountCodes(Arrays.asList("GENERAL20"));
  }

  @Nested
  @DisplayName("Process Checkout Tests")
  class ProcessCheckoutTests {

    @Test
    @DisplayName("Given valid checkout request, when processing checkout, "
        + "then return order response successfully")
    void givenValidCheckoutRequest_whenProcessingCheckout_thenReturnOrderResponseSuccessfully() {
      // Arrange
      List<Product> products = Arrays.asList(product1, product2);
      List<Discount> discounts = Arrays.asList(generalDiscount);

      when(productService.getProductsByIds(validCheckoutRequest.getProductIds()))
          .thenReturn(products);
      when(discountService.validateAndGetDiscounts(validCheckoutRequest.getDiscountCodes()))
          .thenReturn(discounts);
      when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
      when(orderRepository.save(any(Order.class))).thenReturn(new Order());

      // Act
      OrderResponse result = checkoutService.processCheckout(validCheckoutRequest, 1L);

      // Assert
      assertThat(result).isNotNull();
      assertThat(result.getMessage()).isEqualTo("Order created successfully!");
      assertThat(result.getFinalPrice()).isEqualTo(new BigDecimal("120.00")); // 150 - 20% = 120

      // Verify all service interactions
      verify(productService).getProductsByIds(validCheckoutRequest.getProductIds());
      verify(discountService).validateAndGetDiscounts(validCheckoutRequest.getDiscountCodes());
      verify(userRepository).findById(1L);
      verify(orderRepository).save(any(Order.class));
      verify(productService).validateAndUpdateStock(validCheckoutRequest.getProductIds());
      verify(discountService).updateDiscountUsage(discounts);
    }

    @Test
    @DisplayName("Given checkout request with no discounts, when processing checkout, "
        + "then return order response with original price")
    void givenCheckoutRequestWithNoDiscounts_whenProcessingCheckout_thenReturnOriginalPrice() {
      // Arrange
      CheckoutRequest requestWithoutDiscounts = new CheckoutRequest();
      requestWithoutDiscounts.setUserId(1L);
      requestWithoutDiscounts.setProductIds(Arrays.asList(1L, 2L));
      requestWithoutDiscounts.setDiscountCodes(Collections.emptyList());

      List<Product> products = Arrays.asList(product1, product2);

      when(productService.getProductsByIds(requestWithoutDiscounts.getProductIds()))
          .thenReturn(products);
      when(discountService.validateAndGetDiscounts(requestWithoutDiscounts.getDiscountCodes()))
          .thenReturn(Collections.emptyList());
      when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
      when(orderRepository.save(any(Order.class))).thenReturn(new Order());

      // Act
      OrderResponse result = checkoutService.processCheckout(requestWithoutDiscounts, 1L);

      // Assert
      assertThat(result).isNotNull();
      assertThat(result.getFinalPrice()).isEqualTo(new BigDecimal("150.00")); // No discounts
    }

    @Test
    @DisplayName("Given checkout request with product-specific discount, when processing checkout, "
        + "then apply discount only to applicable products")
    void givenCheckoutRequestWithProductSpecificDiscount_whenProcessingCheckout_thenApply() {
      // Arrange
      CheckoutRequest requestWithProductDiscount = new CheckoutRequest();
      requestWithProductDiscount.setUserId(1L);
      requestWithProductDiscount.setProductIds(Arrays.asList(1L, 2L));
      requestWithProductDiscount.setDiscountCodes(Arrays.asList("PRODUCT10"));

      List<Product> products = Arrays.asList(product1, product2);
      List<Discount> discounts = Arrays.asList(productSpecificDiscount);

      when(productService.getProductsByIds(requestWithProductDiscount.getProductIds()))
          .thenReturn(products);
      when(discountService.validateAndGetDiscounts(
          requestWithProductDiscount.getDiscountCodes())).thenReturn(discounts);
      when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
      when(orderRepository.save(any(Order.class))).thenReturn(new Order());

      // Act
      OrderResponse result = checkoutService.processCheckout(
          requestWithProductDiscount, 1L);

      // Assert
      assertThat(result).isNotNull();
      // Product1: 100 - 10% = 90, Product2: 50 (no discount) = Total: 140
      assertThat(result.getFinalPrice()).isEqualTo(new BigDecimal("140.00"));
    }

    @Test
    @DisplayName("Given checkout request with both general and product-specific discounts, "
        + "when processing checkout, then apply both discount types correctly")
    void givenCheckoutRequestWithBothDiscountTypes_whenProcessingCheckout_thenApplyBoth() {
      // Arrange
      CheckoutRequest requestWithBothDiscounts = new CheckoutRequest();
      requestWithBothDiscounts.setUserId(1L);
      requestWithBothDiscounts.setProductIds(Arrays.asList(1L, 2L));
      requestWithBothDiscounts.setDiscountCodes(Arrays.asList("GENERAL20", "PRODUCT10"));

      List<Product> products = Arrays.asList(product1, product2);
      List<Discount> discounts = Arrays.asList(generalDiscount, productSpecificDiscount);

      when(productService.getProductsByIds(requestWithBothDiscounts.getProductIds()))
          .thenReturn(products);
      when(discountService.validateAndGetDiscounts(
          requestWithBothDiscounts.getDiscountCodes())).thenReturn(discounts);
      when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
      when(orderRepository.save(any(Order.class))).thenReturn(new Order());

      // Act
      OrderResponse result = checkoutService.processCheckout(requestWithBothDiscounts, 1L);

      // Assert
      assertThat(result).isNotNull();
      // Product-specific first: Product1: 100 - 10% = 90, Product2: 50 = 140
      // Then general: 140 - 20% = 112
      assertThat(result.getFinalPrice()).isEqualTo(new BigDecimal("112.00"));
    }
  }

  @Nested
  @DisplayName("User Authorization Tests")
  class UserAuthorizationTests {

    @Test
    @DisplayName("Given mismatched user IDs, when processing checkout, "
        + "then throw UnauthorizedAccessException")
    void givenMismatchedUserIds_whenProcessingCheckout_thenThrowUnauthorizedAccessException() {
      // Arrange
      Long authenticatedUserId = 2L; // Different from request user ID (1L)

      // Act & Assert
      assertThatThrownBy(() -> checkoutService.processCheckout(
          validCheckoutRequest, authenticatedUserId))
          .isInstanceOf(UnauthorizedAccessException.class)
          .hasMessageContaining("User cannot place order for another user");

      // Verify no further processing occurred
      verify(productService, never()).getProductsByIds(anyList());
      verify(discountService, never()).validateAndGetDiscounts(anyList());
    }

    @Test
    @DisplayName("Given null authenticated user ID, when processing checkout, "
        + "then throw UnauthorizedAccessException")
    void givenNullAuthenticatedUserId_whenProcessingCheckout_thenThrowUnauthorizedException() {
      // Act & Assert
      assertThatThrownBy(() -> checkoutService.processCheckout(
          validCheckoutRequest, null))
          .isInstanceOf(UnauthorizedAccessException.class);
    }

    @Test
    @DisplayName("Given null request user ID, when processing checkout, "
        + "then throw NullPointerException")
    void givenNullRequestUserId_whenProcessingCheckout_thenThrowNullPointerException() {
      // Arrange
      CheckoutRequest requestWithNullUserId = new CheckoutRequest();
      requestWithNullUserId.setUserId(null);
      requestWithNullUserId.setProductIds(Arrays.asList(1L, 2L));

      // Act & Assert
      assertThatThrownBy(() -> checkoutService.processCheckout(
          requestWithNullUserId, 1L))
          .isInstanceOf(NullPointerException.class);
    }
  }

  @Nested
  @DisplayName("Maximum Discount Validation Tests")
  class MaximumDiscountValidationTests {

    @Test
    @DisplayName("Given discount exceeding 75%, when processing checkout, "
        + "then throw ExcessiveDiscountException")
    void givenDiscountExceeding75Percent_whenProcessingCheckout_thenThrowExcessiveDiscount() {
      // Arrange
      Discount excessiveDiscount = new Discount();
      excessiveDiscount.setId(3L);
      excessiveDiscount.setCode("EXCESSIVE80");
      excessiveDiscount.setPercentage(new BigDecimal("80.00"));
      excessiveDiscount.setType(DiscountType.GENERAL);
      excessiveDiscount.setValidFrom(LocalDate.now().minusDays(1));
      excessiveDiscount.setValidUntil(LocalDate.now().plusDays(30));
      excessiveDiscount.setRemainingUses(10);

      CheckoutRequest requestWithExcessiveDiscount = new CheckoutRequest();
      requestWithExcessiveDiscount.setUserId(1L);
      requestWithExcessiveDiscount.setProductIds(Arrays.asList(1L));
      requestWithExcessiveDiscount.setDiscountCodes(Arrays.asList("EXCESSIVE80"));

      List<Product> products = Arrays.asList(product1);
      List<Discount> discounts = Arrays.asList(excessiveDiscount);

      when(productService.getProductsByIds(requestWithExcessiveDiscount.getProductIds()))
          .thenReturn(products);
      when(discountService.validateAndGetDiscounts(requestWithExcessiveDiscount.getDiscountCodes()))
          .thenReturn(discounts);

      // Act & Assert
      assertThatThrownBy(() -> checkoutService.processCheckout(requestWithExcessiveDiscount, 1L))
          .isInstanceOf(ExcessiveDiscountException.class);

      // Verify transaction was not committed
      verify(userRepository, never()).findById(any());
      verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    @DisplayName("Given discount exactly at 75%, when processing checkout, "
        + "then process successfully")
    void givenDiscountExactlyAt75Percent_whenProcessingCheckout_thenProcessSuccessfully() {
      // Arrange
      Discount maxAllowedDiscount = new Discount();
      maxAllowedDiscount.setId(4L);
      maxAllowedDiscount.setCode("MAX75");
      maxAllowedDiscount.setPercentage(new BigDecimal("75.00"));
      maxAllowedDiscount.setType(DiscountType.GENERAL);
      maxAllowedDiscount.setValidFrom(LocalDate.now().minusDays(1));
      maxAllowedDiscount.setValidUntil(LocalDate.now().plusDays(30));
      maxAllowedDiscount.setRemainingUses(10);

      CheckoutRequest requestWithMaxDiscount = new CheckoutRequest();
      requestWithMaxDiscount.setUserId(1L);
      requestWithMaxDiscount.setProductIds(Arrays.asList(1L));
      requestWithMaxDiscount.setDiscountCodes(Arrays.asList("MAX75"));

      List<Product> products = Arrays.asList(product1);
      List<Discount> discounts = Arrays.asList(maxAllowedDiscount);

      when(productService.getProductsByIds(requestWithMaxDiscount.getProductIds()))
          .thenReturn(products);
      when(discountService.validateAndGetDiscounts(requestWithMaxDiscount.getDiscountCodes()))
          .thenReturn(discounts);
      when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
      when(orderRepository.save(any(Order.class))).thenReturn(new Order());

      // Act
      OrderResponse result = checkoutService.processCheckout(requestWithMaxDiscount, 1L);

      // Assert
      assertThat(result).isNotNull();
      assertThat(result.getFinalPrice()).isEqualTo(new BigDecimal("25.00")); // 100 - 75% = 25
    }
  }

  @Nested
  @DisplayName("Exception Handling Tests")
  class ExceptionHandlingTests {

    @Test
    @DisplayName("Given product service throws exception, when processing checkout, "
        + "then propagate exception")
    void givenProductServiceThrowsException_whenProcessingCheckout_thenPropagateException() {
      // Arrange
      when(productService.getProductsByIds(validCheckoutRequest.getProductIds()))
          .thenThrow(new RuntimeException("Product service error"));

      // Act & Assert
      assertThatThrownBy(() -> checkoutService.processCheckout(validCheckoutRequest, 1L))
          .isInstanceOf(RuntimeException.class)
          .hasMessageContaining("Product service error");
    }

    @Test
    @DisplayName("Given discount service throws exception, when processing checkout, "
        + "then propagate exception")
    void givenDiscountServiceThrowsException_whenProcessingCheckout_thenPropagateException() {
      // Arrange
      List<Product> products = Arrays.asList(product1, product2);
      when(productService.getProductsByIds(validCheckoutRequest.getProductIds()))
          .thenReturn(products);
      when(discountService.validateAndGetDiscounts(validCheckoutRequest.getDiscountCodes()))
          .thenThrow(new RuntimeException("Discount service error"));

      // Act & Assert
      assertThatThrownBy(() -> checkoutService.processCheckout(validCheckoutRequest, 1L))
          .isInstanceOf(RuntimeException.class)
          .hasMessageContaining("Discount service error");
    }

    @Test
    @DisplayName("Given user not found, when processing checkout, then throw RuntimeException")
    void givenUserNotFound_whenProcessingCheckout_thenThrowRuntimeException() {
      // Arrange
      List<Product> products = Arrays.asList(product1, product2);
      List<Discount> discounts = Arrays.asList(generalDiscount);

      when(productService.getProductsByIds(validCheckoutRequest.getProductIds()))
          .thenReturn(products);
      when(discountService.validateAndGetDiscounts(validCheckoutRequest.getDiscountCodes()))
          .thenReturn(discounts);
      when(userRepository.findById(1L)).thenReturn(Optional.empty());

      // Act & Assert
      assertThatThrownBy(() -> checkoutService.processCheckout(validCheckoutRequest, 1L))
          .isInstanceOf(RuntimeException.class)
          .hasMessageContaining("User not found");

      // Verify order was not saved
      verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    @DisplayName("Given order repository throws exception, when processing checkout, "
        + "then propagate exception")
    void givenOrderRepositoryThrowsException_whenProcessingCheckout_thenPropagateException() {
      // Arrange
      List<Product> products = Arrays.asList(product1, product2);
      List<Discount> discounts = Arrays.asList(generalDiscount);

      when(productService.getProductsByIds(validCheckoutRequest.getProductIds()))
          .thenReturn(products);
      when(discountService.validateAndGetDiscounts(validCheckoutRequest.getDiscountCodes()))
          .thenReturn(discounts);
      when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
      when(orderRepository.save(any(Order.class)))
          .thenThrow(new RuntimeException("Database error"));

      // Act & Assert
      assertThatThrownBy(() -> checkoutService.processCheckout(validCheckoutRequest, 1L))
          .isInstanceOf(RuntimeException.class)
          .hasMessageContaining("Database error");
    }

    @Test
    @DisplayName("Given stock validation fails, when processing checkout, then propagate exception")
    void givenStockValidationFails_whenProcessingCheckout_thenPropagateException() {
      // Arrange
      List<Product> products = Arrays.asList(product1, product2);
      List<Discount> discounts = Arrays.asList(generalDiscount);

      when(productService.getProductsByIds(validCheckoutRequest.getProductIds()))
          .thenReturn(products);
      when(discountService.validateAndGetDiscounts(validCheckoutRequest.getDiscountCodes()))
          .thenReturn(discounts);
      when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
      when(orderRepository.save(any(Order.class))).thenReturn(new Order());
      doThrow(new RuntimeException("Insufficient stock"))
          .when(productService).validateAndUpdateStock(validCheckoutRequest.getProductIds());

      // Act & Assert
      assertThatThrownBy(() -> checkoutService.processCheckout(validCheckoutRequest, 1L))
          .isInstanceOf(RuntimeException.class)
          .hasMessageContaining("Insufficient stock");
    }

    @Test
    @DisplayName("Given discount usage update fails, when processing checkout, "
        + "then propagate exception")
    void givenDiscountUsageUpdateFails_whenProcessingCheckout_thenPropagateException() {
      // Arrange
      List<Product> products = Arrays.asList(product1, product2);
      List<Discount> discounts = Arrays.asList(generalDiscount);

      when(productService.getProductsByIds(validCheckoutRequest.getProductIds()))
          .thenReturn(products);
      when(discountService.validateAndGetDiscounts(validCheckoutRequest.getDiscountCodes()))
          .thenReturn(discounts);
      when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
      when(orderRepository.save(any(Order.class))).thenReturn(new Order());
      doThrow(new RuntimeException("Discount update failed"))
          .when(discountService).updateDiscountUsage(discounts);

      // Act & Assert
      assertThatThrownBy(() -> checkoutService.processCheckout(validCheckoutRequest, 1L))
          .isInstanceOf(RuntimeException.class)
          .hasMessageContaining("Discount update failed");
    }
  }

  @Nested
  @DisplayName("Edge Cases and Boundary Tests")
  class EdgeCasesAndBoundaryTests {

    @Test
    @DisplayName("Given single product with zero price, when processing checkout, "
        + "then throw ArithmeticException due to division by zero")
    void givenSingleProductWithZeroPrice_whenProcessingCheckout_thenThrowArithmeticException() {
      // Arrange
      final Product freeProduct = new Product(3L, "Free Product", BigDecimal.ZERO, 10);
      CheckoutRequest freeProductRequest = new CheckoutRequest();
      freeProductRequest.setUserId(1L);
      freeProductRequest.setProductIds(Arrays.asList(3L));
      freeProductRequest.setDiscountCodes(Arrays.asList("GENERAL20"));

      when(productService.getProductsByIds(freeProductRequest.getProductIds()))
          .thenReturn(Arrays.asList(freeProduct));
      when(discountService.validateAndGetDiscounts(
          freeProductRequest.getDiscountCodes())).thenReturn(Arrays.asList(generalDiscount));

      // Act & Assert
      assertThatThrownBy(() -> checkoutService.processCheckout(freeProductRequest, 1L))
          .isInstanceOf(ArithmeticException.class)
          .hasMessageContaining("/ by zero");
    }

    @Test
    @DisplayName("Given single product with zero price and no discounts, when processing checkout, "
        + "then throw ArithmeticException due to division by zero in validation")
    void givenSingleProductWithZeroPriceAndNoDiscounts_whenProcessingCheckout_thenThrow() {
      // Arrange
      final Product freeProduct = new Product(3L, "Free Product", BigDecimal.ZERO, 10);
      CheckoutRequest freeProductRequest = new CheckoutRequest();
      freeProductRequest.setUserId(1L);
      freeProductRequest.setProductIds(Arrays.asList(3L));
      freeProductRequest.setDiscountCodes(Collections.emptyList());

      when(productService.getProductsByIds(freeProductRequest.getProductIds()))
          .thenReturn(Arrays.asList(freeProduct));
      when(discountService.validateAndGetDiscounts(
          freeProductRequest.getDiscountCodes())).thenReturn(Collections.emptyList());

      // Act & Assert
      assertThatThrownBy(() -> checkoutService.processCheckout(freeProductRequest, 1L))
          .isInstanceOf(ArithmeticException.class)
          .hasMessageContaining("/ by zero");
    }

    @Test
    @DisplayName("Given multiple same products, when processing checkout, "
        + "then throw IllegalStateException due to duplicate keys")
    void givenMultipleSameProducts_whenProcessingCheckout_thenThrowIllegalStateException() {
      // Arrange
      CheckoutRequest multipleProductsRequest = new CheckoutRequest();
      multipleProductsRequest.setUserId(1L);
      multipleProductsRequest.setProductIds(Arrays.asList(1L, 1L, 1L)); // 3 of same product
      multipleProductsRequest.setDiscountCodes(Collections.emptyList());

      when(productService.getProductsByIds(multipleProductsRequest.getProductIds()))
          .thenReturn(Arrays.asList(product1, product1, product1));

      // Act & Assert
      assertThatThrownBy(() -> checkoutService.processCheckout(multipleProductsRequest, 1L))
          .isInstanceOf(IllegalStateException.class)
          .hasMessageContaining("Duplicate key");
    }

    @Test
    @DisplayName("Given product-specific discount with no applicable products, "
        + "when processing checkout, then apply no discount")
    void givenProductSpecificDiscountWithNoApplicableProducts_whenProcessingCheckout_thenApplyNo() {
      // Arrange
      Discount nonApplicableDiscount = new Discount();
      nonApplicableDiscount.setId(5L);
      nonApplicableDiscount.setCode("NONAPPLICABLE");
      nonApplicableDiscount.setPercentage(new BigDecimal("50.00"));
      nonApplicableDiscount.setType(DiscountType.PRODUCT_SPECIFIC);
      nonApplicableDiscount.setValidFrom(LocalDate.now().minusDays(1));
      nonApplicableDiscount.setValidUntil(LocalDate.now().plusDays(30));
      nonApplicableDiscount.setRemainingUses(10);
      nonApplicableDiscount.setApplicableProducts(new HashSet<>()); // No applicable products

      CheckoutRequest requestWithNonApplicableDiscount = new CheckoutRequest();
      requestWithNonApplicableDiscount.setUserId(1L);
      requestWithNonApplicableDiscount.setProductIds(Arrays.asList(1L, 2L));
      requestWithNonApplicableDiscount.setDiscountCodes(Arrays.asList("NONAPPLICABLE"));

      List<Product> products = Arrays.asList(product1, product2);
      List<Discount> discounts = Arrays.asList(nonApplicableDiscount);

      when(productService.getProductsByIds(
          requestWithNonApplicableDiscount.getProductIds())).thenReturn(products);
      when(discountService.validateAndGetDiscounts(
          requestWithNonApplicableDiscount.getDiscountCodes())).thenReturn(discounts);
      when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
      when(orderRepository.save(any(Order.class))).thenReturn(new Order());

      // Act
      OrderResponse result = checkoutService.processCheckout(
          requestWithNonApplicableDiscount, 1L);

      // Assert
      assertThat(result).isNotNull();
      assertThat(result.getFinalPrice()).isEqualTo(new BigDecimal("150.00")); // No discount applied
    }

    @Test
    @DisplayName("Given multiple general discounts, when processing checkout, "
        + "then apply all discounts sequentially")
    void givenMultipleGeneralDiscounts_whenProcessingCheckout_thenApplyAllDiscountsSequentially() {
      // Arrange
      Discount generalDiscount1 = new Discount();
      generalDiscount1.setId(6L);
      generalDiscount1.setCode("GENERAL10");
      generalDiscount1.setPercentage(new BigDecimal("10.00"));
      generalDiscount1.setType(DiscountType.GENERAL);
      generalDiscount1.setValidFrom(LocalDate.now().minusDays(1));
      generalDiscount1.setValidUntil(LocalDate.now().plusDays(30));
      generalDiscount1.setRemainingUses(10);

      Discount generalDiscount2 = new Discount();
      generalDiscount2.setId(7L);
      generalDiscount2.setCode("GENERAL15");
      generalDiscount2.setPercentage(new BigDecimal("15.00"));
      generalDiscount2.setType(DiscountType.GENERAL);
      generalDiscount2.setValidFrom(LocalDate.now().minusDays(1));
      generalDiscount2.setValidUntil(LocalDate.now().plusDays(30));
      generalDiscount2.setRemainingUses(10);

      CheckoutRequest requestWithMultipleGeneralDiscounts = new CheckoutRequest();
      requestWithMultipleGeneralDiscounts.setUserId(1L);
      requestWithMultipleGeneralDiscounts.setProductIds(Arrays.asList(1L));
      requestWithMultipleGeneralDiscounts.setDiscountCodes(Arrays.asList("GENERAL10", "GENERAL15"));

      List<Product> products = Arrays.asList(product1);
      List<Discount> discounts = Arrays.asList(generalDiscount1, generalDiscount2);

      when(productService.getProductsByIds(
          requestWithMultipleGeneralDiscounts.getProductIds())).thenReturn(products);
      when(discountService.validateAndGetDiscounts(
          requestWithMultipleGeneralDiscounts.getDiscountCodes())).thenReturn(discounts);
      when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
      when(orderRepository.save(any(Order.class))).thenReturn(new Order());

      // Act
      OrderResponse result = checkoutService.processCheckout(
          requestWithMultipleGeneralDiscounts, 1L);

      // Assert
      assertThat(result).isNotNull();
      // 100 - 10% = 90, then 90 - 15% = 76.50
      assertThat(result.getFinalPrice()).isEqualTo(new BigDecimal("76.50"));
    }

    @Test
    @DisplayName("Given multiple product-specific discounts for same product, "
        + "when processing checkout, then apply all applicable discounts")
    void givenMultipleProductSpecificDiscountsForSameProduct_whenProcessingCheckout_thenApplyAll() {
      // Arrange
      Discount productDiscount1 = new Discount();
      productDiscount1.setId(8L);
      productDiscount1.setCode("PRODUCT5");
      productDiscount1.setPercentage(new BigDecimal("5.00"));
      productDiscount1.setType(DiscountType.PRODUCT_SPECIFIC);
      productDiscount1.setValidFrom(LocalDate.now().minusDays(1));
      productDiscount1.setValidUntil(LocalDate.now().plusDays(30));
      productDiscount1.setRemainingUses(10);
      productDiscount1.setApplicableProducts(Set.of(product1));

      Discount productDiscount2 = new Discount();
      productDiscount2.setId(9L);
      productDiscount2.setCode("PRODUCT15");
      productDiscount2.setPercentage(new BigDecimal("15.00"));
      productDiscount2.setType(DiscountType.PRODUCT_SPECIFIC);
      productDiscount2.setValidFrom(LocalDate.now().minusDays(1));
      productDiscount2.setValidUntil(LocalDate.now().plusDays(30));
      productDiscount2.setRemainingUses(10);
      productDiscount2.setApplicableProducts(Set.of(product1));

      CheckoutRequest requestWithMultipleProductDiscounts = new CheckoutRequest();
      requestWithMultipleProductDiscounts.setUserId(1L);
      requestWithMultipleProductDiscounts.setProductIds(Arrays.asList(1L));
      requestWithMultipleProductDiscounts.setDiscountCodes(Arrays.asList("PRODUCT5", "PRODUCT15"));

      List<Product> products = Arrays.asList(product1);
      List<Discount> discounts = Arrays.asList(productDiscount1, productDiscount2);

      when(productService.getProductsByIds(
          requestWithMultipleProductDiscounts.getProductIds())).thenReturn(products);
      when(discountService.validateAndGetDiscounts(
          requestWithMultipleProductDiscounts.getDiscountCodes())).thenReturn(discounts);
      when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
      when(orderRepository.save(any(Order.class))).thenReturn(new Order());

      // Act
      OrderResponse result = checkoutService.processCheckout(
          requestWithMultipleProductDiscounts, 1L);

      // Assert
      assertThat(result).isNotNull();
      // 100 - (5% + 15%) = 100 - 20% = 80
      assertThat(result.getFinalPrice()).isEqualTo(new BigDecimal("80.00"));
    }
  }
}
