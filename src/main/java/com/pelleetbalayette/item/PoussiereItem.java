package com.pelleetbalayette.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** La boule de poussière. */
public class PoussiereItem extends Item {

    public PoussiereItem(Properties properties) {
        super(properties);
    }

    //#if mc26
    //$$ @Override
    //$$ public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> out, TooltipFlag flag) {
    //$$     InfoItem.lignes(out, "item.pelle_et_balayette.poussiere.", "usage", "mouton");
    //$$ }
    //#elif mc1201
    //$$ @Override
    //$$ public void appendHoverText(ItemStack stack, net.minecraft.world.level.Level level, List<Component> lines, TooltipFlag flag) {
    //$$     InfoItem.lignes(lines::add, "item.pelle_et_balayette.poussiere.", "usage", "mouton");
    //$$ }
    //#else
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        InfoItem.lignes(lines::add, "item.pelle_et_balayette.poussiere.", "usage", "mouton");
    }
    //#endif
}
