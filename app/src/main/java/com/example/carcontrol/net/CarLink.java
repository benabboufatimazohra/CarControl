package com.example.carcontrol.net;

/**
 * Liaison avec la voiture. Une commande = une ligne de texte (voir PROTOCOLE.md).
 * Les implémentations envoient en arrière-plan : send() peut être appelé depuis n'importe quel thread.
 */
public interface CarLink {

    interface Listener {
        /** Une ligne reçue de la voiture (appelé sur un thread d'arrière-plan). */
        void onLine(String line);

        /** Erreur réseau (appelé sur un thread d'arrière-plan). */
        void onError(String message);
    }

    void start(Listener listener);

    void send(String command);

    /** Ferme la liaison, après avoir envoyé les commandes déjà demandées. */
    void stop();
}
