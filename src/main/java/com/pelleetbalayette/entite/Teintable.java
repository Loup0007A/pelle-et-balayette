package com.pelleetbalayette.entite;

import com.pelleetbalayette.platform.Compat;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Ce qu'on peut repeindre d'un clic avec une teinture. */
public interface Teintable {

    /** Couleur choisie (0xRRGGBB), ou −1 pour celle d'origine. */
    int couleur();

    void couleur(int rgb);

    /** Repeint si le joueur tient une teinture. Renvoie vrai si le clic est consommé. */
    default boolean teindre(Entity self, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        int rgb = Compat.dye(stack);
        if (rgb < 0) return false;
        if (!self.level().isClientSide() && rgb != couleur()) {
            couleur(rgb);
            self.level().playSound(null, self.getX(), self.getY(), self.getZ(), SoundEvents.DYE_USE, SoundSource.PLAYERS, 1f, 1f);
            if (!player.getAbilities().instabuild) stack.shrink(1);
            Compat.award(player, "sur_mesure");
        }
        return true;
    }
}
