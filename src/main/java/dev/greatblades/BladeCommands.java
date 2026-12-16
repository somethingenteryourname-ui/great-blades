package dev.greatblades;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import dev.greatblades.ability.Mastery;
import dev.greatblades.item.BladeKind;
import dev.greatblades.ability.Moves;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/**
 * /greatblades destruction true|false   - moves really break blocks (on by default)
 * /greatblades drops true|false         - broken blocks drop items (off by default)
 * /greatblades nocooldown               - (cheats) no cooldowns, for testing
 * /greatblades mastery                  - your mastery levels
 * /greatblades mastery set greatsword|katana|twin 0-10   - (cheats) set a mastery level
 */
public final class BladeCommands {

    private BladeCommands() {
    }

    private static void say(ServerCommandSource src, String msg) {
        src.sendFeedback(() -> Text.literal(msg).formatted(Formatting.YELLOW), false);
    }

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(CommandManager.literal("greatblades")
                .executes(ctx -> {
                    Config c = Config.get();
                    say(ctx.getSource(), "Great Blades: destruction " + (c.destruction ? "ON" : "OFF")
                            + ", block drops " + (c.dropBrokenBlocks ? "ON" : "OFF")
                            + ". Settings file: config/greatblades.json");
                    return 1;
                })
                .then(CommandManager.literal("destruction")
                        .then(CommandManager.argument("on", BoolArgumentType.bool()).executes(ctx -> {
                            Config.get().destruction = BoolArgumentType.getBool(ctx, "on");
                            Config.save();
                            say(ctx.getSource(), "Blade destruction " + (Config.get().destruction ? "ON: moves cut and break blocks." : "OFF: moves never break blocks."));
                            return 1;
                        })))
                .then(CommandManager.literal("drops")
                        .then(CommandManager.argument("on", BoolArgumentType.bool()).executes(ctx -> {
                            Config.get().dropBrokenBlocks = BoolArgumentType.getBool(ctx, "on");
                            Config.save();
                            say(ctx.getSource(), "Broken blocks " + (Config.get().dropBrokenBlocks ? "now drop items." : "no longer drop items."));
                            return 1;
                        })))
                .then(CommandManager.literal("mastery")
                        .executes(ctx -> {
                            ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                            StringBuilder sb = new StringBuilder("Blade mastery:");
                            for (BladeKind k : BladeKind.values()) sb.append("  ").append(k.masteryName()).append(" ").append(Mastery.level(p, k)).append("/10");
                            say(ctx.getSource(), sb.toString());
                            return 1;
                        })
                        .then(CommandManager.literal("set")
                                .requires(CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK))
                                .then(CommandManager.argument("kind", StringArgumentType.word())
                                        .suggests((c, b) -> {
                                            b.suggest("greatsword");
                                            b.suggest("katana");
                                            b.suggest("twin");
                                            return b.buildFuture();
                                        })
                                        .then(CommandManager.argument("level", IntegerArgumentType.integer(0, 10)).executes(ctx -> {
                                            ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                                            String k = StringArgumentType.getString(ctx, "kind");
                                            BladeKind kind = k.startsWith("g") ? BladeKind.GREATSWORD : k.startsWith("k") ? BladeKind.KATANA : BladeKind.DUAL;
                                            int lvl = IntegerArgumentType.getInteger(ctx, "level");
                                            Mastery.set(p, kind, lvl);
                                            say(ctx.getSource(), kind.masteryName() + " mastery set to " + lvl);
                                            return 1;
                                        })))))
                .then(CommandManager.literal("nocooldown")
                        .requires(CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK))
                        .executes(ctx -> {
                            ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                            boolean on = Moves.toggleNoCooldown(p);
                            say(ctx.getSource(), "No-cooldown mode " + (on ? "ON" : "OFF"));
                            return 1;
                        })));
    }
}
