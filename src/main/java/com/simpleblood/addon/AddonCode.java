package com.simpleblood.addon;

import com.simpleblood.SimpleBlood;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Supplier;

/** Internal: runs code that another mod handed in. If it throws, it is named in the log and never asked again. */
public final class AddonCode {

    private AddonCode() {}

    private static final Set<Object> BROKEN = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
    private static volatile boolean anyBroken;

    public static <T> T call(Object hook, String what, Supplier<T> code, T otherwise) {
        if (anyBroken && BROKEN.contains(hook)) return otherwise;
        try {
            return code.get();
        } catch (OutOfMemoryError e) {
            throw e;
        } catch (Throwable t) {
            switchOff(hook, what, t);
            return otherwise;
        }
    }

    public static void run(Object hook, String what, Runnable code) {
        call(hook, what, () -> {
            code.run();
            return null;
        }, null);
    }

    private static void switchOff(Object hook, String what, Throwable t) {
        if (!BROKEN.add(hook)) return;
        anyBroken = true;
        SimpleBlood.LOGGER.error("Another mod's code ({}) failed while handling {}. Simple Blood won't call it again until the game restarts. "
                + "Please report this to that mod, not to Simple Blood.", ownerOf(hook), what, t);
    }

    /** The class that wrote the hook: a lambda's own class is named after it. */
    static String ownerOf(Object hook) {
        String name = hook.getClass().getName();
        int lambda = name.indexOf("$$Lambda");
        return lambda < 0 ? name : name.substring(0, lambda);
    }
}
