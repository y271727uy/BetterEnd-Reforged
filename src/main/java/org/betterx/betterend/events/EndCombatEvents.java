package org.betterx.betterend.events;

import org.betterx.betterend.BetterEnd;
import org.betterx.betterend.effects.EndStatusEffects;
import org.betterx.betterend.registry.EndAttributes;
import org.betterx.betterend.registry.EndEnchantments;

import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.event.entity.living.EnderManAngerEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = BetterEnd.MOD_ID)
public final class EndCombatEvents {
    private EndCombatEvents() {
    }

    @SubscribeEvent
    public static void onEnderManAnger(EnderManAngerEvent event) {
        var player = event.getPlayer();
        if (player.isCreative() || player.hasEffect(EndStatusEffects.END_VEIL)
                || EnchantmentHelper.getItemEnchantmentLevel(
                        EndEnchantments.END_VEIL, player.getItemBySlot(EquipmentSlot.HEAD)
                ) > 0) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onEffectApplicable(MobEffectEvent.Applicable event) {
        if (event.getEffectInstance().getEffect() != MobEffects.BLINDNESS) return;
        var resistance = event.getEntity().getAttribute(EndAttributes.BLINDNESS_RESISTANCE);
        if (resistance != null && resistance.getValue() > 0.0) {
            event.setResult(Event.Result.DENY);
        }
    }
}
