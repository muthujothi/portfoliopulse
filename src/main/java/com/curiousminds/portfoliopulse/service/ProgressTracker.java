package com.curiousminds.portfoliopulse.service;

import com.curiousminds.portfoliopulse.model.response.ProgressEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.concurrent.ConcurrentHashMap;

/**
 * Registry of SSE emitters indexed by requestId.
 *
 * Race-condition handling: if the analysis completes before the client connects to the
 * SSE endpoint, the final COMPLETE/ERROR event is stored as a "last event" so that
 * createEmitter() can replay it immediately on connection.
 */
@Component
public class ProgressTracker {

    private static final Logger log = LoggerFactory.getLogger(ProgressTracker.class);
    private static final long SSE_TIMEOUT_MS = 5 * 60 * 1000L; // 5 minutes

    private final ConcurrentHashMap<String, SseEmitter> emitters = new ConcurrentHashMap<>();
    // Stores the terminal event (COMPLETE or ERROR) for requests that finished before SSE connected
    private final ConcurrentHashMap<String, ProgressEvent> terminalEvents = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Called by the controller's SSE endpoint. Returns an emitter for the given requestId.
     * If the analysis already completed, the COMPLETE/ERROR event is sent immediately.
     */
    public SseEmitter createEmitter(String requestId) {
        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT_MS);
        emitter.onCompletion(() -> emitters.remove(requestId));
        emitter.onTimeout(() -> emitters.remove(requestId));
        emitter.onError(e -> emitters.remove(requestId));

        ProgressEvent terminal = terminalEvents.remove(requestId);
        if (terminal != null) {
            // Analysis already done — send terminal event immediately then close
            sendToEmitter(emitter, terminal);
            emitter.complete();
            return emitter;
        }

        emitters.put(requestId, emitter);
        return emitter;
    }

    /**
     * Emits a progress event for an in-flight analysis.
     * If no SSE connection exists yet (client hasn't connected), the event is silently dropped
     * for non-terminal events (the client will poll for the result once COMPLETE fires).
     */
    public void emit(String requestId, ProgressEvent event) {
        SseEmitter emitter = emitters.get(requestId);
        if (emitter == null) return;
        sendToEmitter(emitter, event);
    }

    /**
     * Signals that the analysis completed successfully.
     * Sends the COMPLETE event and closes the SSE stream.
     */
    public void complete(String requestId) {
        ProgressEvent event = new ProgressEvent("COMPLETE", 0, 0, requestId);
        SseEmitter emitter = emitters.remove(requestId);
        if (emitter != null) {
            sendToEmitter(emitter, event);
            emitter.complete();
        } else {
            // No SSE connection yet — buffer the terminal event
            terminalEvents.put(requestId, event);
        }
    }

    /**
     * Signals that the analysis failed.
     */
    public void error(String requestId, String message) {
        ProgressEvent event = new ProgressEvent("ERROR", 0, 0, message);
        SseEmitter emitter = emitters.remove(requestId);
        if (emitter != null) {
            sendToEmitter(emitter, event);
            emitter.complete();
        } else {
            terminalEvents.put(requestId, event);
        }
    }

    private void sendToEmitter(SseEmitter emitter, ProgressEvent event) {
        try {
            emitter.send(SseEmitter.event()
                    .name("progress")
                    .data(event, MediaType.APPLICATION_JSON));
        } catch (Exception e) {
            log.debug("Failed to send SSE event — client likely disconnected: {}", e.getMessage());
        }
    }
}
