package com.pelleetbalayette.bloc;

import com.pelleetbalayette.PelleEtBalayette;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Le vernis laissé par la lisseuse : une pellicule sans épaisseur posée sur le sol.
 * Elle n'a aucune boîte de sélection (on vise, casse et construit à travers) et s'use en trois stades (un par jour, sauf réglage).
 */
public class SolLisseBlock extends Block {

    /** 0 = neuf, 2 = dernier jour. */
    public static final IntegerProperty USURE = IntegerProperty.create("usure", 0, 2);
    /** Environ 10 % de vitesse en plus à la marche ; plus haut, on glisserait sans fin en sautant. */
    public static final float VITESSE = 1.08f;

    public SolLisseBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(USURE, 0));
    }

    /** Peut-on lisser le dessus de ce bloc ? (La glace glisse déjà bien assez.) */
    public static boolean lissable(LevelReader level, BlockPos sol) {
        BlockState state = level.getBlockState(sol);
        return state.isFaceSturdy(level, sol, Direction.UP) && state.getBlock().getFriction() <= 0.61f;
    }

    /** Durée de chacun des trois stades d'usure, en ticks. */
    private static int stade() {
        return com.pelleetbalayette.platform.Reglages.jours() * 24000 / 3;
    }

    /** Lisse ou ravive une case. Renvoie faux s'il n'y avait rien à faire. */
    public static boolean lisser(ServerLevel level, BlockPos sol) {
        BlockPos dessus = sol.above();
        BlockState actuel = level.getBlockState(dessus);
        Block vernis = PelleEtBalayette.SOL_LISSE.get();
        boolean deja = actuel.is(vernis);
        if (deja && actuel.getValue(USURE) == 0) return false;
        if (!deja && !actuel.isAir()) return false;
        if (!lissable(level, sol)) return false;
        level.setBlock(dessus, vernis.defaultBlockState(), 3);
        // Sans cela, l'ancienne échéance resterait en place et le sol ravivé ternirait trop tôt.
        level.getBlockTicks().clearArea(new net.minecraft.world.level.levelgen.structure.BoundingBox(dessus));
        level.scheduleTick(dessus, vernis, stade());
        return true;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(USURE);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int usure = state.getValue(USURE);
        if (usure >= 2) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        } else {
            level.setBlock(pos, state.setValue(USURE, usure + 1), 3);
            level.scheduleTick(pos, this, stade());
        }
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return lissable(level, pos.below());
    }

    //#if mc26
    //$$ @Override
    //$$ protected BlockState updateShape(BlockState state, LevelReader level, net.minecraft.world.level.ScheduledTickAccess ticks, BlockPos pos, Direction dir, BlockPos other, BlockState otherState, RandomSource random) {
    //$$     return dir == Direction.DOWN && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState() : state;
    //$$ }
    //#else
    @Override
    public BlockState updateShape(BlockState state, Direction dir, BlockState otherState, net.minecraft.world.level.LevelAccessor level, BlockPos pos, BlockPos other) {
        return dir == Direction.DOWN && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState() : state;
    }
    //#endif

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }
}
