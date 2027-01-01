package com.pelleetbalayette.entite;

import com.pelleetbalayette.platform.Compat;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import java.util.List;

/**
 * Base commune des deux engins. Ce sont des « mobs » pour profiter du déplacement et de la synchronisation du jeu,
 * mais ils n'ont ni vie, ni bousculade, ni disparition : seuls les coups d'un joueur les démontent.
 */
public abstract class Machine extends PathfinderMob implements Teintable {

    private static final EntityDataAccessor<Integer> COULEUR = SynchedEntityData.defineId(Machine.class, EntityDataSerializers.INT);

    /** Entretient le bruit du moteur, côté client. Rempli par ClientInit. */
    public static java.util.function.Consumer<Machine> ronron = m -> {};
    /** Le son en cours (client uniquement). */
    public Object moteur;

    protected Machine(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    @Override
    public int couleur() {
        return entityData.get(COULEUR);
    }

    @Override
    public void couleur(int rgb) {
        entityData.set(COULEUR, rgb);
    }

    //#if mc1201
    //$$ @Override
    //$$ protected void defineSynchedData() {
    //$$     super.defineSynchedData();
    //$$     entityData.define(COULEUR, -1);
    //$$ }
    //#else
    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(COULEUR, -1);
    }
    //#endif

    //#if mc26
    //$$ @Override
    //$$ protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput out) {
    //$$     super.addAdditionalSaveData(out);
    //$$     out.putInt("Couleur", couleur());
    //$$ }
    //$$
    //$$ @Override
    //$$ protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput in) {
    //$$     super.readAdditionalSaveData(in);
    //$$     couleur(in.getIntOr("Couleur", -1));
    //$$ }
    //#else
    @Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Couleur", couleur());
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Couleur")) couleur(tag.getInt("Couleur"));
    }
    //#endif

    /** L'objet rendu quand on démonte l'engin. */
    protected abstract Item objet();

    /** Ce qu'il contient, pour tout rendre au démontage. */
    protected abstract List<ItemStack> contenu();

    /** Coup d'un joueur : renvoie vrai si l'engin doit être démonté. */
    protected abstract boolean coup(Player player);

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            if (tourne() && tickCount % 10 == 1) ronron.accept(this);
            animer();
        }
    }

    /** Le moteur tourne-t-il ? */
    public abstract boolean tourne();

    /** Animation, côté client, une fois par tick. */
    protected abstract void animer();

    public void demonter(Player player) {
        if (!(level() instanceof ServerLevel server) || isRemoved()) return;
        ejectPassengers();
        for (ItemStack stack : contenu()) if (!stack.isEmpty()) Block.popResource(server, blockPosition(), stack.copy());
        if (player == null || !player.getAbilities().instabuild) Block.popResource(server, blockPosition(), enObjet());
        playSound(SoundEvents.METAL_BREAK, 0.8f, 1.0f);
        discard();
    }

    /** L'engin redevenu objet, avec sa couleur et son nom. */
    private ItemStack enObjet() {
        ItemStack stack = new ItemStack(objet());
        if (hasCustomName()) Compat.name(stack, getCustomName());
        if (couleur() >= 0) Compat.setColor(stack, couleur());
        return stack;
    }

    private boolean encaisser(DamageSource source) {
        // Détruit par une commande ou par le vide : il rend son contenu, comme un wagonnet.
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            demonter(null);
            return true;
        }
        // Seul un coup porté à la main démonte : une flèche perdue rebondit.
        if (source.getDirectEntity() instanceof Player player && player.getAbilities().mayBuild) {
            if (player.getAbilities().instabuild || coup(player)) demonter(player);
            return true;
        }
        return false;
    }

    //#if mc26
    //$$ @Override
    //$$ public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
    //$$     return encaisser(source);
    //$$ }
    //#else
    @Override
    public boolean hurt(DamageSource source, float amount) {
        return !level().isClientSide() && encaisser(source);
    }
    //#endif

    @Override
    public ItemStack getPickResult() {
        return enObjet();
    }

    /** Ni barque, ni wagonnet, ni laisse, ni potion : c'est une machine. */
    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }

    //#if mc1201
    //$$ @Override
    //$$ public boolean canBeLeashed(Player player) {
    //$$     return false;
    //$$ }
    //#else
    @Override
    public boolean canBeLeashed() {
        return false;
    }
    //#endif

    @Override
    public boolean isAffectedByPotions() {
        return false;
    }

    @Override
    public boolean canBeAffected(net.minecraft.world.effect.MobEffectInstance effect) {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushEntities() {}

    @Override
    protected void doPush(Entity entity) {}

    @Override
    public void push(Entity entity) {}

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.METAL_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.METAL_BREAK;
    }

    @Override
    protected void playStepSound(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {}
}
