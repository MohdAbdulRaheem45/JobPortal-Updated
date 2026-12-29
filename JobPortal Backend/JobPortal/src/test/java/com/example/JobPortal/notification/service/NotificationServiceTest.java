
package com.example.JobPortal.notification.service;

import com.example.JobPortal.exception.ResourceNotFoundException;
import com.example.JobPortal.notification.dto.NotificationResponse;
import com.example.JobPortal.notification.entity.Notification;
import com.example.JobPortal.notification.repo.NotificationRepository;
import com.example.JobPortal.user.entity.User;
import com.example.JobPortal.user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository notificationRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private NotificationService notificationService;

    private User user;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setEmail("test@example.com");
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

    @Test
    void createNotification_shouldSaveNotification() {
        String message = "Your application was accepted";

        notificationService.createNotification(user, message);

        ArgumentCaptor<Notification> captor =
                ArgumentCaptor.forClass(Notification.class);

        verify(notificationRepository).save(captor.capture());

        Notification saved = captor.getValue();

        assertEquals(message, saved.getMessage());
        assertFalse(saved.isRead());
        assertEquals(user, saved.getUser());
        assertNotNull(saved.getCreatedAt());
    }

    @Test
    void getMyNotifications_shouldReturnUserNotifications() {
        Notification notification = Notification.builder()
                .message("Application received")
                .isRead(false)
                .user(user)
                .build();

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(user);

        when(notificationRepository.findByUserOrderByCreatedAtDesc(user))
                .thenReturn(List.of(notification));

        List<NotificationResponse> result =
                notificationService.getMyNotifications();

        assertEquals(1, result.size());
        assertEquals("Application received", result.get(0).getMessage());
        assertFalse(result.get(0).isRead());

        verify(userRepository).findByEmail("test@example.com");
        verify(notificationRepository)
                .findByUserOrderByCreatedAtDesc(user);
    }

    @Test
    void getMyNotifications_shouldReturnEmptyList_whenNoNotificationsExist() {
        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(user);

        when(notificationRepository.findByUserOrderByCreatedAtDesc(user))
                .thenReturn(List.of());

        List<NotificationResponse> result =
                notificationService.getMyNotifications();

        assertTrue(result.isEmpty());
    }

    @Test
    void markAsRead_shouldMarkNotificationAsRead() {
        Notification notification = Notification.builder()
                .message("New notification")
                .isRead(false)
                .user(user)
                .build();

        when(notificationRepository.findById(1L))
                .thenReturn(Optional.of(notification));

        String result = notificationService.markAsRead(1L);

        assertTrue(notification.isRead());
        assertEquals("Notification marked as read", result);

        verify(notificationRepository).save(notification);
    }

    @Test
    void markAsRead_shouldThrowException_whenNotificationDoesNotExist() {
        when(notificationRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> notificationService.markAsRead(1L)
        );

        verify(notificationRepository, never()).save(any());
    }
}
