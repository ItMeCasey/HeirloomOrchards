package com.itmecasey.heirloomorchards.neoforge;

import com.itmecasey.heirloomorchards.ModInfo;
import net.neoforged.fml.common.Mod;

@Mod(ModInfo.ID)
public final class NeoForgeEntry {
    public NeoForgeEntry() {
        Settings.register();
        Sounds.register();
        Content.register();
        OrchardContent.register();
        Woods.register();
        Processes.register();
        Tending.register();
        com.itmecasey.heirloomorchards.neoforge.script.Scripting.install();
        if (System.getenv("MOD_SELFTEST") != null) {
            try {
                Class.forName("com.itmecasey.heirloomorchards.neoforge.dev.SelfTest").getMethod("install").invoke(null);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("MOD_SELFTEST is set but the self test is not in this build (run with -PdevTools)", e);
            }
        }
    }
}
