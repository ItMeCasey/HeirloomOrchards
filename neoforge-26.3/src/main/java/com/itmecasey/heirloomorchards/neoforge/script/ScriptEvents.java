package com.itmecasey.heirloomorchards.neoforge.script;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/** Script listeners. The game fires these; with no script they cost an empty loop. */
public final class ScriptEvents {
    /** A listener and which script engine added it: each engine reloads on its own. */
    private record Listener(String source, Consumer<Map<String, Object>> call) {
    }

    private static final Map<String, List<Listener>> LISTENERS = new LinkedHashMap<>();

    static {
        for (String name : new String[] {"pick", "grow", "press", "dry"}) {
            LISTENERS.put(name, new CopyOnWriteArrayList<>());
        }
    }

    private ScriptEvents() {
    }

    static boolean on(String source, String event, Consumer<Map<String, Object>> listener) {
        List<Listener> list = LISTENERS.get(event);
        if (list == null || listener == null) {
            System.out.println("[heirloomorchards] script: no event called " + event);
            return false;
        }
        return list.add(new Listener(source, listener));
    }

    /** Drops one engine's listeners, before its scripts load again. */
    static void clear(String source) {
        LISTENERS.values().forEach(list -> list.removeIf(listener -> listener.source().equals(source)));
    }

    /** Tells listeners; {@code pairs} are names and values. A failing listener is logged and never reaches the game. */
    public static void fire(String event, Object... pairs) {
        List<Listener> list = LISTENERS.get(event);
        if (list.isEmpty()) {
            return;
        }
        Map<String, Object> data = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            data.put((String) pairs[i], pairs[i + 1]);
        }
        for (Listener listener : list) {
            try {
                listener.call().accept(data);
            } catch (RuntimeException | LinkageError e) {
                System.out.println("[heirloomorchards] script " + event + " listener failed: " + e);
            }
        }
    }
}
