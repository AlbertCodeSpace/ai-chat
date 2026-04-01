package com.albertstack.aichat.repository;

import com.albertstack.aichat.entity.Message;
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
class MessageRepositoryTest {

    @Autowired
    private MessageRepository messageRepository;

    @Autowired
    private TopicRepository topicRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private DatabaseClient databaseClient;

    private Long topicId;

    @BeforeEach
    void setUp() {
        // 截断所有关联表（先关闭外键检查，截断后恢复）
        databaseClient.sql("SET REFERENTIAL_INTEGRITY FALSE").then().block();
        databaseClient.sql("TRUNCATE TABLE MESSAGES RESTART IDENTITY").then().block();
        databaseClient.sql("TRUNCATE TABLE TOPICS RESTART IDENTITY").then().block();
        databaseClient.sql("TRUNCATE TABLE USERS RESTART IDENTITY").then().block();
        databaseClient.sql("SET REFERENTIAL_INTEGRITY TRUE").then().block();

        // 创建测试用户和话题（满足外键约束）
        Long userId = userRepository.save(User.create("testuser", "pass123")).block().id();
        topicId = topicRepository.save(Topic.create(userId, "测试话题")).block().id();
    }

    @Test
    void save_shouldPersistMessage() {
        Message message = Message.create(topicId, "user", "你好");

        StepVerifier.create(messageRepository.save(message))
                .expectNextMatches(saved -> {
                    log.info("save_shouldPersistMessage => id={}, role={}, content={}",
                            saved.id(), saved.role(), saved.content());
                    return saved.id() != null && saved.content().equals("你好");
                })
                .verifyComplete();
    }

    @Test
    void findByTopicId_shouldReturnMessagesInOrder() {
        messageRepository.save(Message.create(topicId, "user", "第一条")).block();
        messageRepository.save(Message.create(topicId, "assistant", "回复")).block();
        messageRepository.save(Message.create(topicId, "user", "第二条")).block();

        StepVerifier.create(messageRepository.findByTopicIdOrderByCreatedAtAsc(topicId))
                .expectNextMatches(m -> {
                    log.info("findByTopicId_shouldReturnMessagesInOrder => role={}, content={}", m.role(), m.content());
                    return m.content().equals("第一条");
                })
                .expectNextMatches(m -> {
                    log.info("findByTopicId_shouldReturnMessagesInOrder => role={}, content={}", m.role(), m.content());
                    return m.content().equals("回复");
                })
                .expectNextMatches(m -> {
                    log.info("findByTopicId_shouldReturnMessagesInOrder => role={}, content={}", m.role(), m.content());
                    return m.content().equals("第二条");
                })
                .verifyComplete();
        log.info(" ✅ 消息按时间正序返回");
    }

    @Test
    void deleteByTopicId_shouldRemoveAllMessages() {
        messageRepository.save(Message.create(topicId, "user", "消息1")).block();
        messageRepository.save(Message.create(topicId, "assistant", "消息2")).block();
        log.info("已插入 2 条消息");

        StepVerifier.create(messageRepository.deleteByTopicId(topicId))
                .verifyComplete();

        StepVerifier.create(messageRepository.findByTopicIdOrderByCreatedAtAsc(topicId))
                .verifyComplete();
        log.info(" ✅ 删除后消息为空");
    }
}