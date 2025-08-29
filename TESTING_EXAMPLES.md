# Practical Testing Examples for Digigoods API

This document provides concrete examples of how to implement the testing guidelines for the specific components in the Digigoods API project.

## Service Layer Testing Examples

### DiscountService Testing (Currently Missing)

Based on the project structure, here's how to test the `DiscountService`:

```java
package com.example.digigoods.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.digigoods.exception.InvalidDiscountException;
import com.example.digigoods.model.Discount;
import com.example.digigoods.model.DiscountType;
import com.example.digigoods.repository.DiscountRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DiscountServiceTest {

    @Mock
    private DiscountRepository discountRepository;

    @InjectMocks
    private DiscountService discountService;

    private Discount validDiscount;
    private Discount expiredDiscount;
    private Discount exhaustedDiscount;

    @BeforeEach
    void setUp() {
        validDiscount = new Discount(
            1L, "SUMMER20", new BigDecimal("20.00"), DiscountType.PERCENTAGE,
            LocalDate.now().minusDays(1), LocalDate.now().plusDays(30), 100
        );
        
        expiredDiscount = new Discount(
            2L, "EXPIRED10", new BigDecimal("10.00"), DiscountType.PERCENTAGE,
            LocalDate.now().minusDays(30), LocalDate.now().minusDays(1), 50
        );
        
        exhaustedDiscount = new Discount(
            3L, "EXHAUSTED15", new BigDecimal("15.00"), DiscountType.PERCENTAGE,
            LocalDate.now().minusDays(1), LocalDate.now().plusDays(30), 0
        );
    }

    @Nested
    @DisplayName("Get All Discounts Tests")
    class GetAllDiscountsTests {

        @Test
        @DisplayName("Given discounts exist, when getting all discounts, then return all discounts")
        void givenDiscountsExist_whenGettingAllDiscounts_thenReturnAllDiscounts() {
            // Arrange
            List<Discount> expectedDiscounts = Arrays.asList(validDiscount, expiredDiscount);
            when(discountRepository.findAll()).thenReturn(expectedDiscounts);

            // Act
            List<Discount> result = discountService.getAllDiscounts();

            // Assert
            assertThat(result).hasSize(2);
            assertThat(result).containsExactlyElementsOf(expectedDiscounts);
            verify(discountRepository).findAll();
        }

        @Test
        @DisplayName("Given no discounts exist, when getting all discounts, then return empty list")
        void givenNoDiscountsExist_whenGettingAllDiscounts_thenReturnEmptyList() {
            // Arrange
            when(discountRepository.findAll()).thenReturn(Collections.emptyList());

            // Act
            List<Discount> result = discountService.getAllDiscounts();

            // Assert
            assertThat(result).isEmpty();
            verify(discountRepository).findAll();
        }
    }

    @Nested
    @DisplayName("Validate Discount Code Tests")
    class ValidateDiscountCodeTests {

        @Test
        @DisplayName("Given valid discount code, when validating, then return discount")
        void givenValidDiscountCode_whenValidating_thenReturnDiscount() {
            // Arrange
            when(discountRepository.findByCode("SUMMER20")).thenReturn(Optional.of(validDiscount));

            // Act
            Discount result = discountService.validateDiscountCode("SUMMER20");

            // Assert
            assertThat(result).isEqualTo(validDiscount);
            verify(discountRepository).findByCode("SUMMER20");
        }

        @Test
        @DisplayName("Given non-existent discount code, when validating, then throw InvalidDiscountException")
        void givenNonExistentDiscountCode_whenValidating_thenThrowInvalidDiscountException() {
            // Arrange
            when(discountRepository.findByCode("INVALID")).thenReturn(Optional.empty());

            // Act & Assert
            assertThatThrownBy(() -> discountService.validateDiscountCode("INVALID"))
                .isInstanceOf(InvalidDiscountException.class)
                .hasMessageContaining("Discount code not found: INVALID");
        }

        @Test
        @DisplayName("Given expired discount code, when validating, then throw InvalidDiscountException")
        void givenExpiredDiscountCode_whenValidating_thenThrowInvalidDiscountException() {
            // Arrange
            when(discountRepository.findByCode("EXPIRED10")).thenReturn(Optional.of(expiredDiscount));

            // Act & Assert
            assertThatThrownBy(() -> discountService.validateDiscountCode("EXPIRED10"))
                .isInstanceOf(InvalidDiscountException.class)
                .hasMessageContaining("Discount code has expired: EXPIRED10");
        }

        @Test
        @DisplayName("Given exhausted discount code, when validating, then throw InvalidDiscountException")
        void givenExhaustedDiscountCode_whenValidating_thenThrowInvalidDiscountException() {
            // Arrange
            when(discountRepository.findByCode("EXHAUSTED15")).thenReturn(Optional.of(exhaustedDiscount));

            // Act & Assert
            assertThatThrownBy(() -> discountService.validateDiscountCode("EXHAUSTED15"))
                .isInstanceOf(InvalidDiscountException.class)
                .hasMessageContaining("Discount code has no remaining uses: EXHAUSTED15");
        }
    }
}
```

### AuthService Testing Example

```java
package com.example.digigoods.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.digigoods.dto.LoginRequest;
import com.example.digigoods.dto.LoginResponse;
import com.example.digigoods.model.User;
import com.example.digigoods.repository.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private UserRepository userRepository;

    @Mock
    private JwtService jwtService;

    @Mock
    private Authentication authentication;

    @InjectMocks
    private AuthService authService;

    private User testUser;
    private LoginRequest loginRequest;

    @BeforeEach
    void setUp() {
        testUser = new User();
        testUser.setId(1L);
        testUser.setUsername("testuser");
        testUser.setPassword("encodedPassword");

        loginRequest = new LoginRequest("testuser", "password");
    }

    @Test
    @DisplayName("Given valid credentials, when logging in, then return login response with JWT token")
    void givenValidCredentials_whenLoggingIn_thenReturnLoginResponseWithJwtToken() {
        // Arrange
        String expectedToken = "jwt.token.here";
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
            .thenReturn(authentication);
        when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));
        when(jwtService.generateToken(1L, "testuser")).thenReturn(expectedToken);

        // Act
        LoginResponse result = authService.login(loginRequest);

        // Assert
        assertThat(result).isNotNull();
        assertThat(result.getToken()).isEqualTo(expectedToken);
        assertThat(result.getType()).isEqualTo("Bearer");
        assertThat(result.getUsername()).isEqualTo("testuser");
        assertThat(result.getUserId()).isEqualTo(1L);

        verify(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));
        verify(userRepository).findByUsername("testuser");
        verify(jwtService).generateToken(1L, "testuser");
    }

    @Test
    @DisplayName("Given invalid credentials, when logging in, then throw BadCredentialsException")
    void givenInvalidCredentials_whenLoggingIn_thenThrowBadCredentialsException() {
        // Arrange
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
            .thenThrow(new BadCredentialsException("Invalid credentials"));

        // Act & Assert
        assertThatThrownBy(() -> authService.login(loginRequest))
            .isInstanceOf(BadCredentialsException.class)
            .hasMessageContaining("Invalid credentials");
    }
}
```

## Controller Layer Testing Examples

### CheckoutController Integration Test

```java
package com.example.digigoods.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.digigoods.dto.CheckoutRequest;
import com.example.digigoods.model.Discount;
import com.example.digigoods.model.DiscountType;
import com.example.digigoods.model.Product;
import com.example.digigoods.model.User;
import com.example.digigoods.repository.DiscountRepository;
import com.example.digigoods.repository.ProductRepository;
import com.example.digigoods.repository.UserRepository;
import com.example.digigoods.service.JwtService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureWebMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebMvc
@ActiveProfiles("test")
@Transactional
class CheckoutControllerIntegrationTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private DiscountRepository discountRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtService jwtService;

    private User testUser;
    private Product product1;
    private Product product2;
    private Discount discount;
    private String jwtToken;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();

        // Clear existing data
        productRepository.deleteAll();
        discountRepository.deleteAll();
        userRepository.deleteAll();

        // Create test user
        testUser = new User();
        testUser.setUsername("testuser");
        testUser.setPassword("password");
        testUser = userRepository.save(testUser);

        // Create test products
        product1 = new Product();
        product1.setName("Product 1");
        product1.setPrice(new BigDecimal("100.00"));
        product1.setStock(10);
        product1 = productRepository.save(product1);

        product2 = new Product();
        product2.setName("Product 2");
        product2.setPrice(new BigDecimal("50.00"));
        product2.setStock(5);
        product2 = productRepository.save(product2);

        // Create test discount
        discount = new Discount();
        discount.setCode("SUMMER20");
        discount.setPercentage(new BigDecimal("20.00"));
        discount.setType(DiscountType.PERCENTAGE);
        discount.setValidFrom(LocalDate.now().minusDays(1));
        discount.setValidUntil(LocalDate.now().plusDays(30));
        discount.setRemainingUses(100);
        discount = discountRepository.save(discount);

        // Generate JWT token
        jwtToken = jwtService.generateToken(testUser.getId(), testUser.getUsername());
    }

    @Test
    @DisplayName("Given valid checkout request with JWT, when processing order, then create order successfully")
    void givenValidCheckoutRequestWithJwt_whenProcessingOrder_thenCreateOrderSuccessfully() throws Exception {
        // Arrange
        CheckoutRequest request = new CheckoutRequest();
        request.setProductIds(Arrays.asList(product1.getId(), product2.getId()));
        request.setDiscountCodes(Arrays.asList("SUMMER20"));

        // Act & Assert
        mockMvc.perform(post("/orders")
                .header("Authorization", "Bearer " + jwtToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isCreated())
            .andExpected(jsonPath("$.orderId").exists())
            .andExpected(jsonPath("$.originalSubtotal").value(150.00))
            .andExpected(jsonPath("$.finalPrice").value(120.00)) // 20% discount applied
            .andExpected(jsonPath("$.appliedDiscounts[0].code").value("SUMMER20"));
    }

    @Test
    @DisplayName("Given checkout request without JWT, when processing order, then return 401")
    void givenCheckoutRequestWithoutJwt_whenProcessingOrder_thenReturn401() throws Exception {
        // Arrange
        CheckoutRequest request = new CheckoutRequest();
        request.setProductIds(Arrays.asList(product1.getId()));

        // Act & Assert
        mockMvc.perform(post("/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isUnauthorized());
    }
}
```

## Repository Testing Examples

### Custom Repository Method Testing

```java
package com.example.digigoods.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.digigoods.model.Product;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@ActiveProfiles("test")
class ProductRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private ProductRepository productRepository;

    private Product product1;
    private Product product2;
    private Product product3;

    @BeforeEach
    void setUp() {
        product1 = new Product(null, "Product 1", new BigDecimal("10.00"), 5);
        product2 = new Product(null, "Product 2", new BigDecimal("20.00"), 3);
        product3 = new Product(null, "Product 3", new BigDecimal("30.00"), 8);

        product1 = entityManager.persistAndFlush(product1);
        product2 = entityManager.persistAndFlush(product2);
        product3 = entityManager.persistAndFlush(product3);
    }

    @Test
    @DisplayName("Given existing product IDs, when finding by ID list, then return matching products")
    void givenExistingProductIds_whenFindingByIdList_thenReturnMatchingProducts() {
        // Arrange
        List<Long> productIds = Arrays.asList(product1.getId(), product3.getId());

        // Act
        List<Product> result = productRepository.findAllByIdIn(productIds);

        // Assert
        assertThat(result).hasSize(2);
        assertThat(result).extracting(Product::getName)
            .containsExactlyInAnyOrder("Product 1", "Product 3");
    }

    @Test
    @DisplayName("Given non-existing product IDs, when finding by ID list, then return empty list")
    void givenNonExistingProductIds_whenFindingByIdList_thenReturnEmptyList() {
        // Arrange
        List<Long> nonExistingIds = Arrays.asList(999L, 1000L);

        // Act
        List<Product> result = productRepository.findAllByIdIn(nonExistingIds);

        // Assert
        assertThat(result).isEmpty();
    }
}
```

## Exception Testing Examples

### Global Exception Handler Testing

```java
package com.example.digigoods.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.digigoods.dto.CheckoutRequest;
import com.example.digigoods.service.JwtService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Arrays;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureWebMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebMvc
@ActiveProfiles("test")
@Transactional
class GlobalExceptionHandlerIntegrationTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }

    @Test
    @DisplayName("Given request for non-existent product, when getting product, then return 404 with error details")
    void givenRequestForNonExistentProduct_whenGettingProduct_thenReturn404WithErrorDetails() throws Exception {
        // Arrange
        String jwtToken = jwtService.generateToken(1L, "testuser");
        CheckoutRequest request = new CheckoutRequest();
        request.setProductIds(Arrays.asList(999L)); // Non-existent product

        // Act & Assert
        mockMvc.perform(post("/orders")
                .header("Authorization", "Bearer " + jwtToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error").value("Product Not Found"))
            .andExpect(jsonPath("$.message").value("Products not found with IDs: [999]"))
            .andExpect(jsonPath("$.timestamp").exists())
            .andExpect(jsonPath("$.path").value("/orders"));
    }

    @Test
    @DisplayName("Given invalid request body, when making request, then return 400 with validation errors")
    void givenInvalidRequestBody_whenMakingRequest_thenReturn400WithValidationErrors() throws Exception {
        // Arrange
        String jwtToken = jwtService.generateToken(1L, "testuser");
        String invalidJson = "{}"; // Missing required fields

        // Act & Assert
        mockMvc.perform(post("/orders")
                .header("Authorization", "Bearer " + jwtToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(invalidJson))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value("Validation Failed"))
            .andExpect(jsonPath("$.message").exists())
            .andExpect(jsonPath("$.timestamp").exists());
    }
}
```

These examples demonstrate:

1. **Comprehensive service testing** with nested test classes for better organization
2. **Integration testing** that covers the full request-response cycle
3. **Repository testing** using `@DataJpaTest` for focused database testing
4. **Exception handling testing** to ensure proper error responses
5. **Security testing** with JWT token validation
6. **Proper test data setup** and cleanup using `@Transactional`

Each test follows the established patterns from the guidelines:
- Clear Given-When-Then naming
- Arrange-Act-Assert structure
- Focused testing (one concept per test)
- Proper use of mocks vs real components
- Comprehensive assertions
