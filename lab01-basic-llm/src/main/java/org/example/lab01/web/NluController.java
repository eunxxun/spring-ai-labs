package org.example.lab01.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.StreamSupport;

@RestController
@RequestMapping("/api/ai")
public class NluController {
    private final ChatClient chat;
    private final ObjectMapper om = new ObjectMapper();

    public NluController(ChatClient chat){ this.chat = chat; }

    public record AnalyzeReq(String text) {}
    public record AnalyzeRes(String language, String sentiment, List<String> keyPhrases) {}

    @PostMapping("/analyze")
    public Mono<AnalyzeRes> analyze(@RequestBody AnalyzeReq req) throws Exception {
        var prompt = """
      You are a JSON API. Return strictly valid JSON with fields:
      language (string), sentiment ("positive"|"neutral"|"negative"),
      keyPhrases (string[]). No extra text.
      Text: %s
      """.formatted(req.text());

        var out = chat.prompt().system("Return strictly valid JSON only.").user(prompt).call().content();
        JsonNode n = om.readTree(out);

        List<String> keys = new ArrayList<>();
        if (n.has("keyPhrases")) {
            keys = StreamSupport.stream(n.get("keyPhrases").spliterator(), false)
                    .map(JsonNode::asText).toList();
        }
        return Mono.just(new AnalyzeRes(
                n.path("language").asText("unknown"),
                n.path("sentiment").asText("neutral"),
                keys
        ));
    }
}
