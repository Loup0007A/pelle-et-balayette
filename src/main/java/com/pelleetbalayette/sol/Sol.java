package com.pelleetbalayette.sol;

import com.pelleetbalayette.PelleEtBalayette;
import com.pelleetbalayette.platform.Compat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Le morceau de sol qu'on balaie. */
public record Sol(BlockPos pos, BlockState state, TypeSol type, boolean lisse) {

    /** Premier bloc solide sous ce point (jusqu'à deux blocs plus bas), ou null dans le vide. */
    public static Sol sous(Level level, Vec3 at) {
        BlockPos pos = BlockPos.containing(at.x, at.y + 0.3, at.z);
        for (int i = 0; i < 3; i++, pos = pos.below()) {
            BlockState state = level.getBlockState(pos);
            if (!state.getCollisionShape(level, pos).isEmpty()) {
                boolean lisse = level.getBlockState(pos.above()).is(PelleEtBalayette.SOL_LISSE.get());
                return new Sol(pos, state, TypeSol.de(state), lisse);
            }
        }
        return null;
    }

    /** Tire au sort un mouton de poussière. Un sol lissé n'en donne jamais. */
    public boolean poussiere(Level level, float facteur) {
        return !lisse && level.getRandom().nextFloat() < type.chancePoussiere * facteur;
    }

    /** Chance de trouvaille par coup de balai. */
    public static final float CHANCE_TROUVAILLE = 0.02f;

    /** Un petit trésor coincé dans ce sol : le plus souvent rien. La table dépend du type de sol (data/…/balayage). */
    public ItemStack trouvaille(ServerLevel level, Vec3 at, float facteur) {
        if (lisse || level.getRandom().nextFloat() >= CHANCE_TROUVAILLE * facteur) return ItemStack.EMPTY;
        ItemStack found = Compat.loot(level, "balayage/" + type.name().toLowerCase(java.util.Locale.ROOT));
        if (!found.isEmpty()) {
            level.playSound(null, at.x, at.y, at.z, PelleEtBalayette.SON_TROUVAILLE.get(), SoundSource.PLAYERS, 0.7f, 0.95f + level.getRandom().nextFloat() * 0.1f);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, at.x, pos.getY() + 1.25, at.z, 6, 0.25, 0.12, 0.25, 0);
        }
        return found;
    }

    public void bruit(Level level, Vec3 at, float volume) {
        level.playSound(null, at.x, at.y, at.z, type.son.get(), SoundSource.PLAYERS, volume, 0.94f + level.getRandom().nextFloat() * 0.12f);
    }

    /** Miettes du bloc balayé, soulevées au ras du sol. */
    public void miettes(ServerLevel level, Vec3 at, int nombre) {
        if (lisse) return;
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), at.x, pos.getY() + 1.08, at.z, nombre, 0.22, 0.03, 0.22, 0.03);
    }
}
