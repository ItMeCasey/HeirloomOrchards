package com.itmecasey.heirloomorchards.neoforge.script;

import com.itmecasey.barelycore.api.compat.BarelyCoreMods;
import com.itmecasey.heirloomorchards.neoforge.Processes;
import java.io.IOException;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * The optional script bridges. ModJS gets a global {@code HeirloomOrchards} through reflection; KubeJS, when installed, gets a
 * small startup script that loads the same object. Without either nothing happens.
 */
public final class Scripting {
    public static final OrchardApi API = new OrchardApi();

    private static final String KUBE = "// Written by Heirloom Orchards. An existing file is never overwritten.\n"
            + "global.HeirloomOrchards = Java.loadClass('com.itmecasey.heirloomorchards.neoforge.script.Scripting').API\n";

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
                            ScriptEvents.clear();
                            Processes.clearScripted();
                        }
                        put.invoke(null, args[2], "HeirloomOrchards", javaToJs.invoke(null, API, args[2]));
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

    static void writeKubeHelper(Path gameDir) {
        Path file = gameDir.resolve("kubejs").resolve("startup_scripts").resolve("heirloomorchards.js");
        try {
            if (!Files.exists(file)) {
                Files.createDirectories(file.getParent());
                Files.writeString(file, KUBE);
            }
        } catch (IOException e) {
            System.out.println("[heirloomorchards] could not write the KubeJS helper script: " + e);
        }
    }
}
