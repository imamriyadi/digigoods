# Testing Quick Reference Card

## 🚀 Quick Commands

```bash
# Run all tests
./mvnw test

# Run tests with coverage
./mvnw clean test jacoco:report

# Run specific test class
./mvnw test -Dtest=ProductServiceTest

# Run integration tests only
./mvnw test -Dtest="**/*IntegrationTest"

# Run unit tests only (exclude integration)
./mvnw test -Dtest="**/*Test" -Dtest.exclude="**/*IntegrationTest"

# View coverage report
open target/site/jacoco/index.html
```

## 📋 Test Class Templates

### Unit Test Template
```java
@ExtendWith(MockitoExtension.class)
class ServiceNameTest {
    
    @Mock
    private DependencyRepository repository;
    
    @InjectMocks
    private ServiceName service;
    
    @Test
    @DisplayName("Given condition, when action, then expected result")
    void givenCondition_whenAction_thenExpectedResult() {
        // Arrange
        
        // Act
        
        // Assert
    }
}
```

### Integration Test Template
```java
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebMvc
@ActiveProfiles("test")
@Transactional
class ControllerNameIntegrationTest {
    
    @Autowired
    private WebApplicationContext webApplicationContext;
    
    private MockMvc mockMvc;
    
    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
    }
    
    @Test
    @DisplayName("Given condition, when action, then expected result")
    void givenCondition_whenAction_thenExpectedResult() throws Exception {
        // Arrange
        
        // Act & Assert
        mockMvc.perform(get("/endpoint"))
            .andExpect(status().isOk());
    }
}
```

## 🎯 Coverage Targets

| Component | Line Coverage | Branch Coverage |
|-----------|---------------|-----------------|
| Services  | 90%           | 85%             |
| Controllers | 80%         | 75%             |
| Repositories | 85%        | 80%             |
| Overall   | 85%           | 80%             |

## 🔧 Common Annotations

### Test Annotations
```java
@Test                           // Basic test method
@DisplayName("Description")     // Human-readable test name
@ParameterizedTest             // Test with multiple inputs
@ValueSource(strings = {...})  // Parameter source
@BeforeEach                    // Setup before each test
@AfterEach                     // Cleanup after each test
@Nested                        // Group related tests
```

### Spring Test Annotations
```java
@SpringBootTest                // Full application context
@WebMvcTest                    // Web layer only
@DataJpaTest                   // JPA repositories only
@MockBean                      // Mock Spring beans
@Autowired                     // Inject real beans
@ActiveProfiles("test")        // Use test profile
@Transactional                 // Auto rollback
```

### Mockito Annotations
```java
@Mock                          // Create mock
@InjectMocks                   // Inject mocks into this object
@Spy                           // Partial mock
@Captor                        // Capture arguments
```

## 🧪 Common Test Patterns

### Mock Setup
```java
// Return value
when(repository.findById(1L)).thenReturn(Optional.of(entity));

// Throw exception
when(service.method()).thenThrow(new RuntimeException("Error"));

// Argument matchers
when(repository.save(any(Entity.class))).thenReturn(entity);
```

### Verification
```java
// Verify method called
verify(repository).save(entity);

// Verify method called with specific args
verify(repository).findById(1L);

// Verify number of calls
verify(repository, times(2)).findAll();

// Verify no interactions
verifyNoInteractions(repository);
```

### Assertions (AssertJ)
```java
// Basic assertions
assertThat(result).isNotNull();
assertThat(result).isEqualTo(expected);
assertThat(list).hasSize(3);
assertThat(list).isEmpty();

// Collection assertions
assertThat(list).containsExactly(item1, item2);
assertThat(list).containsExactlyInAnyOrder(item2, item1);
assertThat(list).extracting(Entity::getName).containsOnly("name1", "name2");

// Exception assertions
assertThatThrownBy(() -> service.method())
    .isInstanceOf(CustomException.class)
    .hasMessageContaining("expected message");
```

### MockMvc Assertions
```java
mockMvc.perform(get("/api/endpoint"))
    .andExpect(status().isOk())
    .andExpect(content().contentType(MediaType.APPLICATION_JSON))
    .andExpect(jsonPath("$.field").value("expectedValue"))
    .andExpect(jsonPath("$.list").isArray())
    .andExpected(jsonPath("$.list.length()").value(2));
```

## 🏗️ Test Data Builders

### Product Builder Example
```java
public class ProductTestDataBuilder {
    private Long id;
    private String name = "Default Product";
    private BigDecimal price = new BigDecimal("10.00");
    private Integer stock = 5;
    
    public ProductTestDataBuilder withId(Long id) {
        this.id = id;
        return this;
    }
    
    public ProductTestDataBuilder withName(String name) {
        this.name = name;
        return this;
    }
    
    public ProductTestDataBuilder withPrice(String price) {
        this.price = new BigDecimal(price);
        return this;
    }
    
    public ProductTestDataBuilder withStock(Integer stock) {
        this.stock = stock;
        return this;
    }
    
    public Product build() {
        return new Product(id, name, price, stock);
    }
}

// Usage
Product product = new ProductTestDataBuilder()
    .withName("Test Product")
    .withPrice("25.99")
    .build();
```

## 🚨 Common Pitfalls

### ❌ Don't Do
```java
// Testing implementation details
verify(repository, times(1)).findById(any());

// Complex test setup
@BeforeEach
void setUp() {
    // 50 lines of setup code
}

// Multiple assertions in one test
@Test
void testEverything() {
    // Test creation, update, deletion all in one
}

// Hardcoded values
assertThat(result.getCreatedDate()).isEqualTo("2024-01-15");
```

### ✅ Do Instead
```java
// Test behavior
assertThat(result).isEqualTo(expectedResult);

// Simple, focused setup
@BeforeEach
void setUp() {
    testProduct = createTestProduct();
}

// One concept per test
@Test
void givenValidData_whenCreating_thenReturnCreated() {
    // Test only creation
}

// Use relative dates
assertThat(result.getCreatedDate()).isAfter(testStartTime);
```

## 🔍 Debugging Tests

### Common Issues
1. **Tests pass individually but fail in suite**
   - Check for shared state
   - Use `@DirtiesContext` if needed
   - Ensure proper cleanup in `@AfterEach`

2. **MockMvc returns 404**
   - Verify `@AutoConfigureWebMvc` is present
   - Check controller is being scanned
   - Verify request mapping paths

3. **Mocks not working**
   - Ensure `@ExtendWith(MockitoExtension.class)`
   - Check mock setup matches actual method calls
   - Verify argument matchers

4. **Database tests failing**
   - Use `@Transactional` for auto-rollback
   - Check test profile configuration
   - Verify H2 database setup

## 📊 Coverage Analysis

### View Coverage by Package
1. Run: `./mvnw clean test jacoco:report`
2. Open: `target/site/jacoco/index.html`
3. Click on package names to drill down
4. Red lines = not covered, Green lines = covered

### Focus Areas for Coverage
1. **Service layer** - Business logic (highest priority)
2. **Controller layer** - API endpoints
3. **Exception handling** - Error scenarios
4. **Security components** - Authentication/authorization
5. **Utility classes** - Helper methods

### Exclude from Coverage
- Model/Entity classes (POJOs)
- DTOs (Data Transfer Objects)
- Configuration classes
- Main application class
- Generated code (Lombok)

---

**💡 Pro Tip**: Start with service layer tests for maximum coverage impact, then add controller integration tests for end-to-end validation.
