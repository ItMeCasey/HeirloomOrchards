package com.itmecasey.heirloomorchards.neoforge;

import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations;
import com.itmecasey.heirloomorchards.ModInfo;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;

/** The mod's sound events. {@code sounds.json} points each one at vanilla sounds, so the mod ships no audio. */
public final class Sounds {
    /** The names of every event, for tests. */
    public static final List<String> NAMES = new ArrayList<>();

    public static final Supplier<SoundEvent> PRESS_WORKING = sound("press_working");
    public static final Supplier<SoundEvent> TAKE_CUTTING = sound("take_cutting");
    public static final Supplier<SoundEvent> GRAFT_BRANCH = sound("graft_branch");
    public static final Supplier<SoundEvent> PRUNE = sound("prune");
    public static final Supplier<SoundEvent> SHAKE_TREE = sound("shake_tree");
    public static final Supplier<SoundEvent> SAP_DRIP = sound("sap_drip");
    public static final Supplier<SoundEvent> COLLECT_SAP = sound("collect_sap");
    public static final Supplier<SoundEvent> COLLECT_RESIN = sound("collect_resin");

    private Sounds() {
    }

    private static Supplier<SoundEvent> sound(String name) {
        NAMES.add(name);
        return BarelyCoreRegistrations.register(ModInfo.ID, Registries.SOUND_EVENT, name, SoundEvent::createVariableRangeEvent);
    }

    /** Registers the events, by loading this class. */
    static void register() {
    }
}
