package dev.greatblades;

import dev.greatblades.ability.Mastery;
import dev.greatblades.ability.MeleeFx;
import dev.greatblades.ability.TwinBlades;
import dev.greatblades.item.BladeItem;
import dev.greatblades.item.OffhandBladeItem;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.server.network.ServerPlayerEntity;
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
            Mastery.tick(server, Moves.now());
            if (Moves.now() % 5 == 0) {
                for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) TwinBlades.tick(p);
            }
            Carver.tick();
            Scheduler.tick();
            Vfx.tick();
        });

        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            Vfx.onEntityLoad(entity);
            // the second twin blade can never lie around as a dropped item
            if (entity instanceof ItemEntity item && item.getStack().getItem() instanceof OffhandBladeItem) entity.discard();
        });

        // defeating enemies with a blade earns mastery; the second twin blade is removed before death
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (source.getAttacker() instanceof ServerPlayerEntity p && p.getMainHandStack().getItem() instanceof BladeItem b) {
                Mastery.add(p, b.kind, entity instanceof Monster ? 6 : 3);
            }
        });
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
            if (entity instanceof ServerPlayerEntity p) TwinBlades.clear(p);
            return true;
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> Mastery.onJoin(handler.getPlayer(), server));
        ServerLifecycleEvents.SERVER_STARTED.register(Mastery::load);

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            Moves.forget(handler.getPlayer());
            Mastery.onLeave(handler.getPlayer());
            TwinBlades.clear(handler.getPlayer());
            MeleeFx.forget(handler.getPlayer());
        });

        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) TwinBlades.clear(p);
            Mastery.save();
            Mastery.clear();
            Scheduler.clear();
            Vfx.clearAll();
            Moves.clear();
        });

        LOG.info("Great Blades loaded: {} blades.", ModItems.BLADES.size());
    }
}
