package com.albertstack.aichat.ai;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import lombok.extern.slf4j.Slf4j;

import static org.junit.jupiter.api.Assertions.*;

@Slf4j
@SpringBootTest
class ToolCallingTest {

    @Autowired
    private ChatClient chatClient;

    @Test
    void dateTimeTool_shouldReturnCurrentTime() {
        String response = chatClient.prompt()
                .user("现在几点了？")
                .call()
                .content();

        log.info("时间查询回复: {}", response);
        assertNotNull(response);
        assertTrue(response.matches(".*\\d{2}.*"),
                "回复应包含时间信息，实际: " + response);
        log.info(" ✅ 时间工具调用成功");
    }

    @Test
    void mathTool_shouldCalculateExpression() {
        String response = chatClient.prompt()
                .user("请帮我计算 (123 + 456) * 789 是多少？")
                .call()
                .content();

        log.info("计算回复: {}", response);
        assertNotNull(response);
        assertTrue(response.contains("456831"),
                "回复应包含正确计算结果 456831，实际: " + response);
        log.info(" ✅ 数学工具调用成功");
    }

    @Test
    void webSearchTool_shouldReturnSearchResults() {
        String response = chatClient.prompt()
                .user("请搜索一下 Spring Framework 是什么？")
                .call()
                .content();

        log.info("搜索回复: {}", response);
        assertNotNull(response);
        assertFalse(response.isBlank(), "搜索回复不应为空");
        log.info(" ✅ 联网搜索工具调用成功");
    }
}
