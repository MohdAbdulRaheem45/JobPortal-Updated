
package com.example.JobPortal.ai.service;

import com.example.JobPortal.ai.pdf.PdfReaderUtil;
import com.example.JobPortal.util.FileUploadUtil;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ResumeAnalyzerServiceTest {

    @Mock
    private FileUploadUtil fileUploadUtil;

    @Mock
    private PdfReaderUtil pdfReaderUtil;

    @Mock
    private AIService aiService;

    @Mock
    private MultipartFile resume;

    @InjectMocks
    private ResumeAnalyzerService resumeAnalyzerService;

    @Test
    void analyzeResume_shouldReturnAIAnalysis_whenResumeIsValid()
            throws IOException {

        String filePath = "uploads/resume.pdf";
        String resumeText = "Java Developer with Spring Boot experience";
        String expectedResponse = """
                Strengths:
                - Java experience

                Weaknesses:
                - Limited experience

                Missing Skills:
                - AWS

                Suggestions:
                - Learn AWS
                """;

        when(fileUploadUtil.saveFile(resume))
                .thenReturn(filePath);

        when(pdfReaderUtil.extractText(filePath))
                .thenReturn(resumeText);

        when(aiService.chat(anyString()))
                .thenReturn(expectedResponse);

        String result =
                resumeAnalyzerService.analyzeResume(resume);

        assertEquals(expectedResponse, result);

        verify(fileUploadUtil).saveFile(resume);
        verify(pdfReaderUtil).extractText(filePath);

        verify(aiService).chat(argThat(prompt ->
                prompt.contains(resumeText)
                        && prompt.contains("Strengths:")
                        && prompt.contains("Weaknesses:")
                        && prompt.contains("Missing Skills:")
                        && prompt.contains("Suggestions:")
        ));
    }

    @Test
    void analyzeResume_shouldThrowIOException_whenFileSavingFails()
            throws IOException {

        when(fileUploadUtil.saveFile(resume))
                .thenThrow(new IOException("File upload failed"));

        IOException exception = assertThrows(
                IOException.class,
                () -> resumeAnalyzerService.analyzeResume(resume)
        );

        assertEquals("File upload failed", exception.getMessage());

        verify(pdfReaderUtil, never()).extractText(anyString());
        verifyNoInteractions(aiService);
    }

    @Test
    void analyzeResume_shouldThrowIOException_whenPDFExtractionFails()
            throws IOException {

        String filePath = "uploads/resume.pdf";

        when(fileUploadUtil.saveFile(resume))
                .thenReturn(filePath);

        when(pdfReaderUtil.extractText(filePath))
                .thenThrow(new IOException("PDF extraction failed"));

        IOException exception = assertThrows(
                IOException.class,
                () -> resumeAnalyzerService.analyzeResume(resume)
        );

        assertEquals("PDF extraction failed", exception.getMessage());

        verify(fileUploadUtil).saveFile(resume);
        verify(pdfReaderUtil).extractText(filePath);
        verifyNoInteractions(aiService);
    }

    @Test
    void analyzeResume_shouldPropagateException_whenAIServiceFails()
            throws IOException {

        String filePath = "uploads/resume.pdf";
        String resumeText = "Java Developer";

        when(fileUploadUtil.saveFile(resume))
                .thenReturn(filePath);

        when(pdfReaderUtil.extractText(filePath))
                .thenReturn(resumeText);

        when(aiService.chat(anyString()))
                .thenThrow(new RuntimeException("AI service unavailable"));

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> resumeAnalyzerService.analyzeResume(resume)
        );

        assertEquals("AI service unavailable", exception.getMessage());

        verify(fileUploadUtil).saveFile(resume);
        verify(pdfReaderUtil).extractText(filePath);
        verify(aiService).chat(anyString());
    }
}
