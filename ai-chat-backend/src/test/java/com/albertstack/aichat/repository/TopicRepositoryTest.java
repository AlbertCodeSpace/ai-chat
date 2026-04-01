package com.albertstack.aichat.repository;

import com.albertstack.aichat.entity.Topic;
import com.albertstack.aichat.entity.User;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.r2dbc.core.DatabaseClient;
import reactor.test.StepVerifier;

@Slf4j
@SpringBootTest
class TopicRepositoryTest {

    @Autowired
    private TopicRepository topicRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private DatabaseClient databaseClient;

    private Long userId1;
    private Long userId2;

    @BeforeEach
    void setUp() {
        // 截断所有关联表（先关闭外键检查，截断后恢复）
        databaseClient.sql("SET REFERENTIAL_INTEGRITY FALSE").then().block();
        databaseClient.sql("TRUNCATE TABLE MESSAGES RESTART IDENTITY").then().block();
        databaseClient.sql("TRUNCATE TABLE TOPICS RESTART IDENTITY").then().block();
        databaseClient.sql("TRUNCATE TABLE USERS RESTART IDENTITY").then().block();
        databaseClient.sql("SET REFERENTIAL_INTEGRITY TRUE").then().block();

        // 创建测试用户（满足外键约束）
        userId1 = userRepository.save(User.create("Albert", "ps123456")).block().id();
        userId2 = userRepository.save(User.create("Macy", "ps123456")).block().id();
    }

    @Test
    void save_shouldPersistTopic() {
        Topic topic = Topic.create(userId1, "测试话题");

        StepVerifier.create(topicRepository.save(topic))
                .expectNextMatches(saved -> {
                    log.info("save_shouldPersistTopic => id={}, title={}, userId={}",
                            saved.id(), saved.title(), saved.userId());
                    return saved.id() != null && saved.title().equals("测试话题");
                })
                .verifyComplete();
    }

    @Test
    void findByUserId_shouldReturnOnlyUserTopics() {
        topicRepository.save(Topic.create(userId1, "用户1的话题")).block();
        topicRepository.save(Topic.create(userId2, "用户2的话题")).block();

        StepVerifier.create(topicRepository.findByUserIdOrderByCreatedAtDesc(userId1))
                .expectNextMatches(topic -> {
                    log.info("findByUserId_shouldReturnOnlyUserTopics => id={}, title={}", topic.id(), topic.title());
                    return topic.title().equals("用户1的话题");
                })
                .verifyComplete();
        log.info(" ✅ 用户 1 只能查到自己的话题");
    }

    @Test
    void findByIdAndUserId_shouldEnforceOwnership() {
        Topic saved = topicRepository.save(Topic.create(userId1, "用户1的话题")).block();
        log.info("创建话题 => id={}", saved.id());

        // 用户 1 查询自己的话题 —— 能查到
        StepVerifier.create(topicRepository.findByIdAndUserId(saved.id(), userId1))
                .expectNextMatches(t -> {
                    log.info(" ✅ 用户 1 查询自己的话题 => 找到: {}", t.title());
                    return true;
                })
                .verifyComplete();

        // 用户 2 查询同一个话题 —— 查不到（数据隔离）
        StepVerifier.create(
                        topicRepository.findByIdAndUserId(saved.id(), userId2)
                                .doOnSuccess(t -> {
                                    if (t == null) {
                                        log.info(" ✅ 用户 2 查询用户 1 的话题 => 未找到（数据隔离生效）");
                                    }
                                })
                )
                .verifyComplete();
    }
}