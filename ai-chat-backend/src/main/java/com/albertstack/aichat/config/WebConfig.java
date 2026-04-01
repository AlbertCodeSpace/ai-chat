package com.albertstack.aichat.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.http.codec.ServerCodecConfigurer;
import org.springframework.web.reactive.config.WebFluxConfigurer;

@Configuration
public class WebConfig implements WebFluxConfigurer {

    @Override
    public void configureHttpMessageCodecs(ServerCodecConfigurer configurer) {
        // 图片 base64 约 1-2MB，默认 256KB 不够
        configurer.defaultCodecs().maxInMemorySize(10 * 1024 * 1024);
    }
}
