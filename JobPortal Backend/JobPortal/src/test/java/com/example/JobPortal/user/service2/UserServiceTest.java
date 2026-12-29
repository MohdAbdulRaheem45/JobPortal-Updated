
package com.example.JobPortal.user.service2;

import com.example.JobPortal.user.dtos.UpdateUserRequest;
import com.example.JobPortal.user.dtos.UserResponse;
import com.example.JobPortal.user.entity.Role;
import com.example.JobPortal.user.entity.User;
import com.example.JobPortal.user.repository.UserRepository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserService userService;

    private User user;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(1L);
        user.setUsername("oldUsername");
        user.setEmail("test@example.com");
        user.setPhone("9876543210");
        user.setRole(Role.JOB_SEEKER);

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        "test@example.com", null
                )
        );
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    // 1. Get profile successfully
    @Test
    void getMyProfile_shouldReturnLoggedInUserProfile() {

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(user);

        UserResponse result = userService.getMyProfile();

        assertNotNull(result);
        assertEquals(1L, result.getId());
        assertEquals("oldUsername", result.getUsername());
        assertEquals("test@example.com", result.getEmail());
        assertEquals("9876543210", result.getPhone());
        assertEquals(Role.JOB_SEEKER, result.getRole());

        verify(userRepository).findByEmail("test@example.com");
    }

    // 2. Get profile should map the user's role
    @Test
    void getMyProfile_shouldReturnCorrectRole() {

        user.setRole(Role.RECRUITER);

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(user);

        UserResponse result = userService.getMyProfile();

        assertEquals(Role.RECRUITER, result.getRole());
    }

    // 3. Update profile successfully
    @Test
    void updateProfile_shouldUpdateUsernameAndPhone() {

        UpdateUserRequest request = new UpdateUserRequest();
        request.setUsername("newUsername");
        request.setPhone("9123456780");

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(user);

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        UserResponse result = userService.updateProfile(request);

        assertEquals("newUsername", result.getUsername());
        assertEquals("9123456780", result.getPhone());

        assertEquals("newUsername", user.getUsername());
        assertEquals("9123456780", user.getPhone());

        verify(userRepository).save(user);
    }

    // 4. Update profile should preserve email and role
    @Test
    void updateProfile_shouldNotChangeEmailAndRole() {

        UpdateUserRequest request = new UpdateUserRequest();
        request.setUsername("updatedName");
        request.setPhone("9000000000");

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(user);

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        UserResponse result = userService.updateProfile(request);

        assertEquals("test@example.com", result.getEmail());
        assertEquals(Role.JOB_SEEKER, result.getRole());
    }

    // 5. Update profile should return updated profile details
    @Test
    void updateProfile_shouldReturnUpdatedProfileResponse() {

        UpdateUserRequest request = new UpdateUserRequest();
        request.setUsername("updatedUser");
        request.setPhone("9000000001");

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(user);

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        UserResponse result = userService.updateProfile(request);

        assertNotNull(result);
        assertEquals(1L, result.getId());
        assertEquals("updatedUser", result.getUsername());
        assertEquals("test@example.com", result.getEmail());
        assertEquals("9000000001", result.getPhone());
    }
}
