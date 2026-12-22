package de.tum.cit.fop.platformer;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Dispatches events synchronously to listeners of a single game session. */
final class GameEvents {
    private final List<Consumer<GameEvent>> listeners = new ArrayList<>();

    /** Adds a listener for the lifetime of this session. */
    void listen(Consumer<GameEvent> listener) {
        listeners.add(listener);
    }

    /** Delivers a transition in registration order before the next physics step. */
    void emit(GameEvent event) {
        for (var listener : listeners) listener.accept(event);
    }
}
