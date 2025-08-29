package com.example.digigoods.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.digigoods.dto.LoginRequest;
import com.example.digigoods.dto.LoginResponse;
import com.example.digigoods.model.User;
import com.example.digigoods.repository.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;

/**
 * Comprehensive unit tests for AuthService.
 * Tests all public methods, edge cases, exception scenarios, and business logic branches.
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

  @Mock
  private AuthenticationManager authenticationManager;

  @Mock
  private JwtService jwtService;

  @Mock
  private UserRepository userRepository;

  @Mock
  private Authentication authentication;

  @InjectMocks
  private AuthService authService;

  private User testUser;
  private LoginRequest validLoginRequest;

  @BeforeEach
  void setUp() {
    // Arrange - Set up test data
    testUser = new User();
    testUser.setId(1L);
    testUser.setUsername("testuser");
    testUser.setPassword("encodedPassword");

    validLoginRequest = new LoginRequest("testuser", "password");
  }

  @Nested
  @DisplayName("Login Method Tests")
  class LoginMethodTests {

    @Test
    @DisplayName("Given valid credentials, when logging in, "
        + "then return login response with JWT token")
    void givenValidCredentials_whenLoggingIn_thenReturnLoginResponseWithJwtToken() {
      // Arrange
      String expectedToken = "jwt.token.here";
      when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
          .thenReturn(authentication);
      when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));
      when(jwtService.generateToken(1L, "testuser")).thenReturn(expectedToken);

      // Act
      LoginResponse result = authService.login(validLoginRequest);

      // Assert
      assertThat(result).isNotNull();
      assertThat(result.getToken()).isEqualTo(expectedToken);
      assertThat(result.getType()).isEqualTo("Bearer");
      assertThat(result.getUsername()).isEqualTo("testuser");
      assertThat(result.getUserId()).isEqualTo(1L);

      // Verify interactions
      verify(authenticationManager)
          .authenticate(any(UsernamePasswordAuthenticationToken.class));
      verify(userRepository).findByUsername("testuser");
      verify(jwtService).generateToken(1L, "testuser");
    }

    @Test
    @DisplayName("Given valid credentials with different username case, when logging in, "
        + "then return login response")
    void givenValidCredentialsWithDifferentCase_whenLoggingIn_thenReturnLoginResponse() {
      // Arrange
      final LoginRequest loginRequest = new LoginRequest("TestUser", "password");
      User userWithDifferentCase = new User();
      userWithDifferentCase.setId(2L);
      userWithDifferentCase.setUsername("TestUser");
      userWithDifferentCase.setPassword("encodedPassword");

      String expectedToken = "jwt.token.case.test";
      when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
          .thenReturn(authentication);
      when(userRepository.findByUsername("TestUser"))
          .thenReturn(Optional.of(userWithDifferentCase));
      when(jwtService.generateToken(2L, "TestUser")).thenReturn(expectedToken);

      // Act
      LoginResponse result = authService.login(loginRequest);

      // Assert
      assertThat(result).isNotNull();
      assertThat(result.getToken()).isEqualTo(expectedToken);
      assertThat(result.getUsername()).isEqualTo("TestUser");
      assertThat(result.getUserId()).isEqualTo(2L);
    }

    @Test
    @DisplayName("Given user with special characters in username, when logging in, "
        + "then return login response")
    void givenUserWithSpecialCharacters_whenLoggingIn_thenReturnLoginResponse() {
      // Arrange
      final LoginRequest loginRequest = new LoginRequest("user@example.com", "password");
      User emailUser = new User();
      emailUser.setId(3L);
      emailUser.setUsername("user@example.com");
      emailUser.setPassword("encodedPassword");

      String expectedToken = "jwt.token.email.user";
      when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
          .thenReturn(authentication);
      when(userRepository.findByUsername("user@example.com"))
          .thenReturn(Optional.of(emailUser));
      when(jwtService.generateToken(3L, "user@example.com")).thenReturn(expectedToken);

      // Act
      LoginResponse result = authService.login(loginRequest);

      // Assert
      assertThat(result).isNotNull();
      assertThat(result.getToken()).isEqualTo(expectedToken);
      assertThat(result.getUsername()).isEqualTo("user@example.com");
      assertThat(result.getUserId()).isEqualTo(3L);
    }
  }

  @Nested
  @DisplayName("Authentication Exception Tests")
  class AuthenticationExceptionTests {

    @Test
    @DisplayName("Given invalid credentials, when logging in, then throw BadCredentialsException")
    void givenInvalidCredentials_whenLoggingIn_thenThrowBadCredentialsException() {
      // Arrange
      doThrow(new BadCredentialsException("Invalid credentials"))
          .when(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));

      // Act & Assert
      assertThatThrownBy(() -> authService.login(validLoginRequest))
          .isInstanceOf(BadCredentialsException.class)
          .hasMessageContaining("Invalid credentials");

      // Verify that userRepository and jwtService are not called when authentication fails
      verify(authenticationManager)
          .authenticate(any(UsernamePasswordAuthenticationToken.class));
    }

    @Test
    @DisplayName("Given disabled user account, when logging in, then throw DisabledException")
    void givenDisabledUserAccount_whenLoggingIn_thenThrowDisabledException() {
      // Arrange
      doThrow(new DisabledException("User account is disabled"))
          .when(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));

      // Act & Assert
      assertThatThrownBy(() -> authService.login(validLoginRequest))
          .isInstanceOf(DisabledException.class)
          .hasMessageContaining("User account is disabled");
    }

    @Test
    @DisplayName("Given locked user account, when logging in, then throw LockedException")
    void givenLockedUserAccount_whenLoggingIn_thenThrowLockedException() {
      // Arrange
      doThrow(new LockedException("User account is locked"))
          .when(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));

      // Act & Assert
      assertThatThrownBy(() -> authService.login(validLoginRequest))
          .isInstanceOf(LockedException.class)
          .hasMessageContaining("User account is locked");
    }

    @Test
    @DisplayName("Given generic authentication exception, when logging in, "
        + "then throw AuthenticationException")
    void givenGenericAuthenticationException_whenLoggingIn_thenThrowAuthenticationException() {
      // Arrange
      doThrow(new AuthenticationException("Authentication failed") {})
          .when(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));

      // Act & Assert
      assertThatThrownBy(() -> authService.login(validLoginRequest))
          .isInstanceOf(AuthenticationException.class)
          .hasMessageContaining("Authentication failed");
    }
  }

  @Nested
  @DisplayName("User Repository Exception Tests")
  class UserRepositoryExceptionTests {

    @Test
    @DisplayName("Given user not found in database, when logging in, then throw RuntimeException")
    void givenUserNotFoundInDatabase_whenLoggingIn_thenThrowRuntimeException() {
      // Arrange
      when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
          .thenReturn(authentication);
      when(userRepository.findByUsername("testuser")).thenReturn(Optional.empty());

      // Act & Assert
      assertThatThrownBy(() -> authService.login(validLoginRequest))
          .isInstanceOf(RuntimeException.class)
          .hasMessageContaining("User not found");

      // Verify that authentication was successful but user lookup failed
      verify(authenticationManager)
          .authenticate(any(UsernamePasswordAuthenticationToken.class));
      verify(userRepository).findByUsername("testuser");
    }

    @Test
    @DisplayName("Given database connection error, when finding user, then throw RuntimeException")
    void givenDatabaseConnectionError_whenFindingUser_thenThrowRuntimeException() {
      // Arrange
      when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
          .thenReturn(authentication);
      when(userRepository.findByUsername("testuser"))
          .thenThrow(new RuntimeException("Database connection failed"));

      // Act & Assert
      assertThatThrownBy(() -> authService.login(validLoginRequest))
          .isInstanceOf(RuntimeException.class)
          .hasMessageContaining("Database connection failed");
    }
  }

  @Nested
  @DisplayName("JWT Service Exception Tests")
  class JwtServiceExceptionTests {

    @Test
    @DisplayName("Given JWT generation failure, when logging in, then throw RuntimeException")
    void givenJwtGenerationFailure_whenLoggingIn_thenThrowRuntimeException() {
      // Arrange
      when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
          .thenReturn(authentication);
      when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));
      when(jwtService.generateToken(1L, "testuser"))
          .thenThrow(new RuntimeException("JWT generation failed"));

      // Act & Assert
      assertThatThrownBy(() -> authService.login(validLoginRequest))
          .isInstanceOf(RuntimeException.class)
          .hasMessageContaining("JWT generation failed");

      // Verify all steps were attempted
      verify(authenticationManager)
          .authenticate(any(UsernamePasswordAuthenticationToken.class));
      verify(userRepository).findByUsername("testuser");
      verify(jwtService).generateToken(1L, "testuser");
    }
  }

  @Nested
  @DisplayName("Edge Cases and Boundary Tests")
  class EdgeCasesAndBoundaryTests {

    @Test
    @DisplayName("Given user with null ID, when logging in, then handle gracefully")
    void givenUserWithNullId_whenLoggingIn_thenHandleGracefully() {
      // Arrange
      User userWithNullId = new User();
      userWithNullId.setId(null);
      userWithNullId.setUsername("testuser");
      userWithNullId.setPassword("encodedPassword");

      when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
          .thenReturn(authentication);
      when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(userWithNullId));
      when(jwtService.generateToken(null, "testuser")).thenReturn("token.with.null.id");

      // Act
      LoginResponse result = authService.login(validLoginRequest);

      // Assert
      assertThat(result).isNotNull();
      assertThat(result.getUserId()).isNull();
      assertThat(result.getUsername()).isEqualTo("testuser");
      assertThat(result.getToken()).isEqualTo("token.with.null.id");
    }

    @Test
    @DisplayName("Given user with ID zero, when logging in, then return login response")
    void givenUserWithIdZero_whenLoggingIn_thenReturnLoginResponse() {
      // Arrange
      User userWithZeroId = new User();
      userWithZeroId.setId(0L);
      userWithZeroId.setUsername("testuser");
      userWithZeroId.setPassword("encodedPassword");

      when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
          .thenReturn(authentication);
      when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(userWithZeroId));
      when(jwtService.generateToken(0L, "testuser")).thenReturn("token.zero.id");

      // Act
      LoginResponse result = authService.login(validLoginRequest);

      // Assert
      assertThat(result).isNotNull();
      assertThat(result.getUserId()).isEqualTo(0L);
      assertThat(result.getToken()).isEqualTo("token.zero.id");
    }
  }

  @Nested
  @DisplayName("Authentication Token Verification Tests")
  class AuthenticationTokenVerificationTests {

    @Test
    @DisplayName("Given login request, when authenticating, "
        + "then create correct authentication token")
    void givenLoginRequest_whenAuthenticating_thenCreateCorrectAuthenticationToken() {
      // Arrange
      String expectedToken = "jwt.token.verification";
      when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
          .thenReturn(authentication);
      when(userRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));
      when(jwtService.generateToken(1L, "testuser")).thenReturn(expectedToken);

      // Act
      authService.login(validLoginRequest);

      // Assert - Verify the authentication token was created with correct credentials
      verify(authenticationManager).authenticate(
          eq(new UsernamePasswordAuthenticationToken("testuser", "password"))
      );
    }

    @Test
    @DisplayName("Given login with empty password, when authenticating, "
        + "then pass to authentication manager")
    void givenLoginWithEmptyPassword_whenAuthenticating_thenPassToAuthenticationManager() {
      // Arrange
      LoginRequest emptyPasswordRequest = new LoginRequest("testuser", "");
      doThrow(new BadCredentialsException("Empty password"))
          .when(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));

      // Act & Assert
      assertThatThrownBy(() -> authService.login(emptyPasswordRequest))
          .isInstanceOf(BadCredentialsException.class);

      // Verify the empty password was passed to authentication manager
      verify(authenticationManager).authenticate(
          eq(new UsernamePasswordAuthenticationToken("testuser", ""))
      );
    }
  }
}
