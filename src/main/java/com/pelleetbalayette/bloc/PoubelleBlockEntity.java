package com.pelleetbalayette.bloc;

import com.pelleetbalayette.PelleEtBalayette;
import com.pelleetbalayette.platform.Compat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.UUID;

/** Contenu de la poubelle, et mouvement du couvercle (ouvert tant que quelqu'un regarde dedans). */
public class PoubelleBlockEntity extends RandomizableContainerBlockEntity {

    private NonNullList<ItemStack> items = NonNullList.withSize(27, ItemStack.EMPTY);

    // Serveur
    private boolean ouverte;
    private long ouverteJusqua;
    private UUID demandeur;
    private long demandeJusqua;

    // Client : angle du couvercle, 0 fermé, 1 ouvert
    private boolean cible;
    private float couvercle, couvercleAvant, elan;

    public PoubelleBlockEntity(BlockPos pos, BlockState state) {
        super(PelleEtBalayette.POUBELLE_ENTITE.get(), pos, state);
    }

    // ── Couvercle ──

    /** Garde le couvercle ouvert un instant (quand une pelle ou un robot se vide). */
    public void entrouvrir() {
        if (level != null) ouverteJusqua = level.getGameTime() + 16;
    }

    public static void tickServeur(Level level, BlockPos pos, BlockState state, PoubelleBlockEntity be) {
        boolean ouvrir = level.getGameTime() < be.ouverteJusqua;
        if (!ouvrir) {
            for (Player p : level.players()) {
                if (p.containerMenu instanceof ChestMenu menu && menu.getContainer() == be) {
                    ouvrir = true;
                    break;
                }
            }
        }
        if (ouvrir != be.ouverte) {
            be.ouverte = ouvrir;
            level.blockEvent(pos, state.getBlock(), 1, ouvrir ? 1 : 0);
            be.bruit(ouvrir ? PelleEtBalayette.SON_OUVRE.get() : PelleEtBalayette.SON_FERME.get());
        } else if (ouvrir && level.getGameTime() % 40 == 0) {
            // Pour les joueurs arrivés entre-temps.
            level.blockEvent(pos, state.getBlock(), 1, 1);
        }
    }

    public static void tickClient(Level level, BlockPos pos, BlockState state, PoubelleBlockEntity be) {
        be.couvercleAvant = be.couvercle;
        if (be.cible) {
            // S'ouvre en ralentissant.
            be.couvercle += (1 - be.couvercle) * 0.34f;
            be.elan = 0;
        } else if (be.couvercle > 0 || be.elan != 0) {
            // Retombe de tout son poids, avec un petit rebond.
            be.elan += 0.055f;
            be.couvercle -= be.elan;
            if (be.couvercle <= 0) {
                be.couvercle = 0;
                be.elan = be.elan > 0.12f ? -be.elan * 0.28f : 0;
            }
        }
    }

    public float couvercle(float partiel) {
        return couvercleAvant + (couvercle - couvercleAvant) * partiel;
    }

    @Override
    public boolean triggerEvent(int id, int valeur) {
        if (id == 1) {
            cible = valeur == 1;
            return true;
        }
        return super.triggerEvent(id, valeur);
    }

    private void bruit(SoundEvent son) {
        if (level != null) level.playSound(null, worldPosition, son, SoundSource.BLOCKS, 0.6f, 0.95f + level.getRandom().nextFloat() * 0.1f);
    }

    // ── Jeter pour de bon ──

    /** Deux demandes du même joueur en moins de trois secondes : le contenu disparaît. */
    public void jeter(Player player) {
        if (!(level instanceof ServerLevel server) || !canOpen(player)) return;
        int piles = 0;
        for (ItemStack stack : items) if (!stack.isEmpty()) piles++;
        String cle = "block.pelle_et_balayette.poubelle.";
        if (piles == 0) {
            Compat.overlay(player, Component.translatable(cle + "vide"));
            return;
        }
        long now = server.getGameTime();
        if (!player.getUUID().equals(demandeur) || now > demandeJusqua) {
            demandeur = player.getUUID();
            demandeJusqua = now + 60;
            Compat.overlay(player, Component.translatable(cle + "confirmer", piles));
            return;
        }
        demandeur = null;
        clearContent();
        setChanged();
        entrouvrir();
        bruit(PelleEtBalayette.SON_VIDER.get());
        server.sendParticles(ParticleTypes.POOF, worldPosition.getX() + 0.5, worldPosition.getY() + 1.0, worldPosition.getZ() + 0.5, 14, 0.2, 0.1, 0.2, 0.03);
        Compat.overlay(player, Component.translatable(cle + "jete"));
    }

    // ── Conteneur ──

    @Override
    public int getContainerSize() {
        return items.size();
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("block.pelle_et_balayette.poubelle");
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return ChestMenu.threeRows(id, inventory, this);
    }

    //#if mc1201
    //$$ @Override
    //$$ protected void saveAdditional(net.minecraft.nbt.CompoundTag tag) {
    //$$     super.saveAdditional(tag);
    //$$     if (!trySaveLootTable(tag)) ContainerHelper.saveAllItems(tag, items);
    //$$ }
    //$$
    //$$ @Override
    //$$ public void load(net.minecraft.nbt.CompoundTag tag) {
    //$$     super.load(tag);
    //$$     items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
    //$$     if (!tryLoadLootTable(tag)) ContainerHelper.loadAllItems(tag, items);
    //$$ }
    //#elif mc26
    //$$ @Override
    //$$ protected void saveAdditional(net.minecraft.world.level.storage.ValueOutput out) {
    //$$     super.saveAdditional(out);
    //$$     if (!trySaveLootTable(out)) ContainerHelper.saveAllItems(out, items);
    //$$ }
    //$$
    //$$ @Override
    //$$ protected void loadAdditional(net.minecraft.world.level.storage.ValueInput in) {
    //$$     super.loadAdditional(in);
    //$$     items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
    //$$     if (!tryLoadLootTable(in)) ContainerHelper.loadAllItems(in, items);
    //$$ }
    //#else
    @Override
    protected void saveAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!trySaveLootTable(tag)) ContainerHelper.saveAllItems(tag, items, registries);
    }

    @Override
    protected void loadAdditional(net.minecraft.nbt.CompoundTag tag, net.minecraft.core.HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
        if (!tryLoadLootTable(tag)) ContainerHelper.loadAllItems(tag, items, registries);
    }
    //#endif
}
