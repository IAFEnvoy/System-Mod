package com.iafenvoy.system.agent;

import com.iafenvoy.assistant.AssistantException;
import com.iafenvoy.saturn.runtime.resulting.Failure;

import java.util.Objects;

/**
 * Carries a typed refusal through asynchronous execution; presentation uses the failure's own message.
 */
public final class AgentException extends RuntimeException {
    private final Failure failure;

    public AgentException(Failure failure) {
        super(Objects.requireNonNull(failure).name());
        this.failure = failure;
    }

    public AgentException(Failure failure, Throwable cause) {
        super(Objects.requireNonNull(failure).name(), cause);
        this.failure = failure;
    }

    public Failure failure() {
        return this.failure;
    }

    public static Failure failure(Throwable error) {
        for (Throwable current = error; current != null; current = current.getCause()) {
            if (current instanceof AgentException known) return known.failure();
            if (current instanceof AssistantException known) return AgentFailure.fromCode(known.reason().name());
        }
        return AgentFailure.MODULE_FAILED;
    }

    /** Model failure causes can contain generated content, provider details or rejected arguments. */
    public static Throwable logCause(Failure failure, Throwable error) {
        if (failure == AgentFailure.MODEL_INVALID || failure == AgentFailure.MODEL_UNAVAILABLE || failure == AgentFailure.MODEL_TIMEOUT)
            return null;
        return error;
    }
}
