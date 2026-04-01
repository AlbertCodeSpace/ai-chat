package com.albertstack.aichat.tool;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

@Component
public class DateTimeTool {

    @Tool(description = "获取指定时区的当前日期和时间。如果用户没有指定时区，默认使用 Asia/Shanghai")
    public String getCurrentDateTime(
            @ToolParam(description = "时区 ID，例如 Asia/Shanghai、America/New_York", required = false)
            String timezone) {
        ZoneId zoneId = timezone != null ? ZoneId.of(timezone) : ZoneId.of("Asia/Shanghai");
        return LocalDateTime.now(zoneId)
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss (EEEE)"));
    }
}
