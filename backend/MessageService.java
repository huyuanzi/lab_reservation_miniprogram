package com.example.lab.service;

import com.example.lab.entity.Message;
import com.example.lab.repository.MessageRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class MessageService {

    private final MessageRepository messageRepository;

    public MessageService(MessageRepository messageRepository) {
        this.messageRepository = messageRepository;
    }

    /**
     * 提交留言
     */
    public Message submitMessage(Long userId, Long labId, Long deviceId, String content) {
        Message message = new Message();
        message.setUserId(userId);
        message.setLabId(labId);
        message.setDeviceId(deviceId);
        message.setContent(content);
        message.setStatus(0); // 未回复
        message.setCreateTime(LocalDateTime.now());
        message.setUpdateTime(LocalDateTime.now());
        return messageRepository.save(message);
    }

    /**
     * 获取我的留言列表
     */
    public List<Message> getMyMessages(Long userId) {
        return messageRepository.findByUserIdOrderByCreateTimeDesc(userId);
    }

    /**
     * 获取实验室的留言列表
     */
    public List<Message> getLabMessages(Long labId) {
        return messageRepository.findByLabIdOrderByCreateTimeDesc(labId);
    }

    /**
     * 获取所有留言（管理员用）
     */
    public List<Message> getAllMessages() {
        return messageRepository.findAllByOrderByCreateTimeDesc();
    }

    /**
     * 获取未回复留言（管理员用）
     */
    public List<Message> getPendingMessages() {
        return messageRepository.findByStatusOrderByCreateTimeDesc(0);
    }

    /**
     * 回复留言（管理员用）
     */
    public Message replyMessage(Long messageId, String reply) {
        Optional<Message> optionalMessage = messageRepository.findById(messageId);
        if (optionalMessage.isEmpty()) {
            throw new RuntimeException("留言不存在");
        }
        Message message = optionalMessage.get();
        message.setReply(reply);
        message.setStatus(1); // 已回复
        message.setReplyTime(LocalDateTime.now());
        message.setUpdateTime(LocalDateTime.now());
        return messageRepository.save(message);
    }

    /**
     * 删除留言（用户删除自己的）
     */
    public void deleteMessage(Long id, Long userId) {
        Optional<Message> optionalMessage = messageRepository.findById(id);
        if (optionalMessage.isEmpty()) {
            throw new RuntimeException("留言不存在");
        }
        Message message = optionalMessage.get();
        // 只能删除自己的留言
        if (!message.getUserId().equals(userId)) {
            throw new RuntimeException("无权删除此留言");
        }
        messageRepository.deleteById(id);
    }

    /**
     * 管理员删除留言（超级管理员权限）
     */
    public void deleteMessageByAdmin(Long id) {
        Optional<Message> optionalMessage = messageRepository.findById(id);
        if (optionalMessage.isEmpty()) {
            throw new RuntimeException("留言不存在");
        }
        messageRepository.deleteById(id);
    }
}
