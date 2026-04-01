package com.albertstack.aichat.repository;

import com.albertstack.aichat.entity.Message;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface MessageRepository extends ReactiveCrudRepository<Message, Long> {
    // 查询某个话题的所有消息，按时间正序
    Flux<Message> findByTopicIdOrderByCreatedAtAsc(Long topicId);

    // 删除某个话题的所有消息（级联删除时使用）
    Mono<Void> deleteByTopicId(Long topicId);
}