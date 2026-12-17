package com.example.carcontrol.net;

import com.example.carcontrol.DriveMode;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Fabrique et lit les messages texte échangés avec la voiture (voir PROTOCOLE.md). */
public final class Protocol {

    public static final String STOP = "STOP";

    private Protocol() {
    }

    // ---- Téléphone -> voiture ----

    public static String moteurs(int gauche, int droit) {
        return "MOT " + gauche + " " + droit;
    }

    public static String mode(DriveMode mode) {
        return "MODE " + mode.code;
    }

    public static String phares(boolean allumes) {
        return "PHARES " + (allumes ? 1 : 0);
    }

    public static String warnings(boolean allumes) {
        return "WARN " + (allumes ? 1 : 0);
    }

    public static String klaxon(boolean actif) {
        return "KLAXON " + (actif ? 1 : 0);
    }

    public static String ping(int numero) {
        return "PING " + numero;
    }

    // ---- Voiture -> téléphone ----

    /** Numéro d'un « PONG n », ou -1 si la ligne n'en est pas un. */
    public static int lirePong(String ligne) {
        if (ligne == null || !ligne.startsWith("PONG ")) return -1;
        try {
            return Integer.parseInt(ligne.substring(5).trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /**
     * Valeurs d'une ligne « TEL cle=valeur cle=valeur ... », ou null si la ligne n'en est pas une.
     * Les clés sont mises en minuscules.
     */
    public static Map<String, String> lireTelemetrie(String ligne) {
        if (ligne == null || !(ligne.equals("TEL") || ligne.startsWith("TEL "))) return null;
        Map<String, String> valeurs = new HashMap<>();
        for (String morceau : ligne.substring(3).trim().split("\\s+")) {
            int egal = morceau.indexOf('=');
            if (egal > 0) {
                valeurs.put(morceau.substring(0, egal).toLowerCase(Locale.ROOT), morceau.substring(egal + 1));
            }
        }
        return valeurs;
    }
}
