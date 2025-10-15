package com.practo.mcp_server.tools;

import org.springframework.ai.tool.annotation.Tool;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Map;

public class UtilityTools {

    @Tool(name = "echo", description = "Echo back the provided text")
    public Map<String, Object> echo(String text) {
        return Map.of("echo", text);
    }

    @Tool(name = "timeNow", description = "Get the current time in ISO-8601 format")
    public Map<String, Object> timeNow() {
        String now = DateTimeFormatter.ISO_OFFSET_DATE_TIME
                .withZone(ZoneId.systemDefault())
                .format(Instant.now());
        return Map.of("now", now);
    }
}


