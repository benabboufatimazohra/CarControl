package com.example.carcontrol;

import java.util.Objects;

/** Photo instantanée de l'état de la voiture, affichée par l'écran de pilotage. */
public final class CarState {

    public enum Lien {
        /** On attend la première réponse de la voiture. */
        CONNEXION,
        /** La voiture répond. */
        CONNECTE,
        /** Plus de réponse depuis un moment. */
        PERDU
    }

    public final Lien lien;
    /** Distance devant la voiture en cm, -1 si inconnue. */
    public final int distanceCm;
    /** Tension de la batterie en volts, NaN si inconnue. */
    public final float batterieV;
    /** Aller-retour d'un message en ms, -1 si inconnu. */
    public final int latenceMs;
    public final int moteurGauche;
    public final int moteurDroit;
    public final DriveMode mode;
    /** Message d'erreur réseau, ou null. */
    public final String erreur;

    public CarState(Lien lien, int distanceCm, float batterieV, int latenceMs,
                    int moteurGauche, int moteurDroit, DriveMode mode, String erreur) {
        this.lien = lien;
        this.distanceCm = distanceCm;
        this.batterieV = batterieV;
        this.latenceMs = latenceMs;
        this.moteurGauche = moteurGauche;
        this.moteurDroit = moteurDroit;
        this.mode = mode;
        this.erreur = erreur;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CarState)) return false;
        CarState s = (CarState) o;
        return lien == s.lien && distanceCm == s.distanceCm
                && Float.compare(batterieV, s.batterieV) == 0
                && latenceMs == s.latenceMs && moteurGauche == s.moteurGauche
                && moteurDroit == s.moteurDroit && mode == s.mode
                && Objects.equals(erreur, s.erreur);
    }

    @Override
    public int hashCode() {
        return Objects.hash(lien, distanceCm, batterieV, latenceMs, moteurGauche, moteurDroit, mode, erreur);
    }
}
