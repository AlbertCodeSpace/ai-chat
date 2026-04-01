package com.albertstack.aichat.util;

import lombok.extern.slf4j.Slf4j;
import org.springframework.test.web.reactive.server.WebTestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.fail;

/**
 * 接口测试工具：封装请求执行、响应日志、字段校验
 */
@Slf4j
public class ApiTest {

    private static final ObjectMapper objectMapper = new ObjectMapper();
    private static final JsonNode EMPTY = objectMapper.createObjectNode();

    private final WebTestClient client;
    private String method;
    private String uri;
    private Object body;
    private String token;
    private int expectedStatus = 200;

    private ApiTest(WebTestClient client) {
        this.client = client;
    }

    // ========== 构建请求 ==========

    public static ApiTest of(WebTestClient client) {
        return new ApiTest(client);
    }

    public ApiTest get(String uri) {
        this.method = "GET"; this.uri = uri; return this;
    }

    public ApiTest post(String uri, Object body) {
        this.method = "POST"; this.uri = uri; this.body = body; return this;
    }

    public ApiTest put(String uri, Object body) {
        this.method = "PUT"; this.uri = uri; this.body = body; return this;
    }

    public ApiTest delete(String uri) {
        this.method = "DELETE"; this.uri = uri; return this;
    }

    public ApiTest withToken(String token) {
        this.token = token; return this;
    }

    public ApiTest expectStatus(int status) {
        this.expectedStatus = status; return this;
    }

    // ========== 执行请求并校验 ==========

    @SafeVarargs
    public final void verify(Function<JsonNode, Boolean>... checks) {
        // 构建请求
        WebTestClient.RequestHeadersSpec<?> spec = switch (method) {
            case "GET" -> client.get().uri(uri);
            case "DELETE" -> client.delete().uri(uri);
            case "POST" -> client.post().uri(uri).bodyValue(body);
            case "PUT" -> client.put().uri(uri).bodyValue(body);
            default -> throw new IllegalStateException("未指定 HTTP 方法");
        };

        if (token != null) {
            spec = spec.header("Authorization", "Bearer " + token);
        }

        // 执行请求并获取响应
        byte[] responseBytes = spec.exchange()
                .expectStatus().isEqualTo(expectedStatus)
                .expectBody(byte[].class)
                .returnResult()
                .getResponseBody();

        String responseBody = responseBytes != null
                ? new String(responseBytes, StandardCharsets.UTF_8) : "";

        // 解析并打印响应
        log.info("---------- {} {} ----------", method, uri);
        log.info(" ✅ JSON Response: {}", responseBody.isEmpty() ? "(空)" : responseBody);

        JsonNode json;
        try {
            json = responseBody.isEmpty() ? EMPTY : objectMapper.readTree(responseBody);
        } catch (Exception e) {
            json = EMPTY;
            log.info(" ⚠️ Invalid JSON Response: {}", e.getMessage());
        }

        // 执行校验函数
        for (var check : checks) {
            check.apply(json);
        }

    }

    // ========== 快捷校验函数 ==========

    /** 校验字段值相等 —— 支持 "data.username" 点号路径 */
    public static Function<JsonNode, Boolean> eq(String path, Object expected) {
        return json -> {
            JsonNode node = resolvePath(json, path);
            Object actual = extractValue(node, expected);
            if (Objects.equals(actual, expected)) {
                log.info(" ✅ {} = {}", path, actual);
                return true;
            } else {
                log.error(" ❌ {} 期望: {}, 实际: {}", path, expected, actual);
                fail(path + " 校验失败: 期望 [" + expected + "], 实际 [" + actual + "]");
                return false;
            }
        };
    }

    /** 校验字段不为空 */
    public static Function<JsonNode, Boolean> notNull(String path) {
        return json -> {
            JsonNode node = resolvePath(json, path);
            boolean present = !node.isMissingNode() && !node.isNull()
                    && !node.asString().isEmpty();
            if (present) {
                log.info(" ✅ {} = {}", path, node.asString());
                return true;
            } else {
                log.error(" ❌ {} 为空", path);
                fail(path + " 不应为空");
                return false;
            }
        };
    }

    /** 校验数组长度 */
    public static Function<JsonNode, Boolean> size(String path, int expected) {
        return json -> {
            JsonNode node = resolvePath(json, path);
            int actual = node.isArray() ? node.size() : -1;
            if (actual == expected) {
                log.info(" ✅ {}.size() = {}", path, actual);
                return true;
            } else {
                log.error(" ❌ {}.size() 期望: {}, 实际: {}", path, expected, actual);
                fail(path + " 数量校验失败: 期望 " + expected + ", 实际 " + actual);
                return false;
            }
        };
    }

    // ========== 内部工具 ==========

    /** 按点号路径解析 JsonNode，如 "data.username" → json.get("data").get("username") */
    private static JsonNode resolvePath(JsonNode root, String path) {
        JsonNode current = root;
        for (String part : path.split("\\.")) {
            if (current == null || current.isNull() || current.isMissingNode()) {
                return EMPTY;
            }
            current = current.get(part);
        }
        return current != null ? current : EMPTY;
    }

    /** 根据期望值类型自动提取 JsonNode 中的值 */
    private static Object extractValue(JsonNode node, Object expected) {
        if (node == null || node.isNull() || node.isMissingNode()) return null;
        if (expected instanceof Integer) return node.asInt();
        if (expected instanceof Long) return node.asLong();
        if (expected instanceof Boolean) return node.asBoolean();
        return node.asString();
    }

}