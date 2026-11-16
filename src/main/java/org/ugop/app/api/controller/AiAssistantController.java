package org.ugop.app.api.controller;
/*
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.context.annotation.Profile;
import org.ugop.app.application.service.UgopAiAssistantService;

import java.util.Map;

/*@RestController
@RequestMapping("/api/v1/ai")
@Profile("!local")
public class AiAssistantController {

    private final UgopAiAssistantService ugopAiAssistantService;

    public AiAssistantController(UgopAiAssistantService ugopAiAssistantService) {
        this.ugopAiAssistantService = ugopAiAssistantService;
    }

    @PostMapping("/ask")
    public String ask(@RequestBody Map<String, String> message) {
        String prompt = message.get("message");
        if (prompt == null || prompt.isBlank()) {
            throw new IllegalArgumentException("Le champ 'message' est requis.");
        }
        return ugopAiAssistantService.ask(prompt);
    }
}*/
