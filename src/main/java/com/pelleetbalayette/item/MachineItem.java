package com.pelleetbalayette.item;

import com.pelleetbalayette.PelleEtBalayette;
import com.pelleetbalayette.entite.BalayeuseEntity;
import com.pelleetbalayette.entite.MoutonEntity;
import com.pelleetbalayette.entite.RobotEntity;
import com.pelleetbalayette.entite.Teintable;
import com.pelleetbalayette.platform.Compat;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Pose le robot, la balayeuse ou la mascotte sur le sol visé, avec sa couleur et son nom. */
public class MachineItem extends Item {

    private final String nom;
    private final String[] infos;

    public MachineItem(Properties properties, String nom, String... infos) {
        super(properties);
        this.nom = nom;
        this.infos = infos;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        if (player == null || context.getClickedFace() != Direction.UP) return InteractionResult.PASS;
        if (!player.mayUseItemAt(context.getClickedPos().above(), Direction.UP, context.getItemInHand())) return InteractionResult.FAIL;

        Vec3 at = context.getClickLocation();
        Mob machine = switch (nom) {
            case "robot" -> new RobotEntity(PelleEtBalayette.ROBOT_TYPE.get(), level);
            case "mouton" -> new MoutonEntity(PelleEtBalayette.MOUTON_TYPE.get(), level);
            default -> new BalayeuseEntity(PelleEtBalayette.BALAYEUSE_TYPE.get(), level);
        };
        // Le robot se pose au centre de la case : sa base est un bloc précis.
        double x = nom.equals("robot") ? context.getClickedPos().getX() + 0.5 : at.x;
        double z = nom.equals("robot") ? context.getClickedPos().getZ() + 0.5 : at.z;
        machine.setPos(x, at.y, z);
        // Pas la place (mur, autre machine) : on ne pose rien plutôt que de coincer l'engin.
        if (!level.noCollision(machine, machine.getBoundingBox())) return InteractionResult.FAIL;

        if (!level.isClientSide()) {
            float yaw = player.getYRot();
            machine.setYRot(yaw);
            machine.yRotO = yaw;
            machine.setYBodyRot(yaw);
            machine.setYHeadRot(yaw);
            if (machine instanceof RobotEntity robot) robot.definirBase(machine.blockPosition());
            if (machine instanceof MoutonEntity mouton) mouton.adopter(player);
            if (Compat.color(context.getItemInHand()) >= 0) ((Teintable) machine).couleur(Compat.color(context.getItemInHand()));
            if (Compat.customName(context.getItemInHand()) != null) machine.setCustomName(Compat.customName(context.getItemInHand()));
            level.addFreshEntity(machine);
            level.playSound(null, x, at.y, z, nom.equals("mouton") ? PelleEtBalayette.SON_COUINE.get() : SoundEvents.METAL_PLACE, SoundSource.BLOCKS, 0.8f, 1.1f);
            if (!player.getAbilities().instabuild) context.getItemInHand().shrink(1);
        }
        return InteractionResult.SUCCESS;
    }

    //#if mc26
    //$$ @Override
    //$$ public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> out, TooltipFlag flag) {
    //$$     InfoItem.lignes(out, "item.pelle_et_balayette." + nom + ".", infos);
    //$$ }
    //#elif mc1201
    //$$ @Override
    //$$ public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
    //$$     InfoItem.lignes(lines::add, "item.pelle_et_balayette." + nom + ".", infos);
    //$$ }
    //#else
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        InfoItem.lignes(lines::add, "item.pelle_et_balayette." + nom + ".", infos);
    }
    //#endif
}
