package com.pelleetbalayette.entite;

import com.pelleetbalayette.PelleEtBalayette;
import com.pelleetbalayette.item.Conteneurs;
import com.pelleetbalayette.item.Floor;
import com.pelleetbalayette.platform.Compat;
import com.pelleetbalayette.sol.Sol;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HasCustomInventoryScreen;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** La balayeuse autoportée : on la conduit, ses brosses avalent tout sur trois blocs de large. */
public class BalayeuseEntity extends Machine implements Container, HasCustomInventoryScreen {

    private static final EntityDataAccessor<Integer> DEGATS = SynchedEntityData.defineId(BalayeuseEntity.class, EntityDataSerializers.INT);

    /** Hauteur des pieds du conducteur : son bassin tombe pile sur l'assise. */
    private static final double SIEGE_Y = 0.165, SIEGE_RECUL = 0.16;

    private final SimpleContainer trappe = new SimpleContainer(27) {
        @Override
        public boolean stillValid(Player player) {
            return BalayeuseEntity.this.isAlive() && player.distanceToSqr(BalayeuseEntity.this) < 64;
        }
    };

    /** Allure du moteur (−0,45 à 1), tenue par le client du conducteur : départ et freinage progressifs. */
    private float allure;
    private Vec3 dernier = Vec3.ZERO;
    private double parcouru;
    private int averti = -100;

    // Client
    public float roue, roueAvant, brosse, brosseAvant, braquage, braquageAvant, phare, phareAvant, regime, secousse;

    public BalayeuseEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributs() {
        return createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.13).add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    @Override
    protected Item objet() {
        return PelleEtBalayette.BALAYEUSE.get();
    }

    @Override
    protected List<ItemStack> contenu() {
        List<ItemStack> out = new ArrayList<>();
        for (int i = 0; i < trappe.getContainerSize(); i++) out.add(trappe.getItem(i));
        return out;
    }

    /** Il faut trois coups rapprochés : un clic malheureux ne démonte pas l'engin. */
    @Override
    protected boolean coup(Player player) {
        if (player.getVehicle() == this) return false;
        entityData.set(DEGATS, entityData.get(DEGATS) + 1);
        playSound(SoundEvents.METAL_HIT, 0.8f, 0.9f);
        return entityData.get(DEGATS) >= 3;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (teindre(this, player, hand)) return InteractionResult.SUCCESS;
        if (!level().isClientSide()) {
            if (player.isShiftKeyDown()) {
                openCustomInventoryScreen(player);
            } else if (!isVehicle()) {
                player.setYRot(getYRot());
                player.startRiding(this);
                Compat.award(player, "permis");
            }
        }
        return InteractionResult.SUCCESS;
    }

    /** Aussi appelé par le jeu quand le conducteur appuie sur la touche d'inventaire. */
    @Override
    public void openCustomInventoryScreen(Player player) {
        if (!level().isClientSide()) player.openMenu(new SimpleMenuProvider((id, inv, p) -> ChestMenu.threeRows(id, inv, trappe), getName()));
    }

    /** Le bac, pour les tuyaux des autres mods. */
    public Container bac() {
        return trappe;
    }

    // ── Bac visible du jeu : un entonnoir placé sous la machine garée le vide, comme un wagonnet à coffre ──

    @Override
    public int getContainerSize() {
        return trappe.getContainerSize();
    }

    @Override
    public boolean isEmpty() {
        return trappe.isEmpty();
    }

    @Override
    public ItemStack getItem(int slot) {
        return trappe.getItem(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int count) {
        return trappe.removeItem(slot, count);
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return trappe.removeItemNoUpdate(slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        trappe.setItem(slot, stack);
    }

    @Override
    public void setChanged() {
        trappe.setChanged();
    }

    @Override
    public boolean stillValid(Player player) {
        return trappe.stillValid(player);
    }

    @Override
    public void clearContent() {
        trappe.clearContent();
    }

    // ── Conduite ──

    @Override
    public LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof Player player ? player : null;
    }

    @Override
    public float maxUpStep() {
        return 1.05f;
    }

    @Override
    protected Vec3 getRiddenInput(Player player, Vec3 input) {
        return new Vec3(0, 0, allure);
    }

    @Override
    protected float getRiddenSpeed(Player player) {
        return (float) getAttributeValue(Attributes.MOVEMENT_SPEED);
    }

    @Override
    protected void tickRidden(Player player, Vec3 input) {
        super.tickRidden(player, input);
        if (Compat.pilots(this)) {
            float gaz = player.zza;
            float cible = gaz > 0 ? 1 : gaz < 0 ? -0.45f : 0;
            // Accélère doucement, freine plus fort.
            float pas = cible == 0 || cible * allure < 0 ? 0.09f : 0.045f;
            allure = Mth.approach(allure, cible, pas);
            // On ne braque qu'en roulant, un peu quand même à l'arrêt pour se dégager d'un mur.
            float prise = Math.max(0.35f, Math.min(1f, Math.abs(allure) * 1.4f)) * (allure < -0.02f ? -1 : 1);
            float virage = -Math.signum(player.xxa) * 4.2f * prise;
            if (virage != 0) {
                setYRot(getYRot() + virage);
                // La vue suit la machine, sans empêcher de regarder ailleurs.
                player.setYRot(player.getYRot() + virage);
            }
        }
        setXRot(0);
        yBodyRot = yHeadRot = getYRot();
    }

    @Override
    protected void positionRider(Entity passenger, Entity.MoveFunction move) {
        if (!hasPassenger(passenger)) return;
        Vec3 f = Floor.forward(getYRot());
        move.accept(passenger, getX() - f.x * SIEGE_RECUL, getY() + SIEGE_Y, getZ() - f.z * SIEGE_RECUL);
    }

    /** On descend sur le côté, jamais à l'intérieur de la machine ni dans un mur. */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        Vec3 f = Floor.forward(getYRot());
        Vec3 gauche = new Vec3(f.z, 0, -f.x);
        for (Vec3 dir : new Vec3[]{gauche, gauche.scale(-1), f.scale(-1), f}) {
            for (double dy : new double[]{0, 1, -1}) {
                // La boîte de collision ne tourne pas avec la machine : en biais, il faut s'écarter davantage.
                double ecart = 1.25 / Math.max(Math.abs(dir.x), Math.abs(dir.z));
                Vec3 at = position().add(dir.scale(ecart)).add(0, dy, 0);
                AABB place = passenger.getBoundingBox().move(at.subtract(passenger.position()));
                if (level().noCollision(passenger, place) && !level().noCollision(passenger, place.move(0, -0.6, 0))) return at;
            }
        }
        return super.getDismountLocationForPassenger(passenger);
    }

    // ── Balayage ──

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel server) {
            if (!isVehicle()) allure = 0;
            if (entityData.get(DEGATS) > 0 && tickCount % 50 == 0) entityData.set(DEGATS, entityData.get(DEGATS) - 1);
            double pas = position().subtract(dernier).horizontalDistance();
            dernier = position();
            if (isVehicle() && getFirstPassenger() instanceof Player player && pas > 0.01 && pas < 4) balayer(server, player, pas);
        }
    }

    private void balayer(ServerLevel server, Player player, double pas) {
        Vec3 f = Floor.forward(getYRot());
        Vec3 nez = position().add(f.scale(0.9));
        AABB zone = new AABB(nez.x - 1.5, getY() - 0.4, nez.z - 1.5, nez.x + 1.5, getY() + 0.9, nez.z + 1.5);
        for (ItemEntity item : server.getEntitiesOfClass(ItemEntity.class, zone)) {
            if (!Floor.prenable(item, player, this)) continue;
            ItemStack stack = item.getItem().copy();
            if (!Conteneurs.poser(trappe, stack)) {
                if (tickCount - averti > 60) {
                    averti = tickCount;
                    Compat.overlay(player, Component.translatable("entity.pelle_et_balayette.balayeuse.plein"));
                }
                continue;
            }
            if (stack.isEmpty()) item.discard();
            else item.setItem(stack);
            playSound(SoundEvents.ITEM_PICKUP, 0.3f, 0.5f);
            Compat.award(player, "coup_de_balai");
        }
        // Un « coup de balai » par bloc et demi parcouru : rouler sur place ne rapporte rien.
        parcouru += pas;
        if (parcouru < 1.5) return;
        parcouru = 0;
        Sol sol = Sol.sous(server, nez);
        if (sol == null) return;
        sol.bruit(server, nez, 0.45f);
        Vec3 cote = new Vec3(-f.z, 0, f.x);
        for (int i = -1; i <= 1; i += 2) sol.miettes(server, nez.add(cote.scale(i * 0.8)), 3);
        if (sol.poussiere(server, 0.7f)) Conteneurs.poser(trappe, new ItemStack(PelleEtBalayette.POUSSIERE.get()));
        ItemStack found = sol.trouvaille(server, nez, 0.7f);
        if (!found.isEmpty()) {
            if (!Conteneurs.poser(trappe, found)) net.minecraft.world.level.block.Block.popResource(server, blockPosition(), found);
            Compat.award(player, "trouvaille");
        }
    }

    // ── Animation ──

    @Override
    public boolean tourne() {
        return isVehicle();
    }

    @Override
    protected void animer() {
        Vec3 f = Floor.forward(getYRot());
        double avance = (getX() - xo) * f.x + (getZ() - zo) * f.z;
        roueAvant = roue;
        // Une roue arrière fait 0,21 bloc de rayon : elle tourne d'autant que la machine avance.
        roue += (float) Math.toDegrees(avance / 0.2125);
        regime += ((isVehicle() ? 1 : 0) - regime) * 0.1f;
        brosseAvant = brosse;
        brosse += regime * 24;
        phareAvant = phare;
        phare += regime * 11;
        braquageAvant = braquage;
        float cible = Mth.clamp(Mth.wrapDegrees(getYRot() - yRotO) * (avance < -0.001 ? -7 : 7), -28, 28);
        braquage += (cible - braquage) * 0.3f;
        secousse = Math.max(0, secousse - 0.1f);
        for (;;) {
            if (brosse > 360) { brosse -= 360; brosseAvant -= 360; }
            else if (phare > 360) { phare -= 360; phareAvant -= 360; }
            else if (roue > 360) { roue -= 360; roueAvant -= 360; }
            else if (roue < -360) { roue += 360; roueAvant += 360; }
            else break;
        }
        if (isVehicle() && tickCount % 5 == 0) {
            // Pot d'échappement
            level().addParticle(net.minecraft.core.particles.ParticleTypes.SMOKE, getX() - f.x * 0.62 - f.z * 0.35, getY() + 1.15, getZ() - f.z * 0.62 + f.x * 0.35, 0, 0.03, 0);
        }
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DEGATS.equals(key) && entityData.get(DEGATS) > 0) secousse = 1;
    }

    // ── Données ──

    private NonNullList<ItemStack> liste() {
        NonNullList<ItemStack> list = NonNullList.withSize(trappe.getContainerSize(), ItemStack.EMPTY);
        for (int i = 0; i < list.size(); i++) list.set(i, trappe.getItem(i));
        return list;
    }

    private void liste(NonNullList<ItemStack> list) {
        for (int i = 0; i < list.size(); i++) trappe.setItem(i, list.get(i));
    }

    //#if mc1201
    //$$ @Override
    //$$ protected void defineSynchedData() {
    //$$     super.defineSynchedData();
    //$$     entityData.define(DEGATS, 0);
    //$$ }
    //$$
    //$$ @Override
    //$$ public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
    //$$     super.addAdditionalSaveData(tag);
    //$$     ContainerHelper.saveAllItems(tag, liste());
    //$$ }
    //$$
    //$$ @Override
    //$$ public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
    //$$     super.readAdditionalSaveData(tag);
    //$$     NonNullList<ItemStack> list = NonNullList.withSize(trappe.getContainerSize(), ItemStack.EMPTY);
    //$$     ContainerHelper.loadAllItems(tag, list);
    //$$     liste(list);
    //$$ }
    //#else
    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DEGATS, 0);
    }

    //#if mc26
    //$$ @Override
    //$$ protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput out) {
    //$$     super.addAdditionalSaveData(out);
    //$$     ContainerHelper.saveAllItems(out, liste());
    //$$ }
    //$$
    //$$ @Override
    //$$ protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput in) {
    //$$     super.readAdditionalSaveData(in);
    //$$     NonNullList<ItemStack> list = NonNullList.withSize(trappe.getContainerSize(), ItemStack.EMPTY);
    //$$     ContainerHelper.loadAllItems(in, list);
    //$$     liste(list);
    //$$ }
    //#else
    @Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        ContainerHelper.saveAllItems(tag, liste(), registryAccess());
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        NonNullList<ItemStack> list = NonNullList.withSize(trappe.getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, list, registryAccess());
        liste(list);
    }
    //#endif
    //#endif
}
