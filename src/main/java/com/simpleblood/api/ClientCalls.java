package com.simpleblood.api;

import com.simpleblood.Guard;
import com.simpleblood.RenderThread;
import com.simpleblood.SimpleBloodClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.ToIntFunction;

/** What every call of the API goes through: the level the player is in, the render thread, no errors let out. */
final class ClientCalls {

    private ClientCalls() {}

    static void run(Level level, String name, Consumer<ClientLevel> work) {
        if (!(level instanceof ClientLevel client)) return;
        RenderThread.run(() -> Guard.run(Guard.Part.API, name, () -> {
            if (isCurrent(client)) work.accept(client);
        }));
    }

    /** Like {@link #run}, for making blood: not while the player has Simple Blood switched off. */
    static void play(Level level, String name, Consumer<ClientLevel> effect) {
        run(level, name, client -> {
            if (SimpleBloodClient.getConfig().globalEnabled()) effect.accept(client);
        });
    }

    static int count(Level level, String name, ToIntFunction<ClientLevel> work) {
        if (!(level instanceof ClientLevel)) return 0;
        if (RenderThread.on()) return ask(level, name, work::applyAsInt, 0);
        run(level, name, work::applyAsInt);
        return 0;
    }

    static <T> T ask(Level level, String name, Function<ClientLevel, T> question, T otherwise) {
        if (!(level instanceof ClientLevel client) || !RenderThread.on() || !isCurrent(client)) return otherwise;
        return Guard.call(Guard.Part.API, name, () -> question.apply(client), otherwise);
    }

    private static boolean isCurrent(ClientLevel level) {
        return Minecraft.getInstance().level == level;
    }
}
