package com.pelleetbalayette.entite;

import com.pelleetbalayette.PelleEtBalayette;
import com.pelleetbalayette.item.BalayetteItem;
import com.pelleetbalayette.platform.Compat;
import com.pelleetbalayette.platform.Reglages;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.UUID;

/**
 * Le mouton de poussière, bien vivant : il surgit parfois sous la balayette, mange la poussière qui traîne,
 * et éternue une trouvaille quand il en a trop avalé. Une poussière offerte suffit souvent à l'adopter.
 */
public class MoutonEntity extends PathfinderMob implements Teintable {

    private static final EntityDataAccessor<Integer> COULEUR = SynchedEntityData.defineId(MoutonEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> ASSIS = SynchedEntityData.defineId(MoutonEntity.class, EntityDataSerializers.BOOLEAN);

    /** Poussières avalées avant d'éternuer. */
    public static final int REPAS = 9;
    /** Au-delà, la poussière reste de la poussière. */
    private static final int FOULE = 4;

    private UUID maitre;
    private int repas, caresses;

    // Client
    private float phase, phaseAvant, allure, allureAvant, tasse, tasseAvant;

    public MoutonEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributs() {
        return createMobAttributes().add(Attributes.MAX_HEALTH, 6).add(Attributes.MOVEMENT_SPEED, 0.24).add(Attributes.FOLLOW_RANGE, 20);
    }

    /** Tire au sort si la poussière qu'on vient de décoller s'enfuit sur ses pattes. */
    public static boolean peutEtre(ServerLevel level, Vec3 at) {
        if (level.getRandom().nextFloat() >= Reglages.moutons()) return false;
        if (level.getEntitiesOfClass(MoutonEntity.class, new AABB(at, at).inflate(24)).size() >= FOULE) return false;
        MoutonEntity mouton = new MoutonEntity(PelleEtBalayette.MOUTON_TYPE.get(), level);
        mouton.setPos(at.x, at.y, at.z);
        if (!level.noCollision(mouton, mouton.getBoundingBox())) return false;
        mouton.setYRot(level.getRandom().nextFloat() * 360);
        level.addFreshEntity(mouton);
        level.sendParticles(ParticleTypes.POOF, at.x, at.y + 0.2, at.z, 12, 0.25, 0.15, 0.25, 0.03);
        mouton.playSound(PelleEtBalayette.SON_COUINE.get(), 1f, 1.2f);
        return true;
    }

    public void adopter(Player player) {
        maitre = player.getUUID();
        setPersistenceRequired();
        Compat.award(player, "adopte");
    }

    public boolean adopte() {
        return maitre != null;
    }

    private Player maitre() {
        return maitre == null ? null : level().getPlayerByUUID(maitre);
    }

    public boolean assis() {
        return entityData.get(ASSIS);
    }

    @Override
    public int couleur() {
        return entityData.get(COULEUR);
    }

    @Override
    public void couleur(int rgb) {
        entityData.set(COULEUR, rgb);
    }

    // ── Interactions ──

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (teindre(this, player, hand)) return InteractionResult.SUCCESS;
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(PelleEtBalayette.POUSSIERE.get()) && !stack.isEmpty()) return InteractionResult.PASS;
        if (!(level() instanceof ServerLevel server)) return InteractionResult.SUCCESS;

        if (!stack.isEmpty()) {
            if (!player.getAbilities().instabuild) stack.shrink(1);
            manger(server);
            if (!adopte() && (++caresses >= 3 || getRandom().nextInt(3) == 0)) {
                adopter(player);
                server.sendParticles(ParticleTypes.HEART, getX(), getY() + 0.7, getZ(), 7, 0.3, 0.2, 0.3, 0);
                Compat.overlay(player, Component.translatable("entity.pelle_et_balayette.mouton.adopte"));
            }
        } else if (player.getUUID().equals(maitre)) {
            if (player.isShiftKeyDown()) {
                reprendre(player, hand);
            } else {
                entityData.set(ASSIS, !assis());
                getNavigation().stop();
                playSound(PelleEtBalayette.SON_COUINE.get(), 0.6f, 1.1f);
                Compat.overlay(player, Component.translatable("entity.pelle_et_balayette.mouton." + (assis() ? "reste" : "suit")));
            }
        } else {
            playSound(PelleEtBalayette.SON_COUINE.get(), 0.6f, 1.2f);
        }
        return InteractionResult.SUCCESS;
    }

    private ItemStack enObjet() {
        ItemStack stack = new ItemStack(PelleEtBalayette.MOUTON.get());
        if (couleur() >= 0) Compat.setColor(stack, couleur());
        if (hasCustomName()) Compat.name(stack, getCustomName());
        return stack;
    }

    private void reprendre(Player player, InteractionHand hand) {
        playSound(PelleEtBalayette.SON_COUINE.get(), 0.8f, 1.3f);
        player.setItemInHand(hand, enObjet());
        Compat.lacher(this);
        discard();
    }

    /** Un mouton adopté ne meurt pas : il se roule en boule, et on le ramasse avec son nom et sa couleur. */
    @Override
    public void die(DamageSource source) {
        if (!adopte() || source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY) || !(level() instanceof ServerLevel server) || isRemoved()) {
            super.die(source);
            return;
        }
        server.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.25, getZ(), 10, 0.2, 0.15, 0.2, 0.03);
        net.minecraft.world.level.block.Block.popResource(server, blockPosition(), enObjet());
        Compat.lacher(this);
        discard();
    }

    @Override
    public ItemStack getPickResult() {
        return enObjet();
    }

    private void manger(ServerLevel level) {
        level.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.2, getZ(), 3, 0.15, 0.05, 0.15, 0.01);
        playSound(PelleEtBalayette.SON_COUINE.get(), 0.7f, 0.95f + getRandom().nextFloat() * 0.2f);
        heal(2);
        if (++repas < REPAS) return;
        repas = 0;
        // Trop, c'est trop.
        Vec3 f = com.pelleetbalayette.item.Floor.forward(yHeadRot);
        playSound(PelleEtBalayette.SON_ETERNUE.get(), 1f, 1f);
        level.sendParticles(ParticleTypes.CLOUD, getX() + f.x * 0.4, getY() + 0.25, getZ() + f.z * 0.4, 14, 0.1, 0.08, 0.1, 0.06);
        ItemStack found = Compat.loot(level, "balayage/eternuement");
        if (!found.isEmpty()) {
            ItemEntity item = new ItemEntity(level, getX() + f.x * 0.4, getY() + 0.3, getZ() + f.z * 0.4, found);
            item.setDeltaMovement(f.x * 0.25, 0.22, f.z * 0.25);
            item.setPickUpDelay(20);
            level.addFreshEntity(item);
        }
        setDeltaMovement(-f.x * 0.35, 0.3, -f.z * 0.35);
        Compat.markMoved(this);
    }

    // ── Comportement ──

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new Assis());
        // Sauvage, il file devant une balayette.
        goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Player.class, 5f, 1.1, 1.5,
            p -> !adopte() && p.getMainHandItem().getItem() instanceof BalayetteItem));
        goalSelector.addGoal(3, new Manger());
        goalSelector.addGoal(4, new Suivre());
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    private final class Assis extends Goal {
        Assis() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return assis();
        }
    }

    private final class Manger extends Goal {
        private ItemEntity cible;
        private int duree, attente;

        Manger() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (--attente > 0) return false;
            attente = 10 + getRandom().nextInt(10);
            cible = null;
            double best = 100;
            for (ItemEntity item : level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(9, 2, 9))) {
                if (!mangeable(item) || distanceToSqr(item) >= best) continue;
                best = distanceToSqr(item);
                cible = item;
            }
            duree = 0;
            return cible != null;
        }

        private boolean mangeable(ItemEntity item) {
            return item.isAlive() && !item.hasPickUpDelay() && item.getItem().is(PelleEtBalayette.POUSSIERE.get());
        }

        @Override
        public boolean canContinueToUse() {
            return cible != null && mangeable(cible) && duree < 160;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void stop() {
            if (duree >= 160) attente = 200;
            cible = null;
            getNavigation().stop();
        }

        @Override
        public void tick() {
            // Le jeu ne revérifie canContinueToUse qu'un tick sur deux : la boule a pu être mangée entre-temps, par lui ou par un autre.
            if (cible == null || !mangeable(cible)) return;
            getLookControl().setLookAt(cible, 30, 30);
            if (distanceToSqr(cible) < 0.7) {
                ItemStack reste = cible.getItem().copy();
                reste.shrink(1);
                if (reste.isEmpty()) cible.discard();
                else cible.setItem(reste);
                if (level() instanceof ServerLevel server) manger(server);
                cible = null;
            } else if (duree++ % 10 == 0) {
                if (distanceToSqr(cible) < 2.2) getMoveControl().setWantedPosition(cible.getX(), cible.getY(), cible.getZ(), 1.0);
                else getNavigation().moveTo(cible, 1.1);
            }
        }
    }

    private final class Suivre extends Goal {
        private int recalcul;

        Suivre() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            Player m = maitre();
            return m != null && !m.isSpectator() && distanceToSqr(m) > 25;
        }

        @Override
        public boolean canContinueToUse() {
            Player m = maitre();
            return m != null && !assis() && distanceToSqr(m) > 6;
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }

        @Override
        public void tick() {
            Player m = maitre();
            if (m == null || --recalcul > 0) return;
            recalcul = 5;
            getLookControl().setLookAt(m, 10, 30);
            if (distanceToSqr(m) > 196) rejoindre(m);
            else getNavigation().moveTo(m, 1.3);
        }

        /** Trop loin : réapparaît sur un sol libre à côté de son maître. */
        private void rejoindre(Player m) {
            for (int i = 0; i < 10; i++) {
                BlockPos p = m.blockPosition().offset(getRandom().nextInt(7) - 3, getRandom().nextInt(3) - 1, getRandom().nextInt(7) - 3);
                if (Math.abs(p.getX() - m.getBlockX()) < 2 && Math.abs(p.getZ() - m.getBlockZ()) < 2) continue;
                BlockState sous = level().getBlockState(p.below());
                AABB place = getBoundingBox().move(p.getX() + 0.5 - getX(), p.getY() - getY(), p.getZ() + 0.5 - getZ());
                if (!sous.isFaceSturdy(level(), p.below(), net.minecraft.core.Direction.UP) || !level().noCollision(MoutonEntity.this, place)
                    || !level().getFluidState(p).isEmpty()) continue;
                teleportTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
                getNavigation().stop();
                return;
            }
        }
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return !adopte();
    }

    /** Une boule de poussière ne se fait pas mal en tombant. */
    @Override
    protected void checkFallDamage(double dy, boolean onGround, BlockState state, BlockPos pos) {
        resetFallDistance();
    }

    @Override
    protected void tickDeath() {
        // Il se disperse d'un coup, au lieu de basculer sur le flanc.
        deathTime = 19;
        super.tickDeath();
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return PelleEtBalayette.SON_COUINE.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 300;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return PelleEtBalayette.SON_COUINE.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return PelleEtBalayette.SON_COUINE.get();
    }

    @Override
    protected float getSoundVolume() {
        return 0.45f;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {}

    // ── Animation ──

    /** Longueur d'un bond, en blocs. */
    private static final float BOND = 0.75f;

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide()) return;
        double dx = getX() - xo, dz = getZ() - zo;
        float pas = (float) Math.min(0.5, Math.sqrt(dx * dx + dz * dz));
        phaseAvant = phase;
        allureAvant = allure;
        tasseAvant = tasse;
        allure += (Math.min(1, pas * 12) - allure) * 0.35f;
        // Le bond suit la distance parcourue ; à l'arrêt, il finit sa course au sol.
        float reste = phase - (float) Math.floor(phase);
        if (pas > 0.01f) phase += pas / BOND;
        else if (reste > 0.02f) phase += Math.min(1 - reste, 0.12f);
        tasse += ((assis() ? 1 : 0) - tasse) * 0.25f;
        if (phase > 1000) {
            phase -= 1000;
            phaseAvant -= 1000;
        }
    }

    /** Hauteur du bond, en blocs. */
    public float saut(float pt) {
        float p = Mth.lerp(pt, phaseAvant, phase);
        return 0.22f * Mth.sin(Mth.PI * (p - (float) Math.floor(p))) * Mth.lerp(pt, allureAvant, allure);
    }

    /** Étirement : positif en montant, négatif en touchant le sol ; un souffle au repos. */
    public float elan(float pt) {
        float p = Mth.lerp(pt, phaseAvant, phase), k = Mth.lerp(pt, allureAvant, allure);
        return 0.8f * k * Mth.cos(Mth.TWO_PI * (p - (float) Math.floor(p)) - 0.9f) + (1 - k) * 0.12f * Mth.sin((tickCount + pt) * 0.12f);
    }

    public float tasse(float pt) {
        return Mth.lerp(pt, tasseAvant, tasse);
    }

    /** Yeux ouverts (1) ou fermés (0) : un clignement toutes les quatre secondes environ. */
    public float yeux(float pt) {
        float c = (tickCount + pt + getId() * 17) % 83;
        return c < 4 ? Math.abs(c - 2) / 2 : 1;
    }

    // ── Données ──

    //#if mc1201
    //$$ @Override
    //$$ protected void defineSynchedData() {
    //$$     super.defineSynchedData();
    //$$     entityData.define(COULEUR, -1);
    //$$     entityData.define(ASSIS, false);
    //$$ }
    //#else
    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(COULEUR, -1);
        builder.define(ASSIS, false);
    }
    //#endif

    //#if mc26
    //$$ @Override
    //$$ protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput out) {
    //$$     super.addAdditionalSaveData(out);
    //$$     out.putInt("Couleur", couleur());
    //$$     out.putInt("Assis", assis() ? 1 : 0);
    //$$     out.putInt("Repas", repas);
    //$$     if (maitre != null) out.putString("Maitre", maitre.toString());
    //$$ }
    //$$
    //$$ @Override
    //$$ protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput in) {
    //$$     super.readAdditionalSaveData(in);
    //$$     couleur(in.getIntOr("Couleur", -1));
    //$$     entityData.set(ASSIS, in.getIntOr("Assis", 0) != 0);
    //$$     repas = in.getIntOr("Repas", 0);
    //$$     String m = in.getStringOr("Maitre", "");
    //$$     maitre = m.isEmpty() ? null : UUID.fromString(m);
    //$$ }
    //#else
    @Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Couleur", couleur());
        tag.putInt("Assis", assis() ? 1 : 0);
        tag.putInt("Repas", repas);
        if (maitre != null) tag.putString("Maitre", maitre.toString());
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Couleur")) couleur(tag.getInt("Couleur"));
        entityData.set(ASSIS, tag.getInt("Assis") != 0);
        repas = tag.getInt("Repas");
        maitre = tag.contains("Maitre") ? UUID.fromString(tag.getString("Maitre")) : null;
    }
    //#endif
}
