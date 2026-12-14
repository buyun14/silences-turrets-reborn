package com.silenceturrets.turret.data;

import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.api.TurretFaction;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.resources.Identifier;

/**
 * Central registry of TurretDefinitions.
 * MVP includes 6 representative turrets spanning all 5 original factions & combat archetypes.
 */
public final class TurretDefinitions {
    private static final Map<Identifier, TurretDefinition> REGISTRY = new LinkedHashMap<>();

    public static final Identifier BEHAVIOR_BALLISTIC = SilenceTurrets.id("ballistic");
    public static final Identifier BEHAVIOR_HELLRAISER = SilenceTurrets.id("hellraiser_beam");
    public static final Identifier BEHAVIOR_PLASMA_RAIL = SilenceTurrets.id("plasma_rail");
    public static final Identifier BEHAVIOR_ACID_SPRAY = SilenceTurrets.id("acid_spray");
    public static final Identifier BEHAVIOR_HEALING_PYLON = SilenceTurrets.id("healing_pylon");

    public static final TurretDefinition CANNON_LV1 = register(new TurretDefinition(
            SilenceTurrets.id("cannon_level1"),
            TurretFaction.DRIVING, 1,
            20.0, 10.0, 4.0, 4.0, 44, 16.0, 1.8F,
            BEHAVIOR_BALLISTIC,
            SilenceTurrets.id("cannon_level1"),
            SilenceTurrets.id("textures/entity/turret/cannon_level1.png"),
            0.0, 1.0, false
    ));

    public static final TurretDefinition CANNON_LV2 = register(new TurretDefinition(
            SilenceTurrets.id("cannon_level2"),
            TurretFaction.DRIVING, 2,
            26.0, 15.0, 7.0, 7.0, 44, 16.0, 2.0F,
            BEHAVIOR_BALLISTIC,
            SilenceTurrets.id("cannon_level2"),
            SilenceTurrets.id("textures/entity/turret/cannon_level2.png"),
            0.0, 1.0, false
    ));

    public static final TurretDefinition CROSSBOW_LV1 = register(new TurretDefinition(
            SilenceTurrets.id("crossbow_turret_level1"),
            TurretFaction.DRIVING, 1,
            16.0, 10.0, 2.0, 2.0, 20, 18.0, 2.2F,
            BEHAVIOR_BALLISTIC,
            SilenceTurrets.id("crossbow_level1"),
            SilenceTurrets.id("textures/entity/turret/crossbow_turret_level1.png"),
            0.0, 1.0, false
    ));

    public static final TurretDefinition HELLRAISER_LV1 = register(new TurretDefinition(
            SilenceTurrets.id("hellraiser_level1"),
            TurretFaction.NETHER, 1,
            22.0, 10.0, 3.0, 15.0, 40, 16.0, 3.0F,
            BEHAVIOR_HELLRAISER,
            SilenceTurrets.id("hellraiser_level1"),
            SilenceTurrets.id("textures/entity/turret/hellraiser_level1.png"),
            0.0, 1.0, false
    ));

    public static final TurretDefinition PLASMA_RAIL = register(new TurretDefinition(
            SilenceTurrets.id("plasma_rail_turret"),
            TurretFaction.ELECTRIC, 3,
            40.0, 18.0, 25.0, 25.0, 60, 30.0, 4.5F,
            BEHAVIOR_PLASMA_RAIL,
            SilenceTurrets.id("plasma_rail"),
            SilenceTurrets.id("textures/entity/turret/plasma_rail_turret.png"),
            0.0, 1.0, false
    ));

    public static final TurretDefinition ACID_EATER_LV1 = register(new TurretDefinition(
            SilenceTurrets.id("acid_eater_level1"),
            TurretFaction.ACID, 1,
            32.0, 10.0, 2.0, 2.0, 70, 16.0, 1.6F,
            BEHAVIOR_ACID_SPRAY,
            SilenceTurrets.id("acid_eater"),
            SilenceTurrets.id("textures/entity/turret/acid_eater_level1.png"),
            0.0, 1.0, false
    ));

    public static final TurretDefinition HEALING_PYLON_LV1 = register(new TurretDefinition(
            SilenceTurrets.id("healing_pylon_level1"),
            TurretFaction.SUPPORT, 1,
            150.0, 10.0, 0.0, 0.0, 70, 15.0, 0.0F,
            BEHAVIOR_HEALING_PYLON,
            SilenceTurrets.id("healing_pylon_level1"),
            SilenceTurrets.id("textures/entity/turret/healing_pylon_level1.png"),
            12.0, 1.3, true
    ));

    private TurretDefinitions() {
    }

    public static TurretDefinition register(TurretDefinition definition) {
        REGISTRY.put(definition.id(), definition);
        return definition;
    }

    public static TurretDefinition getOrDefault(Identifier id) {
        return REGISTRY.getOrDefault(id, CANNON_LV1);
    }

    public static Collection<TurretDefinition> all() {
        return Collections.unmodifiableCollection(REGISTRY.values());
    }
}
