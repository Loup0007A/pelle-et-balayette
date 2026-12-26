package com.pelleetbalayette.sol;

import com.pelleetbalayette.PelleEtBalayette;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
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

    public void bruit(Level level, Vec3 at, float volume) {
        level.playSound(null, at.x, at.y, at.z, type.son.get(), SoundSource.PLAYERS, volume, 0.94f + level.getRandom().nextFloat() * 0.12f);
    }

    /** Miettes du bloc balayé, soulevées au ras du sol. */
    public void miettes(ServerLevel level, Vec3 at, int nombre) {
        if (lisse) return;
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), at.x, pos.getY() + 1.08, at.z, nombre, 0.22, 0.03, 0.22, 0.03);
    }
}
