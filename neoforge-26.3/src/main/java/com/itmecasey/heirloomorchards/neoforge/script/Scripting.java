package com.itmecasey.heirloomorchards.neoforge.script;

import com.itmecasey.barelycore.api.compat.BarelyCoreMods;
import java.io.IOException;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * The optional script bridges. ModJS gets a global {@code HeirloomOrchards} through reflection; KubeJS, when installed, gets a
 * small startup script that loads the same kind of object, and a server script that runs first on every load to drop what the
 * last load added. Without either nothing happens.
 */
public final class Scripting {
    /** The object KubeJS scripts load. */
    public static final OrchardApi API = new OrchardApi("kubejs");
    private static final OrchardApi MODJS = new OrchardApi("modjs");

    private static final String KUBE = "// Written by Heirloom Orchards. An existing file is never overwritten.\n"
            + "global.HeirloomOrchards = Java.loadClass('com.itmecasey.heirloomorchards.neoforge.script.Scripting').API\n";
    private static final String KUBE_RELOAD = "// priority: 1000000\n"
            + "// Written by Heirloom Orchards. Runs before other server scripts so a reload does not add listeners twice.\n"
            + "global.HeirloomOrchards.reload()\n";

    private Scripting() {
    }

    public static void install() {
        modJs();
        if (BarelyCoreMods.isLoaded("kubejs")) {
            writeKubeHelper(BarelyCoreMods.gameDir());
        }
    }

    private static boolean modJs() {
        try {
            Class<?> provider = Class.forName("com.itmecasey.modjs.script.BindingProvider");
            Class<?> extra = Class.forName("com.itmecasey.modjs.script.ExtraBindings");
            Class<?> context = Class.forName("org.mozilla.javascript.Context");
            Class<?> scriptable = Class.forName("org.mozilla.javascript.Scriptable");
            Class<?> scriptableObject = Class.forName("org.mozilla.javascript.ScriptableObject");
            Method javaToJs = context.getMethod("javaToJS", Object.class, scriptable);
            Method put = scriptableObject.getMethod("putProperty", scriptable, String.class, Object.class);
            InvocationHandler handler = (proxy, method, args) -> {
                if (method.getName().equals("install") && args != null && args.length == 3) {
                    String type = String.valueOf(args[0]);
                    if (!"CLIENT".equals(type)) {
                        // server scripts load again on every reload; their old listeners and recipes go first
                        if ("SERVER".equals(type)) {
                            MODJS.reload();
                        }
                        put.invoke(null, args[2], "HeirloomOrchards", javaToJs.invoke(null, MODJS, args[2]));
                    }
                    return null;
                }
                return switch (method.getName()) {
                    case "toString" -> "HeirloomOrchards binding";
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    default -> null;
                };
            };
            Object binding = Proxy.newProxyInstance(provider.getClassLoader(), new Class<?>[] {provider}, handler);
            extra.getMethod("register", provider).invoke(null, binding);
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            System.out.println("[heirloomorchards] could not add the HeirloomOrchards global to ModJS: " + e);
            return false;
        }
    }

    public static void writeKubeHelper(Path gameDir) {
        Path scripts = gameDir.resolve("kubejs");
        write(scripts.resolve("startup_scripts").resolve("heirloomorchards.js"), KUBE);
        write(scripts.resolve("server_scripts").resolve("heirloomorchards.js"), KUBE_RELOAD);
    }

    private static void write(Path file, String script) {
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
