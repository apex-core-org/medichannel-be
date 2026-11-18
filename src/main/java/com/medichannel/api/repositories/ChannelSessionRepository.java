package com.medichannel.api.repositories;

import com.medichannel.api.entities.ChannelSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface ChannelSessionRepository extends JpaRepository<ChannelSession, Long> {

    List<ChannelSession> findByDoctorIdAndSessionDate(Long doctorId, LocalDate sessionDate);

    List<ChannelSession> findBySessionDateAndStatus(LocalDate sessionDate, String status);
}
