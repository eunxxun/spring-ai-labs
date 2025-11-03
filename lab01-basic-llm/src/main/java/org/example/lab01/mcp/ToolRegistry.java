package org.example.lab01.mcp;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class ToolRegistry {
    public interface ToolHandler { Map<String,Object> handle(Map<String,Object> args); }

    public record ToolDef(String name, String description,
                          Map<String,Object> inputSchema, ToolHandler handler) {}

    private final Map<String, ToolDef> tools = new LinkedHashMap<>();

    public ToolRegistry(ChatClient chat) {
        tools.put("summarize", new ToolDef(
                "summarize", "긴 텍스트를 핵심 bullet로 요약",
                Map.of("type","object",
                        "properties", Map.of(
                                "text", Map.of("type","string"),
                                "bullets", Map.of("type","integer","default",5)),
                        "required", List.of("text")),
                args -> {
                    var text = (String) args.get("text");
                    var bullets = ((Number)args.getOrDefault("bullets",5)).intValue();
                    var res = chat.prompt()
                            .user("아래 텍스트를 핵심 bullet " + bullets + "개로 한국어 간결 요약:\n\n" + text)
                            .call().content();
                    return Map.of("markdown", res);
                }
        ));

        tools.put("analyze", new ToolDef(
                "analyze", "텍스트 언어/감성/키프레이즈 추출",
                Map.of("type","object",
                        "properties", Map.of("text", Map.of("type","string")),
                        "required", List.of("text")),
                args -> {
                    var text = (String) args.get("text");
                    var res = chat.prompt()
                            .system("Return JSON with fields: language, sentiment(one of positive|neutral|negative), keyPhrases(string[]). No prose.")
                            .user(text).call().content();
                    return Map.of("json", res);
                }
        ));
    }

    public List<Map<String,Object>> list() {
        return tools.values().stream().map(t -> Map.of(
                "name", t.name(),
                "description", t.description(),
                "inputSchema", t.inputSchema()
        )).toList();
    }

    public Map<String,Object> call(String name, Map<String,Object> args) {
        var t = tools.get(name);
        if (t == null) return Map.of("error","unknown tool: "+name);
        return t.handler().handle(args);
    }
}
