package com.silenceturrets.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.silenceturrets.api.TargetMode;
import com.silenceturrets.api.TargetPriority;
import com.silenceturrets.turret.entity.BaseTurretEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/**
 * Lossless turret loadout DataComponent stored on a safely disassembled TurretPlacerItem.
 * Preserves all 4 module/armor slots, tactical targeting mode/priority, special modes, and sugar boost.
 */
public record TurretLoadoutData(
        ItemContainerContents modules,
        int targetMode,
        int targetPriority,
        boolean infernoMulti,
        boolean eagleAlwaysAlert,
        float sugarBoost
) {
    public static final Codec<TurretLoadoutData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ItemContainerContents.CODEC.optionalFieldOf("modules", ItemContainerContents.EMPTY).forGetter(TurretLoadoutData::modules),
            Codec.INT.optionalFieldOf("target_mode", TargetMode.HOSTILE_ONLY.id()).forGetter(TurretLoadoutData::targetMode),
            Codec.INT.optionalFieldOf("target_priority", TargetPriority.CLOSEST.id()).forGetter(TurretLoadoutData::targetPriority),
            Codec.BOOL.optionalFieldOf("inferno_multi", false).forGetter(TurretLoadoutData::infernoMulti),
            Codec.BOOL.optionalFieldOf("eagle_always_alert", false).forGetter(TurretLoadoutData::eagleAlwaysAlert),
            Codec.FLOAT.optionalFieldOf("sugar_boost", 0.0F).forGetter(TurretLoadoutData::sugarBoost)
    ).apply(instance, TurretLoadoutData::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, TurretLoadoutData> STREAM_CODEC = StreamCodec.composite(
            ItemContainerContents.STREAM_CODEC, TurretLoadoutData::modules,
            ByteBufCodecs.VAR_INT, TurretLoadoutData::targetMode,
            ByteBufCodecs.VAR_INT, TurretLoadoutData::targetPriority,
            ByteBufCodecs.BOOL, TurretLoadoutData::infernoMulti,
            ByteBufCodecs.BOOL, TurretLoadoutData::eagleAlwaysAlert,
            ByteBufCodecs.FLOAT, TurretLoadoutData::sugarBoost,
            TurretLoadoutData::new
    );

    public static TurretLoadoutData capture(BaseTurretEntity turret) {
        List<ItemStack> items = new ArrayList<>(BaseTurretEntity.INVENTORY_SIZE);
        for (int i = 0; i < BaseTurretEntity.INVENTORY_SIZE; i++) {
            ItemStack s = turret.getTurretInventory().getItem(i);
            items.add(s.isEmpty() ? ItemStack.EMPTY : s.copy());
        }
        return new TurretLoadoutData(
                ItemContainerContents.fromItems(items),
                turret.getTargetMode().id(),
                turret.getTargetPriority().id(),
                turret.isInfernoMultiMode(),
                turret.isEagleAlwaysAlert(),
                (float) turret.getCandySugarBoost()
        );
    }

    public boolean hasAnyData() {
        return installedModuleCount() > 0
                || targetMode != TargetMode.HOSTILE_ONLY.id()
                || targetPriority != TargetPriority.CLOSEST.id()
                || infernoMulti
                || eagleAlwaysAlert
                || sugarBoost > 0.001F;
    }

    public int installedModuleCount() {
        return (int) modules.nonEmptyItemCopyStream().count();
    }

    public List<ItemStack> copyInstalledModules() {
        return modules.nonEmptyItemCopyStream().toList();
    }

    public void restoreTo(BaseTurretEntity turret) {
        NonNullList<ItemStack> list = NonNullList.withSize(BaseTurretEntity.INVENTORY_SIZE, ItemStack.EMPTY);
        modules.copyInto(list);
        for (int i = 0; i < BaseTurretEntity.INVENTORY_SIZE; i++) {
            turret.getTurretInventory().setItem(i, list.get(i).copy());
        }
        turret.setTargetMode(TargetMode.byId(targetMode));
        turret.setTargetPriority(TargetPriority.byId(targetPriority));
        if (turret.isInfernoTower()) {
            turret.setInfernoMultiMode(infernoMulti);
        }
        if (turret.isEagleArtillery()) {
            turret.setEagleAlwaysAlert(eagleAlwaysAlert);
        }
        if (sugarBoost > 0.0F) {
            turret.setCandySugarBoost(sugarBoost);
        }
    }
}
