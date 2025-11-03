package org.example.lab01.mcp;

import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/mcp")
public class McpController {
    private final ToolRegistry registry;
    public McpController(ToolRegistry registry){ this.registry = registry; }

    public record RpcReq(String jsonrpc, String method, Map<String,Object> params, String id) {}
    public record RpcRes(String jsonrpc, String id, Object result, Object error) {}

    private Mono<RpcRes> ok(RpcReq req, Object result) {
        return Mono.just(new RpcRes("2.0", req.id(), result, null));
    }
    private Mono<RpcRes> err(RpcReq req, int code, String msg) {
        return Mono.just(new RpcRes("2.0", req.id(), null, Map.of("code",code,"message",msg)));
    }

    @PostMapping
    public Mono<RpcRes> handle(@RequestBody RpcReq req) {
        return switch (req.method()) {
            case "tools/list" -> ok(req, Map.of("tools", registry.list()));
            case "tools/call" -> {
                var name = (String) req.params().get("name");
                var args = (Map<String,Object>) req.params().getOrDefault("arguments", Map.of());
                var result = registry.call(name, args);
                // MCP content 최소 포맷(text)
                yield ok(req, Map.of("content", List.of(Map.of(
                        "type","text",
                        "text", result.containsKey("markdown") ? result.get("markdown").toString()
                                : result.containsKey("json") ? result.get("json").toString()
                                : result.toString()
                ))));
            }
            default -> err(req, -32601, "Method not found");
        };
    }
}
