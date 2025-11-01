package org.example.lab01.web;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/ai")
public class AiController {
    private final ChatClient chat;
    public AiController(ChatClient chat){ this.chat = chat; }

    public record AskReq(String prompt) {}
    public record AskRes(String content) {}

    @PostMapping("/ask")
    public Mono<AskRes> ask(@RequestBody AskReq req) {
        var out = chat.prompt().user(req.prompt()).call().content();
        return Mono.just(new AskRes(out));
    }
}
