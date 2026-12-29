
package com.example.JobPortal.auth.service;

import com.example.JobPortal.auth.dtos.LoginRequest;
import com.example.JobPortal.auth.dtos.RegisterRequest;
import com.example.JobPortal.config.JwtUtil;
import com.example.JobPortal.exception.DuplicateApplicationException;
import com.example.JobPortal.exception.UnauthorizedException;
import com.example.JobPortal.user.entity.Role;
import com.example.JobPortal.user.entity.User;
import com.example.JobPortal.user.repository.UserRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @InjectMocks
    private AuthService authService;

    @Mock
    private BCryptPasswordEncoder passwordEncoder;

    @Mock
    private UserRepository repo;

    // ---------------------------------------
    // 1. register()
    // ---------------------------------------

    @Test
    void register_shouldRegisterUserSuccessfully() {

        RegisterRequest request = new RegisterRequest(
                "john",
                "password123",
                "john@gmail.com",
                "9876543210",
                Role.JOB_SEEKER
        );

        when(repo.existsByEmail("john@gmail.com"))
                .thenReturn(false);

        when(passwordEncoder.encode("password123"))
                .thenReturn("encodedPassword");

        String result = authService.register(request);

        assertEquals("Successfully Registered", result);

        ArgumentCaptor<User> userCaptor =
                ArgumentCaptor.forClass(User.class);

        verify(repo).save(userCaptor.capture());

        User savedUser = userCaptor.getValue();

        assertEquals("john", savedUser.getUsername());
        assertEquals("john@gmail.com", savedUser.getEmail());
        assertEquals("9876543210", savedUser.getPhone());
        assertEquals("encodedPassword", savedUser.getPassword());
        assertEquals(Role.JOB_SEEKER, savedUser.getRole());
        assertNotNull(savedUser.getCreatedAt());

        verify(passwordEncoder).encode("password123");
        verify(repo).existsByEmail("john@gmail.com");
    }

    @Test
    void register_shouldThrowException_whenEmailAlreadyExists() {

        RegisterRequest request = new RegisterRequest(
                "john",
                "password123",
                "john@gmail.com",
                "9876543210",
                Role.JOB_SEEKER
        );

        when(repo.existsByEmail("john@gmail.com"))
                .thenReturn(true);

        assertThrows(
                DuplicateApplicationException.class,
                () -> authService.register(request)
        );

        verify(repo, never()).save(any(User.class));
        verify(passwordEncoder, never()).encode(anyString());
    }

    // ---------------------------------------
    // 2. login()
    // ---------------------------------------

    @Test
    void login_shouldReturnJwtToken_whenCredentialsAreValid() {

        LoginRequest request = new LoginRequest(
                "password123",
                "john@gmail.com"
        );

        User user = User.builder()
                .id(1L)
                .username("john")
                .email("john@gmail.com")
                .password("encodedPassword")
                .role(Role.JOB_SEEKER)
                .build();

        when(repo.findByEmail("john@gmail.com"))
                .thenReturn(user);

        when(passwordEncoder.matches(
                "password123",
                "encodedPassword"
        )).thenReturn(true);

        String token = authService.login(request);

        assertNotNull(token);
        assertFalse(token.isBlank());

        // Verify that the generated JWT belongs to the logged-in user.
        JwtUtil jwtUtil = new JwtUtil();

        assertEquals(
                "john@gmail.com",
                jwtUtil.extractEmail(token)
        );

        verify(repo).findByEmail("john@gmail.com");

        verify(passwordEncoder).matches(
                "password123",
                "encodedPassword"
        );
    }

    @Test
    void login_shouldThrowException_whenPasswordIsIncorrect() {

        LoginRequest request = new LoginRequest(
                "wrongPassword",
                "john@gmail.com"
        );

        User user = User.builder()
                .id(1L)
                .username("john")
                .email("john@gmail.com")
                .password("encodedPassword")
                .role(Role.JOB_SEEKER)
                .build();

        when(repo.findByEmail("john@gmail.com"))
                .thenReturn(user);

        when(passwordEncoder.matches(
                "wrongPassword",
                "encodedPassword"
        )).thenReturn(false);

        assertThrows(
                UnauthorizedException.class,
                () -> authService.login(request)
        );

        verify(repo).findByEmail("john@gmail.com");

        verify(passwordEncoder).matches(
                "wrongPassword",
                "encodedPassword"
        );
    }
}
