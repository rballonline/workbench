package com.tiltedev.springmvc.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tiltedev.springmvc.ai.AssistantChatClientFactory;
import com.tiltedev.springmvc.ai.AssistantTools;
import com.tiltedev.springmvc.model.event.PendingDeleteConfirmation;
import com.tiltedev.springmvc.model.request.ChatRequest;
import com.tiltedev.springmvc.model.response.ApiKeyValidationResponse;
import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import reactor.core.scheduler.Schedulers;

@Slf4j
@Service
@RequiredArgsConstructor
public class AiChatService {

  private final AssistantChatClientFactory assistantChatClientFactory;
  private final ObjectMapper objectMapper;
  private final BlockingHttpClient httpClient;
  private final RestClient anthropicRestClient;

  /**
   * Confirms a key actually works against Anthropic before the frontend locks it in. Hits {@code
   * GET /v1/models} rather than sending a chat message - it is authenticated the same way but costs
   * no tokens. A bad key surfaces as {@link
   * com.tiltedev.springmvc.exception.ApiUnauthorizedException} via {@link BlockingHttpClient}'s
   * error-handling filter, which {@code GlobalExceptionHandler} already turns into a 401
   * ProblemDetail - no special-casing needed here.
   */
  public ApiKeyValidationResponse validateKey(String apiKey) {
    var client = anthropicRestClient.mutate().defaultHeader("x-api-key", apiKey).build();
    httpClient.get(client, "/v1/models", String.class, uri -> uri.queryParam("limit", 1));
    return ApiKeyValidationResponse.builder().validatedAt(Instant.now()).build();
  }

  /**
   * Streams the model's tokens as SSE frames. Spring AI's streaming API is Reactor-based whatever
   * the web stack, so the stream is bridged onto an {@link SseEmitter} here and subscribed off the
   * request thread.
   */
  public SseEmitter chat(ChatRequest request) {
    var emitter = new SseEmitter(0L);
    var pendingDeletes = new CopyOnWriteArrayList<PendingDeleteConfirmation>();
    var toolInvoked = new AtomicBoolean(false);
    var lastEmittedChar = new AtomicReference<Character>();

    var subscription =
        assistantChatClientFactory
            .forApiKey(request.getApiKey())
            .prompt()
            .user(request.getMessage())
            .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, request.getConversationId()))
            .toolContext(
                Map.of(
                    AssistantTools.PENDING_DELETE_CONFIRMATIONS_KEY, pendingDeletes,
                    AssistantTools.TOOL_INVOKED_KEY, toolInvoked))
            .stream()
            .content()
            .subscribeOn(Schedulers.boundedElastic())
            .subscribe(
                chunk ->
                    send(emitter, "token", repairToolSeam(chunk, toolInvoked, lastEmittedChar)),
                ex -> {
                  log.error(
                      "Assistant chat failed for conversation {}", request.getConversationId(), ex);
                  send(emitter, "error", "Something went wrong talking to the assistant.");
                  emitter.complete();
                },
                () -> {
                  pendingDeletes.forEach(p -> send(emitter, "confirm-delete", toJson(p)));
                  emitter.complete();
                });
    emitter.onCompletion(subscription::dispose);
    emitter.onTimeout(subscription::dispose);
    emitter.onError(ex -> subscription.dispose());
    return emitter;
  }

  private void send(SseEmitter emitter, String event, String data) {
    try {
      emitter.send(SseEmitter.event().name(event).data(data));
    } catch (IOException | IllegalStateException e) {
      log.debug("SSE client went away: {}", e.getMessage());
    }
  }

  /**
   * Anthropic starts a fresh generation turn after a tool call, and its first chunk sometimes omits
   * the space that would normally join it to the sentence fragment streamed before the call - see
   * {@link AssistantTools#TOOL_INVOKED_KEY}. Only repair the seam right after a tool ran; mid-word
   * chunk splits within one continuous generation never cross a tool call, so there's no ambiguity
   * between "needs a space" and "resumes the same word".
   */
  private String repairToolSeam(
      String chunk, AtomicBoolean toolInvoked, AtomicReference<Character> lastEmittedChar) {
    var repaired = chunk;
    if (toolInvoked.getAndSet(false)
        && !chunk.isEmpty()
        && lastEmittedChar.get() != null
        && !Character.isWhitespace(lastEmittedChar.get())
        && !Character.isWhitespace(chunk.charAt(0))) {
      repaired = " " + chunk;
    }
    if (!chunk.isEmpty()) {
      lastEmittedChar.set(chunk.charAt(chunk.length() - 1));
    }
    return repaired;
  }

  private String toJson(PendingDeleteConfirmation pending) {
    try {
      return objectMapper.writeValueAsString(pending);
    } catch (JsonProcessingException e) {
      throw new IllegalStateException("Failed to serialize " + pending, e);
    }
  }
}
