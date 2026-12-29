
package com.example.JobPortal.user.service;

import com.example.JobPortal.user.entity.User;
import com.example.JobPortal.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomUserDetailServiceTest {

    @Mock
    private UserRepository repo;

    @InjectMocks
    private CustomUserDetailService customUserDetailService;

    @Test
    void loadUserByUsername_shouldReturnUserDetails_whenUserExists() {
        User user = new User();
        user.setEmail("test@example.com");
        user.setPassword("encodedPassword");
        user.setRole(com.example.JobPortal.user.entity.Role.JOB_SEEKER);

        when(repo.findByEmail("test@example.com"))
                .thenReturn(user);

        UserDetails result =
                customUserDetailService.loadUserByUsername("test@example.com");

        assertEquals("test@example.com", result.getUsername());
        assertEquals("encodedPassword", result.getPassword());
        assertTrue(result.getAuthorities().stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_JOB_SEEKER")));

        verify(repo).findByEmail("test@example.com");
    }

    @Test
    void loadUserByUsername_shouldThrowException_whenUserDoesNotExist() {
        when(repo.findByEmail("missing@example.com"))
                .thenReturn(null);

        assertThrows(
                NullPointerException.class,
                () -> customUserDetailService.loadUserByUsername(
                        "missing@example.com"
                )
        );

        verify(repo).findByEmail("missing@example.com");
    }
}
