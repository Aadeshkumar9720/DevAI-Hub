package com.devaihub.backend.repository;

import com.devaihub.backend.entity.AIMeetingRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AIMeetingRecordRepository
        extends JpaRepository<AIMeetingRecord, Long> {

    Optional<AIMeetingRecord> findByMeeting_Id(
            Long meetingId
    );
}