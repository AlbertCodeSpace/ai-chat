package com.albertstack.aichat.controller;

import com.albertstack.aichat.common.ApiResponse;
import com.albertstack.aichat.dto.TopicRequest;
import com.albertstack.aichat.entity.Message;
import com.albertstack.aichat.entity.Topic;
import com.albertstack.aichat.service.TopicService;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.List;

@RestController
@RequestMapping("/api/topics")
public class TopicController {

    private final TopicService topicService;

    public TopicController(TopicService topicService) {
        this.topicService = topicService;
    }

    @GetMapping
    public Mono<ApiResponse<List<Topic>>> list() {
        return topicService.listTopics()
                .collectList()
                .map(ApiResponse::success);
    }

    @PostMapping
    public Mono<ApiResponse<Topic>> create(@RequestBody TopicRequest request) {
        return topicService.createTopic(request).map(ApiResponse::success);
    }

    @PutMapping("/{topicId}")
    public Mono<ApiResponse<Topic>> update(@PathVariable Long topicId, @RequestBody TopicRequest request) {
        return topicService.updateTopic(topicId, request).map(ApiResponse::success);
    }

    @DeleteMapping("/{topicId}")
    public Mono<ApiResponse<Void>> delete(@PathVariable Long topicId) {
        return topicService.deleteTopic(topicId).then(Mono.just(ApiResponse.success()));
    }

    @GetMapping("/{topicId}/messages")
    public Mono<ApiResponse<List<Message>>> messages(@PathVariable Long topicId) {
        return topicService.listMessages(topicId)
                .collectList()
                .map(ApiResponse::success);
    }
}