package com.pelleetbalayette.client;

import com.pelleetbalayette.PelleEtBalayette;
import com.pelleetbalayette.entite.BalayeuseEntity;
import com.pelleetbalayette.entite.Machine;
import com.pelleetbalayette.entite.RobotEntity;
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
        if (machine instanceof RobotEntity robot) {
            boolean tourne = robot.etat() == RobotEntity.MENAGE || robot.etat() == RobotEntity.RETOUR;
            regime += ((tourne ? 1 : 0) - regime) * 0.12f;
            volume = Math.max(0.0001f, regime * 0.22f);
            pitch = 0.7f + 0.3f * regime;
        } else {
            double vx = machine.getX() - machine.xo, vz = machine.getZ() - machine.zo;
            float vitesse = (float) Math.min(1, Math.sqrt(vx * vx + vz * vz) / 0.28);
            regime += ((((BalayeuseEntity) machine).isVehicle() ? 0.55f + 0.45f * vitesse : 0) - regime) * 0.12f;
            volume = Math.max(0.0001f, regime * 0.6f);
            pitch = 0.65f + 0.55f * regime;
        }
    }
}
