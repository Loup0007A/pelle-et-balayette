package com.pelleetbalayette.item;

import com.pelleetbalayette.PelleEtBalayette;
import com.pelleetbalayette.bloc.SolLisseBlock;
import com.pelleetbalayette.platform.Compat;
import com.pelleetbalayette.platform.Reglages;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.ArrayList;
import java.util.List;

/** La lisseuse : maintenue sur le sol, elle vernit peu à peu un carré de 3 × 3. */
public class LisseuseItem extends OutilMaintenu {

    /** Cases traitées à chaque passage. */
    private static final int PAR_GESTE = 3;

    public LisseuseItem(Properties properties) {
        super(properties);
    }

    @Override
    protected List<Component> infobulle() {
        return List.of(Component.translatable("item.pelle_et_balayette.lisseuse.usage"),
            Component.translatable("item.pelle_et_balayette.lisseuse.effet", Reglages.jours()));
    }

    //#if !mc26
    @Override
    public boolean isValidRepairItem(ItemStack outil, ItemStack materiau) {
        return materiau.is(net.minecraft.world.item.Items.HONEYCOMB);
    }
    //#endif

    @Override
    protected void geste(ServerLevel level, Player player, InteractionHand hand, ItemStack stack) {
        if (player.isSpectator()) return;
        HitResult hit = player.pick(5.0, 1f, false);
        if (!(hit instanceof BlockHitResult block) || hit.getType() != HitResult.Type.BLOCK || block.getDirection() != Direction.UP) return;
        BlockPos center = block.getBlockPos();

        List<BlockPos> cases = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-1, 0, -1), center.offset(1, 0, 1))) cases.add(p.immutable());
        cases.sort(java.util.Comparator.comparingDouble(p -> p.distSqr(center)));

        int faites = 0;
        for (BlockPos sol : cases) {
            if (faites == PAR_GESTE) break;
            //#if mc26
            //$$ if (!player.mayInteract(level, sol)) continue;
            //#else
            if (!level.mayInteract(player, sol)) continue;
            //#endif
            if (!player.mayUseItemAt(sol.above(), Direction.UP, stack) || !SolLisseBlock.lisser(level, sol)) continue;
            faites++;
            level.sendParticles(ParticleTypes.WAX_ON, sol.getX() + 0.5, sol.getY() + 1.1, sol.getZ() + 0.5, 2, 0.3, 0.02, 0.3, 0.0);
        }
        level.playSound(null, center.getX() + 0.5, center.getY() + 1.0, center.getZ() + 0.5, PelleEtBalayette.SON_LISSER.get(),
            SoundSource.PLAYERS, faites > 0 ? 0.8f : 0.45f, 0.95f + level.getRandom().nextFloat() * 0.1f);
        if (faites > 0) {
            Compat.wear(stack, player, hand);
            Compat.award(player, "miroir");
        }
    }
}
