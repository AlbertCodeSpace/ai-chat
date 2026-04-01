package com.albertstack.aichat.util;

import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

@Slf4j
@SpringBootTest
class JwtUtilTest {

    @Autowired
    private JwtUtil jwtUtil;

    @Test
    void generateToken_shouldCreateValidToken() {
        String token = jwtUtil.generateToken(1L, "Albert");
        log.info("generateToken => {}", token);
        assertNotNull(token);
        int parts = token.split("\\.").length;
        log.info(" ✅ JWT 结构 = {} 段（Header.Payload.Signature）", parts);
        assertEquals(3, parts);
    }

    @Test
    void getUserId_shouldExtractCorrectId() {
        String token = jwtUtil.generateToken(42L, "Macy");
        Long userId = jwtUtil.getUserId(token);
        log.info("getUserId => {}", userId);
        log.info(" ✅ userId = {}", userId);
        assertEquals(42L, userId);
    }

    @Test
    void isValid_shouldReturnTrueForValidToken() {
        String token = jwtUtil.generateToken(1L, "Albert");
        boolean valid = jwtUtil.isValid(token);
        log.info("isValid(validToken) => {}", valid);
        log.info(" ✅ 合法 token 验证通过");
        assertTrue(valid);
    }

    @Test
    void isValid_shouldReturnFalseForTamperedToken() {
        String token = jwtUtil.generateToken(1L, "Albert");
        String tampered = token + "tampered";
        boolean valid = jwtUtil.isValid(tampered);
        log.info("isValid(tamperedToken) => {}", valid);
        log.info(" ✅ 篡改 token 验证失败（符合预期）");
        assertFalse(valid);
    }

    @Test
    void isValid_shouldReturnFalseForRandomString() {
        boolean valid = jwtUtil.isValid("not-a-jwt-token");
        log.info("isValid(randomString) => {}", valid);
        log.info(" ✅ 随机字符串验证失败（符合预期）");
        assertFalse(valid);
    }
}