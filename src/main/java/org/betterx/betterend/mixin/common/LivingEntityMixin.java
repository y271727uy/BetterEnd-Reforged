package org.betterx.betterend.mixin.common;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Collection;

@Mixin(value = LivingEntity.class, priority = 200)
public abstract class LivingEntityMixin extends Entity {

    public LivingEntityMixin(EntityType<?> entityType, Level level) {
        super(entityType, level);
    }


    @Unique
    private Entity be_lastAttacker;
    @Unique
    private boolean be_processingDamageKnockback;

    @Inject(method = "hurt", at = @At("HEAD"))
    public void be_hurt(DamageSource source, float amount, CallbackInfoReturnable<Boolean> info) {
        this.be_lastAttacker = source.getEntity();
        this.be_processingDamageKnockback = true;
    }

    @Inject(method = "hurt", at = @At("RETURN"))
    public void be_hurtReturn(DamageSource source, float amount, CallbackInfoReturnable<Boolean> info) {
        this.be_processingDamageKnockback = false;
        this.be_lastAttacker = null;
    }

    @ModifyVariable(method = "knockback", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private double be_increaseKnockback(double value) {
        if (be_processingDamageKnockback && be_lastAttacker instanceof LivingEntity attacker) {
            value += this.be_getKnockback(attacker.getMainHandItem().getItem());
        }
        return value;
    }

    @Unique
    private double be_getKnockback(Item tool) {
        if (tool == null) return 0.0D;
        Collection<AttributeModifier> modifiers = tool.getDefaultAttributeModifiers(EquipmentSlot.MAINHAND)
                                                      .get(Attributes.ATTACK_KNOCKBACK);
        if (modifiers.size() > 0) {
            return modifiers.iterator().next().getAmount();
        }
        return 0.0D;
    }
}
