package com.rikkei.ai.controller;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.ollama.api.OllamaOptions;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/api/v1/incident")
public class IncidentStreamController {

    private final ChatModel chatModel;

    public IncidentStreamController(ChatModel chatModel) {
        this.chatModel = chatModel;
    }

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> streamIncidentAnalysis(
            @RequestParam String rawMessage,
            @RequestParam(defaultValue = "0.5") Double temp,
            @RequestParam(defaultValue = "1000") Integer maxTokens,
            ServerHttpResponse response) {

        // Thêm header HTTP ngăn chặn Nginx reverse proxy đệm dữ liệu stream
        response.getHeaders().add("X-Accel-Buffering", "no");

        // Cấu hình tham số động cấp request (Dynamic ChatOptions)
        OllamaOptions dynamicOptions = OllamaOptions.builder()
                .temperature(temp)
                .numPredict(maxTokens)
                .build();

        String systemPrompt = "Bạn là trợ lý AI điều phối sự cố Logistics. Hãy phân tích tin nhắn và đưa ra phương án xử lý tức thời: ";
        Prompt prompt = new Prompt(systemPrompt + rawMessage, dynamicOptions);

        return chatModel.stream(prompt)
                .map(chatResponse -> {
                    if (chatResponse != null 
                            && chatResponse.getResult() != null 
                            && chatResponse.getResult().getOutput() != null 
                            && chatResponse.getResult().getOutput().getText() != null) {
                        return chatResponse.getResult().getOutput().getText();
                    }
                    return "";
                })
                .filter(chunk -> !chunk.isEmpty());
    }
}
