package com.example.JobPortal.job.service;
import com.example.JobPortal.job.entity.Job;
import com.example.JobPortal.job.entity.JobStatus;
import com.example.JobPortal.job.dtos.JobResponse;
import com.example.JobPortal.job.repository.JobRepository;
import com.example.JobPortal.user.entity.User;
import com.example.JobPortal.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import java.util.List;
import java.util.Optional;
import com.example.JobPortal.exception.ResourceNotFoundException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.example.JobPortal.job.dtos.JobRequest;

import com.example.JobPortal.exception.UnauthorizedException;

import org.junit.jupiter.api.AfterEach;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.anyString;
@ExtendWith(MockitoExtension.class)
public class JobServiceTest {
    @InjectMocks
    private JobService jobService;
    @Mock
    private JobRepository jobRepository;
    @Mock
    private UserRepository userRepository;
    private void setLoggedInUser(String email) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(email, "password")
        );
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }
    @Test
    void getJobById_shouldReturnJob_whenJobExists(){
        User postedBy=mock(User.class);
        when(postedBy.getUsername()).thenReturn("Abdul");
        Job job = Job.builder()
                .id(1L)
                .title("Java Developer")
                .description("Spring Boot Developer")
                .company("Google")
                .location("Hyderabad")
                .salaryRange("8-12 LPA")
                .status(JobStatus.OPEN)
                .postedBy(postedBy)
                .build();
        when(jobRepository.findById(1L)).thenReturn(Optional.of(job));
        JobResponse jobResponse = jobService.getJobById(1L);
        assertNotNull(jobResponse);
        assertEquals(job.getTitle(),jobResponse.getTitle());
        assertEquals(job.getDescription(),jobResponse.getDescription());
        assertEquals(job.getCompany(),jobResponse.getCompany());
        assertEquals(1L,job.getId());

    }
    @Test
    void getJobById_shouldThrowException_whenJobDoesNotExist() {

        // Arrange
        when(jobRepository.findById(99L))
                .thenReturn(Optional.empty());

        // Act + Assert
        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> jobService.getJobById(99L)
        );

        // Verify exception message
        assertEquals("Job Not Found", exception.getMessage());

        // Verify repository was called
        verify(jobRepository).findById(99L);
    }
    @Test
    void getAllJobs_shouldReturnOpenJobs() {

        // Arrange
        User user = mock(User.class);
        when(user.getUsername()).thenReturn("Abdul");

        Job job = Job.builder()
                .id(1L)
                .title("Java Developer")
                .company("Google")
                .location("Hyderabad")
                .postedBy(user)
                .status(JobStatus.OPEN)
                .build();

        List<Job> jobs = List.of(job);

        Page<Job> jobPage = new PageImpl<>(jobs);

        when(jobRepository.findByStatus(
                eq(JobStatus.OPEN),
                any(Pageable.class)
        )).thenReturn(jobPage);

        // Act
        List<JobResponse> result = jobService.getAllJobs(0, 5);

        // Assert
        assertEquals(1, result.size());
        assertEquals("Java Developer", result.get(0).getTitle());
        assertEquals("Google", result.get(0).getCompany());

        verify(jobRepository).findByStatus(
                eq(JobStatus.OPEN),
                any(Pageable.class)
        );
    }
    @Test
    void createJob_shouldCreateJobForLoggedInUser() {

        // ARRANGE
        setLoggedInUser("abdul@gmail.com");

        User user = mock(User.class);
        when(user.getUsername()).thenReturn("Abdul");

        when(userRepository.findByEmail("abdul@gmail.com"))
                .thenReturn(user);

        JobRequest request = mock(JobRequest.class);

        when(request.getTitle()).thenReturn("Java Developer");
        when(request.getDescription()).thenReturn("Spring Boot Developer");
        when(request.getCompany()).thenReturn("Google");
        when(request.getLocation()).thenReturn("Hyderabad");
        when(request.getSalaryRange()).thenReturn("8-12 LPA");

        when(jobRepository.save(any(Job.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // ACT
        JobResponse response = jobService.createJob(request);

        // ASSERT
        assertNotNull(response);
        assertEquals("Java Developer", response.getTitle());
        assertEquals("Google", response.getCompany());
        assertEquals("Abdul", response.getPostedByName());
        assertEquals(JobStatus.OPEN, response.getStatus());

        // VERIFY
        verify(userRepository).findByEmail("abdul@gmail.com");
        verify(jobRepository).save(any(Job.class));
    }
    @Test
    void searchJobs_shouldReturnMatchingJobs() {

        // ARRANGE
        User user = mock(User.class);
        when(user.getUsername()).thenReturn("Abdul");

        Job job = Job.builder()
                .id(1L)
                .title("Java Developer")
                .company("Google")
                .location("Hyderabad")
                .postedBy(user)
                .status(JobStatus.OPEN)
                .build();

        Page<Job> jobPage = new PageImpl<>(List.of(job));

        when(jobRepository
                .findByTitleContainingIgnoreCaseAndLocationContainingIgnoreCaseAndStatus(
                        eq("Java"),
                        eq("Hyderabad"),
                        eq(JobStatus.OPEN),
                        any(Pageable.class)
                )).thenReturn(jobPage);

        // ACT
        List<JobResponse> result =
                jobService.searchJobs("Java", "Hyderabad", 0, 5);

        // ASSERT
        assertEquals(1, result.size());
        assertEquals("Java Developer", result.get(0).getTitle());
        assertEquals("Hyderabad", result.get(0).getLocation());

        // VERIFY
        verify(jobRepository)
                .findByTitleContainingIgnoreCaseAndLocationContainingIgnoreCaseAndStatus(
                        eq("Java"),
                        eq("Hyderabad"),
                        eq(JobStatus.OPEN),
                        any(Pageable.class)
                );
    }
    @Test
    void searchJobs_shouldHandleNullSearchParameters() {

        // ARRANGE
        Page<Job> emptyPage = new PageImpl<>(List.of());

        when(jobRepository
                .findByTitleContainingIgnoreCaseAndLocationContainingIgnoreCaseAndStatus(
                        eq(""),
                        eq(""),
                        eq(JobStatus.OPEN),
                        any(Pageable.class)
                )).thenReturn(emptyPage);

        // ACT
        List<JobResponse> result =
                jobService.searchJobs(null, null, 0, 5);

        // ASSERT
        assertNotNull(result);
        assertTrue(result.isEmpty());

        // VERIFY
        verify(jobRepository)
                .findByTitleContainingIgnoreCaseAndLocationContainingIgnoreCaseAndStatus(
                        eq(""),
                        eq(""),
                        eq(JobStatus.OPEN),
                        any(Pageable.class)
                );
    }
    @Test
    void closeJob_shouldCloseJob_whenLoggedInUserIsOwner() {

        // ARRANGE
        setLoggedInUser("owner@gmail.com");

        User owner = mock(User.class);
        when(owner.getId()).thenReturn(10L);

        User loggedInUser = mock(User.class);
        when(loggedInUser.getId()).thenReturn(10L);

        Job job = Job.builder()
                .id(1L)
                .title("Java Developer")
                .postedBy(owner)
                .status(JobStatus.OPEN)
                .build();

        when(jobRepository.findById(1L))
                .thenReturn(Optional.of(job));

        when(userRepository.findByEmail("owner@gmail.com"))
                .thenReturn(loggedInUser);

        when(jobRepository.save(any(Job.class)))
                .thenReturn(job);

        // ACT
        String result = jobService.closeJob(1L);

        // ASSERT
        assertEquals("Job closed successfully", result);
        assertEquals(JobStatus.CLOSED, job.getStatus());

        // VERIFY
        verify(jobRepository).findById(1L);
        verify(jobRepository).save(job);
    }
    @Test
    void closeJob_shouldThrowException_whenUserIsNotOwner() {

        // ARRANGE
        setLoggedInUser("other@gmail.com");

        User owner = mock(User.class);
        when(owner.getId()).thenReturn(10L);

        User otherUser = mock(User.class);
        when(otherUser.getId()).thenReturn(20L);

        Job job = Job.builder()
                .id(1L)
                .title("Java Developer")
                .postedBy(owner)
                .status(JobStatus.OPEN)
                .build();

        when(jobRepository.findById(1L))
                .thenReturn(Optional.of(job));

        when(userRepository.findByEmail("other@gmail.com"))
                .thenReturn(otherUser);

        // ACT + ASSERT
        UnauthorizedException exception = assertThrows(
                UnauthorizedException.class,
                () -> jobService.closeJob(1L)
        );

        assertEquals("Unauthorized", exception.getMessage());

        // VERIFY
        verify(jobRepository, never()).save(any(Job.class));

        assertEquals(JobStatus.OPEN, job.getStatus());
    }
    @Test
    void closeJob_shouldThrowException_whenJobDoesNotExist() {

        // ARRANGE
        when(jobRepository.findById(99L))
                .thenReturn(Optional.empty());

        // ACT + ASSERT
        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> jobService.closeJob(99L)
        );

        assertEquals("Job Not Found", exception.getMessage());

        // VERIFY
        verify(userRepository, never()).findByEmail(anyString());
        verify(jobRepository, never()).save(any(Job.class));
    }

    @Test
    void getMyJobs_shouldReturnJobsPostedByLoggedInUser() {

        // ARRANGE
        setLoggedInUser("abdul@gmail.com");

        User user = mock(User.class);
        when(user.getUsername()).thenReturn("Abdul");

        when(userRepository.findByEmail("abdul@gmail.com"))
                .thenReturn(user);

        Job job = Job.builder()
                .id(1L)
                .title("Java Developer")
                .company("Google")
                .location("Hyderabad")
                .postedBy(user)
                .status(JobStatus.OPEN)
                .build();

        when(jobRepository.findByPostedBy(user))
                .thenReturn(List.of(job));

        // ACT
        List<JobResponse> result = jobService.getMyJobs();

        // ASSERT
        assertEquals(1, result.size());
        assertEquals("Java Developer", result.get(0).getTitle());
        assertEquals("Abdul", result.get(0).getPostedByName());

        // VERIFY
        verify(userRepository).findByEmail("abdul@gmail.com");
        verify(jobRepository).findByPostedBy(user);
    }
    @Test
    void getMyJobs_shouldReturnEmptyList_whenUserHasNoJobs() {

        // ARRANGE
        setLoggedInUser("abdul@gmail.com");

        User user = mock(User.class);

        when(userRepository.findByEmail("abdul@gmail.com"))
                .thenReturn(user);

        when(jobRepository.findByPostedBy(user))
                .thenReturn(List.of());

        // ACT
        List<JobResponse> result = jobService.getMyJobs();

        // ASSERT
        assertNotNull(result);
        assertTrue(result.isEmpty());

        // VERIFY
        verify(jobRepository).findByPostedBy(user);
    }

}
