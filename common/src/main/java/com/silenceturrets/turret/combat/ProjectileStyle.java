package com.silenceturrets.turret.combat;

import com.silenceturrets.SilenceTurrets;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

/**
 * Data-driven visual & particle profile for unified TurretProjectileEntity.
 * Synced as a single compact integer ID so 1 entity class renders all 13 ported 3D models,
 * 19 authentic textures, spin animations, and zero-server-cost client-side particle trails.
 */
public enum ProjectileStyle {
    CANNONBALL(0, "cannonball", "cannonball.png", 1.0F, 18.0F, 2, ParticleTypes.SMOKE, ParticleTypes.LARGE_SMOKE),
    BOLT(1, "bolt", "bolt.png", 1.0F, 0.0F, 3, ParticleTypes.CRIT, ParticleTypes.CRIT),
    HEAVY_BOLT(2, "heavy_bolt", "heavy_bolt.png", 1.15F, 0.0F, 1, ParticleTypes.CRIT, ParticleTypes.ENCHANTED_HIT),
    HURRICANE_BOLT(3, "bolt", "bolt.png", 1.05F, 0.0F, 1, ParticleTypes.CLOUD, ParticleTypes.GUST),
    ICE_BALL(4, "cannonball", "ice_ball.png", 1.0F, 14.0F, 1, ParticleTypes.SNOWFLAKE, ParticleTypes.SNOWFLAKE),
    ICE_SHARD(5, "ice_shard", "ice_shard.png", 1.05F, 10.0F, 1, ParticleTypes.SNOWFLAKE, new ItemParticleOption(ParticleTypes.ITEM, Items.SNOWBALL)),
    DART(6, "bolt", "bolt.png", 0.8F, 0.0F, 4, null, ParticleTypes.CRIT),
    GIANT_DART_1(7, "giant_dart_1", "giant_dart_1.png", 1.0F, 36.0F, 2, ParticleTypes.SWEEP_ATTACK, ParticleTypes.CRIT),
    GIANT_DART_2(8, "giant_dart_2", "giant_dart_2.png", 1.05F, 42.0F, 1, ParticleTypes.ELECTRIC_SPARK, ParticleTypes.ELECTRIC_SPARK),
    CANDY_1(9, "candy_1", "candy_1.png", 1.0F, 22.0F, 2, ParticleTypes.HAPPY_VILLAGER, ParticleTypes.FIREWORK),
    CANDY_2(10, "candy_2", "candy_2.png", 1.05F, 26.0F, 2, ParticleTypes.FIREWORK, ParticleTypes.FIREWORK),
    FIREWORK(11, "firework", "firework.png", 1.1F, 0.0F, 1, ParticleTypes.FIREWORK, ParticleTypes.EXPLOSION),
    FIREWORK_HOSTILE(12, "firework", "firework_hostile.png", 1.1F, 0.0F, 1, ParticleTypes.FLAME, ParticleTypes.EXPLOSION),
    ELECTRO_BOLT(13, "electro_bolt", "electro_bolt.png", 1.05F, 0.0F, 1, ParticleTypes.ELECTRIC_SPARK, ParticleTypes.ELECTRIC_SPARK),
    ACID_GLOB(14, "cannonball", "acid_glob.png", 0.85F, 15.0F, 2, ParticleTypes.SNEEZE, ParticleTypes.ITEM_SLIME),
    ACID_MORTAR(15, "cannonball", "acid_glob.png", 1.35F, 16.0F, 1, ParticleTypes.SNEEZE, ParticleTypes.ITEM_SLIME),
    SOUL_BOLT(16, "bolt", "soul_bolt.png", 1.1F, 0.0F, 1, ParticleTypes.SOUL_FIRE_FLAME, ParticleTypes.SOUL),
    STICKY_BOMB(17, "cannonball", "sticky_bomb.png", 0.72F, 22.0F, 2, ParticleTypes.LAVA, ParticleTypes.FLAME),
    AMETHYST_SHARD(18, "heavy_bolt", "amethyst_shard.png", 0.85F, 18.0F, 2, ParticleTypes.WITCH, ParticleTypes.END_ROD),
    TYRANT_SHELL(19, "tyrant_shell", "tyrant_shell.png", 1.15F, 14.0F, 2, ParticleTypes.CRIMSON_SPORE, ParticleTypes.FLAME),
    CLOUD_ORB(20, "cannonball", "ice_ball.png", 1.1F, 12.0F, 1, ParticleTypes.CLOUD, ParticleTypes.GUST),
    TORPEDO(21, "torpedo", "torpedo.png", 1.0F, 0.0F, 1, ParticleTypes.BUBBLE, ParticleTypes.BUBBLE_POP),
    LARGE_FIREWORK(22, "firework", "firework.png", 1.45F, 0.0F, 1, ParticleTypes.FIREWORK, ParticleTypes.EXPLOSION),
    SENTRY_SHELL(23, "cannonball", "cannonball.png", 0.82F, 18.0F, 1, ParticleTypes.CRIT, ParticleTypes.EXPLOSION),
    CANDY_PELLET(24, "candy_1", "candy_1.png", 0.55F, 28.0F, 2, ParticleTypes.HAPPY_VILLAGER, ParticleTypes.CRIT),
    PLASMA_ORB(25, "cannonball", "plasma_orb.png", 1.15F, 20.0F, 1, ParticleTypes.ELECTRIC_SPARK, ParticleTypes.ELECTRIC_SPARK),
    ACID_BOLT(26, "bolt", "bolt.png", 1.0F, 0.0F, 1, ParticleTypes.SNEEZE, ParticleTypes.ITEM_SLIME),
    ACID_DART(27, "bolt", "bolt.png", 0.8F, 0.0F, 2, ParticleTypes.SNEEZE, ParticleTypes.ITEM_SLIME),
    HELL_ORB(28, "hell_orb", "hell_orb.png", 1.05F, 18.0F, 1, ParticleTypes.FLAME, ParticleTypes.LAVA),
    ALCHEMY_FLASK(29, "cannonball", "alchemy_flask.png", 0.78F, 24.0F, 1, ParticleTypes.WITCH, ParticleTypes.WITCH),
    MOLTEN_BOULDER(30, "cannonball", "molten_boulder.png", 1.35F, 16.0F, 1, ParticleTypes.LAVA, ParticleTypes.FLAME),
    EAGLE_SHELL(31, "eagle_missile", "eagle_shell.png", 1.35F, 12.0F, 1, ParticleTypes.FLAME, ParticleTypes.EXPLOSION),
    SPARKY_BLAST(32, "cannonball", "sparky_blast.png", 1.75F, 24.0F, 1, ParticleTypes.ELECTRIC_SPARK, ParticleTypes.ELECTRIC_SPARK),
    GLAIVE_DISC(33, "giant_dart_1", "glaive_disc.png", 0.65F, 48.0F, 1, ParticleTypes.END_ROD, ParticleTypes.CRIT);

    private static final ProjectileStyle[] BY_ID = values();

    private final int id;
    private final Identifier modelId;
    private final Identifier textureId;
    private final float scale;
    private final float spinDegreesPerTick;
    private final int trailIntervalTicks;
    @Nullable
    private final ParticleOptions trailParticle;
    @Nullable
    private final ParticleOptions impactParticle;

    ProjectileStyle(int id, String modelPath, String texFile, float scale, float spinDegreesPerTick,
                    int trailIntervalTicks, @Nullable ParticleOptions trailParticle,
                    @Nullable ParticleOptions impactParticle) {
        this.id = id;
        this.modelId = SilenceTurrets.id(modelPath);
        this.textureId = SilenceTurrets.id("textures/entity/projectile/" + texFile);
        this.scale = scale;
        this.spinDegreesPerTick = spinDegreesPerTick;
        this.trailIntervalTicks = Math.max(1, trailIntervalTicks);
        this.trailParticle = trailParticle;
        this.impactParticle = impactParticle;
    }

    public int id() {
        return id;
    }

    public Identifier modelId() {
        return modelId;
    }

    public Identifier textureId() {
        return textureId;
    }

    public float scale() {
        return scale;
    }

    public float spinDegreesPerTick() {
        return spinDegreesPerTick;
    }

    public int trailIntervalTicks() {
        return trailIntervalTicks;
    }

    @Nullable
    public ParticleOptions trailParticle() {
        return trailParticle;
    }

    @Nullable
    public ParticleOptions impactParticle() {
        return impactParticle;
    }

    public static ProjectileStyle byId(int id) {
        if (id >= 0 && id < BY_ID.length) {
            return BY_ID[id];
        }
        return CANNONBALL;
    }
}
