package com.albertstack.aichat.service;

import com.albertstack.aichat.dto.TopicRequest;
import com.albertstack.aichat.entity.Message;
import com.albertstack.aichat.entity.Topic;
import com.albertstack.aichat.repository.MessageRepository;
import com.albertstack.aichat.repository.TopicRepository;
import com.albertstack.aichat.util.SecurityUtils;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Service
public class TopicService {

    private final TopicRepository topicRepository;
    private final MessageRepository messageRepository;

    public TopicService(TopicRepository topicRepository, MessageRepository messageRepository) {
        this.topicRepository = topicRepository;
        this.messageRepository = messageRepository;
    }

    // 查询当前用户的所有话题
    public Flux<Topic> listTopics() {
        return SecurityUtils.getCurrentUserId()
                .flatMapMany(topicRepository::findByUserIdOrderByCreatedAtDesc);
    }

    // 创建话题
    public Mono<Topic> createTopic(TopicRequest request) {
        return SecurityUtils.getCurrentUserId()
                .flatMap(userId -> {
                    String title = (request.title() != null && !request.title().isBlank())
                            ? request.title() : "新对话";
                    return topicRepository.save(Topic.create(userId, title));
                });
    }

    // 更新话题标题
    public Mono<Topic> updateTopic(Long topicId, TopicRequest request) {
        return SecurityUtils.getCurrentUserId()
                .flatMap(userId -> topicRepository.findByIdAndUserId(topicId, userId))
                .switchIfEmpty(Mono.error(new RuntimeException("话题不存在")))
                .flatMap(topic -> {
                    Topic updated = new Topic(topic.id(), topic.userId(), request.title(), topic.createdAt());
                    return topicRepository.save(updated);
                });
    }

    // 删除话题（级联删除消息）
    public Mono<Void> deleteTopic(Long topicId) {
        return SecurityUtils.getCurrentUserId()
                .flatMap(userId -> topicRepository.findByIdAndUserId(topicId, userId))
                .switchIfEmpty(Mono.error(new RuntimeException("话题不存在")))
                .flatMap(topic -> messageRepository.deleteByTopicId(topic.id())
                        .then(topicRepository.deleteById(topic.id()))
                );
    }

    // 查询话题下的消息列表
    public Flux<Message> listMessages(Long topicId) {
        return SecurityUtils.getCurrentUserId()
                .flatMap(userId -> topicRepository.findByIdAndUserId(topicId, userId))
                .switchIfEmpty(Mono.error(new RuntimeException("话题不存在")))
                .flatMapMany(topic -> messageRepository.findByTopicIdOrderByCreatedAtAsc(topic.id()));
    }
}