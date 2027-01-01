package com.pelleetbalayette.client;

import com.pelleetbalayette.PelleEtBalayette;
import com.pelleetbalayette.entite.Machine;
import com.pelleetbalayette.entite.RobotEntity;
import com.pelleetbalayette.platform.Reglages;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;

/** Bruit de moteur en boucle, attaché à un engin ; il monte et retombe avec le régime. */
public class MoteurSound extends AbstractTickableSoundInstance {

    private final Machine machine;
    private float regime;

    public MoteurSound(Machine machine) {
        super(machine instanceof RobotEntity ? PelleEtBalayette.SON_ASPIRATEUR.get() : PelleEtBalayette.SON_MOTEUR.get(),
            SoundSource.NEUTRAL, SoundInstance.createUnseededRandom());
        this.machine = machine;
        looping = true;
        delay = 0;
        volume = 0.0001f;
        suivre();
    }

    private void suivre() {
        x = machine.getX();
        y = machine.getY();
        z = machine.getZ();
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }

    @Override
    public void tick() {
        if (machine.isRemoved() || !machine.isAlive()) {
            stop();
            return;
        }
        suivre();
        // Moteur arrêté et redevenu silencieux : on libère le canal, Machine.tick le relancera.
        if (!machine.tourne() && regime < 0.02f) {
            stop();
            return;
        }
        float fort = Reglages.volumeMoteurs();
        if (machine instanceof RobotEntity) {
            regime += ((machine.tourne() ? 1 : 0) - regime) * 0.12f;
            volume = Math.max(0.0001f, regime * 0.22f * fort);
            pitch = 0.7f + 0.3f * regime;
        } else {
            double vx = machine.getX() - machine.xo, vz = machine.getZ() - machine.zo;
            float vitesse = (float) Math.min(1, Math.sqrt(vx * vx + vz * vz) / 0.28);
            regime += ((machine.tourne() ? 0.55f + 0.45f * vitesse : 0) - regime) * 0.12f;
            volume = Math.max(0.0001f, regime * 0.6f * fort);
            pitch = 0.65f + 0.55f * regime;
        }
    }
}
