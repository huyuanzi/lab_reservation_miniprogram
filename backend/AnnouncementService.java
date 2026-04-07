package com.example.lab.service;

import com.example.lab.entity.Announcement;
import com.example.lab.repository.AnnouncementRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class AnnouncementService {

    private final AnnouncementRepository announcementRepository;

    public AnnouncementService(AnnouncementRepository announcementRepository) {
        this.announcementRepository = announcementRepository;
    }

    /**
     * 创建公告
     */
    public Announcement createAnnouncement(Long adminId, String title, String content) {
        Announcement announcement = new Announcement();
        announcement.setTitle(title);
        announcement.setContent(content);
        announcement.setStatus(1); // 直接发布
        announcement.setCreateBy(adminId);
        announcement.setPublishTime(LocalDateTime.now());
        announcement.setCreateTime(LocalDateTime.now());
        announcement.setUpdateTime(LocalDateTime.now());
        return announcementRepository.save(announcement);
    }

    /**
     * 更新公告
     */
    public Announcement updateAnnouncement(Long id, String title, String content) {
        Optional<Announcement> optional = announcementRepository.findById(id);
        if (optional.isEmpty()) {
            throw new RuntimeException("公告不存在");
        }
        Announcement announcement = optional.get();
        if (title != null) {
            announcement.setTitle(title);
        }
        if (content != null) {
            announcement.setContent(content);
        }
        announcement.setUpdateTime(LocalDateTime.now());
        return announcementRepository.save(announcement);
    }

    /**
     * 删除公告
     */
    public void deleteAnnouncement(Long id) {
        announcementRepository.deleteById(id);
    }

    /**
     * 获取已发布的公告列表
     */
    public List<Announcement> getPublishedAnnouncements() {
        return announcementRepository.findByStatusOrderByPublishTimeDesc(1);
    }

    /**
     * 获取所有公告（管理员用）
     */
    public List<Announcement> getAllAnnouncements() {
        return announcementRepository.findAllByOrderByCreateTimeDesc();
    }

    /**
     * 获取公告详情
     */
    public Announcement getAnnouncementById(Long id) {
        Optional<Announcement> optional = announcementRepository.findById(id);
        return optional.orElse(null);
    }
}
