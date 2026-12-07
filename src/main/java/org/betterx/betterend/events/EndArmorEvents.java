package org.betterx.betterend.events;

import org.betterx.betterend.BetterEnd;
import org.betterx.betterend.interfaces.MobEffectApplier;
import org.betterx.betterend.item.CrystaliteArmor;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = BetterEnd.MOD_ID)
public final class EndArmorEvents {
    private EndArmorEvents() {
    }

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity owner = event.getEntity();
        if (owner.level().isClientSide()) {
            return;
        }

        // Armor that raised max health may have been taken off since the last tick.
        float maxHealth = owner.getMaxHealth();
        if (owner.getHealth() > maxHealth) {
            owner.setHealth(maxHealth);
        }

        boolean anyCrystalite = false;
        boolean fullCrystaliteSet = true;
        for (ItemStack armorStack : owner.getArmorSlots()) {
            Item armorItem = armorStack.getItem();
            if (armorItem instanceof CrystaliteArmor) {
                anyCrystalite = true;
            } else {
                fullCrystaliteSet = false;
            }
            if (armorItem instanceof MobEffectApplier effectArmor) {
                effectArmor.applyEffect(owner);
            }
        }
        if (anyCrystalite && fullCrystaliteSet) {
            CrystaliteArmor.applySetEffect(owner);
        }
    }
}
