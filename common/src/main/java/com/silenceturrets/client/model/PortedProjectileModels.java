package com.silenceturrets.client.model;

import com.silenceturrets.SilenceTurrets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;

/**
 * Auto-ported 3D Blockbench projectile LayerDefinitions from Silence's Turrets v2.14.3.
 * Generated directly from original bytecode by scripts/port_projectile_models.py.
 */
public final class PortedProjectileModels {
    public record ModelEntry(ResourceLocation id, ModelLayerLocation layer, Supplier<LayerDefinition> supplier) {
    }

    private static final Map<ResourceLocation, ModelEntry> ENTRIES = new LinkedHashMap<>();

    static {
        register("cannonball", PortedProjectileModels::layer_cannonball);
        register("ice_shard", PortedProjectileModels::layer_ice_shard);
        register("candy_1", PortedProjectileModels::layer_candy_1);
        register("candy_2", PortedProjectileModels::layer_candy_2);
        register("firework", PortedProjectileModels::layer_firework);
        register("giant_dart_1", PortedProjectileModels::layer_giant_dart_1);
        register("giant_dart_2", PortedProjectileModels::layer_giant_dart_2);
        register("hell_orb", PortedProjectileModels::layer_hell_orb);
        register("tyrant_shell", PortedProjectileModels::layer_tyrant_shell);
        register("heavy_bolt", PortedProjectileModels::layer_heavy_bolt);
        register("bolt", PortedProjectileModels::layer_bolt);
        register("electro_bolt", PortedProjectileModels::layer_electro_bolt);
        register("torpedo", PortedProjectileModels::layer_torpedo);
        register("amethyst_cage", PortedProjectileModels::layer_amethyst_cage);
        register("eagle_missile", PortedProjectileModels::layer_eagle_missile);
    }

    private PortedProjectileModels() {
    }

    private static void register(String path, Supplier<LayerDefinition> supplier) {
        ResourceLocation id = SilenceTurrets.id("proj_" + path);
        ModelLayerLocation layer = new ModelLayerLocation(id, "main");
        ENTRIES.put(SilenceTurrets.id(path), new ModelEntry(SilenceTurrets.id(path), layer, supplier));
    }

    public static Map<ResourceLocation, ModelEntry> all() {
        return Collections.unmodifiableMap(ENTRIES);
    }

    public static ModelEntry getOrDefault(ResourceLocation id) {
        return ENTRIES.getOrDefault(id, ENTRIES.get(SilenceTurrets.id("cannonball")));
    }

    private static LayerDefinition layer_cannonball() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();
        PartDefinition p1 = partdefinition.addOrReplaceChild("bone", CubeListBuilder.create().texOffs(0, 0).addBox(-2.5F, -4.0F, -3.0F, 5.0F, 5.0F, 5.0F, new CubeDeformation(0.5F)), PartPose.offset(0.0F, 7.0F, 0.5F));
        return LayerDefinition.create(meshdefinition, 32, 32);
    }

    private static LayerDefinition layer_ice_shard() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();
        PartDefinition p1 = partdefinition.addOrReplaceChild("bone", CubeListBuilder.create().texOffs(0, 0).addBox(-10.5F, 5.0F, 5.0F, 5.0F, 5.0F, 5.0F, new CubeDeformation(1.6F)), PartPose.offset(8.0F, -3.0F, -7.5F));
        return LayerDefinition.create(meshdefinition, 32, 32);
    }

    private static LayerDefinition layer_candy_1() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();
        PartDefinition p1 = partdefinition.addOrReplaceChild("bone", CubeListBuilder.create().texOffs(0, 0).addBox(-3.0F, -4.0F, -3.0F, 5.0F, 5.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(0.5F, 4.0F, 0.5F));
        return LayerDefinition.create(meshdefinition, 32, 32);
    }

    private static LayerDefinition layer_candy_2() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();
        PartDefinition p1 = partdefinition.addOrReplaceChild("bone", CubeListBuilder.create().texOffs(0, 0).addBox(-2.0F, -24.0F, -2.0F, 4.0F, 14.0F, 4.0F, new CubeDeformation(-0.1F)), PartPose.offset(0.0F, 15.0F, 0.0F));
        return LayerDefinition.create(meshdefinition, 32, 32);
    }

    private static LayerDefinition layer_firework() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();
        PartDefinition p1 = partdefinition.addOrReplaceChild("bone", CubeListBuilder.create().texOffs(0, 0).addBox(-2.0F, -12.0F, -2.0F, 3.0F, 6.0F, 3.0F, new CubeDeformation(0.0F)).texOffs(0, 9).addBox(-1.0F, -6.0F, -1.0F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(0.5F, 9.0F, 0.5F));
        return LayerDefinition.create(meshdefinition, 16, 16);
    }

    private static LayerDefinition layer_giant_dart_1() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();
        PartDefinition p1 = partdefinition.addOrReplaceChild("Biao", CubeListBuilder.create(), PartPose.offset(0.0F, 25.0F, 0.0F));
        PartDefinition p2 = p1.addOrReplaceChild("bone5", CubeListBuilder.create().texOffs(23, 3).addBox(-13.0F, -2.7F, -3.5F, 8.0F, 2.0F, 7.0F, new CubeDeformation(0.0F)).texOffs(0, 29).addBox(-16.0F, -2.7F, -4.5F, 3.0F, 2.0F, 9.0F, new CubeDeformation(0.1F)), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p3 = p2.addOrReplaceChild("cube_r1", CubeListBuilder.create().texOffs(0, 40).addBox(-2.0F, -2.8F, -7.0F, 4.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)).texOffs(13, 43).addBox(-2.0F, -2.8F, 2.0F, 4.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)).texOffs(45, 24).addBox(-7.0F, -2.8F, -2.0F, 5.0F, 2.0F, 4.0F, new CubeDeformation(0.0F)).texOffs(36, 17).addBox(-7.0F, -3.0F, 2.0F, 5.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)).texOffs(19, 36).addBox(-7.0F, -3.0F, -7.0F, 5.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)).texOffs(36, 31).addBox(2.0F, -3.0F, -7.0F, 5.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)).texOffs(31, 45).addBox(2.0F, -2.8F, -2.0F, 5.0F, 2.0F, 4.0F, new CubeDeformation(0.0F)).texOffs(34, 38).addBox(2.0F, -3.0F, 2.0F, 5.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.7854F, 0.0F));
        PartDefinition p4 = p1.addOrReplaceChild("bone6", CubeListBuilder.create().texOffs(0, 0).addBox(-3.5F, -2.7F, -10.0F, 7.0F, 2.0F, 8.0F, new CubeDeformation(0.0F)).texOffs(22, 12).addBox(-5.0F, -2.7F, -13.0F, 10.0F, 2.0F, 3.0F, new CubeDeformation(0.1F)), PartPose.offset(0.0F, 0.0F, -3.0F));
        PartDefinition p5 = p1.addOrReplaceChild("bone7", CubeListBuilder.create().texOffs(0, 10).addBox(-4.5F, -2.7F, 1.0F, 7.0F, 2.0F, 8.0F, new CubeDeformation(0.0F)).texOffs(15, 31).addBox(-6.0F, -2.7F, 9.0F, 10.0F, 2.0F, 3.0F, new CubeDeformation(0.1F)), PartPose.offset(1.0F, 0.0F, 4.0F));
        PartDefinition p6 = p1.addOrReplaceChild("bone8", CubeListBuilder.create().texOffs(0, 20).addBox(-13.0F, -2.7F, 6.5F, 8.0F, 2.0F, 7.0F, new CubeDeformation(0.0F)).texOffs(21, 20).addBox(-5.0F, -2.7F, 5.5F, 3.0F, 2.0F, 9.0F, new CubeDeformation(0.1F)), PartPose.offset(18.0F, 0.0F, -10.0F));
        return LayerDefinition.create(meshdefinition, 64, 64);
    }

    private static LayerDefinition layer_giant_dart_2() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();
        PartDefinition p1 = partdefinition.addOrReplaceChild("bone", CubeListBuilder.create().texOffs(28, 10).addBox(-4.0F, -2.0F, -14.2F, 8.0F, 2.0F, 3.0F, new CubeDeformation(0.0F)).texOffs(0, 0).addBox(-3.0F, -2.0F, -11.2F, 6.0F, 2.0F, 8.0F, new CubeDeformation(0.0F)).texOffs(0, 10).addBox(-3.0F, -2.0F, 2.8F, 6.0F, 2.0F, 8.0F, new CubeDeformation(0.0F)).texOffs(28, 15).addBox(-4.0F, -2.0F, 10.8F, 8.0F, 2.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 40.0F, 0.2F));
        PartDefinition p2 = p1.addOrReplaceChild("cube_r1", CubeListBuilder.create().texOffs(28, 0).addBox(-4.2F, -2.0F, 3.0F, 6.0F, 2.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 1.0F, 0.0F, -1.5708F, 0.0F));
        PartDefinition p3 = p1.addOrReplaceChild("cube_r2", CubeListBuilder.create().texOffs(28, 25).addBox(-5.2F, -2.0F, 13.0F, 8.0F, 2.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(2.0F, 0.0F, 1.0F, 0.0F, -1.5708F, 0.0F));
        PartDefinition p4 = p1.addOrReplaceChild("cube_r3", CubeListBuilder.create().texOffs(28, 20).addBox(-2.8F, -2.0F, 13.0F, 8.0F, 2.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-2.0F, 0.0F, 1.0F, 0.0F, 1.5708F, 0.0F));
        PartDefinition p5 = p1.addOrReplaceChild("cube_r4", CubeListBuilder.create().texOffs(0, 20).addBox(-1.8F, -2.0F, 3.0F, 6.0F, 2.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 1.0F, 0.0F, 1.5708F, 0.0F));
        PartDefinition p6 = p1.addOrReplaceChild("cube_r5", CubeListBuilder.create().texOffs(20, 37).addBox(1.8F, -3.0F, -7.0F, 5.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)).texOffs(40, 37).addBox(-2.2F, -2.5F, -7.0F, 4.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)).texOffs(18, 44).addBox(1.8F, -2.5F, -2.0F, 5.0F, 2.0F, 4.0F, new CubeDeformation(0.0F)).texOffs(0, 30).addBox(1.8F, -3.0F, 2.0F, 5.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)).texOffs(40, 30).addBox(-2.2F, -2.5F, 2.0F, 4.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)).texOffs(0, 37).addBox(-7.2F, -3.0F, 2.0F, 5.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)).texOffs(0, 44).addBox(-7.2F, -2.5F, -2.0F, 5.0F, 2.0F, 4.0F, new CubeDeformation(0.0F)).texOffs(20, 30).addBox(-7.2F, -3.0F, -7.0F, 5.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.7854F, 0.0F));
        return LayerDefinition.create(meshdefinition, 64, 64);
    }

    private static LayerDefinition layer_hell_orb() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();
        PartDefinition p1 = partdefinition.addOrReplaceChild("bone", CubeListBuilder.create().texOffs(0, 0).addBox(0.0F, -6.0F, -1.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(12, 9).addBox(0.0F, -4.0F, 0.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(12, 9).addBox(0.0F, -4.0F, -2.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 5.0F, 0.0F));
        PartDefinition p2 = p1.addOrReplaceChild("cube_r1", CubeListBuilder.create().texOffs(0, 0).addBox(-1.0F, -1.0F, -4.0F, 3.0F, 3.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -1.5708F, 0.0F, 0.0F));
        PartDefinition p3 = p1.addOrReplaceChild("bone2", CubeListBuilder.create().texOffs(0, 3).addBox(0.0F, -5.0F, -1.0F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(0, 9).addBox(-1.0F, -4.0F, -2.0F, 3.0F, 1.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 7.0F, 0.0F));
        return LayerDefinition.create(meshdefinition, 32, 32);
    }

    private static LayerDefinition layer_tyrant_shell() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();
        PartDefinition p1 = partdefinition.addOrReplaceChild("bone", CubeListBuilder.create().texOffs(0, 0).addBox(-10.5F, 4.0F, 5.0F, 5.0F, 5.0F, 5.0F, new CubeDeformation(0.6F)), PartPose.offset(8.0F, -5.0F, -7.5F));
        return LayerDefinition.create(meshdefinition, 32, 32);
    }

    private static LayerDefinition layer_heavy_bolt() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();
        PartDefinition p1 = partdefinition.addOrReplaceChild("bone4", CubeListBuilder.create().texOffs(0, 0).addBox(-1.0F, -10.0F, -6.0F, 2.0F, 2.0F, 20.0F, new CubeDeformation(0.0F)).texOffs(0, 0).addBox(-2.0F, -9.0F, -12.0F, 4.0F, 0.0F, 6.0F, new CubeDeformation(0.0F)).texOffs(0, 0).addBox(0.0F, -11.0F, -12.0F, 0.0F, 4.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 4.0F, -9.0F, -1.5708F, 0.0F, 0.0F));
        return LayerDefinition.create(meshdefinition, 64, 64);
    }

    private static LayerDefinition layer_bolt() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();
        PartDefinition p1 = partdefinition.addOrReplaceChild("group2", CubeListBuilder.create(), PartPose.offset(0.0F, 2.0F, 0.0F));
        PartDefinition p2 = p1.addOrReplaceChild("group3", CubeListBuilder.create().texOffs(2, 3).addBox(-0.5F, -4.0F, 0.0F, 1.0F, 12.0F, 0.0F, new CubeDeformation(0.0F)).texOffs(10, 0).addBox(-2.5F, 4.0F, 0.0F, 2.0F, 4.0F, 0.0F, new CubeDeformation(0.0F)).texOffs(8, 9).addBox(0.5F, 4.0F, 0.0F, 2.0F, 4.0F, 0.0F, new CubeDeformation(0.0F)).texOffs(8, 6).addBox(-1.5F, -7.0F, 0.0F, 3.0F, 3.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p3 = p1.addOrReplaceChild("group", CubeListBuilder.create().texOffs(0, 0).addBox(0.0F, -4.0F, -0.5F, 0.0F, 12.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(4, 8).addBox(0.0F, 4.0F, -2.5F, 0.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)).texOffs(4, 4).addBox(0.0F, 4.0F, 0.5F, 0.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)).texOffs(4, 0).addBox(0.0F, -7.0F, -1.5F, 0.0F, 3.0F, 3.0F, new CubeDeformation(0.0F)).texOffs(0, 0).addBox(-1.5F, 7.0F, -1.5F, 3.0F, 0.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, 0.0F));
        return LayerDefinition.create(meshdefinition, 16, 16);
    }

    private static LayerDefinition layer_electro_bolt() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();
        PartDefinition p1 = partdefinition.addOrReplaceChild("group2", CubeListBuilder.create(), PartPose.offset(0.0F, -3.0F, 0.0F));
        PartDefinition p2 = p1.addOrReplaceChild("group3", CubeListBuilder.create().texOffs(2, 6).addBox(-0.5F, -3.0F, 0.0F, 1.0F, 10.0F, 0.0F, new CubeDeformation(-0.1F)).texOffs(0, 5).addBox(0.0F, -3.0F, -0.5F, 0.0F, 10.0F, 1.0F, new CubeDeformation(-0.1F)), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition p3 = p1.addOrReplaceChild("bone", CubeListBuilder.create().texOffs(0, 0).addBox(-2.0F, -2.3F, -0.6F, 4.0F, 5.0F, 1.0F, new CubeDeformation(-0.6F)), PartPose.offset(0.0F, 6.0F, 0.0F));
        PartDefinition p4 = p3.addOrReplaceChild("cube_r1", CubeListBuilder.create().texOffs(0, 0).addBox(-2.0F, -4.3F, -0.6F, 4.0F, 5.0F, 1.0F, new CubeDeformation(-0.6F)), PartPose.offsetAndRotation(0.0F, 2.0F, 0.0F, 0.0F, -1.5708F, 0.0F));
        PartDefinition p5 = p1.addOrReplaceChild("bone2", CubeListBuilder.create().texOffs(6, 7).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 1.0F, 0.0F, new CubeDeformation(0.0F)).texOffs(4, 6).addBox(0.0F, -2.0F, -0.5F, 0.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)).texOffs(6, 8).addBox(-0.5F, -2.0F, 0.0F, 1.0F, 2.0F, 0.0F, new CubeDeformation(0.0F)).texOffs(4, 4).addBox(0.0F, -1.0F, -1.0F, 0.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -2.0F, 0.0F));
        return LayerDefinition.create(meshdefinition, 16, 16);
    }

    private static LayerDefinition layer_torpedo() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();
        PartDefinition p1 = partdefinition.addOrReplaceChild("ALL", CubeListBuilder.create().texOffs(0, 0).addBox(-2.5F, -2.0F, 0.5F, 3.0F, 3.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.9F, -3.0F, -0.5F, -1.5708F, 0.0F, 0.0F));
        return LayerDefinition.create(meshdefinition, 32, 32);
    }

    private static LayerDefinition layer_amethyst_cage() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();
        PartDefinition p1 = partdefinition.addOrReplaceChild("bone2", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));
        PartDefinition p2 = p1.addOrReplaceChild("cube_r1", CubeListBuilder.create().texOffs(40, 26).addBox(-2.0F, -7.0F, -3.0F, 4.0F, 7.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-3.0F, 0.0F, 2.0F, 0.0F, 0.0F, -0.1309F));
        PartDefinition p3 = p1.addOrReplaceChild("cube_r2", CubeListBuilder.create().texOffs(36, 40).addBox(0.0F, -8.0F, 3.0F, 4.0F, 5.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-1.0F, 0.0F, -2.0F, -0.48F, 0.0F, 0.2618F));
        PartDefinition p4 = p1.addOrReplaceChild("cube_r3", CubeListBuilder.create().texOffs(16, 0).addBox(-2.0F, -14.0F, 3.0F, 4.0F, 14.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -2.0F, -0.1745F, 0.0F, 0.0F));
        PartDefinition p5 = p1.addOrReplaceChild("cube_r4", CubeListBuilder.create().texOffs(0, 0).addBox(0.0F, -16.0F, -2.0F, 4.0F, 16.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(2.0F, 0.0F, 0.0F, 0.0859F, -0.0151F, 0.2611F));
        PartDefinition p6 = p1.addOrReplaceChild("cube_r5", CubeListBuilder.create().texOffs(24, 30).addBox(-2.0F, -10.0F, -2.0F, 4.0F, 10.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -2.0F, 0.1745F, 0.0F, 0.0F));
        PartDefinition p7 = p1.addOrReplaceChild("cube_r6", CubeListBuilder.create().texOffs(12, 18).addBox(0.0F, -12.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 2.0F, -0.1983F, 0.0916F, 0.4272F));
        PartDefinition p8 = p1.addOrReplaceChild("cube_r7", CubeListBuilder.create().texOffs(28, 14).addBox(-4.0F, -12.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-2.0F, 0.0F, 3.0F, -0.4702F, -0.1001F, -0.1942F));
        PartDefinition p9 = p1.addOrReplaceChild("cube_r8", CubeListBuilder.create().texOffs(32, 0).addBox(-4.0F, -9.0F, -2.0F, 4.0F, 9.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-2.0F, 0.0F, -4.0F, 0.2502F, 0.0779F, -0.2956F));
        PartDefinition p10 = p1.addOrReplaceChild("cube_r9", CubeListBuilder.create().texOffs(0, 30).addBox(0.0F, -12.0F, -4.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -2.0F, 0.3054F, 0.0F, 0.2182F));
        return LayerDefinition.create(meshdefinition, 64, 64);
    }

    private static LayerDefinition layer_eagle_missile() {
        MeshDefinition meshdefinition = new MeshDefinition();
        PartDefinition partdefinition = meshdefinition.getRoot();
        // Heavy tail-finned orbital warhead (aligned nose-forward along local +Z / -Y per projectile renderer)
        PartDefinition warhead = partdefinition.addOrReplaceChild("warhead",
                CubeListBuilder.create()
                        // Main gilded warhead core [0..16, 0..12]
                        .texOffs(0, 0).addBox(-2.0F, -5.0F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(0.0F))
                        // Glowing nose cone tip [16..28, 0..6]
                        .texOffs(16, 0).addBox(-1.5F, -8.0F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                        // Glowing thruster nozzle [16..28, 6..12]
                        .texOffs(16, 6).addBox(-1.5F, 3.0F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
                        // Golden stabilizer collar [0..20, 12..19]
                        .texOffs(0, 12).addBox(-2.5F, -1.0F, -2.5F, 5.0F, 2.0F, 5.0F, new CubeDeformation(0.0F))
                        // Cruciform tail fin A [0..20, 19..24]
                        .texOffs(0, 19).addBox(-4.5F, 1.5F, -0.5F, 9.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -1.5708F, 0.0F, 0.0F));
        // Cruciform tail fin B rotated 90 deg around missile axis (shares UV [0..20, 19..24])
        warhead.addOrReplaceChild("fin_cross",
                CubeListBuilder.create()
                        .texOffs(0, 19).addBox(-4.5F, 1.5F, -0.5F, 9.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 1.5708F, 0.0F));
        return LayerDefinition.create(meshdefinition, 32, 32);
    }

}
