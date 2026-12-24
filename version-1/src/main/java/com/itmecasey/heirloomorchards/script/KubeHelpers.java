package com.itmecasey.heirloomorchards.script;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * The KubeJS helper scripts. No Minecraft class is touched here: on Fabric this runs before the game loads, so the files
 * are there when KubeJS first reads its startup scripts.
 */
public final class KubeHelpers {
    private KubeHelpers() {
    }

    private static final String KUBE = "// Written by Heirloom Orchards. An existing file is never overwritten.\n"
            + "global.HeirloomOrchards = Java.loadClass('com.itmecasey.heirloomorchards.script.Scripting').API\n";
    private static final String KUBE_RELOAD = "// priority: 1000000\n"
            + "// Written by Heirloom Orchards. Runs before other server scripts so a reload does not add listeners twice.\n"
            + "global.HeirloomOrchards.reload()\n";

    public static void write(Path gameDir) {
        Path scripts = gameDir.resolve("kubejs");
        file(scripts.resolve("startup_scripts").resolve("heirloomorchards.js"), KUBE);
        file(scripts.resolve("server_scripts").resolve("heirloomorchards.js"), KUBE_RELOAD);
    }

    private static void file(Path file, String script) {
        try {
            if (!Files.exists(file)) {
                Files.createDirectories(file.getParent());
                Files.writeString(file, script);
            }
        } catch (IOException e) {
            System.out.println("[heirloomorchards] could not write the KubeJS helper script: " + e);
        }
    }
}
