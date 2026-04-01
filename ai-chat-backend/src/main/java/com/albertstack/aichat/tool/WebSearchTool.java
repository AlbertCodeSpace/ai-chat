package com.albertstack.aichat.tool;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.List;
import java.util.Map;

@Component
public class WebSearchTool {

    private final WebClient webClient;
    private final String apiKey;

    public WebSearchTool(@Value("${ai.tool.tavily.api-key}") String apiKey) {
        this.webClient = WebClient.builder()
                .baseUrl("https://api.tavily.com")
                .build();
        this.apiKey = apiKey;
    }

    @Tool(description = "搜索互联网获取实时信息。当用户询问最新新闻、实时数据、不确定的事实时使用此工具")
    public String searchWeb(
            @ToolParam(description = "搜索关键词") String query) {
        try {
            Map<String, Object> response = webClient.post()
                    .uri("/search")
                    .bodyValue(Map.of(
                            "api_key", apiKey,
                            "query", query,
                            "max_results", 5,
                            "include_answer", true
                    ))
                    .retrieve()
                    .bodyToMono(Map.class)
                    .block();

            if (response == null) return "搜索无结果";

            StringBuilder sb = new StringBuilder();

            // Tavily 直接返回的 AI 摘要回答
            String answer = (String) response.get("answer");
            if (answer != null && !answer.isBlank()) {
                sb.append("摘要: ").append(answer).append("\n\n");
            }

            // 搜索结果列表
            List<Map<String, Object>> results = (List<Map<String, Object>>) response.get("results");
            if (results != null && !results.isEmpty()) {
                sb.append("搜索结果:\n");
                for (Map<String, Object> result : results) {
                    String title = (String) result.get("title");
                    String content = (String) result.get("content");
                    String url = (String) result.get("url");
                    if (title != null) {
                        sb.append("- **").append(title).append("**\n");
                        if (content != null) sb.append("  ").append(content, 0, Math.min(200, content.length())).append("\n");
                        if (url != null) sb.append("  来源: ").append(url).append("\n");
                    }
                }
            }

            return sb.isEmpty() ? "未找到相关信息" : sb.toString();
        } catch (Exception e) {
            return "搜索失败: " + e.getMessage();
        }
    }
}
