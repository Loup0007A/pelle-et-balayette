package com.pelleetbalayette.sol;

import com.pelleetbalayette.PelleEtBalayette;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

/** Famille de sol : elle décide du bruit de la balayette et de la chance de décoller de la poussière. */
public enum TypeSol {
    PIERRE(0.10f), BOIS(0.18f), TERRE(0.28f), HERBE(0.20f), SABLE(0.32f), TISSU(0.45f), METAL(0.05f), VERRE(0.06f), NEIGE(0.04f);

    /** Probabilité d'obtenir un mouton de poussière à chaque coup de balayette. */
    public final float chancePoussiere;
    public final Supplier<SoundEvent> son;
    /** Étiquette « sols/… » : un pack de données ou un autre mod peut y ranger ses blocs. */
    private final TagKey<Block> etiquette;

    private static final Map<SoundType, TypeSol> PAR_SON = new IdentityHashMap<>();

    TypeSol(float chance) {
        this.chancePoussiere = chance;
        this.son = PelleEtBalayette.son("balayer_" + name().toLowerCase(Locale.ROOT));
        this.etiquette = TagKey.create(Registries.BLOCK, PelleEtBalayette.id("sols/" + name().toLowerCase(Locale.ROOT)));
    }

    /** Force l'enregistrement des sons au bon moment. */
    public static void charger() {}

    private static void associe(TypeSol type, SoundType... sons) {
        for (SoundType s : sons) PAR_SON.put(s, type);
    }

    static {
        associe(BOIS, SoundType.WOOD, SoundType.BAMBOO_WOOD, SoundType.NETHER_WOOD, SoundType.CHERRY_WOOD, SoundType.LADDER,
            SoundType.SCAFFOLDING, SoundType.BAMBOO, SoundType.STEM, SoundType.CHISELED_BOOKSHELF, SoundType.MANGROVE_ROOTS);
        associe(TERRE, SoundType.GRAVEL, SoundType.ROOTED_DIRT, SoundType.MUD, SoundType.PACKED_MUD, SoundType.SOUL_SOIL,
            SoundType.MUDDY_MANGROVE_ROOTS, SoundType.SUSPICIOUS_GRAVEL, SoundType.NETHERRACK);
        associe(HERBE, SoundType.GRASS, SoundType.WET_GRASS, SoundType.MOSS, SoundType.MOSS_CARPET, SoundType.NYLIUM, SoundType.CROP,
            SoundType.HARD_CROP, SoundType.AZALEA_LEAVES, SoundType.CHERRY_LEAVES, SoundType.WART_BLOCK, SoundType.ROOTS);
        associe(SABLE, SoundType.SAND, SoundType.SOUL_SAND, SoundType.SUSPICIOUS_SAND);
        associe(TISSU, SoundType.WOOL);
        associe(METAL, SoundType.METAL, SoundType.COPPER, SoundType.NETHERITE_BLOCK, SoundType.ANVIL, SoundType.CHAIN,
            SoundType.LANTERN, SoundType.LODESTONE);
        associe(VERRE, SoundType.GLASS, SoundType.AMETHYST, SoundType.AMETHYST_CLUSTER, SoundType.FROGLIGHT);
        associe(NEIGE, SoundType.SNOW, SoundType.POWDER_SNOW);
    }

    public static TypeSol de(BlockState state) {
        for (TypeSol type : values()) if (state.is(type.etiquette)) return type;
        TypeSol type = PAR_SON.get(state.getSoundType());
        if (type != null) return type;
        // Bloc d'un autre mod, avec son propre bruit de pas : l'outil qui le casse dit de quoi il est fait.
        if (state.is(BlockTags.MINEABLE_WITH_AXE)) return BOIS;
        if (state.is(BlockTags.MINEABLE_WITH_SHOVEL)) return TERRE;
        if (state.is(BlockTags.MINEABLE_WITH_HOE)) return HERBE;
        return PIERRE;
    }
}
