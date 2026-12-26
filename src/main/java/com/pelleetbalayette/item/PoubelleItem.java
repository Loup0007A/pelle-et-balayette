package com.pelleetbalayette.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

import java.util.List;

/** L'objet qui pose la poubelle. */
public class PoubelleItem extends BlockItem {

    public PoubelleItem(Block block, Properties properties) {
        super(block, properties);
    }

    //#if mc26
    //$$ @Override
    //$$ public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> out, TooltipFlag flag) {
    //$$     InfoItem.lignes(out, "block.pelle_et_balayette.poubelle.", "ouvrir", "vider");
    //$$ }
    //#elif mc1201
    //$$ @Override
    //$$ public void appendHoverText(ItemStack stack, net.minecraft.world.level.Level level, List<Component> lines, TooltipFlag flag) {
    //$$     InfoItem.lignes(lines::add, "block.pelle_et_balayette.poubelle.", "ouvrir", "vider");
    //$$ }
    //#else
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        InfoItem.lignes(lines::add, "block.pelle_et_balayette.poubelle.", "ouvrir", "vider");
    }
    //#endif
}
