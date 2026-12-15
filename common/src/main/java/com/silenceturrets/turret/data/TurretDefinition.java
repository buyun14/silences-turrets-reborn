package com.silenceturrets.turret.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.silenceturrets.api.TurretFaction;
import net.minecraft.resources.ResourceLocation;

/**
 * Data-driven definition for any turret tier/type (friendly, hostile modified, or training dummy).
 * Supports flat-JSON Codec serialization for datapack overrides in data/<ns>/turret_definitions/*.json.
 */
public record TurretDefinition(
        ResourceLocation id,
        TurretFaction faction,
        int tier,
        double baseHealth,
        double baseArmor,
        double baseDamage,
        double maxDamage,
        int baseCooldownTicks,
        double baseRange,
        float projectileSpeed,
        ResourceLocation attackBehaviorId,
        ResourceLocation modelId,
        ResourceLocation textureId,
        double healTransferBase,
        double healTransferMultiplier,
        boolean supportPylon,
        boolean hostile,
        boolean trainingDummy
) {
    public TurretDefinition(
            ResourceLocation id,
            TurretFaction faction,
            int tier,
            double baseHealth,
            double baseArmor,
            double baseDamage,
            double maxDamage,
            int baseCooldownTicks,
            double baseRange,
            float projectileSpeed,
            ResourceLocation attackBehaviorId,
            ResourceLocation modelId,
            ResourceLocation textureId,
            double healTransferBase,
            double healTransferMultiplier,
            boolean supportPylon
    ) {
        this(id, faction, tier, baseHealth, baseArmor, baseDamage, maxDamage,
                baseCooldownTicks, baseRange, projectileSpeed, attackBehaviorId,
                modelId, textureId, healTransferBase, healTransferMultiplier,
                supportPylon, false, false);
    }

    private record CoreFields(
            ResourceLocation id,
            TurretFaction faction,
            int tier,
            double baseHealth,
            double baseArmor,
            double baseDamage,
            double maxDamage,
            int baseCooldownTicks,
            double baseRange,
            float projectileSpeed
    ) {
        static final MapCodec<CoreFields> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                ResourceLocation.CODEC.fieldOf("id").forGetter(CoreFields::id),
                TurretFaction.CODEC.fieldOf("faction").forGetter(CoreFields::faction),
                Codec.INT.optionalFieldOf("tier", 1).forGetter(CoreFields::tier),
                Codec.DOUBLE.fieldOf("base_health").forGetter(CoreFields::baseHealth),
                Codec.DOUBLE.optionalFieldOf("base_armor", 10.0).forGetter(CoreFields::baseArmor),
                Codec.DOUBLE.fieldOf("base_damage").forGetter(CoreFields::baseDamage),
                Codec.DOUBLE.optionalFieldOf("max_damage", 0.0).forGetter(CoreFields::maxDamage),
                Codec.INT.fieldOf("base_cooldown_ticks").forGetter(CoreFields::baseCooldownTicks),
                Codec.DOUBLE.fieldOf("base_range").forGetter(CoreFields::baseRange),
                Codec.FLOAT.optionalFieldOf("projectile_speed", 1.8F).forGetter(CoreFields::projectileSpeed)
        ).apply(i, CoreFields::new));
    }

    private record ExtraFields(
            ResourceLocation attackBehaviorId,
            ResourceLocation modelId,
            ResourceLocation textureId,
            double healTransferBase,
            double healTransferMultiplier,
            boolean supportPylon,
            boolean hostile,
            boolean trainingDummy
    ) {
        static final MapCodec<ExtraFields> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                ResourceLocation.CODEC.fieldOf("attack_behavior").forGetter(ExtraFields::attackBehaviorId),
                ResourceLocation.CODEC.fieldOf("model").forGetter(ExtraFields::modelId),
                ResourceLocation.CODEC.fieldOf("texture").forGetter(ExtraFields::textureId),
                Codec.DOUBLE.optionalFieldOf("heal_transfer_base", 0.0).forGetter(ExtraFields::healTransferBase),
                Codec.DOUBLE.optionalFieldOf("heal_transfer_multiplier", 1.0).forGetter(ExtraFields::healTransferMultiplier),
                Codec.BOOL.optionalFieldOf("support_pylon", false).forGetter(ExtraFields::supportPylon),
                Codec.BOOL.optionalFieldOf("hostile", false).forGetter(ExtraFields::hostile),
                Codec.BOOL.optionalFieldOf("training_dummy", false).forGetter(ExtraFields::trainingDummy)
        ).apply(i, ExtraFields::new));
    }

    public static final Codec<TurretDefinition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            CoreFields.MAP_CODEC.forGetter(d -> new CoreFields(
                    d.id, d.faction, d.tier, d.baseHealth, d.baseArmor,
                    d.baseDamage, d.maxDamage, d.baseCooldownTicks, d.baseRange, d.projectileSpeed)),
            ExtraFields.MAP_CODEC.forGetter(d -> new ExtraFields(
                    d.attackBehaviorId, d.modelId, d.textureId,
                    d.healTransferBase, d.healTransferMultiplier, d.supportPylon, d.hostile, d.trainingDummy))
    ).apply(instance, (c, e) -> new TurretDefinition(
            c.id, c.faction, c.tier, c.baseHealth, c.baseArmor, c.baseDamage, c.maxDamage,
            c.baseCooldownTicks, c.baseRange, c.projectileSpeed,
            e.attackBehaviorId, e.modelId, e.textureId,
            e.healTransferBase, e.healTransferMultiplier, e.supportPylon, e.hostile, e.trainingDummy
    )));

    public String translationKey() {
        return "turret." + id.getNamespace() + "." + id.getPath();
    }
}
