package org.betterx.bclib.api.v3.bonemeal;

import org.betterx.bclib.BCLib;
import org.betterx.bclib.blocks.FeatureSaplingBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.BonemealEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import org.jetbrains.annotations.ApiStatus;

/**
 * Hooks {@link BonemealAPI} into Forge's bonemeal event. The event is fired for every bonemeal use:
 * by hand, and (with a {@link FakePlayer}) by dispensers and other automation.
 */
@ApiStatus.Internal
@Mod.EventBusSubscriber(modid = BCLib.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BonemealEvents {
    private BonemealEvents() {
    }

    @SubscribeEvent
    public static void onBonemeal(BonemealEvent event) {
        final Level level = event.getLevel();
        final BlockPos pos = event.getPos();
        final BlockState state = event.getBlock();
        final Player player = event.getEntity();
        // Bonemeal applied by hand always grows the feature, automation has to roll for it.
        final boolean byHand = player != null && !(player instanceof FakePlayer);

        // Forge consumes the bonemeal itself once the event result is ALLOW.
        if (BonemealAPI.INSTANCE.hasCustomTarget(state)
                && BonemealAPI.INSTANCE.runSpreaders(event.getStack(), level, pos, byHand, false)) {
            allow(event, byHand);
            return;
        }

        // Creative players grow feature saplings instantly, skipping the growth roll.
        if (byHand
                && player.getAbilities().instabuild
                && level instanceof ServerLevel server
                && state.getBlock() instanceof FeatureSaplingBlock<?, ?> sapling) {
            sapling.performBonemeal(server, level.getRandom(), pos, state);
            allow(event, true);
        }
    }

    private static void allow(BonemealEvent event, boolean byHand) {
        event.setResult(Event.Result.ALLOW);
        if (byHand && !event.getLevel().isClientSide) {
            event.getEntity().gameEvent(GameEvent.ITEM_INTERACT_FINISH);
        }
    }
}
