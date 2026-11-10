package org.betterx.betterend.mixin.common;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EnchantmentTableBlock;

import net.minecraftforge.event.ForgeEventFactory;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(EnchantmentMenu.class)
public abstract class EnchantmentMenuMixin extends AbstractContainerMenu {
    @Final
    @Shadow
    private Container enchantSlots;

    @Final
    @Shadow
    private ContainerLevelAccess access;

    @Final
    @Shadow
    private RandomSource random;

    @Final
    @Shadow
    private DataSlot enchantmentSeed;

    @Shadow
    @Final
    public int[] costs;

    @Shadow
    @Final
    public int[] enchantClue;

    @Shadow
    @Final
    public int[] levelClue;

    protected EnchantmentMenuMixin(MenuType<?> type, int syncId) {
        super(type, syncId);
    }

    @Inject(method = "slotsChanged", at = @At("HEAD"), cancellable = true)
    private void be_slotsChanged(Container inventory, CallbackInfo info) {
        if (inventory == this.enchantSlots) {
            ItemStack itemStack = inventory.getItem(0);
            if (!itemStack.isEmpty() && itemStack.isEnchantable()) {
                this.access.execute((world, blockPos) -> {
                    float power = 0;
                    for (BlockPos offset : EnchantmentTableBlock.BOOKSHELF_OFFSETS) {
                        if (be_isBookshelf(world, blockPos, offset)) {
                            BlockPos shelfPos = blockPos.offset(offset);
                            power += world.getBlockState(shelfPos).getEnchantPowerBonus(world, shelfPos);
                        }
                    }

                    random.setSeed(enchantmentSeed.get());

                    int j;
                    for (j = 0; j < 3; ++j) {
                        costs[j] = EnchantmentHelper.getEnchantmentCost(this.random, j, (int) power, itemStack);
                        enchantClue[j] = -1;
                        levelClue[j] = -1;
                        if (costs[j] < j + 1) {
                            costs[j] = 0;
                        }
                        costs[j] = ForgeEventFactory.onEnchantmentLevelSet(
                                world,
                                blockPos,
                                j,
                                (int) power,
                                itemStack,
                                costs[j]
                        );
                    }

                    for (j = 0; j < 3; ++j) {
                        if (this.costs[j] > 0) {
                            List<EnchantmentInstance> list = this.getEnchantmentList(itemStack, j, this.costs[j]);
                            if (list != null && !list.isEmpty()) {
                                EnchantmentInstance enchantmentLevelEntry = list.get(this.random.nextInt(
                                        list.size()));
                                enchantClue[j] = BuiltInRegistries.ENCHANTMENT.getId(enchantmentLevelEntry.enchantment);
                                levelClue[j] = enchantmentLevelEntry.level;
                            }
                        }
                    }

                    broadcastChanges();
                });
            } else {
                for (int i = 0; i < 3; ++i) {
                    costs[i] = 0;
                    enchantClue[i] = -1;
                    levelClue[i] = -1;
                }
            }
            info.cancel();
        }
    }

    @Shadow
    private List<EnchantmentInstance> getEnchantmentList(ItemStack stack, int slot, int level) {
        return null;
    }

    @Unique
    private static boolean be_isBookshelf(Level level, BlockPos tablePos, BlockPos offset) {
        BlockPos shelfPos = tablePos.offset(offset);
        if (level.getBlockState(shelfPos).getEnchantPowerBonus(level, shelfPos) == 0) {
            return false;
        }
        BlockPos between = tablePos.offset(offset.getX() / 2, offset.getY(), offset.getZ() / 2);
        return level.getBlockState(between).is(BlockTags.ENCHANTMENT_POWER_TRANSMITTER);
    }
}
