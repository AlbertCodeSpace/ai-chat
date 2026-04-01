package com.albertstack.aichat.repository;

import com.albertstack.aichat.entity.Topic;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface TopicRepository extends ReactiveCrudRepository<Topic, Long> {
    // 查询某个用户的所有话题，按创建时间倒序
    Flux<Topic> findByUserIdOrderByCreatedAtDesc(Long userId);

    // 查询某个用户的某个话题（数据隔离：确保话题属于该用户）
    Mono<Topic> findByIdAndUserId(Long id, Long userId);

    // 删除某个用户的某个话题
    Mono<Void> deleteByIdAndUserId(Long id, Long userId);
}