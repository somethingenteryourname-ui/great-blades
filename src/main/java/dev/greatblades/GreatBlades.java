package dev.greatblades;

import dev.greatblades.ability.MeleeFx;
import dev.greatblades.ability.Moves;
import dev.greatblades.fx.FxItems;
import dev.greatblades.fx.Vfx;
import dev.greatblades.item.ModItems;
import dev.greatblades.net.Net;
import dev.greatblades.util.Carver;
import dev.greatblades.util.Scheduler;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class GreatBlades implements ModInitializer {

    public static final String MOD_ID = "greatblades";
    public static final Logger LOG = LoggerFactory.getLogger("Great Blades");

    public static Identifier id(String path) {
        return Identifier.of(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        Config.load();
        ModItems.init();
        FxItems.init();
        Net.initCommon();
        Net.initServerReceivers();

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                BladeCommands.register(dispatcher));

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            Moves.tick();
            Carver.tick();
            Scheduler.tick();
            Vfx.tick();
        });

        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> Vfx.onEntityLoad(entity));

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            Moves.forget(handler.getPlayer());
            MeleeFx.forget(handler.getPlayer());
        });

        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            Scheduler.clear();
            Vfx.clearAll();
            Moves.clear();
        });

        LOG.info("Great Blades loaded: {} blades.", ModItems.BLADES.size());
    }
}
