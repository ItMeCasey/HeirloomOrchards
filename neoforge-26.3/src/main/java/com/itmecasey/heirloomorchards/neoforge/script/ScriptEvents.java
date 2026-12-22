package com.itmecasey.heirloomorchards.neoforge.script;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/** Script listeners. The game fires these; with no script they cost an empty loop. */
public final class ScriptEvents {
    private static final Map<String, List<Consumer<Map<String, Object>>>> LISTENERS = new LinkedHashMap<>();

    static {
        for (String name : new String[] {"pick", "grow", "press", "dry"}) {
            LISTENERS.put(name, new CopyOnWriteArrayList<>());
        }
    }

    private ScriptEvents() {
    }

    static boolean on(String event, Consumer<Map<String, Object>> listener) {
        List<Consumer<Map<String, Object>>> list = LISTENERS.get(event);
        if (list == null || listener == null) {
            System.out.println("[heirloomorchards] script: no event called " + event);
            return false;
        }
        return list.add(listener);
    }

    public static void clear() {
        LISTENERS.values().forEach(List::clear);
    }

    /** Tells listeners; {@code pairs} are names and values. A failing listener is logged and never reaches the game. */
    public static void fire(String event, Object... pairs) {
        List<Consumer<Map<String, Object>>> list = LISTENERS.get(event);
        if (list.isEmpty()) {
            return;
        }
        Map<String, Object> data = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            data.put((String) pairs[i], pairs[i + 1]);
        }
        for (Consumer<Map<String, Object>> listener : list) {
            try {
                listener.accept(data);
            } catch (RuntimeException | LinkageError e) {
                System.out.println("[heirloomorchards] script " + event + " listener failed: " + e);
            }
        }
    }
}
