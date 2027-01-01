package com.pelleetbalayette.bloc;

import com.pelleetbalayette.PelleEtBalayette;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
//#if mc26
//$$ import net.minecraft.world.level.block.state.properties.EnumProperty;
//#else
import net.minecraft.world.level.block.state.properties.DirectionProperty;
//#endif
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** La poubelle : 27 cases, un couvercle qui bascule (voir PoubelleRenderer). */
public class PoubelleBlock extends BaseEntityBlock {

    //#if mc26
    //$$ public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
    //#else
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    //#endif

    /** Cuve et couvercle fermé, au plus près du modèle. */
    private static final VoxelShape FORME = Block.box(2.4, 0, 2.4, 13.6, 14.2, 13.6);

    //#if mc121
    public static final com.mojang.serialization.MapCodec<PoubelleBlock> CODEC = simpleCodec(PoubelleBlock::new);

    @Override
    protected com.mojang.serialization.MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }
    //#endif

    public PoubelleBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return FORME;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PoubelleBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, PelleEtBalayette.POUBELLE_ENTITE.get(),
            level.isClientSide() ? PoubelleBlockEntity::tickClient : PoubelleBlockEntity::tickServeur);
    }

    private static InteractionResult utiliser(Level level, BlockPos pos, Player player) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof PoubelleBlockEntity poubelle) {
            if (player.isShiftKeyDown()) poubelle.jeter(player);
            else player.openMenu(poubelle);
        }
        return InteractionResult.SUCCESS;
    }

    //#if mc1201
    //$$ @Override
    //$$ public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
    //$$     return utiliser(level, pos, player);
    //$$ }
    //#else
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return utiliser(level, pos, player);
    }
    //#endif

    //#if mc1201
    //$$ /** Le nom donné à l'enclume suit la poubelle. */
    //$$ @Override
    //$$ public void setPlacedBy(Level level, BlockPos pos, BlockState state, net.minecraft.world.entity.LivingEntity placer, net.minecraft.world.item.ItemStack stack) {
    //$$     if (stack.hasCustomHoverName() && level.getBlockEntity(pos) instanceof PoubelleBlockEntity poubelle) poubelle.setCustomName(stack.getHoverName());
    //$$ }
    //#endif

    // ── Comparateur : mesure le remplissage ──

    @Override
    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    //#if mc26
    //$$ @Override
    //$$ protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction dir) {
    //$$     return AbstractContainerMenu.getRedstoneSignalFromBlockEntity(level.getBlockEntity(pos));
    //$$ }
    //$$
    //$$ @Override
    //$$ protected void affectNeighborsAfterRemoval(BlockState state, net.minecraft.server.level.ServerLevel level, BlockPos pos, boolean moved) {
    //$$     net.minecraft.world.Containers.updateNeighboursAfterDestroy(state, level, pos);
    //$$ }
    //#else
    @Override
    public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return AbstractContainerMenu.getRedstoneSignalFromBlockEntity(level.getBlockEntity(pos));
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!state.is(next.getBlock()) && level.getBlockEntity(pos) instanceof PoubelleBlockEntity poubelle) {
            net.minecraft.world.Containers.dropContents(level, pos, poubelle);
            level.updateNeighbourForOutputSignal(pos, this);
        }
        super.onRemove(state, level, pos, next, moved);
    }
    //#endif
}
