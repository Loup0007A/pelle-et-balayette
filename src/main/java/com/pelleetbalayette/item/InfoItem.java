package com.pelleetbalayette.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

/** Infobulle grise toute simple, commune aux objets sans comportement particulier. */
final class InfoItem {

    private InfoItem() {}

    static void lignes(Consumer<Component> out, String prefixe, String... cles) {
        for (String cle : cles) out.accept(Component.translatable(prefixe + cle).withStyle(ChatFormatting.GRAY));
    }
}
