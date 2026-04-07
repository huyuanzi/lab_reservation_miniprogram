package com.example.lab.repository;

import com.example.lab.entity.Announcement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AnnouncementRepository extends JpaRepository<Announcement, Long> {
    List<Announcement> findByStatusOrderByPublishTimeDesc(Integer status);
    List<Announcement> findAllByOrderByCreateTimeDesc();
}
