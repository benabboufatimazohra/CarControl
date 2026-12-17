package com.example.carcontrol.net;

import java.util.Locale;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Fausse voiture, pour essayer l'application sans matériel :
 * elle répond aux PING et envoie une télémétrie inventée.
 */
public final class DemoCarLink implements CarLink {

    private final ScheduledExecutorService horloge = Executors.newSingleThreadScheduledExecutor();
    private volatile Listener listener;
    private volatile int gauche, droit;
    private final long debut = System.currentTimeMillis();
    private float distance = 80f;

    @Override
    public void start(Listener l) {
        listener = l;
        horloge.scheduleWithFixedDelay(this::telemetrie, 300, 200, TimeUnit.MILLISECONDS);
    }

    private void telemetrie() {
        // La distance diminue quand on avance, remonte sinon
        float avance = (gauche + droit) / 200f;
        distance += avance > 0 ? -avance * 6f : 2f;
        distance = Math.max(5f, Math.min(150f, distance));
        float secondes = (System.currentTimeMillis() - debut) / 1000f;
        float batterie = Math.max(6.6f, 8.2f - secondes * 0.002f);
        listener.onLine(String.format(Locale.ROOT, "TEL dist=%d bat=%.2f g=%d d=%d",
                Math.round(distance), batterie, gauche, droit));
    }

    @Override
    public void send(String commande) {
        if (horloge.isShutdown()) return;
        String[] mots = commande.trim().split(" ");
        switch (mots[0]) {
            case "PING":
                // Petite latence simulée
                horloge.schedule(() -> listener.onLine("PONG " + mots[1]), 15, TimeUnit.MILLISECONDS);
                break;
            case "MOT":
                gauche = Integer.parseInt(mots[1]);
                droit = Integer.parseInt(mots[2]);
                break;
            case "STOP":
                gauche = 0;
                droit = 0;
                break;
            default:
                break;
        }
    }

    @Override
    public void stop() {
        horloge.shutdownNow();
    }
}
