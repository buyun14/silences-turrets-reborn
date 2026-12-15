package com.silenceturrets.item;

import com.silenceturrets.api.ITurretModule;
import com.silenceturrets.api.TurretStatsBuilder;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/**
 * Composable turret chip / counter item implementing ITurretModule.
 */
public class TurretModuleItem extends Item implements ITurretModule {
    private final SlotKind slotKind;
    private final Consumer<TurretStatsBuilder> modifier;
    private final boolean rechargeableShield;

    public TurretModuleItem(SlotKind slotKind, Consumer<TurretStatsBuilder> modifier, boolean rechargeableShield, Properties properties) {
        super(rechargeableShield ? properties.stacksTo(1).durability(60) : properties.stacksTo(16));
        this.slotKind = slotKind;
        this.modifier = modifier;
        this.rechargeableShield = rechargeableShield;
    }

    @Override
    public SlotKind slotKind() {
        return slotKind;
    }

    @Override
    public void applyModifiers(ItemStack stack, TurretStatsBuilder builder) {
        modifier.accept(builder);
    }

    @Override
    public void onTurretTick(ServerLevel level, BaseTurretEntity turret, ItemStack stack) {
        if (rechargeableShield && stack.isDamageableItem() && stack.getDamageValue() > 0 && turret.tickCount % 40 == 0) {
            stack.setDamageValue(Math.max(0, stack.getDamageValue() - 1));
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        TurretStatsBuilder probe = new TurretStatsBuilder();
        applyModifiers(stack, probe);
        tooltip.accept(Component.translatable(slotKind == SlotKind.COUNTER
                ? "tooltip.silence_turrets.slot.counter"
                : "tooltip.silence_turrets.slot.chip").withStyle(ChatFormatting.YELLOW));
        for (String line : describeModifiers(probe)) {
            tooltip.accept(Component.literal(line).withStyle(ChatFormatting.AQUA));
        }
    }

    public static List<String> describeModifiers(TurretStatsBuilder b) {
        List<String> lines = new ArrayList<>();
        if (Math.abs(b.additiveDamage) > 1.0E-4) lines.add(String.format("DMG %+.0f%%", b.additiveDamage * 100.0));
        if (Math.abs(b.multDamage - 1.0) > 1.0E-4) lines.add(String.format("Final DMG x%.2f", b.multDamage));
        if (Math.abs(b.additiveSpeed) > 1.0E-4) lines.add(String.format("SPD %+.0f%%", b.additiveSpeed * 100.0));
        if (Math.abs(b.multSpeed - 1.0) > 1.0E-4) lines.add(String.format("Final SPD x%.2f", b.multSpeed));
        if (b.protectionPercent > 0.0) lines.add(String.format("Protection +%.0f%%", b.protectionPercent * 100.0));
        if (b.bonusRange != 0.0) lines.add(String.format("Range %+.1f", b.bonusRange));
        if (b.bonusKnockback != 0) lines.add(String.format("Knockback +%d", b.bonusKnockback));
        if (b.pierce != 0) lines.add(String.format("Pierce +%d", b.pierce));
        if (b.burstShots > 1) lines.add(String.format("Burst +%d", b.burstShots - 1));
        if (b.multishot) lines.add("Multishot (+2 Volley / Inferno +2 Beams)");
        if (b.spreadDegrees > 0.0F) lines.add(String.format("Spread +%.0f deg", b.spreadDegrees));
        if (b.lifesteal > 0.0) lines.add(String.format("Lifesteal +%.1f HP", b.lifesteal));
        if (b.explosiveRatio > 0.0) lines.add(String.format("Explosive Splash +%.0f%%", b.explosiveRatio * 100.0));
        if (b.energyShield) lines.add("Rechargeable Energy Shield");
        if (b.cryoInferno) lines.add("Converts Inferno/Eagle -> Cryo / Glacial!");
        if (b.arcanePrism) lines.add("Amethyst -> Arcane Polymorph & 7.5m Recall Warp!");
        if (b.thermalCore) lines.add("Ice -> Steam Mortar | Firework -> Cluster Napalm!");
        if (b.swarmHive) lines.add("Hurricane/Dart -> Homing Swarm | Soul -> Double Splash Souls!");
        if (b.fireSeconds > 0) lines.add("Ignites target (" + b.fireSeconds + "s)");
        if (b.dryIceLevel > 0) lines.add("Cryo Chill / Hypothermia (Lv." + b.dryIceLevel + ")");
        if (b.lightningChainCount > 0) lines.add("Lightning Chain +" + b.lightningChainCount);
        if (b.paralysisBonus > 0.0) lines.add(String.format("Paralysis +%.0f%%", b.paralysisBonus * 100.0));
        if (b.acidRampBonus > 0.0 || b.acidCapBonus > 0.0) {
            lines.add(String.format("Acid Ramp +%.0f%% / Cap +%.0f%%", b.acidRampBonus * 100.0, b.acidCapBonus * 100.0));
        }
        if (b.plagueLevel > 0) lines.add("Plague Spread Lv." + b.plagueLevel);
        if (b.largeFireworksBonus > 0.0) lines.add(String.format("Large Fireworks +%.1f", b.largeFireworksBonus));
        if (b.spikeDamage > 0.0) lines.add(String.format("Thorns %.0f DMG", b.spikeDamage));
        if (b.slimeKnockback > 0) lines.add("Slime Knockback +" + b.slimeKnockback);
        if (b.killMultiplier > 0) lines.add("Kill Counter x" + b.killMultiplier);
        if (b.techDropMultiplier > 1.0) lines.add(String.format("Tech Shard Drops x%.1f", b.techDropMultiplier));
        if (b.drivingCore3Count > 0) lines.add("Black Hole Synergy (+0.5 HP/s & +40% pull)");
        return lines;
    }
}
