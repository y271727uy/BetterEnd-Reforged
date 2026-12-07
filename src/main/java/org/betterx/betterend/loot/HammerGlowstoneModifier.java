package org.betterx.betterend.loot;

import org.betterx.bclib.util.MHelper;
import org.betterx.betterend.BetterEnd;
import org.betterx.betterend.item.tool.EndHammerItem;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;

/**
 * Glowstone broken with an End hammer (without silk touch) drops 3-4 dust instead of the vanilla
 * amount. Which loot table this applies to is decided by the conditions in
 * {@code data/betterend/loot_modifiers/hammer_glowstone.json}.
 */
public class HammerGlowstoneModifier extends LootModifier {
    public static final Codec<HammerGlowstoneModifier> CODEC = RecordCodecBuilder.create(
            instance -> codecStart(instance).apply(instance, HammerGlowstoneModifier::new)
    );

    private static final int MIN_DUST = 3;
    private static final int MAX_DUST = 4;

    public HammerGlowstoneModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    public static void onRegister(RegisterEvent event) {
        event.register(
                ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS,
                helper -> helper.register(BetterEnd.makeID("hammer_glowstone"), CODEC)
        );
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
        ItemStack tool = context.getParamOrNull(LootContextParams.TOOL);
        if (tool == null || !(tool.getItem() instanceof EndHammerItem)) {
            return generatedLoot;
        }
        if (EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SILK_TOUCH, tool) > 0) {
            return generatedLoot;
        }

        int min = MIN_DUST;
        int fortune = EnchantmentHelper.getItemEnchantmentLevel(Enchantments.BLOCK_FORTUNE, tool);
        if (fortune > 0) {
            // Only max-level fortune guarantees the full amount.
            min = Mth.clamp(min + fortune / Enchantments.BLOCK_FORTUNE.getMaxLevel(), MIN_DUST, MAX_DUST);
        }
        int count = min == MAX_DUST ? MAX_DUST : MHelper.randRange(min, MAX_DUST, context.getLevel().getRandom());

        generatedLoot.clear();
        generatedLoot.add(new ItemStack(Items.GLOWSTONE_DUST, count));
        return generatedLoot;
    }

    @Override
    public Codec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}
