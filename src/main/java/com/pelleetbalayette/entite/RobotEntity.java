package com.pelleetbalayette.entite;

import com.pelleetbalayette.PelleEtBalayette;
import com.pelleetbalayette.item.Conteneurs;
import com.pelleetbalayette.item.Floor;
import com.pelleetbalayette.item.PelleItem;
import com.pelleetbalayette.platform.Compat;
import com.pelleetbalayette.platform.Reglages;
import com.pelleetbalayette.sol.Sol;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** L'aspirateur robot : il patrouille autour de sa base, avale ce qui traîne et rentre se vider. */
public class RobotEntity extends Machine {

    public static final byte ARRET = 0, MENAGE = 1, RETOUR = 2, PLEIN = 3;
    private static final EntityDataAccessor<Byte> ETAT = SynchedEntityData.defineId(RobotEntity.class, EntityDataSerializers.BYTE);

    public static final int CAPACITE = 9;

    /** Trace pour les tests en jeu. */
    private static final boolean TRACE = Boolean.getBoolean("pelleetbalayette.selftest");

    /** Null jusqu'au premier tick d'un robot apparu sans passer par l'objet (commande, distributeur…). */
    private BlockPos base;
    /** Le bac est une pelle : même stockage, même sauvegarde. */
    private ItemStack bac = ItemStack.EMPTY;

    // Client
    public float brosse, brosseAvant, tourelle, tourelleAvant;
    private float regime;

    public RobotEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributs() {
        return createMobAttributes().add(Attributes.MAX_HEALTH, 6).add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.FOLLOW_RANGE, 24);
    }

    public byte etat() {
        return entityData.get(ETAT);
    }

    private void etat(byte etat) {
        entityData.set(ETAT, etat);
    }

    public void definirBase(BlockPos pos) {
        base = pos.immutable();
    }

    public List<ItemStack> contenu() {
        return bac.isEmpty() ? new java.util.ArrayList<>() : Compat.contents(bac);
    }

    private void contenu(List<ItemStack> piles) {
        if (bac.isEmpty()) bac = new ItemStack(PelleEtBalayette.PELLE.get());
        Compat.setContents(bac, piles);
    }

    @Override
    protected Item objet() {
        return PelleEtBalayette.ROBOT.get();
    }

    @Override
    protected boolean coup(Player player) {
        return true;
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new NavigationRobot(this, level);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new Menage());
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (teindre(this, player, hand)) return InteractionResult.SUCCESS;
        ItemStack tenu = player.getItemInHand(hand);
        if (!level().isClientSide()) {
            if (tenu.getItem() instanceof PelleItem && !player.isShiftKeyDown()) {
                transvaser(player, tenu);
            } else if (player.isShiftKeyDown()) {
                if (player.getAbilities().mayBuild) demonter(player);
            } else {
                boolean marche = etat() == ARRET || etat() == PLEIN;
                etat(marche ? MENAGE : ARRET);
                playSound(marche ? PelleEtBalayette.SON_ROBOT_MARCHE.get() : PelleEtBalayette.SON_ROBOT_ARRET.get(), 0.6f, 1f);
                Compat.overlay(player, Component.translatable("entity.pelle_et_balayette.robot." + (marche ? "marche" : "arret"), contenu().size(), CAPACITE));
            }
        }
        return InteractionResult.SUCCESS;
    }

    /** Vide le bac dans la pelle du joueur, sans démonter le robot. */
    public void transvaser(Player player, ItemStack pelle) {
        List<ItemStack> piles = contenu(), dedans = Compat.contents(pelle);
        int pris = 0;
        for (ItemStack pile : piles) pris += Conteneurs.ajouter(dedans, pile, PelleItem.CAPACITY);
        if (pris == 0) {
            Compat.overlay(player, Component.translatable("entity.pelle_et_balayette.robot." + (piles.isEmpty() ? "vide" : "pelle_pleine")));
            return;
        }
        piles.removeIf(ItemStack::isEmpty);
        contenu(piles);
        Compat.setContents(pelle, dedans);
        playSound(PelleEtBalayette.SON_PELLE.get(), 0.8f, 1f);
        if (etat() == PLEIN && !plein()) etat(MENAGE);
    }

    // ── Le chat ──

    private int balade, sansChat = 60;

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel server) chat(server);
    }

    /** Un chat debout dans les parages vient s'asseoir dessus, se fait promener une minute environ, puis descend. */
    private void chat(ServerLevel server) {
        boolean roule = tourne();
        if (getFirstPassenger() instanceof Cat cat) {
            cat.setInSittingPose(true);
            if (++balade % 40 == 0) {
                for (Player p : server.players()) if (p.distanceToSqr(this) < 400) Compat.award(p, "taxi");
            }
            if (!roule || balade > 1200 && getRandom().nextInt(200) == 0) cat.stopRiding();
            return;
        }
        if (!roule || --sansChat > 0 || tickCount % 10 != 0 || !Reglages.chats()) return;
        for (Cat cat : server.getEntitiesOfClass(Cat.class, getBoundingBox().inflate(6, 1.5, 6))) {
            // Un chat à qui on a dit « assis » reste où il est.
            if (cat.isPassenger() || cat.isOrderedToSit() || cat.isSleeping()) continue;
            if (cat.distanceToSqr(this) < 1.4) {
                balade = 0;
                if (cat.startRiding(this)) return;
            } else {
                cat.getNavigation().moveTo(this, 1.0);
            }
        }
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (passenger instanceof Cat cat) cat.setInSittingPose(cat.isOrderedToSit());
        sansChat = 600;
    }

    /** Le passager ne conduit pas. */
    @Override
    public LivingEntity getControllingPassenger() {
        return null;
    }

    @Override
    protected void positionRider(Entity passenger, Entity.MoveFunction move) {
        if (!hasPassenger(passenger)) return;
        move.accept(passenger, getX(), getY() + 0.27, getZ());
        passenger.setYRot(yBodyRot);
        if (passenger instanceof LivingEntity vivant) vivant.yBodyRot = yBodyRot;
    }

    /** Aspire un objet au sol. */
    private void aspirer(ServerLevel level, ItemEntity item) {
        List<ItemStack> piles = contenu();
        if (Floor.prendre(item, piles, CAPACITE) > 0) {
            contenu(piles);
            playSound(net.minecraft.sounds.SoundEvents.ITEM_PICKUP, 0.25f, 0.6f);
        }
    }

    private boolean plein() {
        return contenu().size() >= CAPACITE;
    }

    /** Se vide dans le premier conteneur collé à la base (sur les côtés). */
    private boolean seVider() {
        List<ItemStack> piles = contenu();
        if (piles.isEmpty()) return true;
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            if (Conteneurs.vider(piles, level(), base.relative(dir), dir.getOpposite())) {
                contenu(piles);
                playSound(PelleEtBalayette.SON_VIDER.get(), 0.7f, 1.1f);
            }
            if (piles.isEmpty()) return true;
        }
        return false;
    }

    private boolean baseEquipee() {
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            if (Conteneurs.existe(level(), base.relative(dir), dir.getOpposite())) return true;
        }
        return false;
    }

    // ── Comportement ──

    private final class Menage extends Goal {

        private ItemEntity cible;
        private int recalcul, sansProgres, attente, oisif, retour;
        private double meilleure;
        /** Nouvel essai de retour après un échec : sans bruit. */
        private boolean relance;
        /** Objets inaccessibles, à ignorer jusqu'à cette heure de jeu. */
        private final Map<Integer, Long> ignores = new HashMap<>();

        Menage() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return etat() != ARRET;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void stop() {
            getNavigation().stop();
            cible = null;
        }

        private Vec3 centreBase() {
            return new Vec3(base.getX() + 0.5, base.getY(), base.getZ() + 0.5);
        }

        @Override
        public void tick() {
            if (!(level() instanceof ServerLevel server)) return;
            if (base == null) base = blockPosition();
            if (TRACE && tickCount % 10 == 0) {
                PelleEtBalayette.LOGGER.info("[SELFTEST] robot {} {} etat={} cible={} d={} chemin={} ignores={} piles={} progres={} base={}", tickCount, position(), etat(),
                    cible == null ? null : cible.position(), cible == null ? -1 : distanceTo(cible), getNavigation().getPath() == null ? null : getNavigation().getPath().getTarget(), ignores, contenu().size(), sansProgres, base);
            }
            switch (etat()) {
                case MENAGE -> menage(server);
                case RETOUR -> retour(server);
                case PLEIN -> {
                    getNavigation().stop();
                    boolean chezLui = distanceToSqr(centreBase()) < 2.5;
                    if (chezLui && tickCount % 40 == 0 && seVider()) etat(MENAGE);
                    // Porte fermée, robot déplacé… : il retente de rentrer toutes les trente secondes.
                    if (!chezLui && tickCount % 600 == 0) {
                        rentrer();
                        relance = true;
                    }
                }
                default -> {}
            }
        }

        private void menage(ServerLevel server) {
            Vec3 devant = position();
            for (ItemEntity item : Floor.around(server, devant, 0.95)) {
                if (!item.hasPickUpDelay() && Floor.visible(RobotEntity.this, item) && !Compat.reserved(item)) aspirer(server, item);
            }
            if (plein()) {
                rentrer();
                return;
            }
            boolean bouge = !getNavigation().isDone();
            if (bouge && tickCount % 30 == 0) {
                Sol sol = Sol.sous(server, position());
                if (sol != null && sol.poussiere(server, 0.3f)) {
                    List<ItemStack> piles = contenu();
                    if (Conteneurs.ajouter(piles, new ItemStack(PelleEtBalayette.POUSSIERE.get()), CAPACITE) > 0) contenu(piles);
                }
                ItemStack found = sol == null ? ItemStack.EMPTY : sol.trouvaille(server, position(), 0.3f);
                if (!found.isEmpty()) {
                    List<ItemStack> piles = contenu();
                    if (Conteneurs.ajouter(piles, found, CAPACITE) > 0) contenu(piles);
                }
            }

            if (cible != null && (!cible.isAlive() || cible.hasPickUpDelay())) cible = null;
            if (cible == null && tickCount % 10 == 0) chercher(server);
            if (cible != null) {
                oisif = 0;
                double d = distanceToSqr(cible);
                if (d < meilleure - 0.05) {
                    meilleure = d;
                    sansProgres = 0;
                } else if (++sansProgres > 80) {
                    // Bloqué : on oublie cet objet un quart de minute, puis on retente.
                    ignores.put(cible.getId(), server.getGameTime() + 300);
                    cible = null;
                    getNavigation().stop();
                    return;
                }
                aller(cible.position(), d);
                return;
            }

            // Rien à ramasser : on finit par rentrer se vider, sinon on patrouille.
            if (++oisif > 300 && !contenu().isEmpty() && baseEquipee()) {
                rentrer();
                return;
            }
            if (getNavigation().isDone() && --attente <= 0) {
                attente = 10 + getRandom().nextInt(30);
                int rayon = Reglages.rayonRobot();
                Vec3 vers = DefaultRandomPos.getPos(RobotEntity.this, 7, 2);
                if (vers == null || vers.distanceToSqr(centreBase()) > (double) rayon * rayon) vers = centreBase();
                getNavigation().moveTo(vers.x, vers.y, vers.z, 0.9);
            }
        }

        private void chercher(ServerLevel server) {
            ignores.values().removeIf(t -> t < server.getGameTime());
            double best = Double.MAX_VALUE;
            int rayon = Reglages.rayonRobot();
            AABB zone = new AABB(base).inflate(rayon, 3, rayon);
            for (ItemEntity item : server.getEntitiesOfClass(ItemEntity.class, zone)) {
                double d = distanceToSqr(item);
                if (d >= best || !item.isAlive() || item.hasPickUpDelay() || ignores.containsKey(item.getId())) continue;
                if (item.getItem().getItem() instanceof PelleItem || !item.getItem().getItem().canFitInsideContainerItems()) continue;
                // En dernier : sur Forge, cette question coûte cher.
                if (!Compat.reserved(item)) {
                    best = d;
                    cible = item;
                }
            }
            if (cible != null) {
                meilleure = best;
                sansProgres = recalcul = 0;
            }
        }

        private void rentrer() {
            etat(RETOUR);
            relance = false;
            retour = sansProgres = 0;
            cible = null;
            recalcul = 0;
        }

        private void retour(ServerLevel server) {
            Vec3 but = centreBase();
            double dx = getX() - but.x, dz = getZ() - but.z;
            boolean arrive = dx * dx + dz * dz < 0.2 && Math.abs(getY() - but.y) < 1.5;
            if (arrive || ++retour > 600) {
                getNavigation().stop();
                oisif = 0;
                if (arrive && seVider()) {
                    for (Player p : server.players()) if (p.distanceToSqr(RobotEntity.this) < 1024) Compat.award(p, "employe_du_mois");
                    playSound(PelleEtBalayette.SON_ROBOT_FINI.get(), 0.5f, 1f);
                    etat(MENAGE);
                    attente = 40;
                } else if (plein()) {
                    if (!relance) playSound(PelleEtBalayette.SON_ROBOT_ARRET.get(), 0.5f, 1f);
                    etat(PLEIN);
                } else {
                    etat(MENAGE);
                }
                return;
            }
            aller(but, dx * dx + dz * dz);
        }

        /**
         * Va jusqu'au point exact. Un chemin du jeu s'arrête avant le but : dès qu'il est fini, ou tout près,
         * on termine en ligne droite ; coincé contre un angle de mur, on repasse par un chemin pour contourner.
         */
        private void aller(Vec3 but, double distance) {
            if (distance < 2.2 && sansProgres < 15) {
                getNavigation().stop();
            } else if (--recalcul <= 0) {
                recalcul = 10;
                var chemin = getNavigation().createPath(BlockPos.containing(but), 0);
                if (chemin != null) getNavigation().moveTo(chemin, 1.0);
            }
            if (getNavigation().isDone()) getMoveControl().setWantedPosition(but.x, but.y, but.z, 1.0);
        }
    }

    // ── Animation ──

    @Override
    public boolean tourne() {
        return etat() == MENAGE || etat() == RETOUR;
    }

    @Override
    protected void animer() {
        boolean tourne = tourne();
        // Les brosses se lancent et s'arrêtent en douceur.
        regime += ((tourne ? 1 : 0) - regime) * 0.12f;
        brosseAvant = brosse;
        tourelleAvant = tourelle;
        brosse += 38 * regime;
        tourelle += 14 * regime;
        if (brosse > 360) {
            brosse -= 360;
            brosseAvant -= 360;
        }
        if (tourelle > 360) {
            tourelle -= 360;
            tourelleAvant -= 360;
        }
        if (regime > 0.5f && etat() == MENAGE && tickCount % 6 == 0 && getDeltaMovement().horizontalDistanceSqr() + Mth.square(getX() - xo) > 1.0e-5) {
            Vec3 f = Floor.forward(yBodyRot);
            level().addParticle(net.minecraft.core.particles.ParticleTypes.WHITE_ASH, getX() + f.x * 0.45, getY() + 0.08, getZ() + f.z * 0.45, 0, 0.01, 0);
        }
    }

    // ── Données ──

    //#if mc1201
    //$$ @Override
    //$$ protected void defineSynchedData() {
    //$$     super.defineSynchedData();
    //$$     entityData.define(ETAT, MENAGE);
    //$$ }
    //#else
    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ETAT, MENAGE);
    }
    //#endif

    //#if mc26
    //$$ @Override
    //$$ protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput out) {
    //$$     super.addAdditionalSaveData(out);
    //$$     out.putByte("Etat", etat());
    //$$     if (base != null) out.store("Base", BlockPos.CODEC, base);
    //$$     if (!bac.isEmpty()) out.store("Bac", ItemStack.CODEC, bac);
    //$$ }
    //$$
    //$$ @Override
    //$$ protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput in) {
    //$$     super.readAdditionalSaveData(in);
    //$$     etat((byte) in.getIntOr("Etat", MENAGE));
    //$$     base = in.read("Base", BlockPos.CODEC).orElse(null);
    //$$     bac = in.read("Bac", ItemStack.CODEC).orElse(ItemStack.EMPTY);
    //$$ }
    //#else
    @Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putByte("Etat", etat());
        if (base != null) tag.putLong("Base", base.asLong());
        if (!bac.isEmpty()) tag.put("Bac", Compat.saveStack(bac, level()));
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Etat")) etat(tag.getByte("Etat"));
        base = tag.contains("Base") ? BlockPos.of(tag.getLong("Base")) : null;
        bac = tag.contains("Bac") ? Compat.loadStack(tag.getCompound("Bac"), level()) : ItemStack.EMPTY;
    }
    //#endif
}
