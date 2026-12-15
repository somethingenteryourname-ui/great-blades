package dev.greatblades.ability;

import dev.greatblades.Config;
import dev.greatblades.fx.Vfx;
import dev.greatblades.item.Anim;
import dev.greatblades.item.BladeItem;
import dev.greatblades.item.BladeTier;
import dev.greatblades.mixin.ItemDisplayInvoker;
import dev.greatblades.util.Fx;
import dev.greatblades.util.Scheduler;
import dev.greatblades.util.Targets;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.decoration.Brightness;
import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The forging animation when you craft a blade: the new blade rises out of the crafting (or smithing) table,
 * spins while sparks and energy pour into it, bursts with light, then flies into your hand
 * and you raise it to the sky.
 */
public final class Forge {

    private static final Map<UUID, Long> LAST = new HashMap<>();

    private Forge() {
    }

    public static void play(ServerPlayerEntity p, ItemStack crafted, BladeItem blade) {
        if (!Config.get().craftingAnimation) return;
        ServerWorld w = (ServerWorld) p.getEntityWorld();
        long now = Moves.now();
        Long last = LAST.get(p.getUuid());
        if (last != null && now - last < 60) return; // shift-crafting several at once: one show is enough
        LAST.put(p.getUuid(), now);

        Ctx c = Ctx.of(p, crafted, blade);
        Vec3d base = tablePos(c);
        int color = blade.color;
        boolean legendary = blade.tier == BladeTier.LEGENDARY;
        int rise = legendary ? 44 : 32;

        DisplayEntity.ItemDisplayEntity d = EntityType.ITEM_DISPLAY.create(w, SpawnReason.TRIGGERED);
        if (d == null) return;
        ItemStack show = crafted.copy();
        show.setCount(1);
        ((ItemDisplayInvoker) d).gb$setItemStack(show);
        ((ItemDisplayInvoker) d).gb$setItemDisplayContext(ItemDisplayContext.FIXED);
        Vec3d start = base.add(0, 0.05, 0);
        // reuse the effect bookkeeping (auto removed even after a crash)
        DisplayEntity.ItemDisplayEntity holder = Vfx.sprite(w, start, Vfx.Sprite.FLARE, color, DisplayEntity.BillboardMode.CENTER, 0.01f, rise + 30);
        Vfx.pulse(p, holder, legendary ? 2.2f : 1.4f, rise, 0, 0);
        DisplayEntity.ItemDisplayEntity blade3d = adopt(w, d, start, rise + 30);
        if (blade3d == null) return;
        final float bladeScale = blade.isGreatsword() ? 1.6f : 1.35f;
        Vfx.set(blade3d, new Vector3f(), new Quaternionf(), new Vector3f(0.2f), 0);

        Fx.sound(w, start, SoundEvents.BLOCK_SMITHING_TABLE_USE, 1.0f, 0.8f);
        Fx.sound(w, start, SoundEvents.BLOCK_ANVIL_USE, 0.8f, 0.7f);
        p.sendMessage(Text.literal("Forging " + blade.displayName + "...").withColor(color), true);
        Moves.anim(w, p, Anim.RAISE);

        Scheduler.repeat(null, rise, age -> {
            float f = age / (float) rise;
            Vec3d at = start.add(0, f * 0.75, 0);
            Vfx.moveTo(blade3d, at);
            if (age % 2 == 0) {
                float spin = (float) (age * (0.25 + f * 0.6));
                Vfx.set(blade3d, new Vector3f(), new Quaternionf().rotationY(spin).rotateZ((float) Math.toRadians(-45)),
                        new Vector3f(0.2f + bladeScale * Math.min(1f, f * 1.6f)), 2);
            }
            // energy and sparks pour into the blade
            int n = 3 + (int) (f * 6);
            for (int i = 0; i < n; i++) {
                double a = Fx.rand(0, Math.PI * 2);
                double r = 1.6 - f * 0.8;
                Vec3d from = at.add(Math.cos(a) * r, Fx.rand(-0.8, 0.8), Math.sin(a) * r);
                Fx.vel(w, Fx.dust(i % 2 == 0 ? color : blade.accent, 0.9f + f), from, at.subtract(from), 0.18);
            }
            Fx.p(w, ParticleTypes.ENCHANT, at, 6, 0.6, 0.5);
            if (age % 3 == 0) Fx.p(w, ParticleTypes.ELECTRIC_SPARK, at, 4, 0.3, 0.15);
            if (age % 5 == 0) Fx.p(w, ParticleTypes.LAVA, start, 1, 0.2, 0);
            if (age % 6 == 0) Fx.sound(w, at, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.0f, 0.6f + f * 1.2f);
            if (age % 10 == 0) Fx.sound(w, at, SoundEvents.BLOCK_ANVIL_LAND, 0.35f, 1.2f + f * 0.6f);
            // a ring of light climbs up around it
            if (age % 4 == 0) {
                for (int i = 0; i < 20; i++) {
                    double a = i * Math.PI * 2 / 20 + age * 0.1;
                    Fx.p(w, Fx.dust(color, 0.7f), start.add(Math.cos(a) * 0.9, f * 1.0, Math.sin(a) * 0.9), 1, 0.01, 0);
                }
            }
        });

        Scheduler.later(null, rise, () -> {
            Vec3d at = start.add(0, 0.75, 0);
            Fx.sound(w, at, SoundEvents.BLOCK_BEACON_ACTIVATE, 1.0f, 1.4f);
            Fx.sound(w, at, SoundEvents.ITEM_TRIDENT_THUNDER, legendary ? 1.0f : 0.5f, 1.4f);
            Fx.sound(w, at, SoundEvents.ENTITY_PLAYER_LEVELUP, 0.8f, 0.8f);
            Fx.shake(w, at, legendary ? 1.6f : 0.8f, 12);
            Fx.p(w, ParticleTypes.EXPLOSION, at, 1, 0, 0);
            Fx.p(w, ParticleTypes.END_ROD, at, 40, 0.1, 0.3);
            Fx.p(w, ParticleTypes.FIREWORK, at, 30, 0.1, 0.25);
            Fx.p(w, Fx.dust(color, 2.0f), at, 50, 0.8, 0.1);
            Vfx.scaleTo(holder, legendary ? 4.5f : 3.0f, 2);
            Scheduler.later(null, 3, () -> Vfx.scaleTo(holder, 0.01f, 6));
            Scheduler.later(null, 10, () -> Vfx.kill(holder));
            DisplayEntity.ItemDisplayEntity ring = Vfx.sprite(w, at, Vfx.Sprite.RING, color, DisplayEntity.BillboardMode.FIXED, 0.3f, 14);
            Vfx.next(null, () -> Vfx.scaleTo(ring, 5f, 10));
            if (legendary) {
                for (int i = 0; i < 6; i++) {
                    double a = i * Math.PI / 3;
                    Fx.line(w, Fx.dust(blade.accent, 1.2f), at, at.add(Math.cos(a) * 3, 2.5, Math.sin(a) * 3), 0.3, 1, 0.05);
                }
            }
            p.sendMessage(Text.literal("⚔ Forged: ").formatted(Formatting.GOLD)
                    .append(Text.literal(blade.displayName).withColor(color))
                    .append(Text.literal(" ⚔").formatted(Formatting.GOLD)), true);

            // the blade flies to your hand
            Scheduler.repeat(null, 10, age -> {
                float f = (age + 1) / 10f;
                Vec3d hand = p.getEntityPos().add(0, 1.2, 0);
                Vfx.moveTo(blade3d, at.lerp(hand, f));
                Fx.p(w, Fx.dust(color, 1.0f), at.lerp(hand, f), 3, 0.1, 0.01);
                if (age == 0) Vfx.set(blade3d, new Vector3f(), new Quaternionf().rotationZ((float) Math.toRadians(-45)), new Vector3f(0.3f), 9);
                if (age == 9) {
                    Vfx.kill(blade3d);
                    Fx.p(w, ParticleTypes.END_ROD, hand, 12, 0.3, 0.1);
                    Fx.sound(w, hand, SoundEvents.ITEM_ARMOR_EQUIP_NETHERITE, 1.0f, 1.0f);
                }
            });
        });
    }

    /** Above the crafting/smithing table you are looking at, or in front of you. */
    private static Vec3d tablePos(Ctx c) {
        BlockHitResult hit = Targets.lookBlock(c, 6);
        if (hit.getType() == HitResult.Type.BLOCK) {
            BlockPos pos = hit.getBlockPos();
            BlockState s = c.w().getBlockState(pos);
            if (s.isOf(Blocks.CRAFTING_TABLE) || s.isOf(Blocks.SMITHING_TABLE) || s.isOf(Blocks.CRAFTER)) {
                return Vec3d.ofCenter(pos).add(0, 0.6, 0);
            }
        }
        return c.p().getEntityPos().add(c.flatLook().multiply(1.6)).add(0, 0.6, 0);
    }

    /** Registers a display entity with the effect system (removed automatically). */
    private static DisplayEntity.ItemDisplayEntity adopt(ServerWorld w, DisplayEntity.ItemDisplayEntity d, Vec3d pos, int life) {
        dev.greatblades.mixin.DisplayEntityInvoker inv = (dev.greatblades.mixin.DisplayEntityInvoker) d;
        inv.gb$setBrightness(new Brightness(15, 15));
        return Vfx.adopt(w, d, pos, life) ? d : null;
    }
}
