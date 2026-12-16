package com.tiltedev.springmvc.controller;

import com.tiltedev.springmvc.model.request.ChatRequest;
import com.tiltedev.springmvc.model.request.ValidateKeyRequest;
import com.tiltedev.springmvc.model.response.ApiKeyValidationResponse;
import com.tiltedev.springmvc.service.AiChatService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Validated
@RestController
@RequestMapping("/api/assistant")
@RequiredArgsConstructor
public class AiChatController {

  private final AiChatService aiChatService;

  @PostMapping(path = "/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
  public SseEmitter chat(@RequestBody @Valid ChatRequest request) {
    return aiChatService.chat(request);
  }

  @PostMapping("/validate-key")
  public ApiKeyValidationResponse validateKey(@RequestBody @Valid ValidateKeyRequest request) {
    return aiChatService.validateKey(request.getApiKey());
  }
}
