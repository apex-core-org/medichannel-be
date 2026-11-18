package com.medichannel.api.repositories;

import com.medichannel.api.entities.Notice;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NoticeRepository extends JpaRepository<Notice, Long> {

    List<Notice> findByStatus(String status);
}
