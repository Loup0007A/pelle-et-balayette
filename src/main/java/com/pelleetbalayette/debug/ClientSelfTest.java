package com.pelleetbalayette.debug;

import com.pelleetbalayette.PelleEtBalayette;
import com.pelleetbalayette.platform.Compat;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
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
 * balaie, ramasse, vide dans un coffre, et prend des captures d'écran.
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

    private static Minecraft mc() {
        return Minecraft.getInstance();
    }

    private static void step(int wait, Runnable action) {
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

    private static void shot(String name) {
        Minecraft mc = mc();
        //#if mc26
        //$$ mc.gui.toastManager().clear();
        //$$ Screenshot.grab(mc.gameDirectory, name + ".png", mc.gameRenderer.mainRenderTarget(), 1, c -> {});
        //#else
        mc.getToasts().clear();
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), c -> {});
        //#endif
    }

    private static void open(net.minecraft.client.gui.screens.Screen screen) {
        //#if mc26
        //$$ mc().gui.setScreen(screen);
        //#else
        mc().setScreen(screen);
        //#endif
    }

    private static void select(int slot) {
        //#if mc26
        //$$ mc().player.getInventory().setSelectedSlot(slot);
        //#else
        mc().player.getInventory().selected = slot;
        //#endif
    }

    private static void look(float yaw, float pitch) {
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
        step(20, () -> { shot("07_inventaire"); open(null); });
        step(10, () -> { look(72, 35); mc().options.keyShift.setDown(true); });
        step(15, () -> {
            BlockPos chest = new BlockPos(-3, -60, 1);
            mc().gameMode.useItemOn(mc().player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(chest).add(0, 0.4, 0), Direction.UP, chest, false));
        });
        step(30, () -> {
            check(Compat.contents(held()).isEmpty(), "pelle vidée dans le coffre");
            mc().options.keyShift.setDown(false);
            shot("08_coffre");
        });
        step(10, () -> {
            look(0, 10);
            mc().options.setCameraType(CameraType.THIRD_PERSON_FRONT);
        });
        step(30, () -> shot("09_vue_de_face_pelle"));
        step(2, () -> select(0));
        step(20, () -> shot("10_vue_de_face_balayette"));
        step(30, () -> {
            PelleEtBalayette.LOGGER.info("[CLIENTTEST] RESULT: {}", failures == 0 ? "OK" : "ÉCHEC (" + failures + ")");
            mc().stop();
        });
    }

    private static void tick() {
        if (!ENABLED || mc().player == null || mc().level == null) return;
        if (!built) {
            if (++inGame < 200) return;
            build();
        }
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
