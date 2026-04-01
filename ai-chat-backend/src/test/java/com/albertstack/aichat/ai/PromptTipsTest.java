package com.albertstack.aichat.ai;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Map;

import lombok.extern.slf4j.Slf4j;

import static org.junit.jupiter.api.Assertions.*;

@Slf4j
@SpringBootTest
class PromptTipsTest {

    @Autowired
    private ChatClient chatClient; // 默认模型（带思考）

    @Autowired
    private ChatClient noThinkChatClient; // instruct 模型（无思考）

    // ========== 思考模式切换 ==========

    @Test
    void thinkModel_shouldIncludeThinkingProcess() {
        String userMsg = "证明 1 + 1 = 2 的基本思路是什么？用两句话概括";
        log.info("---------- 带思考模型 ----------");
        log.info("[提问] {}", userMsg);

        ChatResponse response = chatClient.prompt()
                .user(userMsg)
                .call()
                .chatResponse();

        Generation result = response.getResult();
        assertNotNull(result);

        String reply = result.getOutput().getText();
        log.info("[回复] {}", reply);

        // 思考模型应包含推理过程
        Object thinking = result.getMetadata().get("thinking");
        boolean hasThinking = thinking != null && !thinking.toString().isBlank();
        log.info("[思考过程] {}", hasThinking ? "有（" + thinking.toString().length() + " 字符）" : "（无）");

        assertTrue(hasThinking, "带思考的模型应返回思考过程");
        log.info(" ✅ 思考模型验证通过");
    }

    @Test
    void noThinkModel_shouldSkipThinkingProcess() {
        String userMsg = "1 + 1 等于几？只回答数字";
        log.info("---------- 无思考模型 ----------");
        log.info("[提问] {}", userMsg);

        ChatResponse response = noThinkChatClient.prompt()
                .user(userMsg)
                .call()
                .chatResponse();

        Generation result = response.getResult();
        assertNotNull(result);

        String reply = result.getOutput().getText();
        log.info("[回复] {}", reply);

        // instruct 模型不应有思考过程
        Object thinking = result.getMetadata().get("thinking");
        boolean hasThinking = thinking != null && !thinking.toString().isBlank();
        log.info("[思考过程] {}", hasThinking ? thinking : "（无）");

        assertFalse(hasThinking, "无思考模型不应返回思考过程");
        log.info(" ✅ 无思考模型验证通过");
    }

    // ========== System Prompt 设计原则 ==========

    @Test
    void systemPrompt_shouldConstrainResponseFormat() {
        String systemPrompt = """
                你是一个 JSON 格式化助手，遵循以下规则：
                1. 只输出合法的 JSON，不要输出任何其他内容
                2. 不要用 Markdown 代码块包裹
                3. 如果无法转为 JSON，返回 {"error": "无法处理"}
                """;
        String userMsg = "将以下信息转为 JSON：名称Albert，年龄18，职业程序员";
        log.info("---------- System Prompt 格式约束 ----------");
        log.info("[系统] {}", systemPrompt);
        log.info("[提问] {}", userMsg);

        String reply = chatClient.prompt()
                .system(systemPrompt)
                .user(userMsg)
                .call()
                .content();

        log.info("[回复] {}", reply);

        // 验证回复是合法 JSON 格式（包含关键字段）
        assertTrue(reply.contains("Albert"), "回复应包含姓名信息");
        assertTrue(reply.contains("{") && reply.contains("}"), "回复应为 JSON 格式");
        log.info(" ✅ 系统提示词成功约束了输出格式");
    }

    @Test
    void systemPrompt_shouldLimitScope() {
        String systemPrompt = """
                你是一个 Java 编程助手。
                规则：只回答 Java 编程相关问题，如果用户问的不是编程问题，回复"抱歉，我只能回答编程相关问题"。
                """;
        String userMsg = "今天天气怎么样？";
        log.info("---------- System Prompt 范围限定 ----------");
        log.info("[系统] {}", systemPrompt);
        log.info("[提问] {}", userMsg);

        String reply = chatClient.prompt()
                .system(systemPrompt)
                .user(userMsg)
                .call()
                .content();

        log.info("[回复] {}", reply);

        // AI 应该拒绝回答非编程问题
        assertTrue(reply.contains("编程") || reply.contains("抱歉") || reply.contains("无法"),
                "AI 应拒绝回答非编程问题，实际回复: " + reply);
        log.info(" ✅ 系统提示词成功限定了回答范围");
    }

    // ========== PromptTemplate 模板化提示词 ==========

    @Test
    void promptTemplate_shouldFillVariables() {
        log.info("---------- PromptTemplate 变量填充 ----------");

        PromptTemplate template = new PromptTemplate(
                "请将以下内容翻译成{language}，直接输出译文：\n\n{content}"
        );

        String targetLang = "英文";
        String content = "Spring AI 让 Java 开发者能快速集成大语言模型";
        log.info("[模板变量] language={}, content={}", targetLang, content);

        Prompt prompt = template.create(Map.of(
                "language", targetLang,
                "content", content
        ));

        String reply = chatClient.prompt(prompt).call().content();
        log.info("[翻译结果] {}", reply);

        // 翻译结果应包含英文单词
        assertTrue(reply.matches(".*[a-zA-Z]{3,}.*"),
                "翻译结果应包含英文，实际回复: " + reply);
        log.info(" ✅ PromptTemplate 变量填充并调用成功");
    }

    @Test
    void promptTemplate_multiVariable_shouldGenerateStructuredOutput() {
        log.info("---------- PromptTemplate 多变量结构化 ----------");

        PromptTemplate template = new PromptTemplate(
                "用{language}写一个{function}函数，要求：\n- 函数名：{functionName}\n- 只输出代码，不要解释"
        );

        Prompt prompt = template.create(Map.of(
                "language", "Java",
                "function", "判断一个数是否为质数",
                "functionName", "isPrime"
        ));

        log.info("[生成的 Prompt] {}", prompt.getContents());

        String reply = chatClient.prompt(prompt).call().content();
        log.info("[生成代码]\n{}", reply);

        // 验证生成了包含指定函数名的代码
        assertTrue(reply.contains("isPrime"),
                "生成的代码应包含函数名 isPrime，实际回复: " + reply);
        log.info(" ✅ 多变量模板成功生成结构化代码");
    }
}