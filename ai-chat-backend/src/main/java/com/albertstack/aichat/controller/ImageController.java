package com.albertstack.aichat.controller;

import com.albertstack.aichat.dto.ChatChunk;
import com.albertstack.aichat.dto.ImageRequest;
import com.albertstack.aichat.service.ImageService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/api/image")
public class ImageController {

    private final ImageService imageService;

    public ImageController(ImageService imageService) {
        this.imageService = imageService;
    }

    @PostMapping(value = "/generate", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ChatChunk> generate(@RequestBody ImageRequest request) {
        return imageService.generateImage(request.topicId(), request.prompt());
    }
}