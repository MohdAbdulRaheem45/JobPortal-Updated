
package com.example.JobPortal.dashboard.service;

import com.example.JobPortal.application.entity.ApplicationStatus;
import com.example.JobPortal.application.repository.ApplicationRepository;
import com.example.JobPortal.dashboard.dto.DashboardResponse;
import com.example.JobPortal.job.entity.JobStatus;
import com.example.JobPortal.job.repository.JobRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @InjectMocks
    private DashboardService dashboardService;

    @Mock
    private JobRepository jobRepository;

    @Mock
    private ApplicationRepository applicationRepository;

    // ---------------------------------------
    // 1. getDashboard()
    // ---------------------------------------

    @Test
    void getDashboard_shouldReturnAllDashboardCounts() {

        // Arrange
        when(jobRepository.count()).thenReturn(100L);

        when(jobRepository.countByStatus(JobStatus.OPEN))
                .thenReturn(70L);

        when(jobRepository.countByStatus(JobStatus.CLOSED))
                .thenReturn(30L);

        when(applicationRepository.count())
                .thenReturn(200L);

        when(applicationRepository.countByStatus(ApplicationStatus.PENDING))
                .thenReturn(100L);

        when(applicationRepository.countByStatus(ApplicationStatus.ACCEPTED))
                .thenReturn(60L);

        when(applicationRepository.countByStatus(ApplicationStatus.REJECTED))
                .thenReturn(40L);

        // Act
        DashboardResponse response = dashboardService.getDashboard();

        // Assert
        assertNotNull(response);

        assertEquals(100L, response.getTotalJobs());
        assertEquals(70L, response.getOpenJobs());
        assertEquals(30L, response.getClosedJobs());

        assertEquals(200L, response.getTotalApplications());
        assertEquals(100L, response.getPendingApplications());
        assertEquals(60L, response.getAcceptedApplications());
        assertEquals(40L, response.getRejectedApplications());

        // Verify repository interactions
        verify(jobRepository).count();
        verify(jobRepository).countByStatus(JobStatus.OPEN);
        verify(jobRepository).countByStatus(JobStatus.CLOSED);

        verify(applicationRepository).count();
        verify(applicationRepository)
                .countByStatus(ApplicationStatus.PENDING);
        verify(applicationRepository)
                .countByStatus(ApplicationStatus.ACCEPTED);
        verify(applicationRepository)
                .countByStatus(ApplicationStatus.REJECTED);
    }

    @Test
    void getDashboard_shouldReturnZeroCounts_whenNoDataExists() {

        // Arrange
        when(jobRepository.count()).thenReturn(0L);

        when(jobRepository.countByStatus(any(JobStatus.class)))
                .thenReturn(0L);

        when(applicationRepository.count()).thenReturn(0L);

        when(applicationRepository.countByStatus(
                any(ApplicationStatus.class)
        )).thenReturn(0L);

        // Act
        DashboardResponse response = dashboardService.getDashboard();

        // Assert
        assertNotNull(response);

        assertEquals(0L, response.getTotalJobs());
        assertEquals(0L, response.getOpenJobs());
        assertEquals(0L, response.getClosedJobs());

        assertEquals(0L, response.getTotalApplications());
        assertEquals(0L, response.getPendingApplications());
        assertEquals(0L, response.getAcceptedApplications());
        assertEquals(0L, response.getRejectedApplications());

        verify(jobRepository, times(2))
                .countByStatus(any(JobStatus.class));

        verify(applicationRepository, times(3))
                .countByStatus(any(ApplicationStatus.class));
    }
}
