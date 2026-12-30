package com.pelleetbalayette.entite;

import net.minecraft.core.Direction;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.PathFinder;
//#if mc1201
//$$ import net.minecraft.world.level.pathfinder.BlockPathTypes;
//#else
import net.minecraft.world.level.pathfinder.PathType;
//#endif
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;

/** Un robot reste à son étage : il contourne les meubles au lieu de sauter dessus, et ne dévale pas les marches. */
final class NavigationRobot extends GroundPathNavigation {

    NavigationRobot(Mob mob, Level level) {
        super(mob, level);
    }

    @Override
    protected PathFinder createPathFinder(int max) {
        nodeEvaluator = new APlat();
        return new PathFinder(nodeEvaluator, max);
    }

    private static final class APlat extends WalkNodeEvaluator {

        //#if mc1201
        //$$ @Override
        //$$ protected Node findAcceptedNode(int x, int y, int z, int saut, double sol, Direction dir, BlockPathTypes type) {
        //#else
        @Override
        protected Node findAcceptedNode(int x, int y, int z, int saut, double sol, Direction dir, PathType type) {
        //#endif
            Node node = super.findAcceptedNode(x, y, z, 0, sol, dir, type);
            return node != null && node.y < y ? null : node;
        }
    }
}
