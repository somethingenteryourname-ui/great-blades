package dev.greatblades.client.test;

import dev.greatblades.ability.Forge;
import dev.greatblades.ability.Mastery;
import dev.greatblades.item.BladeKind;
import dev.greatblades.ability.Moves;
import dev.greatblades.fx.Vfx;
import dev.greatblades.item.ModEnchants;
import dev.greatblades.item.ModItems;
import dev.greatblades.util.Scheduler;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.option.Perspective;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;

/**
 * Automated visual check, only run by the GitHub "visual test" job (never in normal play).
 * Uses every blade move in a real game and takes screenshots (published to the fx-test branch).
 */
public class BladeFxGameTest implements FabricClientGameTest {

    private static ServerPlayerEntity player(MinecraftServer server) {
        return server.getPlayerManager().getPlayerList().get(0);
    }

    private static void view(ClientGameTestContext ctx, Perspective perspective) {
        ctx.runOnClient(mc -> mc.options.setPerspective(perspective));
    }

    private static void place(TestSingleplayerContext sp, int x, float yaw, float pitch) {
        sp.getServer().runOnServer(server -> {
            ServerPlayerEntity p = player(server);
            ServerWorld w = (ServerWorld) p.getEntityWorld();
            w.getChunk(x >> 4, 0);
            int y = w.getTopY(net.minecraft.world.Heightmap.Type.MOTION_BLOCKING, x, 0);
            p.teleport(w, x + 0.5, y, 0.5, java.util.Set.of(), yaw, pitch, false);
        });
    }

    private static void give(TestSingleplayerContext sp, Item item) {
        sp.getServer().runOnServer(server -> player(server).setStackInHand(Hand.MAIN_HAND, new ItemStack(item)));
    }

    private static void husks(TestSingleplayerContext sp, int count, double dist) {
        sp.getServer().runOnServer(server -> {
            ServerPlayerEntity p = player(server);
            for (int i = 0; i < count; i++) {
                double a = (i - (count - 1) / 2.0) * 0.3;
                server.getCommandManager().parseAndExecute(server.getCommandSource(),
                        String.format("summon husk %.1f %.1f %.1f {PersistenceRequired:1b,NoAI:1b}", p.getX() + Math.sin(a) * dist, p.getY(), p.getZ() + Math.cos(a) * dist));
            }
        });
    }

    private static void move(TestSingleplayerContext sp, int slot) {
        sp.getServer().runOnServer(server -> Moves.use(player(server), slot));
    }

    private static void clean(TestSingleplayerContext sp) {
        sp.getServer().runOnServer(server -> {
            Scheduler.clear();
            Vfx.clearAll();
        });
        sp.getServer().runCommand("kill @e[type=husk]");
        sp.getServer().runCommand("kill @e[type=item]");
    }

    /** Shots at the given ticks after the move. */
    private static void shots(ClientGameTestContext ctx, String name, int... at) {
        int waited = 0;
        for (int t : at) {
            ctx.waitTicks(Math.max(1, t - waited));
            waited = t;
            ctx.takeScreenshot(name + "_" + t);
        }
    }

    /** Fly up behind the spot to look down at what the move did to the ground. */
    private static void overview(ClientGameTestContext ctx, TestSingleplayerContext sp, int x, String name) {
        sp.getServer().runOnServer(server -> {
            ServerPlayerEntity p = player(server);
            ServerWorld w = (ServerWorld) p.getEntityWorld();
            int y = w.getTopY(net.minecraft.world.Heightmap.Type.MOTION_BLOCKING, x, 0);
            p.getAbilities().flying = true;
            p.sendAbilitiesUpdate();
            p.teleport(w, x + 0.5, y + 11, -7.5, java.util.Set.of(), 0, 48, false);
        });
        view(ctx, Perspective.FIRST_PERSON);
        ctx.waitTicks(12);
        ctx.takeScreenshot(name);
        sp.getServer().runOnServer(server -> {
            ServerPlayerEntity p = player(server);
            p.getAbilities().flying = false;
            p.sendAbilitiesUpdate();
        });
    }

    private static void stage(ClientGameTestContext ctx, TestSingleplayerContext sp, int x, Item blade, int husks, String wall) {
        clean(sp);
        place(sp, x, 0, 6);
        sp.getClientWorld().waitForChunksRender();
        give(sp, blade);
        if (wall != null) sp.getServer().runCommand("execute as @a at @s run " + wall);
        if (husks > 0) husks(sp, husks, 7);
        ctx.waitTicks(6);
    }

    private static void swing(TestSingleplayerContext sp) {
        sp.getServer().runOnServer(server -> player(server).swingHand(Hand.MAIN_HAND, true));
    }

    private static void mastery(TestSingleplayerContext sp, BladeKind kind, int level) {
        sp.getServer().runOnServer(server -> Mastery.set(player(server), kind, level));
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        ctx.runOnClient(mc -> {
            mc.options.getViewDistance().setValue(6);
            mc.options.getSimulationDistance().setValue(6);
        });
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getClientWorld().waitForChunksRender();
            sp.getServer().runCommand("time set noon");
            sp.getServer().runCommand("weather clear");
            sp.getServer().runCommand("gamerule doDaylightCycle false");
            sp.getServer().runCommand("gamemode creative @a");
            ctx.setScreen(() -> null);
            sp.getServer().runOnServer(server -> Moves.toggleNoCooldown(player(server)));

            // the HUD, first person holding a greatsword, and the two-handed grip from the front
            int x = 0;
            stage(ctx, sp, x, ModItems.NETHERITE_GREATSWORD, 0, null);
            sp.getServer().runOnServer(server -> {
                ServerPlayerEntity p = player(server);
                p.getInventory().setStack(1, new ItemStack(ModItems.DIAMOND_KATANA));
                p.getInventory().setStack(2, new ItemStack(ModItems.TITANS_CLEAVER));
                p.getInventory().setStack(3, new ItemStack(ModItems.DRAGONFANG));
                p.getInventory().setStack(4, new ItemStack(ModItems.IRON_GREATSWORD));
                p.getInventory().setStack(5, new ItemStack(ModItems.RUNE_TITAN));
                p.getInventory().setStack(6, new ItemStack(ModItems.RUNE_RENDING));
                p.getInventory().setStack(7, new ItemStack(ModItems.RUNE_STONE));
            });
            ctx.waitTicks(10);
            ctx.takeScreenshot("00_hud_first_person");
            view(ctx, Perspective.THIRD_PERSON_FRONT);
            ctx.waitTicks(4);
            ctx.takeScreenshot("01_greatsword_grip_front");
            give(sp, ModItems.DRAGONFANG);
            ctx.waitTicks(4);
            ctx.takeScreenshot("02_katana_front");
            view(ctx, Perspective.THIRD_PERSON_BACK);
            ctx.waitTicks(4);
            ctx.takeScreenshot("03_katana_back");

            // ---- body poses, seen from the front
            give(sp, ModItems.NETHERITE_GREATSWORD);
            view(ctx, Perspective.THIRD_PERSON_FRONT);
            ctx.waitTicks(3);
            sp.getServer().runCommand("greatblades destruction false");
            move(sp, 1);
            shots(ctx, "04_pose_overhead", 7, 12);
            clean(sp);
            move(sp, 0);
            shots(ctx, "05_pose_wide", 5, 9);
            clean(sp);
            give(sp, ModItems.NETHERITE_KATANA);
            move(sp, 0);
            shots(ctx, "06_pose_triple", 2, 7);
            clean(sp);

            // ---- normal attack swings: a beginner (mastery 0) and a master (mastery 10), from the front
            give(sp, ModItems.NETHERITE_GREATSWORD);
            mastery(sp, BladeKind.GREATSWORD, 0);
            ctx.waitTicks(30);
            swing(sp);
            shots(ctx, "07_swing_greatsword_lvl0", 3, 7);
            ctx.waitTicks(30);
            mastery(sp, BladeKind.GREATSWORD, 10);
            ctx.waitTicks(3);
            swing(sp);
            shots(ctx, "08_swing_greatsword_lvl10_a", 3, 6);
            ctx.waitTicks(4);
            swing(sp);
            shots(ctx, "08_swing_greatsword_lvl10_b", 3, 6);
            ctx.waitTicks(4);
            swing(sp);
            shots(ctx, "08_swing_greatsword_lvl10_c", 3, 6);
            give(sp, ModItems.DIAMOND_KATANA);
            mastery(sp, BladeKind.KATANA, 10);
            ctx.waitTicks(30);
            for (int i = 0; i < 4; i++) {
                swing(sp);
                shots(ctx, "09_swing_katana_lvl10_" + i, 2, 4);
                ctx.waitTicks(3);
            }
            sp.getServer().runCommand("greatblades destruction true");

            // ---- greatsword R: Crescent Wave into a stone wall with husks in front
            stage(ctx, sp, x += 200, ModItems.NETHERITE_GREATSWORD, 3,
                    "fill ~-6 ~ ~11 ~6 ~6 ~13 minecraft:stone");
            view(ctx, Perspective.THIRD_PERSON_BACK);
            move(sp, 0);
            shots(ctx, "10_crescent_wave", 7, 10, 14, 30);
            overview(ctx, sp, x, "11_crescent_wave_cut");

            // ---- greatsword G: Ground Cleave
            stage(ctx, sp, x += 200, ModItems.DIAMOND_GREATSWORD, 3, null);
            view(ctx, Perspective.THIRD_PERSON_BACK);
            move(sp, 1);
            shots(ctx, "12_ground_cleave", 10, 15, 24);
            overview(ctx, sp, x, "13_ground_cleave_trench");

            // ---- greatsword H: Titan Quake
            stage(ctx, sp, x += 200, ModItems.TITANS_CLEAVER, 5, null);
            view(ctx, Perspective.THIRD_PERSON_BACK);
            move(sp, 2);
            shots(ctx, "14_titan_quake", 7, 16, 22, 30);
            overview(ctx, sp, x, "15_titan_quake_crater");

            // ---- katana R: Wind Cutter
            stage(ctx, sp, x += 200, ModItems.IRON_KATANA, 3,
                    "fill ~-6 ~ ~11 ~6 ~6 ~13 minecraft:oak_log");
            view(ctx, Perspective.THIRD_PERSON_BACK);
            move(sp, 0);
            shots(ctx, "16_wind_cutter", 3, 8, 13, 24);
            overview(ctx, sp, x, "17_wind_cutter_cuts");

            // ---- katana G: Flash Step
            stage(ctx, sp, x += 200, ModItems.NETHERITE_KATANA, 3, null);
            view(ctx, Perspective.THIRD_PERSON_BACK);
            move(sp, 1);
            shots(ctx, "18_flash_step", 3, 6, 15, 18);

            // ---- katana H: Thousand Cuts
            stage(ctx, sp, x += 200, ModItems.DRAGONFANG, 4,
                    "fill ~-3 ~ ~6 ~3 ~3 ~9 minecraft:oak_leaves");
            view(ctx, Perspective.THIRD_PERSON_BACK);
            move(sp, 2);
            shots(ctx, "19_thousand_cuts", 8, 18, 31, 34);
            overview(ctx, sp, x, "20_thousand_cuts_diced");

            // ---- first person: the blade swings on screen
            stage(ctx, sp, x += 200, ModItems.NETHERITE_GREATSWORD, 0, null);
            view(ctx, Perspective.FIRST_PERSON);
            sp.getServer().runCommand("greatblades destruction false");
            move(sp, 1);
            shots(ctx, "21_first_person_overhead", 7, 12);
            clean(sp);
            give(sp, ModItems.DIAMOND_KATANA);
            move(sp, 2);
            shots(ctx, "22_first_person_flurry", 6, 33);
            clean(sp);
            sp.getServer().runCommand("greatblades destruction true");

            // ---- the forging animation over a crafting table
            stage(ctx, sp, x += 200, ModItems.IRON_KATANA, 0, "setblock ~ ~ ~2 minecraft:crafting_table");
            sp.getServer().runOnServer(server -> {
                ServerPlayerEntity p = player(server);
                p.teleport((ServerWorld) p.getEntityWorld(), p.getX(), p.getY(), p.getZ(), java.util.Set.of(), 0, 35, false);
            });
            ctx.waitTicks(3);
            sp.getServer().runOnServer(server -> {
                ServerPlayerEntity p = player(server);
                ItemStack made = new ItemStack(ModItems.TITANS_CLEAVER);
                Forge.play(p, made, ModItems.TITANS_CLEAVER);
            });
            shots(ctx, "23_forge", 14, 30);
            view(ctx, Perspective.THIRD_PERSON_FRONT);
            ctx.waitTicks(2);
            ctx.takeScreenshot("24_forge_raise");
            view(ctx, Perspective.FIRST_PERSON);
            ctx.waitTicks(14);
            ctx.takeScreenshot("25_forge_done");

            // ---- power-up runes and the enchantments
            sp.getServer().runOnServer(server -> {
                ServerPlayerEntity p = player(server);
                ServerWorld w = (ServerWorld) p.getEntityWorld();
                p.setStackInHand(Hand.MAIN_HAND, new ItemStack(ModItems.NETHERITE_GREATSWORD));
                p.setStackInHand(Hand.OFF_HAND, new ItemStack(ModItems.RUNE_TITAN, 3));
                for (int i = 0; i < 3; i++) p.getOffHandStack().use(w, p, Hand.OFF_HAND);
                p.setStackInHand(Hand.OFF_HAND, new ItemStack(ModItems.RUNE_RENDING, 1));
                p.getOffHandStack().use(w, p, Hand.OFF_HAND);
                System.out.println("RUNE_TEST titans_edge=" + ModEnchants.level(w, p.getMainHandStack(), ModEnchants.TITANS_EDGE)
                        + " rending=" + ModEnchants.level(w, p.getMainHandStack(), ModEnchants.RENDING)
                        + " registry=" + (ModEnchants.entry(w, ModEnchants.TEMPEST) != null) + "," + (ModEnchants.entry(w, ModEnchants.AFTERSHOCK) != null));
                p.setStackInHand(Hand.OFF_HAND, ItemStack.EMPTY);
            });
            ctx.waitTicks(10);
            ctx.takeScreenshot("26_rune_powered");

            // ---- twin katanas: one blade in each hand, swings alternate hands, and their three moves
            stage(ctx, sp, x += 200, ModItems.TWIN_NETHERITE, 0, null);
            mastery(sp, BladeKind.DUAL, 10);
            ctx.waitTicks(12);
            ctx.takeScreenshot("27_twins_first_person");
            view(ctx, Perspective.THIRD_PERSON_FRONT);
            ctx.waitTicks(3);
            ctx.takeScreenshot("28_twins_front");
            swing(sp);
            shots(ctx, "29_twins_swing_a", 2, 4);
            ctx.waitTicks(3);
            swing(sp);
            shots(ctx, "29_twins_swing_b", 2, 4);
            view(ctx, Perspective.FIRST_PERSON);
            ctx.waitTicks(10);
            swing(sp);
            shots(ctx, "30_twins_swing_fp_a", 3);
            ctx.waitTicks(4);
            swing(sp);
            shots(ctx, "30_twins_swing_fp_b", 3);
            sp.getServer().runOnServer(server -> System.out.println("TWIN_TEST offhand=" + player(server).getOffHandStack().getItem()));

            stage(ctx, sp, x += 200, ModItems.TWIN_NETHERITE, 3, "fill ~-6 ~ ~11 ~6 ~6 ~13 minecraft:oak_planks");
            view(ctx, Perspective.THIRD_PERSON_BACK);
            ctx.waitTicks(8);
            move(sp, 0);
            shots(ctx, "31_cross_fang", 7, 11, 20);
            stage(ctx, sp, x += 200, ModItems.TWIN_NETHERITE, 5, null);
            view(ctx, Perspective.THIRD_PERSON_BACK);
            ctx.waitTicks(8);
            move(sp, 1);
            shots(ctx, "32_whirlwind", 8, 16, 30);
            stage(ctx, sp, x += 200, ModItems.TWIN_DRAGONFANG, 5, null);
            view(ctx, Perspective.THIRD_PERSON_BACK);
            ctx.waitTicks(8);
            move(sp, 2);
            shots(ctx, "33_petal_storm", 5, 13, 24, 34);
            view(ctx, Perspective.FIRST_PERSON);
        }
    }
}
