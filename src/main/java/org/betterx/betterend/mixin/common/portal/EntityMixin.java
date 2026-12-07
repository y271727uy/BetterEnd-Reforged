package org.betterx.betterend.mixin.common.portal;

import org.betterx.betterend.portal.TravelerState;
import org.betterx.betterend.portal.TravelingEntity;

import net.minecraft.world.entity.Entity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public class EntityMixin implements TravelingEntity {
    @Unique
    private TravelerState be_travelerState;

    @Override
    public TravelerState be_getTravelerState() {
        return be_travelerState;
    }

    @Override
    public TravelerState be_getOrCreateTravelerState() {
        TravelerState state = be_travelerState;
        if (state == null) {
            state = TravelerState.init((Entity) (Object) this);
            be_travelerState = state;
        }
        return state;
    }

    @Inject(method = "tick", at = @At("TAIL"))
    void be_tick(CallbackInfo ci) {
        TravelerState state = be_travelerState;
        if (state != null) {
            state.portalTick();
            if (state.isIdle()) {
                be_travelerState = null;
            }
        }
    }
}
