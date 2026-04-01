package com.albertstack.aichat.repository;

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
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private DatabaseClient databaseClient;

    @BeforeEach
    void setUp() {
        // 截断表：先关闭外键检查，截断后恢复（H2 语法）
        databaseClient.sql("SET REFERENTIAL_INTEGRITY FALSE").then().block();
        databaseClient.sql("TRUNCATE TABLE USERS RESTART IDENTITY").then().block();
        databaseClient.sql("SET REFERENTIAL_INTEGRITY TRUE").then().block();
    }

    @Test
    void save_shouldPersistUser() {
        User user = User.create("Albert", "ps123456");
        StepVerifier.create(userRepository.save(user))
                .expectNextMatches(saved -> {
                    log.info("save_shouldPersistUser => id={}, username={}", saved.id(), saved.username());
                    return saved.id() != null && saved.username().equals("Albert");
                })
                .verifyComplete();
    }

    @Test
    void findByUsername_shouldReturnUser() {
        User user = User.create("Albert", "ps123456");
        userRepository.save(user).block();

        StepVerifier.create(userRepository.findByUsername("Albert"))
                .expectNextMatches(found -> {
                    log.info("findByUsername_shouldReturnUser => id={}, username={}", found.id(), found.username());
                    return found.username().equals("Albert");
                })
                .verifyComplete();
    }

    @Test
    void findByUsername_shouldReturnEmptyForNonExistent() {
        StepVerifier.create(
                        userRepository.findByUsername("Albert")
                                .doOnSuccess(found -> {
                                    if (found == null) {
                                        log.info("findByUsername_shouldReturnEmptyForNonExistent => user 'Albert' not found");
                                    } else {
                                        log.info("findByUsername_shouldReturnEmptyForNonExistent => id={}, username={}", found.id(), found.username());
                                    }
                                })
                )
                .verifyComplete();
    }
}