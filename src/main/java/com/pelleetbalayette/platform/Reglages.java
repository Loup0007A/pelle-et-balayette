package com.pelleetbalayette.platform;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * Réglages du mod. Ceux du jeu sont de type « serveur » : propres à chaque monde et envoyés aux joueurs.
 * Tant que le fichier n'est pas chargé (menu principal), on lit la valeur par défaut.
 */
public final class Reglages {

    private Reglages() {}

    public static final ForgeConfigSpec SERVEUR, CLIENT;

    private static final ForgeConfigSpec.DoubleValue POUSSIERE, TROUVAILLES, MOUTONS, VOLUME;
    private static final ForgeConfigSpec.IntValue RAYON, JOURS;
    private static final ForgeConfigSpec.BooleanValue CHATS;

    static {
        var s = new ForgeConfigSpec.Builder();
        POUSSIERE = cle(s, "dustMultiplier", "How often sweeping lifts dust (1 = normal, 0 = never).", "Fréquence de la poussière (1 = normale, 0 = jamais).")
            .defineInRange("dustMultiplier", 1.0, 0.0, 10.0);
        TROUVAILLES = cle(s, "findChance", "Chance per brush stroke to turn up a find.", "Chance de trouvaille à chaque coup de balayette.")
            .defineInRange("findChance", 0.02, 0.0, 1.0);
        MOUTONS = cle(s, "dustBunnyChance", "Chance that lifted dust runs off as a dust bunny.", "Chance que la poussière soulevée soit un mouton de poussière vivant.")
            .defineInRange("dustBunnyChance", 0.04, 0.0, 1.0);
        JOURS = cle(s, "polishDays", "How many in-game days a polished floor lasts.", "Durée d'un sol lissé, en jours de jeu.")
            .defineInRange("polishDays", 3, 1, 365);
        RAYON = cle(s, "robotRange", "How far the robot vacuum works from its base, in blocks.", "Rayon d'action du robot autour de sa base, en blocs.")
            .defineInRange("robotRange", 12, 3, 32);
        CHATS = cle(s, "catsRideRobots", "Cats may ride the robot vacuum.", "Les chats peuvent monter sur le robot.")
            .define("catsRideRobots", true);
        SERVEUR = s.build();

        var c = new ForgeConfigSpec.Builder();
        VOLUME = cle(c, "machineVolume", "Volume of the robot and sweeper engines.", "Volume des moteurs du robot et de la balayeuse.")
            .defineInRange("machineVolume", 1.0, 0.0, 1.0);
        CLIENT = c.build();
    }

    private static ForgeConfigSpec.Builder cle(ForgeConfigSpec.Builder b, String nom, String en, String fr) {
        return b.comment(en, fr).translation("pelle_et_balayette.configuration." + nom);
    }

    private static <T> T lire(ForgeConfigSpec spec, ForgeConfigSpec.ConfigValue<T> valeur) {
        return spec.isLoaded() ? valeur.get() : valeur.getDefault();
    }

    /** Multiplie la chance de décoller de la poussière. */
    public static float poussiere() {
        return lire(SERVEUR, POUSSIERE).floatValue();
    }

    public static float trouvailles() {
        return lire(SERVEUR, TROUVAILLES).floatValue();
    }

    public static float moutons() {
        return lire(SERVEUR, MOUTONS).floatValue();
    }

    /** Durée d'un sol lissé, en jours. */
    public static int jours() {
        return lire(SERVEUR, JOURS);
    }

    public static int rayonRobot() {
        return lire(SERVEUR, RAYON);
    }

    public static boolean chats() {
        return lire(SERVEUR, CHATS);
    }

    public static float volumeMoteurs() {
        return lire(CLIENT, VOLUME).floatValue();
    }
}
