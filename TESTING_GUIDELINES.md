# Comprehensive Unit Testing Guidelines for Digigoods API

## Table of Contents
1. [Testing Standards and Structure](#testing-standards-and-structure)
2. [Coverage Requirements](#coverage-requirements)
3. [Testing Techniques](#testing-techniques)
4. [Tools and Configuration](#tools-and-configuration)
5. [Best Practices](#best-practices)
6. [Examples](#examples)

## Testing Standards and Structure

### Naming Conventions

#### Test Classes
- **Unit Tests**: `{ClassName}Test.java`
  - Example: `ProductServiceTest.java`, `JwtServiceTest.java`
- **Integration Tests**: `{ClassName}IntegrationTest.java`
  - Example: `ProductControllerIntegrationTest.java`, `AuthControllerIntegrationTest.java`

#### Test Methods
Use the **Given-When-Then** pattern in method names:
```java
@Test
@DisplayName("Given valid user data, when generating token, then return valid JWT token")
void givenValidUserData_whenGeneratingToken_thenReturnValidJwtToken() {
    // Test implementation
}
```

**Naming Pattern**: `given{Condition}_when{Action}_then{ExpectedResult}`

### Test Organization Pattern

#### Mandatory Nested Test Classes
All test classes **MUST** use `@Nested` inner classes to group related test scenarios:

```java
@ExtendWith(MockitoExtension.class)
class OrderHistoryServiceTest {

    @Nested
    @DisplayName("Get User Orders Tests")
    class GetUserOrdersTests {
        // Tests for getUserOrders method
    }

    @Nested
    @DisplayName("Authorization Tests")
    class AuthorizationTests {
        // Tests for authorization scenarios
    }

    @Nested
    @DisplayName("Exception Handling Tests")
    class ExceptionHandlingTests {
        // Tests for error scenarios
    }
}
```

#### Enhanced Test Documentation Requirements
- Every test method **MUST** have a detailed `@DisplayName` annotation
- Complex business logic **MUST** include inline "Why this test matters" comments
- Test methods **MUST** include explanatory comments for non-obvious assertions

#### Parameterized Testing Mandate
When testing multiple similar scenarios, **MUST** use `@ParameterizedTest`:

```java
@ParameterizedTest
@ValueSource(strings = {"PENDING", "COMPLETED", "CANCELLED"})
@DisplayName("Given different order statuses, when filtering orders, then return correct results")
void givenDifferentOrderStatuses_whenFilteringOrders_thenReturnCorrectResults(String status) {
    // This test matters: Ensures all order statuses are handled consistently
    // Test implementation
}
```

Follow the **Arrange-Act-Assert (AAA)** pattern with clear comments:

```java
@Test
void testMethodName() {
    // Arrange - Set up test data and mocks
    Product product = new Product(1L, "Test Product", new BigDecimal("10.00"), 5);
    when(productRepository.findById(1L)).thenReturn(Optional.of(product));
    
    // Act - Execute the method under test
    Product result = productService.getProductById(1L);
    
    // Assert - Verify the results
    assertThat(result).isNotNull();
    assertThat(result.getName()).isEqualTo("Test Product");
}
```

### Package Structure

Mirror the main source package structure in tests:
```
src/test/java/com/example/digigoods/
├── controller/           # Integration tests for controllers
├── service/             # Unit tests for services
├── repository/          # Repository tests (if needed)
├── security/            # Security component tests
├── exception/           # Exception handling tests
├── config/              # Configuration tests
└── DigigoodsApplicationTests.java
```

## Coverage Requirements

### Minimum Coverage Thresholds (ENHANCED STANDARDS)
- **Line Coverage**: 95% minimum (increased from 85% for higher quality assurance)
- **Branch Coverage**: 90% minimum (increased from 80% for comprehensive path testing)
- **Method Coverage**: 95% minimum (increased from 90% for complete method validation)

### Code Requiring Testing

#### Must Test (High Priority)
- **Service Classes**: All business logic methods
- **Controller Classes**: All endpoint methods
- **Security Components**: Authentication and authorization logic
- **Utility Classes**: All public methods
- **Exception Handling**: Custom exceptions and global exception handler

#### Should Test (Medium Priority)
- **Repository Classes**: Custom query methods
- **DTOs**: Validation logic (if any)
- **Configuration Classes**: Complex configuration logic

#### Can Exclude from Coverage
- **Model/Entity Classes**: Simple POJOs with only getters/setters
- **Configuration Classes**: Simple bean definitions
- **Application Main Class**: Spring Boot main method
- **Generated Code**: Lombok-generated methods

### JaCoCo Exclusion Configuration

Add to `pom.xml` in JaCoCo plugin configuration:
```xml
<configuration>
    <excludes>
        <exclude>**/model/**</exclude>
        <exclude>**/dto/**</exclude>
        <exclude>**/DigigoodsApplication.class</exclude>
        <exclude>**/*Config.class</exclude>
    </excludes>
</configuration>
```

## Testing Techniques

### Unit Testing with Mockito

#### Service Layer Testing
```java
@ExtendWith(MockitoExtension.class)
class ProductServiceTest {
    
    @Mock
    private ProductRepository productRepository;
    
    @InjectMocks
    private ProductService productService;
    
    @Test
    void givenValidProductIds_whenGettingProducts_thenReturnProducts() {
        // Arrange
        List<Long> productIds = Arrays.asList(1L, 2L);
        List<Product> expectedProducts = Arrays.asList(
            new Product(1L, "Product 1", new BigDecimal("10.00"), 5),
            new Product(2L, "Product 2", new BigDecimal("20.00"), 3)
        );
        when(productRepository.findAllByIdIn(productIds)).thenReturn(expectedProducts);
        
        // Act
        List<Product> result = productService.getProductsByIds(productIds);
        
        // Assert
        assertThat(result).hasSize(2);
        verify(productRepository).findAllByIdIn(productIds);
    }
}
```

### Integration Testing for Controllers

#### Using MockMvc
```java
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebMvc
@ActiveProfiles("test")
@Transactional
class ProductControllerIntegrationTest {
    
    @Autowired
    private WebApplicationContext webApplicationContext;
    
    private MockMvc mockMvc;
    
    @Autowired
    private ProductRepository productRepository;
    
    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
        productRepository.deleteAll();
    }
    
    @Test
    void givenProductsInDatabase_whenGettingAllProducts_thenReturnProductsList() throws Exception {
        // Arrange
        Product product = new Product();
        product.setName("Test Product");
        product.setPrice(new BigDecimal("100.00"));
        product.setStock(10);
        productRepository.save(product);
        
        // Act & Assert
        mockMvc.perform(get("/products")
                .contentType(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isArray())
            .andExpect(jsonPath("$.length()").value(1));
    }
}
```

### Exception Testing

#### Testing Custom Exceptions
```java
@Test
void givenInvalidProductId_whenGettingProduct_thenThrowProductNotFoundException() {
    // Arrange
    Long invalidId = 999L;
    when(productRepository.findAllByIdIn(Arrays.asList(invalidId)))
        .thenReturn(Collections.emptyList());
    
    // Act & Assert
    assertThatThrownBy(() -> productService.getProductsByIds(Arrays.asList(invalidId)))
        .isInstanceOf(ProductNotFoundException.class)
        .hasMessageContaining("Products not found with IDs: [999]");
}
```

### Parameterized Testing

#### Testing Multiple Scenarios
```java
@ParameterizedTest
@ValueSource(strings = {"", " ", "null"})
@DisplayName("Given invalid discount codes, when validating, then throw InvalidDiscountException")
void givenInvalidDiscountCodes_whenValidating_thenThrowInvalidDiscountException(String code) {
    // Arrange
    String discountCode = "null".equals(code) ? null : code;
    
    // Act & Assert
    assertThatThrownBy(() -> discountService.validateDiscountCode(discountCode))
        .isInstanceOf(InvalidDiscountException.class);
}
```

## Tools and Configuration

### Maven Configuration

The project already includes JaCoCo configuration in `pom.xml`. To run tests with coverage:

```bash
# Run tests and generate coverage report
./mvnw clean test jacoco:report

# View coverage report
open target/site/jacoco/index.html
```

### IDE Integration

#### IntelliJ IDEA
1. Install JaCoCo plugin
2. Run tests with coverage: `Run > Run with Coverage`
3. View coverage in editor gutter

#### VS Code
1. Install Java Test Runner extension
2. Install Coverage Gutters extension
3. Run tests and view coverage highlights

## Best Practices

### When to Use @MockBean vs @Mock

#### Use @Mock for Unit Tests
```java
@ExtendWith(MockitoExtension.class)
class ServiceTest {
    @Mock
    private Repository repository;  // Pure unit test
}
```

#### Use @MockBean for Integration Tests
```java
@SpringBootTest
class IntegrationTest {
    @MockBean
    private ExternalService externalService;  // Mock external dependencies
}
```

### Testing Spring Boot Components

#### Controller Testing
- Use `@WebMvcTest` for focused controller tests
- Use `@SpringBootTest` with `MockMvc` for full integration tests
- Always test both success and error scenarios

#### Service Testing
- Use pure unit tests with `@Mock`
- Test all business logic paths
- Verify interactions with dependencies

#### Repository Testing
- Use `@DataJpaTest` for JPA repository tests
- Test custom query methods
- Use `TestEntityManager` for test data setup

### Performance Considerations

#### Test Execution Speed
- Prefer unit tests over integration tests
- Use `@DirtiesContext` sparingly
- Consider test slices (`@WebMvcTest`, `@DataJpaTest`) for faster execution

#### Memory Usage
- Clean up test data in `@AfterEach` methods
- Use `@Transactional` for automatic rollback
- Avoid creating large test datasets

### Maintainable Test Code

#### Test Data Builders
```java
public class ProductTestDataBuilder {
    private String name = "Default Product";
    private BigDecimal price = new BigDecimal("10.00");
    private Integer stock = 5;
    
    public ProductTestDataBuilder withName(String name) {
        this.name = name;
        return this;
    }
    
    public Product build() {
        return new Product(null, name, price, stock);
    }
}
```

#### Shared Test Utilities
Create utility classes for common test operations:
```java
public class TestUtils {
    public static String createValidJwtToken(JwtService jwtService) {
        return jwtService.generateToken(1L, "testuser");
    }
    
    public static Product createTestProduct(String name, String price) {
        return new Product(null, name, new BigDecimal(price), 10);
    }
}
```

## Examples

### Before: Low Coverage Service Method
```java
// ProductService.java - Original method
public List<Product> getProductsByIds(List<Long> productIds) {
    List<Product> products = productRepository.findAllByIdIn(productIds);
    if (products.size() != productIds.size()) {
        throw new ProductNotFoundException("Some products not found");
    }
    return products;
}
```

### After: Comprehensive Test Coverage
```java
// ProductServiceTest.java - Complete test coverage
@ExtendWith(MockitoExtension.class)
class ProductServiceTest {
    
    @Mock
    private ProductRepository productRepository;
    
    @InjectMocks
    private ProductService productService;
    
    @Test
    @DisplayName("Given valid product IDs, when getting products, then return all products")
    void givenValidProductIds_whenGettingProducts_thenReturnAllProducts() {
        // Arrange
        List<Long> productIds = Arrays.asList(1L, 2L);
        List<Product> expectedProducts = Arrays.asList(
            new Product(1L, "Product 1", new BigDecimal("10.00"), 5),
            new Product(2L, "Product 2", new BigDecimal("20.00"), 3)
        );
        when(productRepository.findAllByIdIn(productIds)).thenReturn(expectedProducts);
        
        // Act
        List<Product> result = productService.getProductsByIds(productIds);
        
        // Assert
        assertThat(result).hasSize(2);
        assertThat(result).containsExactlyElementsOf(expectedProducts);
        verify(productRepository).findAllByIdIn(productIds);
    }
    
    @Test
    @DisplayName("Given missing product IDs, when getting products, then throw ProductNotFoundException")
    void givenMissingProductIds_whenGettingProducts_thenThrowProductNotFoundException() {
        // Arrange
        List<Long> productIds = Arrays.asList(1L, 2L, 3L);
        List<Product> foundProducts = Arrays.asList(
            new Product(1L, "Product 1", new BigDecimal("10.00"), 5)
        );
        when(productRepository.findAllByIdIn(productIds)).thenReturn(foundProducts);
        
        // Act & Assert
        assertThatThrownBy(() -> productService.getProductsByIds(productIds))
            .isInstanceOf(ProductNotFoundException.class)
            .hasMessageContaining("Products not found with IDs: [2, 3]");
    }
    
    @Test
    @DisplayName("Given empty product ID list, when getting products, then return empty list")
    void givenEmptyProductIdList_whenGettingProducts_thenReturnEmptyList() {
        // Arrange
        List<Long> emptyIds = Collections.emptyList();
        when(productRepository.findAllByIdIn(emptyIds)).thenReturn(Collections.emptyList());
        
        // Act
        List<Product> result = productService.getProductsByIds(emptyIds);
        
        // Assert
        assertThat(result).isEmpty();
    }
}
```

This comprehensive testing approach ensures:
- **100% line coverage** of the method
- **100% branch coverage** (all if conditions tested)
- **Edge case coverage** (empty lists, missing products)
- **Clear test documentation** with descriptive names and comments
- **Proper verification** of mock interactions

## Quick Reference Commands

```bash
# Run all tests
./mvnw test

# Run specific test class
./mvnw test -Dtest=ProductServiceTest

# Run tests with coverage report
./mvnw clean test jacoco:report

# Run tests and open coverage report (macOS/Linux)
./mvnw clean test jacoco:report && open target/site/jacoco/index.html

# Run only integration tests
./mvnw test -Dtest="**/*IntegrationTest"

# Run only unit tests (exclude integration tests)
./mvnw test -Dtest="**/*Test" -Dtest.exclude="**/*IntegrationTest"
```

## Advanced Testing Patterns

### Testing Security Components

#### JWT Service Testing
```java
@ExtendWith(MockitoExtension.class)
class JwtServiceTest {

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "secret", "testSecretKey");
        ReflectionTestUtils.setField(jwtService, "expiration", 86400000L);
    }

    @Test
    @DisplayName("Given valid user data, when generating token, then return valid JWT")
    void givenValidUserData_whenGeneratingToken_thenReturnValidJwt() {
        // Arrange
        Long userId = 1L;
        String username = "testuser";

        // Act
        String token = jwtService.generateToken(userId, username);

        // Assert
        assertThat(token).isNotNull().isNotEmpty();
        assertThat(jwtService.extractUserId(token)).isEqualTo(userId);
        assertThat(jwtService.extractUsername(token)).isEqualTo(username);
    }
}
```

#### Controller Security Testing
```java
@Test
@DisplayName("Given no JWT token, when accessing protected endpoint, then return 401")
void givenNoJwtToken_whenAccessingProtectedEndpoint_thenReturn401() throws Exception {
    mockMvc.perform(post("/orders")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{}"))
        .andExpect(status().isUnauthorized());
}

@Test
@DisplayName("Given valid JWT token, when accessing protected endpoint, then return success")
@WithMockUser(username = "testuser", roles = "USER")
void givenValidJwtToken_whenAccessingProtectedEndpoint_thenReturnSuccess() throws Exception {
    // Test implementation with authenticated user
}
```

### Testing Database Operations

#### Repository Testing with @DataJpaTest
```java
@DataJpaTest
@ActiveProfiles("test")
class ProductRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private ProductRepository productRepository;

    @Test
    @DisplayName("Given products in database, when finding by IDs, then return matching products")
    void givenProductsInDatabase_whenFindingByIds_thenReturnMatchingProducts() {
        // Arrange
        Product product1 = new Product(null, "Product 1", new BigDecimal("10.00"), 5);
        Product product2 = new Product(null, "Product 2", new BigDecimal("20.00"), 3);
        entityManager.persistAndFlush(product1);
        entityManager.persistAndFlush(product2);

        // Act
        List<Product> result = productRepository.findAllByIdIn(
            Arrays.asList(product1.getId(), product2.getId()));

        // Assert
        assertThat(result).hasSize(2);
        assertThat(result).extracting(Product::getName)
            .containsExactlyInAnyOrder("Product 1", "Product 2");
    }
}
```

### Testing Complex Business Logic

#### Checkout Service Testing
```java
@ExtendWith(MockitoExtension.class)
class CheckoutServiceTest {

    @Mock
    private ProductService productService;

    @Mock
    private DiscountService discountService;

    @Mock
    private OrderRepository orderRepository;

    @InjectMocks
    private CheckoutService checkoutService;

    @Test
    @DisplayName("Given valid checkout request, when processing order, then create order successfully")
    void givenValidCheckoutRequest_whenProcessingOrder_thenCreateOrderSuccessfully() {
        // Arrange
        CheckoutRequest request = new CheckoutRequest();
        request.setProductIds(Arrays.asList(1L, 2L));
        request.setDiscountCodes(Arrays.asList("SUMMER20"));

        List<Product> products = Arrays.asList(
            new Product(1L, "Product 1", new BigDecimal("100.00"), 10),
            new Product(2L, "Product 2", new BigDecimal("50.00"), 5)
        );

        Discount discount = new Discount();
        discount.setCode("SUMMER20");
        discount.setPercentage(new BigDecimal("20.00"));

        when(productService.getProductsByIds(request.getProductIds())).thenReturn(products);
        when(discountService.validateAndGetDiscounts(request.getDiscountCodes()))
            .thenReturn(Arrays.asList(discount));
        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> {
            Order order = invocation.getArgument(0);
            order.setId(1L);
            return order;
        });

        User user = new User();
        user.setId(1L);

        // Act
        OrderResponse result = checkoutService.processOrder(request, user);

        // Assert
        assertThat(result).isNotNull();
        assertThat(result.getOrderId()).isEqualTo(1L);
        assertThat(result.getOriginalSubtotal()).isEqualTo(new BigDecimal("150.00"));
        assertThat(result.getFinalPrice()).isEqualTo(new BigDecimal("120.00")); // 20% discount

        verify(productService).validateAndUpdateStock(request.getProductIds());
        verify(discountService).applyDiscounts(any(), any());
        verify(orderRepository).save(any(Order.class));
    }
}
```

## Testing Anti-Patterns to Avoid

### ❌ Don't Do This

#### 1. Testing Implementation Details
```java
// BAD: Testing internal method calls instead of behavior
@Test
void testServiceMethod() {
    service.doSomething();
    verify(repository, times(1)).findById(any());  // Testing implementation
}
```

#### 2. Overly Complex Test Setup
```java
// BAD: Complex setup that's hard to understand
@BeforeEach
void setUp() {
    // 50 lines of complex setup code
    // Multiple nested mock configurations
    // Hard to understand what's being tested
}
```

#### 3. Testing Multiple Things in One Test
```java
// BAD: Testing multiple scenarios in one test
@Test
void testEverything() {
    // Test creation
    // Test update
    // Test deletion
    // Test validation
    // Makes it hard to identify what failed
}
```

### ✅ Do This Instead

#### 1. Test Behavior, Not Implementation
```java
// GOOD: Testing the expected behavior
@Test
@DisplayName("Given valid product ID, when getting product, then return product")
void givenValidProductId_whenGettingProduct_thenReturnProduct() {
    // Arrange
    Product expectedProduct = new Product(1L, "Test", new BigDecimal("10"), 5);
    when(repository.findById(1L)).thenReturn(Optional.of(expectedProduct));

    // Act
    Product result = service.getProductById(1L);

    // Assert
    assertThat(result).isEqualTo(expectedProduct);
}
```

#### 2. Clear and Simple Test Setup
```java
// GOOD: Clear, focused setup
@BeforeEach
void setUp() {
    testProduct = new Product(1L, "Test Product", new BigDecimal("10.00"), 5);
}
```

#### 3. One Concept Per Test
```java
// GOOD: Each test focuses on one specific behavior
@Test
@DisplayName("Given valid data, when creating product, then return created product")
void givenValidData_whenCreatingProduct_thenReturnCreatedProduct() {
    // Test only product creation
}

@Test
@DisplayName("Given invalid data, when creating product, then throw validation exception")
void givenInvalidData_whenCreatingProduct_thenThrowValidationException() {
    // Test only validation failure
}
```

## Continuous Integration Integration

### GitHub Actions Configuration

Add to `.github/workflows/ci.yaml`:
```yaml
- name: Run tests with coverage
  run: ./mvnw clean test jacoco:report

- name: Check coverage thresholds
  run: |
    # Extract coverage percentage
    COVERAGE=$(grep -o 'Total[^%]*[0-9]\+%' target/site/jacoco/index.html | grep -o '[0-9]\+%' | head -1 | sed 's/%//')
    echo "Current coverage: $COVERAGE%"

    # Fail if coverage is below threshold
    if [ "$COVERAGE" -lt 85 ]; then
      echo "Coverage $COVERAGE% is below required 85%"
      exit 1
    fi

- name: Comment coverage on PR
  if: github.event_name == 'pull_request'
  uses: actions/github-script@v6
  with:
    script: |
      const fs = require('fs');
      const coverage = fs.readFileSync('target/site/jacoco/index.html', 'utf8')
        .match(/Total[^%]*([0-9]+)%/)?.[1] || 'Unknown';

      github.rest.issues.createComment({
        issue_number: context.issue.number,
        owner: context.repo.owner,
        repo: context.repo.repo,
        body: `## 📊 Test Coverage Report\n\nCurrent coverage: **${coverage}%**\n\n[View detailed report](https://github.com/${context.repo.owner}/${context.repo.repo}/actions/runs/${context.runId})`
      });
```

## Troubleshooting Common Issues

### Issue 1: Tests Pass Individually but Fail in Suite
**Cause**: Shared state between tests
**Solution**:
```java
@TestMethodOrder(OrderAnnotation.class)  // If order matters
// OR
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
// OR ensure proper cleanup in @AfterEach
```

### Issue 2: Flaky Tests Due to Timing
**Cause**: Asynchronous operations or time-dependent logic
**Solution**:
```java
// Use Awaitility for async testing
@Test
void testAsyncOperation() {
    service.startAsyncOperation();

    await().atMost(5, SECONDS)
        .until(() -> service.isOperationComplete());
}
```

### Issue 3: MockMvc Returns 404 for Valid Endpoints
**Cause**: Controller not being scanned or wrong test configuration
**Solution**:
```java
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebMvc  // Ensure this is present
@ActiveProfiles("test")
class ControllerIntegrationTest {
    // Test implementation
}
```

---

**Remember**: High code coverage is not just about reaching percentage targets—it's about ensuring your code is reliable, maintainable, and behaves correctly under all conditions. Focus on testing meaningful scenarios and edge cases that could occur in production.

## Additional Resources

- [Spring Boot Testing Documentation](https://spring.io/guides/gs/testing-web/)
- [Mockito Documentation](https://javadoc.io/doc/org.mockito/mockito-core/latest/org/mockito/Mockito.html)
- [AssertJ Documentation](https://assertj.github.io/doc/)
- [JaCoCo Maven Plugin](https://www.jacoco.org/jacoco/trunk/doc/maven.html)
