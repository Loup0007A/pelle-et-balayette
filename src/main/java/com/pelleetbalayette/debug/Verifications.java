package com.pelleetbalayette.debug;

import com.pelleetbalayette.PelleEtBalayette;
import com.pelleetbalayette.bloc.SolLisseBlock;
import com.pelleetbalayette.entite.BalayeuseEntity;
import com.pelleetbalayette.entite.MoutonEntity;
import com.pelleetbalayette.entite.RobotEntity;
import com.pelleetbalayette.item.Conteneurs;
import com.pelleetbalayette.item.Floor;
import com.pelleetbalayette.platform.Compat;
import com.pelleetbalayette.platform.Reglages;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/** Vérifications côté serveur, une par défaut corrigé (CI uniquement, appelées par ServerSelfTest). */
final class Verifications {

    private Verifications() {}

    /** Coin tranquille de la scène. */
    private static final BlockPos ICI = new BlockPos(-8, -60, -6), VERNIS = new BlockPos(-9, -61, 14);

    /** À la connexion : un sol usé, à l'échéance toute proche, qu'on ravive. Il doit être encore neuf à la fin. */
    static void preparer(ServerLevel level) {
        SolLisseBlock.lisser(level, VERNIS);
        level.setBlock(VERNIS.above(), PelleEtBalayette.SOL_LISSE.get().defaultBlockState().setValue(SolLisseBlock.USURE, 1), 3);
        level.getBlockTicks().clearArea(new net.minecraft.world.level.levelgen.structure.BoundingBox(VERNIS.above()));
        level.scheduleTick(VERNIS.above(), PelleEtBalayette.SOL_LISSE.get(), 100);
        SolLisseBlock.lisser(level, VERNIS);
    }

    static void tout(ServerLevel level, ServerPlayer player, BiConsumer<Boolean, String> verifie) {
        verifie.accept(Reglages.SERVEUR.isLoaded(), "réglages chargés");
        var vernis = level.getBlockState(VERNIS.above());
        verifie.accept(vernis.is(PelleEtBalayette.SOL_LISSE.get()) && vernis.getValue(SolLisseBlock.USURE) == 0, "un sol ravivé repart pour sa durée entière (" + vernis + ")");

        // Mur : hors de portée, puis libre.
        RobotEntity robot = robot(level);
        ItemEntity pomme = new ItemEntity(level, ICI.getX() + 2.5, ICI.getY(), ICI.getZ() + 0.5, new ItemStack(Items.APPLE, 5));
        level.setBlock(ICI.east(), Blocks.STONE.defaultBlockState(), 3);
        level.setBlock(ICI.east().above(), Blocks.STONE.defaultBlockState(), 3);
        verifie.accept(!Floor.visible(robot, pomme), "un mur protège les objets");
        level.setBlock(ICI.east(), Blocks.AIR.defaultBlockState(), 3);
        level.setBlock(ICI.east().above(), Blocks.AIR.defaultBlockState(), 3);
        verifie.accept(Floor.visible(robot, pomme), "sans mur, l'objet est à portée");

        // Le robot avale, la pelle récupère.
        vider(level);
        level.addFreshEntity(robot);
        level.addFreshEntity(new ItemEntity(level, robot.getX() + 0.3, robot.getY(), robot.getZ(), new ItemStack(Items.APPLE, 5)));
        for (int i = 0; i < 20 && robot.contenu().isEmpty(); i++) robot.tick();
        ItemStack pelle = new ItemStack(PelleEtBalayette.PELLE.get());
        robot.transvaser(player, pelle);
        verifie.accept(robot.contenu().isEmpty() && Compat.contents(pelle).stream().anyMatch(s -> s.is(Items.APPLE)), "la pelle vide le robot (" + Compat.contents(pelle) + ")");

        // Une flèche ne démonte pas, la main si.
        //#if mc26
        //$$ var fleche = new net.minecraft.world.entity.projectile.Arrow(net.minecraft.world.entity.EntityTypes.ARROW, level);
        //#else
        var fleche = new net.minecraft.world.entity.projectile.Arrow(net.minecraft.world.entity.EntityType.ARROW, level);
        //#endif
        frapper(level, robot, level.damageSources().arrow(fleche, player));
        verifie.accept(!robot.isRemoved(), "une flèche ne démonte pas le robot");
        frapper(level, robot, level.damageSources().playerAttack(player));
        verifie.accept(robot.isRemoved(), "un coup démonte le robot");

        // Balayeuse : vue par les entonnoirs, et rien n'est perdu si une commande la détruit.
        vider(level);
        BalayeuseEntity balayeuse = poser(level, new BalayeuseEntity(PelleEtBalayette.BALAYEUSE_TYPE.get(), level));
        level.addFreshEntity(balayeuse);
        verifie.accept(HopperBlockEntity.getContainerAt(level, ICI) == balayeuse, "un entonnoir voit le bac de la balayeuse");
        balayeuse.setItem(0, new ItemStack(Items.APPLE, 7));
        balayeuse.setCustomName(Component.literal("Titine"));
        frapper(level, balayeuse, level.damageSources().genericKill());
        verifie.accept(balayeuse.isRemoved() && auSol(level, Items.APPLE) == 7, "détruite par commande, elle rend son contenu (" + auSol(level, Items.APPLE) + " pommes)");
        verifie.accept(nomme(level, PelleEtBalayette.BALAYEUSE.get()), "et garde son nom");

        // Mouton adopté.
        vider(level);
        MoutonEntity mouton = poser(level, new MoutonEntity(PelleEtBalayette.MOUTON_TYPE.get(), level));
        mouton.adopter(player);
        mouton.setCustomName(Component.literal("Flocon"));
        level.addFreshEntity(mouton);
        frapper(level, mouton, level.damageSources().magic());
        verifie.accept(mouton.isRemoved() && nomme(level, PelleEtBalayette.MOUTON.get()), "un mouton adopté se roule en boule au lieu de mourir");

        // Poubelle : nom, comparateur, interface des autres mods.
        vider(level);
        var serveur = level.getServer();
        serveur.getCommands().performPrefixedCommand(serveur.createCommandSourceStack(),
            "setblock " + ICI.getX() + " " + ICI.getY() + " " + ICI.getZ() + " pelle_et_balayette:poubelle{CustomName:'\"Bac\"'}");
        var be = level.getBlockEntity(ICI);
        verifie.accept(be != null && Compat.rangement(level, ICI, be, Direction.UP), "les tuyaux des autres mods voient la poubelle");
        if (be == null) return;
        int reste = Compat.ranger(level, ICI, be, Direction.UP, new ItemStack(Items.APPLE, 10));
        verifie.accept(reste == 0 && ((Container) be).getItem(0).getCount() == 10, "et peuvent la remplir (reste " + reste + ")");
        List<ItemStack> piles = new ArrayList<>();
        for (int i = 0; i < 13; i++) piles.add(new ItemStack(Items.STONE, 64));
        verifie.accept(Conteneurs.vider(piles, level, ICI, Direction.UP) && piles.isEmpty(), "une pelle aussi");
        var etat = level.getBlockState(ICI);
        //#if mc26
        //$$ int signal = etat.getAnalogOutputSignal(level, ICI, Direction.NORTH);
        //#else
        int signal = etat.getAnalogOutputSignal(level, ICI);
        //#endif
        verifie.accept(signal == 7 || signal == 8, "le comparateur mesure son remplissage (" + signal + ")");
        level.destroyBlock(ICI, true, null, 512);
        verifie.accept(auSol(level, Items.APPLE) == 10 && auSol(level, Items.STONE) == 13 * 64, "cassée, elle rend son contenu");
        verifie.accept(nomme(level, PelleEtBalayette.POUBELLE_ITEM.get()), "et garde son nom");
        vider(level);

        for (var outil : List.of(PelleEtBalayette.BALAYETTE, PelleEtBalayette.LISSEUSE)) {
            ItemStack stack = new ItemStack(outil.get());
            ItemStack materiau = new ItemStack(outil == PelleEtBalayette.BALAYETTE ? Items.WHEAT : Items.HONEYCOMB);
            //#if mc26
            //$$ boolean repare = stack.isValidRepairItem(materiau);
            //#else
            boolean repare = outil.get().isValidRepairItem(stack, materiau);
            //#endif
            boolean enchante = stack.isEnchantable();
            //#if !mc1201
            enchante &= stack.is(net.minecraft.tags.ItemTags.DURABILITY_ENCHANTABLE);
            //#endif
            verifie.accept(repare && enchante, stack + " se répare et s'enchante (" + repare + ", " + enchante + ")");
        }
    }

    private static RobotEntity robot(ServerLevel level) {
        RobotEntity robot = poser(level, new RobotEntity(PelleEtBalayette.ROBOT_TYPE.get(), level));
        robot.definirBase(ICI);
        return robot;
    }

    private static <T extends Mob> T poser(ServerLevel level, T mob) {
        mob.setPos(ICI.getX() + 0.5, ICI.getY(), ICI.getZ() + 0.5);
        return mob;
    }

    private static void frapper(ServerLevel level, LivingEntity cible, DamageSource source) {
        //#if mc26
        //$$ cible.hurtServer(level, source, 100);
        //#else
        cible.hurt(source, 100);
        //#endif
    }

    private static List<ItemEntity> objets(ServerLevel level) {
        return level.getEntitiesOfClass(ItemEntity.class, new AABB(ICI).inflate(3));
    }

    private static void vider(ServerLevel level) {
        objets(level).forEach(ItemEntity::discard);
    }

    private static int auSol(ServerLevel level, Item item) {
        return objets(level).stream().filter(e -> e.getItem().is(item)).mapToInt(e -> e.getItem().getCount()).sum();
    }

    private static boolean nomme(ServerLevel level, Item item) {
        return objets(level).stream().anyMatch(e -> e.getItem().is(item) && Compat.customName(e.getItem()) != null);
    }
}
