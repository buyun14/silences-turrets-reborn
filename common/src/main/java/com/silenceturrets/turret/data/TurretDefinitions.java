package com.silenceturrets.turret.data;

import com.silenceturrets.SilenceTurrets;
import com.silenceturrets.api.TurretFaction;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;

/**
 * Full data-driven roster of all 51 friendly Silence's Turrets archetypes & tiers,
 * with all 28 original registry typos corrected and each mapped to its ported Blockbench 3D model.
 */
public final class TurretDefinitions {
    private static final Map<ResourceLocation, TurretDefinition> BUILTIN = new LinkedHashMap<>();
    private static final Map<ResourceLocation, TurretDefinition> ACTIVE = new LinkedHashMap<>();
    private static volatile int reloadGeneration = 0;

    // Attack & support behavior identifiers
    public static final ResourceLocation BEHAVIOR_BALLISTIC = SilenceTurrets.id("ballistic");
    public static final ResourceLocation BEHAVIOR_CANNON = SilenceTurrets.id("cannon");
    public static final ResourceLocation BEHAVIOR_CROSSBOW = SilenceTurrets.id("crossbow");
    public static final ResourceLocation BEHAVIOR_SUPER_CROSSBOW = SilenceTurrets.id("super_crossbow");
    public static final ResourceLocation BEHAVIOR_HEAVY_CROSSBOW = SilenceTurrets.id("heavy_crossbow");
    public static final ResourceLocation BEHAVIOR_ICE_CANNON = SilenceTurrets.id("ice_cannon");
    public static final ResourceLocation BEHAVIOR_HURRICANE = SilenceTurrets.id("hurricane");
    public static final ResourceLocation BEHAVIOR_DART_BURST = SilenceTurrets.id("dart_burst");
    public static final ResourceLocation BEHAVIOR_GIANT_DART = SilenceTurrets.id("giant_dart");
    public static final ResourceLocation BEHAVIOR_SENTRY_GUN = SilenceTurrets.id("sentry_gun");
    public static final ResourceLocation BEHAVIOR_CANDY = SilenceTurrets.id("candy");
    public static final ResourceLocation BEHAVIOR_FIREWORK_AOE = SilenceTurrets.id("firework_aoe");
    public static final ResourceLocation BEHAVIOR_JAMMER = SilenceTurrets.id("jammer");
    public static final ResourceLocation BEHAVIOR_RAPID_ELECTRO = SilenceTurrets.id("rapid_electro");
    public static final ResourceLocation BEHAVIOR_BALL_LIGHTNING = SilenceTurrets.id("ball_lightning");
    public static final ResourceLocation BEHAVIOR_PLASMA_TURRET = SilenceTurrets.id("plasma_turret");
    public static final ResourceLocation BEHAVIOR_PLASMA_RAIL = SilenceTurrets.id("plasma_rail");
    public static final ResourceLocation BEHAVIOR_BLACK_HOLE = SilenceTurrets.id("black_hole");
    public static final ResourceLocation BEHAVIOR_ACID_SPRAY = SilenceTurrets.id("acid_spray");
    public static final ResourceLocation BEHAVIOR_ACID_EATER = SilenceTurrets.id("acid_eater");
    public static final ResourceLocation BEHAVIOR_ACID_CROSSBOW = SilenceTurrets.id("acid_crossbow");
    public static final ResourceLocation BEHAVIOR_ACID_MORTAR = SilenceTurrets.id("acid_mortar");
    public static final ResourceLocation BEHAVIOR_HELLRAISER = SilenceTurrets.id("hellraiser_beam");
    public static final ResourceLocation BEHAVIOR_SOUL_BALLISTA = SilenceTurrets.id("soul_ballista");
    public static final ResourceLocation BEHAVIOR_STICKY_BOMB = SilenceTurrets.id("sticky_bomb");
    public static final ResourceLocation BEHAVIOR_AMETHYST_CANNON = SilenceTurrets.id("amethyst_cannon");
    public static final ResourceLocation BEHAVIOR_TYRANT_DUAL = SilenceTurrets.id("tyrant_dual");
    public static final ResourceLocation BEHAVIOR_CLOUD_CANNON = SilenceTurrets.id("cloud_cannon");
    public static final ResourceLocation BEHAVIOR_HEALING_PYLON = SilenceTurrets.id("healing_pylon");
    public static final ResourceLocation BEHAVIOR_ALCHEMIST_BREW = SilenceTurrets.id("alchemist_brew");
    public static final ResourceLocation BEHAVIOR_TACTICAL_RADAR = SilenceTurrets.id("tactical_radar");
    public static final ResourceLocation BEHAVIOR_CLOCKWORK_BARRACKS = SilenceTurrets.id("clockwork_barracks");
    public static final ResourceLocation BEHAVIOR_SPIKE_FACTORY = SilenceTurrets.id("spike_factory");
    public static final ResourceLocation BEHAVIOR_EAGLE_ARTILLERY = SilenceTurrets.id("eagle_artillery");
    public static final ResourceLocation BEHAVIOR_SCATTERSHOT = SilenceTurrets.id("scattershot");
    public static final ResourceLocation BEHAVIOR_AIR_SWEEPER = SilenceTurrets.id("air_sweeper");
    public static final ResourceLocation BEHAVIOR_SPARKY_CANNON = SilenceTurrets.id("sparky_cannon");
    public static final ResourceLocation BEHAVIOR_LOG_LAUNCHER = SilenceTurrets.id("log_launcher");
    public static final ResourceLocation BEHAVIOR_GLAIVE_RICOCHET = SilenceTurrets.id("glaive_ricochet");
    public static final ResourceLocation BEHAVIOR_MAGNETIC_DISARMER = SilenceTurrets.id("magnetic_disarmer");

    // --- 1. DRIVING / MECHANICAL FACTION ---
    public static final TurretDefinition CANNON_LV1 = turret("cannon_level1", TurretFaction.DRIVING, 1, 20, 10, 4.0, 4.0, 44, 16, 1.7F, BEHAVIOR_CANNON, "cannon_level1", "cannon_level1.png");
    public static final TurretDefinition CANNON_LV2 = turret("cannon_level2", TurretFaction.DRIVING, 2, 26, 15, 7.0, 7.0, 44, 16, 1.7F, BEHAVIOR_CANNON, "cannon_level2", "cannon_level2.png");
    public static final TurretDefinition CANNON_LV3 = turret("cannon_level3", TurretFaction.DRIVING, 3, 32, 20, 9.0, 9.0, 44, 17, 1.81F, BEHAVIOR_CANNON, "cannon_level3", "cannon_level3.png");
    public static final TurretDefinition CANNON_LV4 = turret("cannon_level4", TurretFaction.DRIVING, 4, 40, 24, 11.0, 11.0, 44, 18, 1.91F, BEHAVIOR_CANNON, "cannon_level4", "cannon_level4.png");

    public static final TurretDefinition CROSSBOW_LV1 = turret("crossbow_turret_level1", TurretFaction.DRIVING, 1, 16, 10, 2.0, 2.0, 20, 18, 2.2F, BEHAVIOR_CROSSBOW, "crossbow_level1", "crossbow_turret_level1.png");
    public static final TurretDefinition CROSSBOW_LV2 = turret("crossbow_turret_level2", TurretFaction.DRIVING, 2, 20, 14, 3.0, 3.0, 20, 20, 2.44F, BEHAVIOR_CROSSBOW, "crossbow_level2", "crossbow_turret_level2.png");
    public static final TurretDefinition CROSSBOW_LV3 = turret("crossbow_turret_level3", TurretFaction.DRIVING, 3, 30, 20, 3.3, 3.3, 30, 20, 2.44F, BEHAVIOR_CROSSBOW, "crossbow_level2", "crossbow_turret_level3.png");
    public static final TurretDefinition CROSSBOW_LV4 = turret("crossbow_turret_level4", TurretFaction.DRIVING, 4, 40, 22, 5.0, 5.0, 30, 22, 2.69F, BEHAVIOR_CROSSBOW, "crossbow_level4", "crossbow_turret_level4.png");
    public static final TurretDefinition SUPER_CROSSBOW = turret("super_crossbow_turret", TurretFaction.DRIVING, 5, 100, 30, 3.5, 3.5, 10, 30, 3.0F, BEHAVIOR_SUPER_CROSSBOW, "super_crossbow_turret", "super_crossbow_turret.png");

    public static final TurretDefinition HEAVY_CROSSBOW = turret("heavy_crossbow_turret", TurretFaction.DRIVING, 3, 80, 18, 35.0, 35.0, 90, 22, 2.2F, BEHAVIOR_HEAVY_CROSSBOW, "heavy_crossbow", "heavy_crossbow_turret.png");
    public static final TurretDefinition HURRICANE_LV1 = turret("hurricane_ballista_level1", TurretFaction.DRIVING, 2, 30, 15, 3.0, 12.0, 30, 20, 1.0F, BEHAVIOR_HURRICANE, "hurricane_level1", "hurricane_ballista_level1.png");
    public static final TurretDefinition HURRICANE_LV2 = turret("hurricane_ballista_level2", TurretFaction.DRIVING, 3, 40, 17, 4.5, 18.0, 30, 24, 1.2F, BEHAVIOR_HURRICANE, "hurricane_level2", "hurricane_ballista_level2.png");

    public static final TurretDefinition ICE_CANNON_LV1 = turret("ice_cannon_level1", TurretFaction.DRIVING, 1, 26, 14, 5.0, 5.0, 50, 16, 1.2F, BEHAVIOR_ICE_CANNON, "ice_cannon_level1", "ice_cannon_level1.png");
    public static final TurretDefinition ICE_CANNON_LV2 = turret("ice_cannon_level2", TurretFaction.DRIVING, 2, 30, 18, 5.5, 5.5, 48, 17, 1.2F, BEHAVIOR_ICE_CANNON, "ice_cannon_level2", "ice_cannon_level2.png");
    public static final TurretDefinition ICE_CANNON_LV3 = turret("ice_cannon_level3", TurretFaction.DRIVING, 3, 40, 20, 7.5, 7.5, 46, 18, 1.2F, BEHAVIOR_ICE_CANNON, "ice_cannon_level3", "ice_cannon_level3.png");

    public static final TurretDefinition DART_LV1 = turret("dart_launcher_level1", TurretFaction.DRIVING, 1, 20, 8, 1.5, 1.5, 40, 15, 1.1F, BEHAVIOR_DART_BURST, "dart_level1", "dart_launcher_level1.png");
    public static final TurretDefinition GIANT_DART_LV1 = turret("giant_dart_launcher_level1", TurretFaction.DRIVING, 2, 36, 16, 2.0, 12.0, 80, 16, 1.2F, BEHAVIOR_GIANT_DART, "giant_dart_level1", "giant_dart_launcher_level1.png");
    public static final TurretDefinition GIANT_DART_LV2 = turret("giant_dart_launcher_level2", TurretFaction.ELECTRIC, 3, 40, 16, 3.6, 10.5, 18, 20, 2.0F, BEHAVIOR_GIANT_DART, "giant_dart_level2", "giant_dart_launcher_level2.png");

    public static final TurretDefinition SENTRY_LV1 = turret("sentry_gun_level1", TurretFaction.DRIVING, 2, 28, 20, 3.0, 5.0, 30, 17, 1.0F, BEHAVIOR_SENTRY_GUN, "sentry_gun", "sentry_gun_level1.png");
    public static final TurretDefinition SENTRY_LV2 = turret("sentry_gun_level2", TurretFaction.DRIVING, 3, 36, 20, 4.0, 7.0, 30, 18, 1.0F, BEHAVIOR_SENTRY_GUN, "sentry_gun_level2", "sentry_gun_level2.png");

    public static final TurretDefinition CANDY_LV1 = turret("candy_turret_level1", TurretFaction.DRIVING, 2, 24, 17, 9.0, 9.0, 44, 17, 1.9F, BEHAVIOR_CANDY, "candy_turret", "candy_turret_level1.png");
    public static final TurretDefinition CANDY_LV2 = turret("candy_turret_level2", TurretFaction.DRIVING, 3, 34, 22, 13.0, 13.0, 44, 17, 2.0F, BEHAVIOR_CANDY, "candy_turret_level2", "candy_turret_level2.png");
    public static final TurretDefinition FIREWORK_LAUNCHER = turret("firework_launcher", TurretFaction.DRIVING, 3, 40, 18, 6.0, 6.0, 55, 18, 1.8F, BEHAVIOR_FIREWORK_AOE, "firework_launcher", "firework_launcher.png");
    public static final TurretDefinition BIOLOGICAL_JAMMER = turret("biological_jamming_device", TurretFaction.DRIVING, 2, 30, 18, 0.0, 0.0, 80, 15, 0.0F, BEHAVIOR_JAMMER, "biological_jammer", "biological_jamming_device.png");
    public static final TurretDefinition CLOCKWORK_BARRACKS = register(new TurretDefinition(
            SilenceTurrets.id("clockwork_barracks"), TurretFaction.DRIVING, 2, 44, 16, 6.0, 6.0,
            60, 12, 0.0F, BEHAVIOR_CLOCKWORK_BARRACKS,
            SilenceTurrets.id("clockwork_barracks"),
            SilenceTurrets.id("textures/entity/turret/clockwork_barracks.png"),
            0.0, 1.0, true
    ));
    public static final TurretDefinition SPIKE_FACTORY = register(new TurretDefinition(
            SilenceTurrets.id("spike_factory"), TurretFaction.DRIVING, 2, 36, 14, 4.0, 4.0,
            55, 7, 0.0F, BEHAVIOR_SPIKE_FACTORY,
            SilenceTurrets.id("spike_factory"),
            SilenceTurrets.id("textures/entity/turret/spike_factory.png"),
            0.0, 1.0, true
    ));
    public static final TurretDefinition EAGLE_ARTILLERY = register(new TurretDefinition(
            SilenceTurrets.id("eagle_artillery"), TurretFaction.DRIVING, 4, 120, 24, 28.0, 84.0,
            130, 48, 2.0F, BEHAVIOR_EAGLE_ARTILLERY,
            SilenceTurrets.id("eagle_artillery"),
            SilenceTurrets.id("textures/entity/turret/eagle_artillery.png"),
            0.0, 1.0, true
    ));
    public static final TurretDefinition EAGLE_ARTILLERY_LV2 = register(new TurretDefinition(
            SilenceTurrets.id("eagle_artillery_level2"), TurretFaction.DRIVING, 5, 180, 30, 38.0, 152.0,
            110, 54, 2.2F, BEHAVIOR_EAGLE_ARTILLERY,
            SilenceTurrets.id("eagle_artillery_level2"),
            SilenceTurrets.id("textures/entity/turret/eagle_artillery_level2.png"),
            0.0, 1.0, true
    ));
    public static final TurretDefinition AIR_SWEEPER = turret("air_sweeper", TurretFaction.DRIVING, 2, 34, 14, 2.0, 2.0, 50, 14, 0.0F, BEHAVIOR_AIR_SWEEPER, "air_sweeper", "air_sweeper.png");
    public static final TurretDefinition LOG_LAUNCHER = turret("log_launcher", TurretFaction.DRIVING, 2, 38, 16, 10.0, 10.0, 70, 13, 0.0F, BEHAVIOR_LOG_LAUNCHER, "log_launcher", "log_launcher.png");
    public static final TurretDefinition GLAIVE_RICOCHET_TURRET = turret("glaive_ricochet_turret", TurretFaction.DRIVING, 3, 40, 16, 7.5, 22.5, 34, 18, 1.85F, BEHAVIOR_GLAIVE_RICOCHET, "glaive_ricochet_turret", "glaive_ricochet_turret.png");

    // --- 2. ELECTRIC / PLASMA FACTION ---
    public static final TurretDefinition RAPID_ELECTRO_LV1 = turret("rapid_electro_turret_level1", TurretFaction.ELECTRIC, 2, 30, 16, 3.6, 3.6, 16, 20, 2.0F, BEHAVIOR_RAPID_ELECTRO, "rapid_electro", "rapid_electro_turret_level1.png");
    public static final TurretDefinition RAPID_ELECTRO_LV2 = turret("rapid_electro_turret_level2", TurretFaction.ELECTRIC, 3, 40, 18, 3.6, 3.6, 16, 20, 2.0F, BEHAVIOR_RAPID_ELECTRO, "rapid_electro_level2", "rapid_electro_turret_level2.png");
    public static final TurretDefinition BALL_LIGHTNING_GEN = turret("ball_lightning_generator", TurretFaction.ELECTRIC, 3, 30, 18, 5.5, 5.5, 70, 18, 0.25F, BEHAVIOR_BALL_LIGHTNING, "ball_lightning_gen", "ball_lightning_generator.png");
    public static final TurretDefinition PLASMA_TURRET = turret("plasma_turret", TurretFaction.ELECTRIC, 3, 40, 18, 12.0, 12.0, 80, 20, 1.6F, BEHAVIOR_PLASMA_TURRET, "plasma_turret", "plasma_turret.png");
    public static final TurretDefinition PLASMA_RAIL = turret("plasma_rail_turret", TurretFaction.ELECTRIC, 3, 40, 18, 25.0, 25.0, 70, 30, 2.5F, BEHAVIOR_PLASMA_RAIL, "plasma_rail", "plasma_rail_turret.png");
    public static final TurretDefinition PLASMA_RAIL_2 = turret("plasma_rail_turret_2", TurretFaction.ELECTRIC, 4, 100, 30, 25.0, 25.0, 30, 30, 4.0F, BEHAVIOR_PLASMA_RAIL, "plasma_rail_2", "plasma_rail_turret_2.png");
    public static final TurretDefinition BLACK_HOLE_GEN = turret("black_hole_generator", TurretFaction.ELECTRIC, 4, 36, 16, 3.0, 3.0, 120, 18, 0.18F, BEHAVIOR_BLACK_HOLE, "black_hole_gen", "black_hole_generator.png");
    public static final TurretDefinition SPARKY_CANNON = turret("sparky_cannon", TurretFaction.ELECTRIC, 4, 60, 20, 48.0, 48.0, 90, 18, 0.9F, BEHAVIOR_SPARKY_CANNON, "sparky_cannon", "sparky_cannon.png");
    public static final TurretDefinition MAGNETIC_DISARMER = register(new TurretDefinition(
            SilenceTurrets.id("magnetic_disarmer"), TurretFaction.ELECTRIC, 2, 36, 16, 5.0, 15.0,
            70, 13, 0.0F, BEHAVIOR_MAGNETIC_DISARMER,
            SilenceTurrets.id("magnetic_disarmer"),
            SilenceTurrets.id("textures/entity/turret/magnetic_disarmer.png"),
            0.0, 1.0, true
    ));

    // --- 3. ACID FACTION ---
    public static final TurretDefinition ACID_EATER_LV1 = turret("acid_eater_level1", TurretFaction.ACID, 1, 32, 10, 1.0, 1.0, 80, 16, 0.45F, BEHAVIOR_ACID_EATER, "acid_eater", "acid_eater_level1.png");
    public static final TurretDefinition ACID_EATER_LV2 = turret("acid_eater_level2", TurretFaction.ACID, 2, 48, 10, 1.0, 1.0, 80, 17, 0.45F, BEHAVIOR_ACID_EATER, "acid_eater_level2", "acid_eater_level2.png");
    public static final TurretDefinition ACID_EATER_LV3 = turret("acid_eater_level3", TurretFaction.ACID, 3, 64, 14, 1.0, 1.0, 80, 18, 0.45F, BEHAVIOR_ACID_EATER, "acid_eater_level3", "acid_eater_level3.png");
    public static final TurretDefinition DART_LV2 = turret("dart_launcher_level2", TurretFaction.ACID, 2, 26, 12, 2.0, 2.0, 40, 15, 2.2F, BEHAVIOR_DART_BURST, "dart_level2", "dart_launcher_level2.png");
    public static final TurretDefinition ACID_CROSSBOW_LV1 = turret("acid_crossbow_turret_level1", TurretFaction.ACID, 1, 30, 16, 1.5, 1.5, 30, 18, 2.0F, BEHAVIOR_ACID_CROSSBOW, "acid_crossbow", "acid_crossbow_turret_level1.png");
    public static final TurretDefinition ACID_CROSSBOW_LV2 = turret("acid_crossbow_turret_level2", TurretFaction.ACID, 2, 32, 20, 3.0, 3.0, 30, 18, 2.0F, BEHAVIOR_ACID_CROSSBOW, "acid_crossbow_level2", "acid_crossbow_turret_level2.png");
    public static final TurretDefinition ACID_MORTAR_LV1 = turret("acid_mortar_level1", TurretFaction.ACID, 2, 40, 10, 2.0, 2.0, 80, 24, 1.4F, BEHAVIOR_ACID_MORTAR, "acid_mortar_level1", "acid_mortar_level1.png");
    public static final TurretDefinition ACID_MORTAR_LV2 = turret("acid_mortar_level2", TurretFaction.ACID, 3, 50, 14, 2.0, 2.0, 80, 24, 1.5F, BEHAVIOR_ACID_MORTAR, "acid_mortar_level2", "acid_mortar_level2.png");

    // --- 4. NETHER / SOUL FACTION ---
    public static final TurretDefinition HELLRAISER_LV1 = turret("hellraiser_level1", TurretFaction.NETHER, 1, 24, 12, 3.0, 28.5, 4, 16, 0.0F, BEHAVIOR_HELLRAISER, "hellraiser_level1", "hellraiser_level1.png");
    public static final TurretDefinition HELLRAISER_LV2 = turret("hellraiser_level2", TurretFaction.NETHER, 2, 32, 15, 4.0, 42.0, 4, 17, 0.0F, BEHAVIOR_HELLRAISER, "hellraiser_level2", "hellraiser_level2.png");
    public static final TurretDefinition HELLRAISER_LV3 = turret("hellraiser_level3", TurretFaction.NETHER, 3, 42, 18, 5.0, 57.5, 4, 18, 0.0F, BEHAVIOR_HELLRAISER, "hellraiser_level3", "hellraiser_level3.png");
    public static final TurretDefinition HELLRAISER_LV4 = turret("hellraiser_level4", TurretFaction.NETHER, 4, 56, 22, 6.5, 81.25, 4, 19, 0.0F, BEHAVIOR_HELLRAISER, "hellraiser_level4", "hellraiser_level4.png");
    public static final TurretDefinition SOUL_BALLISTA_LV1 = turret("soul_ballista_level1", TurretFaction.NETHER, 2, 32, 18, 1.0, 9.0, 30, 17, 2.0F, BEHAVIOR_SOUL_BALLISTA, "soul_ballista_level1", "soul_ballista_level1.png");
    public static final TurretDefinition SOUL_BALLISTA_LV2 = turret("soul_ballista_level2", TurretFaction.NETHER, 3, 40, 20, 1.0, 16.0, 30, 18, 2.0F, BEHAVIOR_SOUL_BALLISTA, "soul_ballista_level2", "soul_ballista_level2.png");
    public static final TurretDefinition STICKY_BOMB_BATTERY = turret("sticky_bomb_battery", TurretFaction.NETHER, 2, 36, 15, 2.4, 12.0, 60, 20, 0.5F, BEHAVIOR_STICKY_BOMB, "sticky_bomb", "sticky_bomb_battery.png");
    public static final TurretDefinition AMETHYST_CANNON = turret("amethyst_cannon", TurretFaction.NETHER, 3, 40, 18, 2.0, 2.0, 60, 18, 1.5F, BEHAVIOR_AMETHYST_CANNON, "amethyst_cannon", "amethyst_cannon.png");
    public static final TurretDefinition TYRANT_LV1 = turret("tyrant_cannon_level1", TurretFaction.NETHER, 2, 40, 15, 9.0, 12.0, 60, 16, 1.5F, BEHAVIOR_TYRANT_DUAL, "tyrant_level1", "tyrant_cannon_level1.png");
    public static final TurretDefinition TYRANT_LV2 = turret("tyrant_cannon_level2", TurretFaction.NETHER, 3, 50, 18, 9.0, 15.0, 50, 16, 1.5F, BEHAVIOR_TYRANT_DUAL, "tyrant_level2", "tyrant_cannon_level2.png");
    public static final TurretDefinition CLOUD_CANNON = turret("cloud_cannon", TurretFaction.NETHER, 3, 50, 16, 7.5, 9.75, 60, 16, 2.0F, BEHAVIOR_CLOUD_CANNON, "cloud_cannon", "cloud_cannon.png");
    public static final TurretDefinition SCATTERSHOT_TURRET = turret("scattershot_turret", TurretFaction.NETHER, 3, 52, 18, 14.0, 28.0, 64, 20, 1.35F, BEHAVIOR_SCATTERSHOT, "scattershot_turret", "scattershot_turret.png");

    // --- 5. SUPPORT / HEALING PYLONS ---
    public static final TurretDefinition HEALING_PYLON_LV1 = pylon("healing_pylon_level1", 1, 150, 10, 15, 12.0, 1.3, "healing_pylon_level1", "healing_pylon_level1.png");
    public static final TurretDefinition HEALING_PYLON_LV2 = pylon("healing_pylon_level2", 2, 250, 18, 20, 20.0, 1.5, "healing_pylon_level1", "healing_pylon_level2.png");
    public static final TurretDefinition HEALING_PYLON_LV3 = pylon("healing_pylon_level3", 3, 400, 18, 25, 20.0, 1.7, "healing_pylon_level3", "healing_pylon_level3.png");
    public static final TurretDefinition HEALING_PYLON_LV4 = pylon("healing_pylon_level4", 4, 600, 18, 25, 20.0, 2.0, "healing_pylon_level4", "healing_pylon_level4.png");
    public static final TurretDefinition ALCHEMIST_BREW_TOWER = register(new TurretDefinition(
            SilenceTurrets.id("alchemist_brew_tower"), TurretFaction.SUPPORT, 2, 48, 14, 4.0, 4.0,
            75, 10, 1.15F, BEHAVIOR_ALCHEMIST_BREW,
            SilenceTurrets.id("alchemist_brew_tower"),
            SilenceTurrets.id("textures/entity/turret/alchemist_brew_tower.png"),
            0.0, 1.0, true
    ));
    public static final TurretDefinition TACTICAL_RADAR_TOWER = register(new TurretDefinition(
            SilenceTurrets.id("tactical_radar_tower"), TurretFaction.SUPPORT, 3, 60, 18, 0.0, 0.0,
            30, 11, 0.0F, BEHAVIOR_TACTICAL_RADAR,
            SilenceTurrets.id("tactical_radar_tower"),
            SilenceTurrets.id("textures/entity/turret/tactical_radar_tower.png"),
            0.0, 1.0, true
    ));

    // --- 6. HOSTILE MODIFIED TURRETS (3 wild enemy variants) ---
    public static final TurretDefinition MODIFIED_FIREWORK_LAUNCHER = special(
            "modified_firework_launcher", TurretFaction.DRIVING, 3, 40, 12, 6.0, 6.0, 55, 18, 1.8F,
            BEHAVIOR_FIREWORK_AOE, "firework_launcher", "modified_firework_launcher.png", true, false);
    public static final TurretDefinition MODIFIED_AMETHYST_CANNON = special(
            "modified_amethyst_cannon", TurretFaction.NETHER, 3, 40, 16, 2.5, 2.5, 60, 18, 1.5F,
            BEHAVIOR_AMETHYST_CANNON, "amethyst_cannon", "modified_amethyst_cannon.png", true, false);
    public static final TurretDefinition MODIFIED_SENTRY_GUN = special(
            "modified_sentry_gun", TurretFaction.DRIVING, 2, 28, 12, 3.0, 4.0, 30, 17, 1.5F,
            BEHAVIOR_SENTRY_GUN, "sentry_gun", "modified_sentry_gun.png", true, false);

    // --- 7. TRAINING / DPS TEST ROBOT (fixes original `text_robot` typo & uses authentic ModelJiqir3!) ---
    public static final TurretDefinition TEST_ROBOT = special(
            "test_robot", TurretFaction.SUPPORT, 1, 200, 0, 0.0, 0.0, 200, 0, 0.0F,
            BEHAVIOR_JAMMER, "test_robot", "test_robot.png", false, true);

    private TurretDefinitions() {
    }

    private static TurretDefinition special(String path, TurretFaction faction, int tier,
                                            double hp, double armor, double dmg, double maxDmg,
                                            int cooldown, double range, float projSpeed,
                                            ResourceLocation behavior, String modelKey, String texFile,
                                            boolean hostile, boolean trainingDummy) {
        return register(new TurretDefinition(
                SilenceTurrets.id(path), faction, tier, hp, armor, dmg, maxDmg,
                cooldown, range, projSpeed, behavior,
                SilenceTurrets.id(modelKey),
                SilenceTurrets.id("textures/entity/turret/" + texFile),
                0.0, 1.0, false, hostile, trainingDummy
        ));
    }

    private static TurretDefinition turret(String path, TurretFaction faction, int tier,
                                           double hp, double armor, double dmg, double maxDmg,
                                           int cooldown, double range, float projSpeed,
                                           ResourceLocation behavior, String modelKey, String texFile) {
        return register(new TurretDefinition(
                SilenceTurrets.id(path), faction, tier, hp, armor, dmg, maxDmg,
                cooldown, range, projSpeed, behavior,
                SilenceTurrets.id(modelKey),
                SilenceTurrets.id("textures/entity/turret/" + texFile),
                0.0, 1.0, false
        ));
    }

    private static TurretDefinition pylon(String path, int tier, double hp, double armor, double range,
                                          double transferBase, double transferMult, String modelKey, String texFile) {
        return register(new TurretDefinition(
                SilenceTurrets.id(path), TurretFaction.SUPPORT, tier, hp, armor, 0.0, 0.0,
                70, range, 0.0F, BEHAVIOR_HEALING_PYLON,
                SilenceTurrets.id(modelKey),
                SilenceTurrets.id("textures/entity/turret/" + texFile),
                transferBase, transferMult, true
        ));
    }

    public static TurretDefinition register(TurretDefinition definition) {
        BUILTIN.put(definition.id(), definition);
        ACTIVE.put(definition.id(), definition);
        return definition;
    }

    public static synchronized void applyDatapackOverrides(Map<ResourceLocation, TurretDefinition> overrides) {
        ACTIVE.clear();
        ACTIVE.putAll(BUILTIN);
        ACTIVE.putAll(overrides);
        reloadGeneration++;
    }

    public static synchronized void resetToDefaults() {
        ACTIVE.clear();
        ACTIVE.putAll(BUILTIN);
        reloadGeneration++;
    }

    public static int reloadGeneration() {
        return reloadGeneration;
    }

    public static TurretDefinition getOrDefault(ResourceLocation id) {
        return ACTIVE.getOrDefault(id, BUILTIN.getOrDefault(id, CANNON_LV1));
    }

    public static boolean contains(ResourceLocation id) {
        return ACTIVE.containsKey(id);
    }

    public static Collection<TurretDefinition> all() {
        return Collections.unmodifiableCollection(ACTIVE.values());
    }

    public static Collection<TurretDefinition> builtinAll() {
        return Collections.unmodifiableCollection(BUILTIN.values());
    }
}
