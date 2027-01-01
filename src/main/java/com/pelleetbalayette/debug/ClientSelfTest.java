package com.pelleetbalayette.debug;

import com.pelleetbalayette.PelleEtBalayette;
import com.pelleetbalayette.client.ClientEvents;
import com.pelleetbalayette.entite.BalayeuseEntity;
import com.pelleetbalayette.entite.MoutonEntity;
import com.pelleetbalayette.entite.RobotEntity;
import com.pelleetbalayette.manuel.EcranManuel;
import com.pelleetbalayette.platform.Compat;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/**
 * Test en jeu côté client (CI uniquement, -Dpelleetbalayette.clienttest=true) :
 * chaque outil est utilisé pour de vrai, vérifié et photographié.
 */
//#if !mc26
@Mod.EventBusSubscriber(modid = PelleEtBalayette.MOD_ID, value = Dist.CLIENT)
//#endif
public final class ClientSelfTest {

    private ClientSelfTest() {}

    private static final boolean ENABLED = Boolean.getBoolean("pelleetbalayette.clienttest");

    private record Step(int delay, Runnable action) {}

    private static final Deque<Step> STEPS = new ArrayDeque<>();
    private static boolean built;
    private static int inGame, waited, failures;
    private static double spreadBefore;

    static Minecraft mc() {
        return Minecraft.getInstance();
    }

    static void step(int wait, Runnable action) {
        STEPS.add(new Step(wait, action));
    }

    private static void check(boolean ok, String what) {
        if (ok) {
            PelleEtBalayette.LOGGER.info("[CLIENTTEST] ok : {}", what);
        } else {
            failures++;
            PelleEtBalayette.LOGGER.error("[CLIENTTEST] ÉCHEC : {}", what);
        }
    }

    static void shot(String name) {
        Minecraft mc = mc();
        //#if mc26
        //$$ mc.gui.toastManager().clear();
        //$$ Screenshot.grab(mc.gameDirectory, name + ".png", mc.gameRenderer.mainRenderTarget(), 1, c -> {});
        //#else
        mc.getToasts().clear();
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), c -> {});
        //#endif
    }

    static void open(Screen screen) {
        //#if mc26
        //$$ mc().gui.setScreen(screen);
        //#else
        mc().setScreen(screen);
        //#endif
    }

    static void select(int slot) {
        //#if mc26
        //$$ mc().player.getInventory().setSelectedSlot(slot);
        //#else
        mc().player.getInventory().selected = slot;
        //#endif
    }

    static void look(float yaw, float pitch) {
        mc().player.setYRot(yaw);
        mc().player.setXRot(pitch);
    }

    private static List<ItemEntity> items() {
        return mc().level.getEntitiesOfClass(ItemEntity.class, mc().player.getBoundingBox().inflate(10));
    }

    /** Écart moyen des objets à leur centre : petit quand ils sont en tas. */
    private static double spread() {
        List<ItemEntity> items = items();
        if (items.isEmpty()) return 0;
        double x = 0, z = 0, sum = 0;
        for (ItemEntity e : items) { x += e.getX(); z += e.getZ(); }
        x /= items.size();
        z /= items.size();
        for (ItemEntity e : items) sum += Math.hypot(e.getX() - x, e.getZ() - z);
        return sum / items.size();
    }

    private static ItemStack held() {
        return mc().player.getMainHandItem();
    }

    private static void use() {
        mc().gameMode.useItem(mc().player, InteractionHand.MAIN_HAND);
    }

    private static void build() {
        built = true;
        if (Boolean.getBoolean("pelleetbalayette.vitrine")) {
            Vitrine.tourner();
            return;
        }
        step(1, () -> { select(0); look(0, 8); });
        step(60, () -> {
            check(held().getItem() == PelleEtBalayette.BALAYETTE.get(), "balayette en main");
            shot("01_cadres_et_objets");
        });
        step(5, () -> look(0, 35));
        step(30, () -> {
            spreadBefore = spread();
            check(items().size() == 8, "8 objets au sol (" + items().size() + ")");
            shot("02_balayette_en_main");
        });
        step(2, ClientSelfTest::use);
        step(6, () -> shot("03_coup_de_balayette"));
        step(50, () -> {
            double after = spread();
            check(after < spreadBefore * 0.6, "objets rassemblés (" + spreadBefore + " -> " + after + ")");
            shot("04_le_tas");
            select(1);
        });
        step(20, () -> shot("05_pelle_en_main"));
        step(2, ClientSelfTest::use);
        step(30, () -> {
            int n = Compat.contents(held()).size();
            check(n > 0, "la pelle a ramassé (" + n + " piles)");
            shot("06_pelle_remplie");
            open(new InventoryScreen(mc().player));
        });
        step(20, () -> {
            shot("07_inventaire");
            ClientEvents.simuler = true;
        });
        // La touche Avancer maintenue sur l'infobulle ouvre le mode d'emploi.
        for (int i = 0; i < 14; i++) step(1, () -> { if (!(ecran() instanceof EcranManuel)) Screen.getTooltipFromItem(mc(), held()); });
        step(2, () -> {
            ClientEvents.simuler = false;
            check(ecran() instanceof EcranManuel, "la touche ouvre le mode d'emploi");
        });
        String[] scenes = {"balayette", "pelle", "lisseuse", "poubelle", "robot", "balayeuse", "mouton"};
        float[] instants = {292, 262, 232, 215, 325, 190, 366};
        for (int i = 0; i < scenes.length; i++) {
            String scene = scenes[i];
            float instant = instants[i];
            step(3, () -> { if (ecran() instanceof EcranManuel m) m.figer(scene, instant); });
            step(8, () -> shot("1" + java.util.List.of(scenes).indexOf(scene) + "_manuel_" + scene));
        }
        step(3, () -> {
            if (!(ecran() instanceof EcranManuel m)) return;
            m.figer("pelle", 0);
            m.touche(com.mojang.blaze3d.platform.InputConstants.KEY_RIGHT);
            check(m.position().equals("pelle/2"), "flèche droite : étape suivante (" + m.position() + ")");
            m.touche(com.mojang.blaze3d.platform.InputConstants.KEY_DOWN);
            check(m.position().equals("lisseuse/1"), "flèche bas : chapitre suivant (" + m.position() + ")");
            check(com.pelleetbalayette.platform.Reglages.SERVEUR.isLoaded(), "réglages du serveur reçus");
        });
        //#if neoforge
        //$$ step(3, () -> open(new net.neoforged.neoforge.client.gui.ConfigurationScreen(
        //$$     net.neoforged.fml.ModList.get().getModContainerById(PelleEtBalayette.MOD_ID).orElseThrow(), null)));
        //$$ step(8, () -> shot("18_reglages"));
        //#endif
        step(3, () -> open(null));

        // Pelle dans le coffre
        step(10, () -> { look(72, 35); mc().options.keyShift.setDown(true); });
        step(15, () -> cliquer(new BlockPos(-3, -60, 1)));
        step(30, () -> {
            check(Compat.contents(held()).isEmpty(), "pelle vidée dans le coffre");
            mc().options.keyShift.setDown(false);
            shot("20_coffre");
            commande("tp @s 0.5 -60 -2.5 0 35");
        });
        // … puis dans la poubelle, couvercle ouvert
        step(15, () -> { for (int i = 0; i < 4; i++) objet(new String[]{"apple", "bread", "coal", "stick"}[i], 0.2 + i * 0.2, -0.7); });
        step(30, ClientSelfTest::use);
        step(20, () -> {
            check(Compat.contents(held()).size() >= 4, "pelle remplie à nouveau");
            commande("tp @s 0.5 -60 0.5 -72 30");
        });
        step(10, () -> mc().options.keyShift.setDown(true));
        step(10, () -> cliquer(new BlockPos(3, -60, 1)));
        step(9, () -> {
            shot("21_poubelle_ouverte");
            mc().options.keyShift.setDown(false);
        });
        step(30, () -> {
            check(Compat.contents(held()).isEmpty(), "pelle vidée dans la poubelle");
            shot("22_poubelle_fermee");
        });

        // Lisseuse
        step(2, () -> { select(2); commande("tp @s -5.5 -60 -3.5 0 58"); });
        step(20, () -> { shot("23_lisseuse_en_main"); mc().options.keyUse.setDown(true); });
        step(24, () -> shot("24_lisseuse_geste"));
        step(30, () -> {
            mc().options.keyUse.setDown(false);
            int n = 0;
            for (BlockPos p : BlockPos.betweenClosed(new BlockPos(-9, -60, -6), new BlockPos(-2, -60, 2))) {
                if (mc().level.getBlockState(p).is(PelleEtBalayette.SOL_LISSE.get())) n++;
            }
            check(n >= 9, "sol lissé (" + n + " cases)");
        });
        step(20, () -> shot("25_sol_lisse"));

        // Balayage continu sur de la laine : poussière
        step(2, () -> { select(0); commande("fill 5 -61 -7 11 -61 -1 red_wool"); commande("tp @s 8.5 -60 -5.5 0 35"); });
        step(20, () -> { poussiereVue = false; mc().options.keyUse.setDown(true); });
        step(33, () -> shot("26_balayette_geste_a"));
        step(5, () -> shot("27_balayette_geste_b"));
        step(110, () -> {
            check(mc().player.isUsingItem(), "le balayage continue tant qu'on maintient le clic");
            mc().options.keyUse.setDown(false);
            check(poussiereVue, "poussière décollée de la laine");
            shot("28_poussiere");
        });

        // Vue de face, objets en main
        step(5, () -> { look(0, 10); camera(CameraType.THIRD_PERSON_FRONT); mc().options.keyUse.setDown(true); });
        step(26, () -> { shot("29_face_balayage"); mc().options.keyUse.setDown(false); select(1); });
        step(20, () -> { shot("30_face_pelle"); select(2); });
        step(20, () -> { shot("31_face_lisseuse"); camera(CameraType.FIRST_PERSON); select(8); });

        // Balayeuse
        step(2, () -> {
            commande("tp @s 18.5 -60 4.5 -90 20");
            commande("summon pelle_et_balayette:balayeuse 21.5 -60 4.5 {Rotation:[-90f,0f]}");
            for (int i = 0; i < 8; i++) objet(new String[]{"apple", "bread", "coal", "stick"}[i % 4], 25 + i * 0.6, 3.4 + (i % 3) * 1.1);
        });
        step(30, () -> {
            balayeuse = mc().level.getEntitiesOfClass(BalayeuseEntity.class, mc().player.getBoundingBox().inflate(8)).stream().findFirst().orElse(null);
            check(balayeuse != null, "balayeuse posée");
            shot("32_balayeuse");
            tenir("minecraft:pink_dye");
        });
        step(10, () -> toucher(balayeuse));
        step(10, () -> {
            check(balayeuse.couleur() == 0xF38BAA, "balayeuse repeinte en rose (" + Integer.toHexString(balayeuse.couleur()) + ")");
            shot("32b_balayeuse_rose");
            tenir("minecraft:air");
        });
        step(10, () -> {
            toucher(balayeuse);
        });
        step(15, () -> {
            check(mc().player.getVehicle() == balayeuse && balayeuse != null, "à bord");
            depart = mc().player.position();
            look(-90, 15);
            camera(CameraType.THIRD_PERSON_BACK);
            mc().options.keyUp.setDown(true);
        });
        step(24, () -> shot("33_balayeuse_roule"));
        step(26, () -> {
            double d = mc().player.position().distanceTo(depart);
            check(d > 5, "la balayeuse avance (" + d + " blocs)");
            check(objetsPres(28, 4.5, 5) == 0, "objets avalés (reste " + objetsPres(28, 4.5, 5) + ")");
            capAvant = balayeuse.getYRot();
            mc().options.keyRight.setDown(true);
        });
        step(18, () -> {
            check(Math.abs(balayeuse.getYRot() - capAvant) > 25, "elle tourne (" + (balayeuse.getYRot() - capAvant) + "°)");
            camera(CameraType.THIRD_PERSON_FRONT);
        });
        step(3, () -> {
            shot("34_balayeuse_virage");
            mc().options.keyUp.setDown(false);
            mc().options.keyRight.setDown(false);
        });
        step(20, () -> { camera(CameraType.THIRD_PERSON_BACK); look(balayeuse.getYRot() + 90, 12); });
        step(8, () -> shot("35_conducteur_de_profil"));
        // La touche d'inventaire, à bord, ouvre le bac.
        step(2, () -> {
            check(mc().gameMode.isServerControlledInventory(), "la touche d'inventaire est confiée à la balayeuse");
            mc().player.sendOpenInventory();
        });
        step(15, () -> {
            check(ecran() instanceof net.minecraft.client.gui.screens.inventory.ContainerScreen, "le bac s'ouvre à bord");
            shot("35b_bac_ouvert");
            mc().player.closeContainer();
        });
        step(5, () -> mc().options.keyShift.setDown(true));
        step(12, () -> {
            mc().options.keyShift.setDown(false);
            camera(CameraType.FIRST_PERSON);
            check(mc().player.getVehicle() == null, "descendu");
            check(!mc().player.getBoundingBox().intersects(balayeuse.getBoundingBox()), "descendu à côté, pas dans la machine");
            float cap = (float) Math.toDegrees(Math.atan2(-(balayeuse.getX() - mc().player.getX()), balayeuse.getZ() - mc().player.getZ()));
            look(cap, 25);
        });
        step(15, () -> shot("36_balayeuse_garee"));

        // Robot : coffre collé à sa base
        step(2, () -> {
            commande("setblock -6 -60 11 chest[facing=north]");
            commande("summon pelle_et_balayette:robot -5.5 -60 10.5");
            for (int i = 0; i < 5; i++) objet(new String[]{"apple", "bread", "coal", "stick", "diamond"}[i], -7.5 + i * 1.1, 6.0 + (i % 2) * 0.9);
            commande("tp @s -5.5 -60 1.5 0 22");
        });
        step(30, () -> { shot("37_robot"); robotDepart = objetsPres(-5.5, 7, 5); });
        step(70, () -> shot("37b_robot_en_route"));
        step(230, () -> {
            int reste = objetsPres(-5.5, 7, 5);
            check(robotHaut < -59.5, "le robot est resté au sol (" + robotHaut + ")");
            check(robotDepart >= 4 && reste <= 1, "le robot ramasse (" + robotDepart + " -> " + reste + ")");
            shot("38_robot_au_travail");
        });
        // Il patrouille à vide 15 s, puis rentre se vider : vérifié côté serveur.
        step(700, () -> {
            shot("39_robot_rentre");
            check(objetsPres(-5.5, 7, 5) == 0, "le robot n'a rien laissé (reste " + objetsPres(-5.5, 7, 5) + ")");
            robot = mc().level.getEntitiesOfClass(RobotEntity.class, mc().player.getBoundingBox().inflate(20)).stream().findFirst().orElse(null);
            check(robot != null, "robot toujours là");
            check(robotHaut < -59.5, "le robot n'a grimpé sur rien (" + robotHaut + ")");
            // Un chat apprivoisé, debout, à portée du robot.
            commande("execute at @e[type=pelle_et_balayette:robot,limit=1] run summon cat ~1.5 ~ ~1.5");
        });
        step(5, () -> commande("execute at @e[type=pelle_et_balayette:robot,limit=1] run tp @s ~ ~ ~-4 0 30"));
        step(5, () -> commande("data modify entity @e[type=cat,limit=1] Owner set from entity @s UUID"));
        step(200, () -> {
            check(robot.getFirstPassenger() instanceof Cat, "un chat est monté sur le robot (" + robot.getFirstPassenger() + ")");
            float cap = (float) Math.toDegrees(Math.atan2(-(robot.getX() - mc().player.getX()), robot.getZ() - mc().player.getZ()));
            look(cap, 25);
        });
        step(3, () -> { shot("40_chat_sur_robot"); commande("kill @e[type=cat]"); commande("kill @e[type=pelle_et_balayette:mouton]"); });

        // Mascotte : poser, nourrir jusqu'à l'éternuement, teindre, reprendre
        step(5, () -> { commande("tp @s 0.5 -60 -4.5 180 35"); tenir("pelle_et_balayette:mouton"); });
        step(20, () -> mc().gameMode.useItemOn(mc().player, InteractionHand.MAIN_HAND,
            new BlockHitResult(new Vec3(0.5, -60, -6.5), Direction.UP, new BlockPos(0, -61, -7), false)));
        step(20, () -> {
            mouton = mc().level.getEntitiesOfClass(MoutonEntity.class, mc().player.getBoundingBox().inflate(8)).stream().findFirst().orElse(null);
            check(mouton != null, "mouton de poussière posé");
            tenir("minecraft:light_blue_dye");
        });
        step(10, () -> toucher(mouton));
        step(10, () -> {
            check(mouton.couleur() == 0x3AB3DA, "mouton teint (" + Integer.toHexString(mouton.couleur()) + ")");
            commande("kill @e[type=item]");
            tenir("pelle_et_balayette:poussiere");
        });
        for (int i = 0; i < MoutonEntity.REPAS + 5; i++) {
            boolean premier = i == 0;
            step(premier ? 10 : 4, () -> {
                // Ce qui traînait avant le repas ne compte pas.
                if (premier) trouvaille = false;
                if (!trouvaille) toucher(mouton);
            });
        }
        step(6, () -> shot("41_mouton_eternue"));
        step(12, () -> {
            check(trouvaille, "il a éternué une trouvaille");
            commande("kill @e[type=item]");
        });
        step(5, () -> commande("kill @e[type=item]"));
        step(5, () -> {
            tenir("minecraft:air");
        });
        step(10, () -> toucher(mouton));
        step(12, () -> { check(mouton.assis(), "assis sur demande"); shot("42_mouton_assis"); mc().options.keyShift.setDown(true); });
        step(8, () -> toucher(mouton));
        step(12, () -> {
            mc().options.keyShift.setDown(false);
            check(mouton.isRemoved() && held().getItem() == PelleEtBalayette.MOUTON.get() && Compat.color(held()) == 0x3AB3DA, "repris en main avec sa couleur");
            shot("43_mouton_en_main");
            // Une petite bande livrée à elle-même, qui se dispute la poussière.
            for (int i = 0; i < 4; i++) commande("summon pelle_et_balayette:mouton " + (i - 1) + " -60 -7 {Repas:" + (i == 0 ? 7 : 1) + "}");
            for (int i = 0; i < 10; i++) commande(String.format(java.util.Locale.ROOT, "summon item %.1f -59.8 %.1f {Item:{id:\"pelle_et_balayette:poussiere\",Count:3b,count:3}}", -2 + i % 5 * 1.1, -6.5 + i / 5 * 1.2));
        });
        step(20, () -> boules = boules());
        step(100, () -> shot("44_moutons_a_table"));
        step(200, () -> {
            check(boules >= 8 && boules() < boules / 2, "les moutons mangent seuls (" + boules + " -> " + boules() + ")");
            PelleEtBalayette.LOGGER.info("[CLIENTTEST] RESULT: {}", failures == 0 ? "OK" : "ÉCHEC (" + failures + ")");
        });
        step(5, () -> mc().stop());
    }

    /** Met un objet dans la main (case 9, vide au repos). */
    static void tenir(String id) {
        select(8);
        commande("item replace entity @s hotbar.8 with " + id);
    }

    /** Clic droit sur une entité, comme un vrai joueur. */
    static void toucher(Entity e) {
        if (e == null) return;
        //#if mc26
        //$$ mc().gameMode.interact(mc().player, e, new net.minecraft.world.phys.EntityHitResult(e), InteractionHand.MAIN_HAND);
        //#else
        mc().gameMode.interact(mc().player, e, InteractionHand.MAIN_HAND);
        //#endif
    }

    private static boolean trouvaille;
    /** Vue au moins une fois : un mouton sauvage a pu la manger avant la fin du balayage. */
    private static boolean poussiereVue;
    private static int boules, perdu;

    private static int boules() {
        return items().stream().filter(e -> e.getItem().getItem() == PelleEtBalayette.POUSSIERE.get()).mapToInt(e -> e.getItem().getCount()).sum();
    }

    private static double robotHaut = -60;
    private static RobotEntity robot;
    private static MoutonEntity mouton;
    private static BalayeuseEntity balayeuse;
    private static Vec3 depart = Vec3.ZERO;
    private static float capAvant;
    private static int robotDepart;

    static Screen ecran() {
        //#if mc26
        //$$ return mc().gui.screen();
        //#else
        return mc().screen;
        //#endif
    }

    static void camera(CameraType type) {
        mc().options.setCameraType(type);
    }

    static void commande(String commande) {
        mc().player.connection.sendCommand(commande);
    }

    private static void objet(String nom, double x, double z) {
        commande(String.format(java.util.Locale.ROOT, "summon item %.2f -59.8 %.2f {Item:{id:\"minecraft:%s\",Count:1b,count:1}}", x, z, nom));
    }

    private static int objetsPres(double x, double z, double rayon) {
        return mc().level.getEntitiesOfClass(ItemEntity.class, new net.minecraft.world.phys.AABB(x - rayon, -62, z - rayon, x + rayon, -56, z + rayon)).size();
    }

    private static void cliquer(BlockPos pos) {
        mc().gameMode.useItemOn(mc().player, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.3, 0), Direction.UP, pos, false));
    }

    private static void tick() {
        if (!ENABLED) return;
        if (mc().player == null || mc().level == null) {
            if (built && ++perdu == 100) {
                PelleEtBalayette.LOGGER.error("[CLIENTTEST] RESULT: ÉCHEC (connexion perdue : le serveur est tombé ?)");
                mc().stop();
            }
            return;
        }
        if (!built) {
            if (++inGame < 200) return;
            build();
        }
        for (RobotEntity r : mc().level.getEntitiesOfClass(RobotEntity.class, mc().player.getBoundingBox().inflate(24))) robotHaut = Math.max(robotHaut, r.getY());
        if (mouton != null && !trouvaille) trouvaille = items().stream().anyMatch(e -> e.getItem().getItem() != PelleEtBalayette.POUSSIERE.get());
        poussiereVue |= boules() > 0;
        Step next = STEPS.peek();
        if (next == null || ++waited < next.delay()) return;
        waited = 0;
        STEPS.poll().action().run();
    }

    //#if mc1201
    //$$ @SubscribeEvent
    //$$ public static void onTick(TickEvent.ClientTickEvent event) {
    //$$     if (event.phase == TickEvent.Phase.END) tick();
    //$$ }
    //#else
    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent.Post event) {
        tick();
    }
    //#endif
}
