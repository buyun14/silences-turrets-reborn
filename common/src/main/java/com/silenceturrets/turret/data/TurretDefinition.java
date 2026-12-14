package com.silenceturrets.turret.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.silenceturrets.api.TurretFaction;
import net.minecraft.resources.Identifier;

/**
 * Data-driven definition for any turret tier/type.
 * Adding a new turret only requires registering a TurretDefinition (or JSON datapack entry)
 * rather than duplicating Entity + Block + BlockEntity + Menu + Screen classes.
 */
public record TurretDefinition(
        Identifier id,
        TurretFaction faction,
        int tier,
        double baseHealth,
        double baseArmor,
        double baseDamage,
        double maxDamage,
        int baseCooldownTicks,
        double baseRange,
        float projectileSpeed,
        Identifier attackBehaviorId,
        Identifier modelId,
        Identifier textureId,
        double healTransferBase,
        double healTransferMultiplier,
        boolean supportPylon
) {
    public static final Codec<TurretDefinition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Identifier.CODEC.fieldOf("id").forGetter(TurretDefinition::id),
            TurretFaction.CODEC.fieldOf("faction").forGetter(TurretDefinition::faction),
            Codec.INT.optionalFieldOf("tier", 1).forGetter(TurretDefinition::tier),
            Codec.DOUBLE.fieldOf("base_health").forGetter(TurretDefinition::baseHealth),
            Codec.DOUBLE.optionalFieldOf("base_armor", 10.0).forGetter(TurretDefinition::baseArmor),
            Codec.DOUBLE.fieldOf("base_damage").forGetter(TurretDefinition::baseDamage),
            Codec.DOUBLE.optionalFieldOf("max_damage", 0.0).forGetter(TurretDefinition::maxDamage),
            Codec.INT.fieldOf("base_cooldown_ticks").forGetter(TurretDefinition::baseCooldownTicks),
            Codec.DOUBLE.fieldOf("base_range").forGetter(TurretDefinition::baseRange),
            Codec.FLOAT.optionalFieldOf("projectile_speed", 1.8F).forGetter(TurretDefinition::projectileSpeed),
            Identifier.CODEC.fieldOf("attack_behavior").forGetter(TurretDefinition::attackBehaviorId),
            Identifier.CODEC.fieldOf("model").forGetter(TurretDefinition::modelId),
            Identifier.CODEC.fieldOf("texture").forGetter(TurretDefinition::textureId),
            Codec.DOUBLE.optionalFieldOf("heal_transfer_base", 0.0).forGetter(TurretDefinition::healTransferBase),
            Codec.DOUBLE.optionalFieldOf("heal_transfer_multiplier", 1.0).forGetter(TurretDefinition::healTransferMultiplier),
            Codec.BOOL.optionalFieldOf("support_pylon", false).forGetter(TurretDefinition::supportPylon)
    ).apply(instance, TurretDefinition::new));

    public String translationKey() {
        return "turret." + id.getNamespace() + "." + id.getPath();
    }
}
