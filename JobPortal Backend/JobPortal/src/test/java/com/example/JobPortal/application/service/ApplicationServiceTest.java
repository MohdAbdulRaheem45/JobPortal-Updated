
package com.example.JobPortal.application.service;

import com.example.JobPortal.application.dto.ApplicationResponse;
import com.example.JobPortal.application.entity.Application;
import com.example.JobPortal.application.entity.ApplicationStatus;
import com.example.JobPortal.application.repository.ApplicationRepository;
import com.example.JobPortal.email.EmailService;
import com.example.JobPortal.exception.DuplicateApplicationException;
import com.example.JobPortal.exception.ResourceNotFoundException;
import com.example.JobPortal.exception.UnauthorizedException;
import com.example.JobPortal.job.entity.Job;
import com.example.JobPortal.job.entity.JobStatus;
import com.example.JobPortal.job.repository.JobRepository;
import com.example.JobPortal.notification.service.NotificationService;
import com.example.JobPortal.user.entity.User;
import com.example.JobPortal.user.repository.UserRepository;
import com.example.JobPortal.util.FileUploadUtil;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ApplicationServiceTest {

    @InjectMocks
    private ApplicationService applicationService;

    @Mock
    private ApplicationRepository applicationRepository;

    @Mock
    private NotificationService notificationService;

    @Mock
    private UserRepository userRepository;

    @Mock
    private JobRepository jobRepository;

    @Mock
    private FileUploadUtil fileUploadUtil;

    @Mock
    private EmailService emailService;

    private User applicant;
    private User recruiter;
    private Job job;
    private Application application;

    @BeforeEach
    void setUp() {

        applicant = User.builder()
                .id(1L)
                .username("applicant")
                .email("applicant@gmail.com")
                .password("password")
                .build();

        recruiter = User.builder()
                .id(2L)
                .username("recruiter")
                .email("recruiter@gmail.com")
                .password("password")
                .build();

        job = Job.builder()
                .id(10L)
                .title("Java Developer")
                .company("ABC Company")
                .location("Hyderabad")
                .status(JobStatus.OPEN)
                .postedBy(recruiter)
                .build();

        application = Application.builder()
                .id(100L)
                .applicant(applicant)
                .job(job)
                .resumePath("uploads/resumes/resume.pdf")
                .coverLetter("I am interested in this position")
                .status(ApplicationStatus.PENDING)
                .appliedAt(LocalDateTime.now())
                .build();
    }

    private void setLoggedInUser(String email) {

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        email,
                        null
                )
        );
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    // ---------------------------------------
    // 1. applyToJob()
    // ---------------------------------------

    @Test
    void applyToJob_shouldSubmitApplicationSuccessfully() throws IOException {

        setLoggedInUser(applicant.getEmail());

        MultipartFile resume = new MockMultipartFile(
                "resume",
                "resume.pdf",
                "application/pdf",
                "resume content".getBytes()
        );

        when(userRepository.findByEmail(applicant.getEmail()))
                .thenReturn(applicant);

        when(jobRepository.findById(10L))
                .thenReturn(Optional.of(job));

        when(applicationRepository.findByApplicantAndJob(applicant, job))
                .thenReturn(Optional.empty());

        when(fileUploadUtil.saveFile(resume))
                .thenReturn("uploads/resumes/resume.pdf");

        String result = applicationService.applyToJob(
                10L,
                resume,
                "I am interested in this position"
        );

        assertEquals("Application submitted successfully", result);

        ArgumentCaptor<Application> captor =
                ArgumentCaptor.forClass(Application.class);

        verify(applicationRepository).save(captor.capture());

        Application savedApplication = captor.getValue();

        assertEquals(applicant, savedApplication.getApplicant());
        assertEquals(job, savedApplication.getJob());
        assertEquals("uploads/resumes/resume.pdf",
                savedApplication.getResumePath());
        assertEquals("I am interested in this position",
                savedApplication.getCoverLetter());
        assertEquals(ApplicationStatus.PENDING,
                savedApplication.getStatus());
        assertNotNull(savedApplication.getAppliedAt());

        verify(emailService).sendApplicationSubmittedEmail(
                applicant.getEmail(),
                applicant.getUsername(),
                job.getTitle()
        );

        verify(notificationService).createNotification(
                applicant,
                "Application submitted for " + job.getTitle()
        );
    }

    @Test
    void applyToJob_shouldThrowException_whenJobDoesNotExist() throws IOException {

        setLoggedInUser(applicant.getEmail());

        MultipartFile resume = mock(MultipartFile.class);

        when(userRepository.findByEmail(applicant.getEmail()))
                .thenReturn(applicant);

        when(jobRepository.findById(10L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> applicationService.applyToJob(
                        10L,
                        resume,
                        "Cover letter"
                )
        );

        verify(applicationRepository, never()).save(any());
        verify(fileUploadUtil, never()).saveFile(any());
    }

    @Test
    void applyToJob_shouldThrowException_whenJobIsClosed() throws IOException {

        setLoggedInUser(applicant.getEmail());

        job.setStatus(JobStatus.CLOSED);

        MultipartFile resume = mock(MultipartFile.class);

        when(userRepository.findByEmail(applicant.getEmail()))
                .thenReturn(applicant);

        when(jobRepository.findById(10L))
                .thenReturn(Optional.of(job));

        assertThrows(
                RuntimeException.class,
                () -> applicationService.applyToJob(
                        10L,
                        resume,
                        "Cover letter"
                )
        );

        verify(applicationRepository, never()).save(any());
        verify(fileUploadUtil, never()).saveFile(any());
    }

    @Test
    void applyToJob_shouldThrowException_whenAlreadyApplied() throws IOException {

        setLoggedInUser(applicant.getEmail());

        MultipartFile resume = mock(MultipartFile.class);

        when(userRepository.findByEmail(applicant.getEmail()))
                .thenReturn(applicant);

        when(jobRepository.findById(10L))
                .thenReturn(Optional.of(job));

        when(applicationRepository.findByApplicantAndJob(applicant, job))
                .thenReturn(Optional.of(application));

        assertThrows(
                DuplicateApplicationException.class,
                () -> applicationService.applyToJob(
                        10L,
                        resume,
                        "Cover letter"
                )
        );

        verify(applicationRepository, never()).save(any());
        verify(fileUploadUtil, never()).saveFile(any());
    }

    @Test
    void applyToJob_shouldPropagateIOException_whenResumeUploadFails()
            throws IOException {

        setLoggedInUser(applicant.getEmail());

        MultipartFile resume = mock(MultipartFile.class);

        when(userRepository.findByEmail(applicant.getEmail()))
                .thenReturn(applicant);

        when(jobRepository.findById(10L))
                .thenReturn(Optional.of(job));

        when(applicationRepository.findByApplicantAndJob(applicant, job))
                .thenReturn(Optional.empty());

        when(fileUploadUtil.saveFile(resume))
                .thenThrow(new IOException("Upload failed"));

        assertThrows(
                IOException.class,
                () -> applicationService.applyToJob(
                        10L,
                        resume,
                        "Cover letter"
                )
        );

        verify(applicationRepository, never()).save(any());
        verify(emailService, never())
                .sendApplicationSubmittedEmail(anyString(), anyString(), anyString());
    }

    // ---------------------------------------
    // 2. getMyApplications()
    // ---------------------------------------

    @Test
    void getMyApplications_shouldReturnApplicationsForLoggedInUser() {

        setLoggedInUser(applicant.getEmail());

        when(userRepository.findByEmail(applicant.getEmail()))
                .thenReturn(applicant);

        when(applicationRepository.findByApplicant(applicant))
                .thenReturn(List.of(application));

        List<ApplicationResponse> result =
                applicationService.getMyApplications();

        assertEquals(1, result.size());

        ApplicationResponse response = result.get(0);

        assertEquals(100L, response.getId());
        assertEquals("applicant", response.getApplicantName());
        assertEquals("applicant@gmail.com", response.getApplicantEmail());
        assertEquals(10L, response.getJobId());
        assertEquals("Java Developer", response.getJobTitle());
        assertEquals("api/applications/100/resume", response.getResumePath());
        assertEquals("I am interested in this position", response.getCoverLetter());
        assertEquals(ApplicationStatus.PENDING, response.getStatus());

        verify(applicationRepository).findByApplicant(applicant);
    }

    @Test
    void getMyApplications_shouldReturnEmptyList_whenNoApplicationsExist() {

        setLoggedInUser(applicant.getEmail());

        when(userRepository.findByEmail(applicant.getEmail()))
                .thenReturn(applicant);

        when(applicationRepository.findByApplicant(applicant))
                .thenReturn(List.of());

        List<ApplicationResponse> result =
                applicationService.getMyApplications();

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }

    // ---------------------------------------
    // 3. getApplicationsByJob()
    // ---------------------------------------

    @Test
    void getApplicationsByJob_shouldReturnApplications_whenRecruiterOwnsJob() {

        setLoggedInUser(recruiter.getEmail());

        when(jobRepository.findById(10L))
                .thenReturn(Optional.of(job));

        when(userRepository.findByEmail(recruiter.getEmail()))
                .thenReturn(recruiter);

        when(applicationRepository.findByJob(job))
                .thenReturn(List.of(application));

        List<ApplicationResponse> result =
                applicationService.getApplicationsByJob(10L);

        assertEquals(1, result.size());
        assertEquals(100L, result.get(0).getId());
        assertEquals("Java Developer", result.get(0).getJobTitle());

        verify(applicationRepository).findByJob(job);
    }

    @Test
    void getApplicationsByJob_shouldThrowException_whenJobDoesNotExist() {

        when(jobRepository.findById(10L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> applicationService.getApplicationsByJob(10L)
        );

        verify(applicationRepository, never()).findByJob(any());
    }

    @Test
    void getApplicationsByJob_shouldThrowException_whenRecruiterDoesNotOwnJob() {

        setLoggedInUser(applicant.getEmail());

        when(jobRepository.findById(10L))
                .thenReturn(Optional.of(job));

        when(userRepository.findByEmail(applicant.getEmail()))
                .thenReturn(applicant);

        assertThrows(
                UnauthorizedException.class,
                () -> applicationService.getApplicationsByJob(10L)
        );

        verify(applicationRepository, never()).findByJob(any());
    }

    // ---------------------------------------
    // 4. withdrawApplication()
    // ---------------------------------------

    @Test
    void withdrawApplication_shouldDeleteApplication_whenApplicantOwnsIt() {

        setLoggedInUser(applicant.getEmail());

        when(userRepository.findByEmail(applicant.getEmail()))
                .thenReturn(applicant);

        when(applicationRepository.findById(100L))
                .thenReturn(Optional.of(application));

        String result = applicationService.withdrawApplication(100L);

        assertEquals("Application withdrawn successfully", result);

        verify(applicationRepository).delete(application);
    }

    @Test
    void withdrawApplication_shouldThrowException_whenApplicationDoesNotExist() {

        setLoggedInUser(applicant.getEmail());

        when(userRepository.findByEmail(applicant.getEmail()))
                .thenReturn(applicant);

        when(applicationRepository.findById(100L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> applicationService.withdrawApplication(100L)
        );

        verify(applicationRepository, never()).delete(any());
    }

    @Test
    void withdrawApplication_shouldThrowException_whenApplicantDoesNotOwnIt() {

        setLoggedInUser(recruiter.getEmail());

        when(userRepository.findByEmail(recruiter.getEmail()))
                .thenReturn(recruiter);

        when(applicationRepository.findById(100L))
                .thenReturn(Optional.of(application));

        assertThrows(
                UnauthorizedException.class,
                () -> applicationService.withdrawApplication(100L)
        );

        verify(applicationRepository, never()).delete(any());
    }

    // ---------------------------------------
    // 5. updateStatus()
    // ---------------------------------------

    @Test
    void updateStatus_shouldUpdateStatus_whenRecruiterOwnsJob() {

        setLoggedInUser(recruiter.getEmail());

        when(applicationRepository.findById(100L))
                .thenReturn(Optional.of(application));

        when(userRepository.findByEmail(recruiter.getEmail()))
                .thenReturn(recruiter);

        String result = applicationService.updateStatus(
                100L,
                ApplicationStatus.PENDING
        );

        assertEquals("Status updated successfully", result);
        assertEquals(ApplicationStatus.PENDING, application.getStatus());

        verify(applicationRepository).save(application);

        verify(emailService, never())
                .sendApplicationAcceptedEmail(anyString(), anyString(), anyString());

        verify(emailService, never())
                .sendApplicationRejectedEmail(anyString(), anyString(), anyString());

        verifyNoInteractions(notificationService);
    }

    @Test
    void updateStatus_shouldSendAcceptedEmailAndNotification_whenAccepted() {

        setLoggedInUser(recruiter.getEmail());

        when(applicationRepository.findById(100L))
                .thenReturn(Optional.of(application));

        when(userRepository.findByEmail(recruiter.getEmail()))
                .thenReturn(recruiter);

        String result = applicationService.updateStatus(
                100L,
                ApplicationStatus.ACCEPTED
        );

        assertEquals("Status updated successfully", result);
        assertEquals(ApplicationStatus.ACCEPTED, application.getStatus());

        verify(applicationRepository).save(application);

        verify(emailService).sendApplicationAcceptedEmail(
                applicant.getEmail(),
                applicant.getUsername(),
                job.getTitle()
        );

        verify(notificationService).createNotification(
                applicant,
                "Your application for " + job.getTitle() + " was accepted"
        );
    }

    @Test
    void updateStatus_shouldSendRejectedEmailAndNotification_whenRejected() {

        setLoggedInUser(recruiter.getEmail());

        when(applicationRepository.findById(100L))
                .thenReturn(Optional.of(application));

        when(userRepository.findByEmail(recruiter.getEmail()))
                .thenReturn(recruiter);

        String result = applicationService.updateStatus(
                100L,
                ApplicationStatus.REJECTED
        );

        assertEquals("Status updated successfully", result);
        assertEquals(ApplicationStatus.REJECTED, application.getStatus());

        verify(applicationRepository).save(application);

        verify(emailService).sendApplicationRejectedEmail(
                applicant.getEmail(),
                applicant.getUsername(),
                job.getTitle()
        );

        verify(notificationService).createNotification(
                applicant,
                "Your application for " + job.getTitle() + " was rejected"
        );
    }

    @Test
    void updateStatus_shouldThrowException_whenApplicationDoesNotExist() {

        when(applicationRepository.findById(100L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> applicationService.updateStatus(
                        100L,
                        ApplicationStatus.ACCEPTED
                )
        );

        verify(applicationRepository, never()).save(any());
    }

    @Test
    void updateStatus_shouldThrowException_whenRecruiterDoesNotOwnJob() {

        setLoggedInUser(applicant.getEmail());

        when(applicationRepository.findById(100L))
                .thenReturn(Optional.of(application));

        when(userRepository.findByEmail(applicant.getEmail()))
                .thenReturn(applicant);

        assertThrows(
                UnauthorizedException.class,
                () -> applicationService.updateStatus(
                        100L,
                        ApplicationStatus.ACCEPTED
                )
        );

        verify(applicationRepository, never()).save(any());

        verify(emailService, never())
                .sendApplicationAcceptedEmail(anyString(), anyString(), anyString());

        verifyNoInteractions(notificationService);
    }
}
