package com.itmecasey.heirloomorchards;

import com.itmecasey.heirloomorchards.script.Scripting;

/** What every loader runs at start, on both sides. */
public final class OrchardMod {
    private OrchardMod() {
    }

    public static void init() {
        Settings.register();
        Sounds.register();
        Content.register();
        OrchardContent.register();
        Woods.register();
        Processes.register();
        Tending.register();
        Scripting.install();
        if (System.getenv("MOD_SELFTEST") != null) {
            dev("SelfTest", "MOD_SELFTEST");
        }
    }

    /** Runs a dev class's {@code install}; only builds made with -PdevTools have them. */
    static void dev(String name, String why) {
        try {
            Class.forName("com.itmecasey.heirloomorchards.dev." + name).getMethod("install").invoke(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(why + " is set but the dev class " + name + " is not in this build (run with -PdevTools)", e);
        }
    }
}
