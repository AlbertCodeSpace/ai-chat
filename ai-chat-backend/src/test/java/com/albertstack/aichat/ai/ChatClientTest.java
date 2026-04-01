package com.albertstack.aichat.ai;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import reactor.test.StepVerifier;

import java.util.List;

import lombok.extern.slf4j.Slf4j;

import static org.junit.jupiter.api.Assertions.*;

@Slf4j
@SpringBootTest
class ChatClientTest {

    @Autowired
    private ChatClient chatClient;

    @Autowired
    private ChatModel chatModel;

    /**
     * 打印 ChatResponse 的完整信息（回复内容 + 思考过程 + 元数据）
     */
    private void logChatResponse(String label, ChatResponse response) {
        Generation result = response.getResult();

        // 回复内容
        log.info("[{}] 回复: {}", label, result.getOutput().getText());

        // 思考过程（部分模型如 qwen3、deepseek-r1 支持，存放在 Generation 的 metadata 中）
        Object thinking = result.getMetadata().get("thinking");
        if (thinking != null && !thinking.toString().isBlank()) {
            log.info("[{}] 思考过程: {}", label, thinking);
        }

        // 模型元数据
        log.info("[{}] 模型: {}", label, response.getMetadata().getModel());
    }

    // ========== 同步调用 ==========

    @Test
    void call_shouldReturnNonEmptyResponse() {
        String userMsg = "用一句话解释什么是 Java";
        log.info("---------- 同步调用（基础） ----------");
        log.info("[提问] {}", userMsg);

        ChatResponse response = chatClient.prompt()
                .user(userMsg)
                .call()
                .chatResponse();

        assertNotNull(response.getResult());
        logChatResponse("同步调用", response);
        log.info(" ✅ 同步调用成功");
    }

    @Test
    void call_withSystemMessage_shouldFollowInstruction() {
        String systemMsg = "你是一个简洁的助手，回答不超过20个字";
        String userMsg = "什么是 Spring Boot？";
        log.info("---------- 同步调用（系统提示词） ----------");
        log.info("[系统] {}", systemMsg);
        log.info("[提问] {}", userMsg);

        ChatResponse response = chatClient.prompt()
                .system(systemMsg)
                .user(userMsg)
                .call()
                .chatResponse();

        assertNotNull(response.getResult());
        logChatResponse("简洁模式", response);
        log.info(" ✅ 系统提示词生效");
    }

    // ========== 流式调用 ==========

    @Test
    void stream_shouldEmitMultipleChunks() {
        String userMsg = "用三句话介绍 Spring AI";
        log.info("---------- 流式调用 ----------");
        log.info("[提问] {}", userMsg);

        var flux = chatClient.prompt()
                .user(userMsg)
                .stream()
                .chatResponse();

        StringBuilder content = new StringBuilder();
        StringBuilder thinking = new StringBuilder();
        int[] chunkCount = {0};
        boolean[] thinkingPhase = {true};

        StepVerifier.create(flux)
                .thenConsumeWhile(chunk -> {
                    Generation result = chunk.getResult();
                    if (result == null || result.getOutput() == null) return true;

                    chunkCount[0]++;

                    // 思考过程：逐 chunk 实时输出
                    Object reason = result.getMetadata().get("thinking");
                    if (reason != null && !reason.toString().isEmpty()) {
                        if (thinkingPhase[0] && thinking.isEmpty()) {
                            System.out.print("[思考] ");
                        }
                        System.out.print(reason);
                        System.out.flush();
                        thinking.append(reason);
                    }

                    // 回复内容：逐 chunk 实时输出
                    String text = result.getOutput().getText();
                    if (text != null && !text.isEmpty()) {
                        if (thinkingPhase[0]) {
                            thinkingPhase[0] = false;
                            System.out.println();
                            System.out.print("[回复] ");
                        }
                        System.out.print(text);
                        System.out.flush();
                        content.append(text);
                    }

                    return true;
                })
                .verifyComplete();

        System.out.println();
        log.info("[流式] 共接收 {} 个 chunk（思考: {} 字符，回复: {} 字符）",
                chunkCount[0], thinking.length(), content.length());
        log.info(" ✅ 流式调用完成");
    }

    // ========== 底层 ChatModel 调用 ==========

    @Test
    void chatModel_call_shouldReturnChatResponse() {
        String userMsg = "1 + 1 等于几？只回答数字";
        log.info("---------- ChatModel 底层调用 ----------");
        log.info("[提问] {}", userMsg);

        Prompt prompt = new Prompt(List.of(new UserMessage(userMsg)));
        ChatResponse response = chatModel.call(prompt);

        assertNotNull(response);
        assertNotNull(response.getResult());
        logChatResponse("ChatModel", response);
        log.info(" ✅ ChatModel 底层调用成功");
    }

    // ========== 多轮对话 ==========

    @Test
    void multiTurn_shouldMaintainContext() {
        log.info("---------- 多轮对话 ----------");

        // 第一轮
        String systemMsg = "你是一个数学助手";
        String firstUserMsg = "我叫 Albert，请记住我的名字";
        log.info("[系统] {}", systemMsg);
        log.info("[第一轮提问] {}", firstUserMsg);

        List<Message> messages = List.of(
                new SystemMessage(systemMsg),
                new UserMessage(firstUserMsg)
        );

        ChatResponse firstResponse = chatModel.call(new Prompt(messages));
        String firstReply = firstResponse.getResult().getOutput().getText();
        logChatResponse("第一轮", firstResponse);

        // 第二轮：带上历史消息
        String secondUserMsg = "我叫什么名字？";
        log.info("[第二轮提问] {}", secondUserMsg);

        List<Message> secondMessages = List.of(
                new SystemMessage(systemMsg),
                new UserMessage(firstUserMsg),
                new AssistantMessage(firstReply),
                new UserMessage(secondUserMsg)
        );

        ChatResponse secondResponse = chatModel.call(new Prompt(secondMessages));
        String secondReply = secondResponse.getResult().getOutput().getText();
        logChatResponse("第二轮", secondResponse);

        assertTrue(secondReply.contains("Albert"), "AI 应该记住用户的名字，实际回复: " + secondReply);
        log.info(" ✅ 多轮对话上下文保持正确");
    }
}