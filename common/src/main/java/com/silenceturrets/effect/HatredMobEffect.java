package com.silenceturrets.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * Hatred stack marker used by Hellraiser ramp-up beams (+5 per hit -> +amp/2 damage).
 */
public class HatredMobEffect extends MobEffect {
    public HatredMobEffect() {
        super(MobEffectCategory.HARMFUL, 0xFFE63928);
    }
}
