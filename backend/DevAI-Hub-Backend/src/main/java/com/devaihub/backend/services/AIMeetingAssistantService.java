package com.devaihub.backend.services;

import com.devaihub.backend.dto.ai.meeting.*;
import com.devaihub.backend.dto.ai.projectmanager.ProjectContextResponse;

import com.devaihub.backend.entity.AIMeetingRecord;
import com.devaihub.backend.entity.Meeting;
import com.devaihub.backend.entity.Project;

import com.devaihub.backend.repository.AIMeetingRecordRepository;
import com.devaihub.backend.repository.MeetingRepository;
import com.devaihub.backend.repository.ProjectRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Objects;

@Service
public class AIMeetingAssistantService {

    private final AIMeetingRecordRepository recordRepository;
    private final MeetingRepository meetingRepository;
    private final ProjectRepository projectRepository;

    private final AIProjectContextService contextService;
    private final AIProvider aiProvider;
    private final AIMeetingPromptService promptService;
    private final AIMeetingResponseParser responseParser;

    public AIMeetingAssistantService(
            AIMeetingRecordRepository recordRepository,
            MeetingRepository meetingRepository,
            ProjectRepository projectRepository,
            AIProjectContextService contextService,
            AIProvider aiProvider,
            AIMeetingPromptService promptService,
            AIMeetingResponseParser responseParser
    ) {

        this.recordRepository = recordRepository;
        this.meetingRepository = meetingRepository;
        this.projectRepository = projectRepository;
        this.contextService = contextService;
        this.aiProvider = aiProvider;
        this.promptService = promptService;
        this.responseParser = responseParser;
    }

    // Save or update transcript

    @Transactional
    public MeetingTranscriptResponse saveTranscript(
            Long projectId,
            Long meetingId,
            MeetingTranscriptRequest request
    ) {

        contextService.getProjectContext(projectId);

        Meeting meeting = findMeeting(projectId, meetingId);

        validateMeetingStatus(meeting);

        String transcript = request.transcript() == null
                ? ""
                : request.transcript().trim();

        if (transcript.isBlank()
                || transcript.length() > 30000) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid meeting transcript."
            );
        }

        AIMeetingRecord record = recordRepository
                .findByMeeting_Id(meetingId)
                .orElseGet(() -> {

                    AIMeetingRecord newRecord =
                            new AIMeetingRecord();

                    newRecord.setMeeting(meeting);

                    return newRecord;
                });

        // Invalidate the previous report if the transcript changes.

        if (!Objects.equals(
                record.getTranscript(),
                transcript
        )) {

            record.setTranscript(transcript);
            record.setReportJson(null);
            record.setAnalyzedAt(null);
        }

        AIMeetingRecord saved =
                recordRepository.saveAndFlush(record);

        return mapTranscript(projectId, meeting, saved);
    }

    // Retrieve saved transcript

    @Transactional(readOnly = true)
    public MeetingTranscriptResponse getTranscript(
            Long projectId,
            Long meetingId
    ) {

        contextService.getProjectContext(projectId);

        Meeting meeting = findMeeting(projectId, meetingId);

        AIMeetingRecord record = findRecord(meetingId);

        return mapTranscript(projectId, meeting, record);
    }

    // Generate complete AI meeting report

    @Transactional
    public AIMeetingAnalysisResponse analyzeMeeting(
            Long projectId,
            Long meetingId,
            AIMeetingAnalysisRequest request
    ) {

        ProjectContextResponse context =
                contextService.getProjectContext(projectId);

        Meeting meeting = findMeeting(projectId, meetingId);

        validateMeetingStatus(meeting);

        AIMeetingRecord record = findRecord(meetingId);

        String prompt = promptService.buildPrompt(
                meeting,
                record.getTranscript(),
                request.normalizedInstructions(),
                context
        );

        String rawResponse =
                aiProvider.generateResponse(prompt);

        AIMeetingResponseParser.ParsedReport report;

        try {

            report = responseParser.parse(
                    rawResponse,
                    context
            );

        } catch (ResponseStatusException exception) {

            if (exception.getStatusCode().value() != 502) {
                throw exception;
            }

            // Retry once if the AI returns invalid JSON
            // or an invalid structured report.

            String retryResponse = aiProvider.generateResponse(
                    prompt + """

                    IMPORTANT:
                    Follow the exact JSON structure.
                    Return only valid JSON.
                    Do not invent IDs.
                    Use null for unknown assignees and dates.
                    """
            );

            report = responseParser.parse(
                    retryResponse,
                    context
            );
        }

        record.setReportJson(
                responseParser.serialize(report)
        );

        record.setAnalyzedAt(LocalDateTime.now());

        recordRepository.saveAndFlush(record);

        return mapReport(
                projectId,
                meeting,
                record,
                report
        );
    }

    // Retrieve previously generated report

    @Transactional(readOnly = true)
    public AIMeetingAnalysisResponse getReport(
            Long projectId,
            Long meetingId
    ) {

        contextService.getProjectContext(projectId);

        Meeting meeting = findMeeting(projectId, meetingId);

        AIMeetingRecord record = findRecord(meetingId);

        if (record.getReportJson() == null) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "No AI report is available for this meeting."
            );
        }

        var report = responseParser.deserialize(
                record.getReportJson()
        );

        return mapReport(
                projectId,
                meeting,
                record,
                report
        );
    }

    private Meeting findMeeting(
            Long projectId,
            Long meetingId
    ) {

        Project project = projectRepository
                .findById(projectId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Project not found."
                        )
                );

        return meetingRepository
                .findByIdAndProject(meetingId, project)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Meeting not found in this project."
                        )
                );
    }

    private AIMeetingRecord findRecord(Long meetingId) {

        return recordRepository
                .findByMeeting_Id(meetingId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "No transcript has been saved."
                        )
                );
    }

    private void validateMeetingStatus(Meeting meeting) {

        if (meeting.getStatus()
                != Meeting.MeetingStatus.LIVE
                && meeting.getStatus()
                != Meeting.MeetingStatus.ENDED) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "AI Meeting Assistant is available only "
                            + "for live or ended meetings."
            );
        }
    }

    private MeetingTranscriptResponse mapTranscript(
            Long projectId,
            Meeting meeting,
            AIMeetingRecord record
    ) {

        return new MeetingTranscriptResponse(
                projectId,
                meeting.getId(),
                meeting.getTitle(),
                record.getTranscript(),
                record.getReportJson() != null,
                record.getCreatedAt(),
                record.getUpdatedAt(),
                record.getAnalyzedAt()
        );
    }

    private AIMeetingAnalysisResponse mapReport(
            Long projectId,
            Meeting meeting,
            AIMeetingRecord record,
            AIMeetingResponseParser.ParsedReport report
    ) {

        return new AIMeetingAnalysisResponse(
                projectId,
                meeting.getId(),
                meeting.getTitle(),
                record.getAnalyzedAt(),
                report.summary(),
                report.discussionPoints(),
                report.decisions(),
                report.actionItems(),
                report.suggestedTasks(),
                report.risks(),
                report.followUpRecommendations(),
                report.limitations()
        );
    }
}