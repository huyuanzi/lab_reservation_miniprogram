package com.example.lab.repository;

import com.example.lab.entity.Message;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MessageRepository extends JpaRepository<Message, Long> {
    List<Message> findByUserIdOrderByCreateTimeDesc(Long userId);
    List<Message> findByLabIdOrderByCreateTimeDesc(Long labId);
    List<Message> findByStatusOrderByCreateTimeDesc(Integer status);
    List<Message> findAllByOrderByCreateTimeDesc();
}
