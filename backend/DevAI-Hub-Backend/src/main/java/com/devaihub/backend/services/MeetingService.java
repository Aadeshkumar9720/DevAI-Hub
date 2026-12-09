package com.devaihub.backend.services;

import com.devaihub.backend.entity.Meeting;
import com.devaihub.backend.entity.Project;
import com.devaihub.backend.entity.User;
import com.devaihub.backend.repository.MeetingRepository;
import com.devaihub.backend.repository.ProjectRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class MeetingService {

    private final MeetingRepository meetingRepository;
    private final ProjectRepository projectRepository;
    private final ProjectAuthorizationService projectAuthorizationService;

    public MeetingService(
            MeetingRepository meetingRepository,
            ProjectRepository projectRepository,
            ProjectAuthorizationService projectAuthorizationService
    ) {
        this.meetingRepository = meetingRepository;
        this.projectRepository = projectRepository;
        this.projectAuthorizationService = projectAuthorizationService;
    }

    @Transactional
    public Meeting createMeeting(
            Long projectId,
            String title,
            String description,
            java.time.LocalDateTime scheduledAt,
            User currentUser
    ) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() ->
                        new RuntimeException("Project not found")
                );

        verifyProjectAccess(
                project,
                currentUser
        );

        Meeting meeting = new Meeting();

        meeting.setProject(project);
        meeting.setTitle(title);
        meeting.setDescription(description);
        meeting.setScheduledAt(scheduledAt);
        meeting.setStatus(Meeting.MeetingStatus.SCHEDULED);

        return meetingRepository.save(meeting);
    }

    public List<Meeting> getProjectMeetings(
            Long projectId,
            User currentUser
    ) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() ->
                        new RuntimeException("Project not found")
                );

        verifyProjectAccess(
                project,
                currentUser
        );

        return meetingRepository
                .findByProjectOrderByScheduledAtAsc(project);
    }
    @Transactional
    public Meeting startMeeting(
            Long projectId,
            Long meetingId,
            User currentUser
    ) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() ->
                        new RuntimeException("Project not found")
                );

        verifyProjectAccess(
                project,
                currentUser
        );

        Meeting meeting = meetingRepository
                .findByIdAndProject(meetingId, project)
                .orElseThrow(() ->
                        new RuntimeException("Meeting not found")
                );

        if (meeting.getStatus() != Meeting.MeetingStatus.SCHEDULED) {
            throw new RuntimeException(
                    "Only scheduled meetings can be started"
            );
        }

        meeting.setStatus(Meeting.MeetingStatus.LIVE);

        return meetingRepository.save(meeting);
    }
    @Transactional
    public Meeting endMeeting(
            Long projectId,
            Long meetingId,
            User currentUser
    ) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() ->
                        new RuntimeException("Project not found")
                );

        verifyProjectAccess(
                project,
                currentUser
        );

        Meeting meeting = meetingRepository
                .findByIdAndProject(meetingId, project)
                .orElseThrow(() ->
                        new RuntimeException("Meeting not found")
                );

        if (meeting.getStatus() != Meeting.MeetingStatus.LIVE) {
            throw new RuntimeException(
                    "Only live meetings can be ended"
            );
        }

        meeting.setStatus(Meeting.MeetingStatus.ENDED);

        return meetingRepository.save(meeting);
    }
    @Transactional
    public Meeting cancelMeeting(
            Long projectId,
            Long meetingId,
            User currentUser
    ) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() ->
                        new RuntimeException("Project not found")
                );

        verifyProjectAccess(
                project,
                currentUser
        );

        Meeting meeting = meetingRepository
                .findByIdAndProject(meetingId, project)
                .orElseThrow(() ->
                        new RuntimeException("Meeting not found")
                );

        if (meeting.getStatus() != Meeting.MeetingStatus.SCHEDULED) {
            throw new RuntimeException(
                    "Only scheduled meetings can be cancelled"
            );
        }

        meeting.setStatus(Meeting.MeetingStatus.CANCELLED);

        return meetingRepository.save(meeting);
    }
    @Transactional(readOnly = true)
    public void verifyMeetingParticipant(
            Long projectId,
            Long meetingId,
            User currentUser
    ) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() ->
                        new RuntimeException("Project not found")
                );

        verifyProjectAccess(
                project,
                currentUser
        );

        Meeting meeting = meetingRepository
                .findByIdAndProject(meetingId, project)
                .orElseThrow(() ->
                        new RuntimeException("Meeting not found")
                );

        if (meeting.getStatus() != Meeting.MeetingStatus.LIVE) {
            throw new RuntimeException(
                    "WebRTC signaling is only allowed for live meetings"
            );
        }
    }
    private void verifyProjectAccess(
            Project project,
            User currentUser
    ) {
        if (projectAuthorizationService.isOwner(
                project,
                currentUser
        )) {
            return;
        }

        projectAuthorizationService.getMembership(
                project,
                currentUser
        );
    }
}