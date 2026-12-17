package com.example.carcontrol;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.carcontrol.net.CarLink;
import com.example.carcontrol.net.DemoCarLink;
import com.example.carcontrol.net.Protocol;
import com.example.carcontrol.net.UdpCarLink;

import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Garde la liaison avec la voiture (elle survit à la rotation de l'écran) et
 * envoie les commandes à intervalle régulier.
 *
 * Toutes les 100 ms : « MOT g d » (en mode manuel). Ce flux continu sert aussi de
 * « battement de cœur » : si la voiture ne reçoit plus rien, elle doit s'arrêter seule.
 * Toutes les secondes : PING (pour la latence) et rappel de l'état (mode, phares…),
 * car un datagramme UDP peut se perdre.
 */
public class ControlViewModel extends ViewModel {

    static final long PERIODE_MS = 100;
    private static final int TICKS_PAR_SECONDE = (int) (1000 / PERIODE_MS);
    private static final long DELAI_PERDU_MS = 1500;
    private static final long DELAI_PREMIERE_REPONSE_MS = 3000;

    private final MutableLiveData<CarState> etat = new MutableLiveData<>();

    private CarLink lien;
    private ScheduledExecutorService horloge;

    // Commandes de l'utilisateur (écrites par le thread de l'interface)
    private volatile float joyX, joyY;
    private volatile int pivot;
    private volatile int limiteVitesse = 60;
    private volatile DriveMode mode = DriveMode.MANUEL;
    private volatile boolean phares, warnings, klaxon;
    /** Après un STOP, on n'avance plus tant que le joystick n'est pas revenu au centre. */
    private volatile boolean arretVerrouille;
    private volatile boolean enPause;

    // Ce que dit la voiture (écrit par le thread de réception)
    private volatile long debut, derniereReception;
    private volatile int distanceCm = -1;
    private volatile float batterieV = Float.NaN;
    private volatile int latenceMs = -1;
    private volatile Integer moteurGaucheLu, moteurDroitLu;
    private volatile String erreur;

    // Utilisés seulement par le thread de l'horloge
    private int tick;
    private int numeroPing;
    private volatile long envoiPing;
    private volatile int pingAttendu = -1;
    private int[] moteursEnvoyes = {0, 0};
    private CarState dernierEtat;

    public LiveData<CarState> getEtat() {
        return etat;
    }

    /** Ouvre la liaison (ne fait rien si elle est déjà ouverte, par ex. après une rotation). */
    public void connecter(String hote, int port, boolean demo) {
        if (lien != null) return;
        lien = demo ? new DemoCarLink() : new UdpCarLink(hote, port);
        debut = System.currentTimeMillis();
        lien.start(new CarLink.Listener() {
            @Override
            public void onLine(String ligne) {
                recevoir(ligne);
            }

            @Override
            public void onError(String message) {
                erreur = message;
            }
        });
        horloge = Executors.newSingleThreadScheduledExecutor();
        horloge.scheduleWithFixedDelay(this::battement, 0, PERIODE_MS, TimeUnit.MILLISECONDS);
    }

    // ---- Commandes venant de l'écran ----

    public void setJoystick(float x, float y) {
        joyX = x;
        joyY = y;
        if (x == 0f && y == 0f) arretVerrouille = false;
    }

    public void setPivot(int sens) {
        pivot = sens;
        if (sens == 0) arretVerrouille = false;
    }

    public void setLimiteVitesse(int pourcent) {
        limiteVitesse = pourcent;
    }

    public int getLimiteVitesse() {
        return limiteVitesse;
    }

    public void setMode(DriveMode m) {
        if (mode == m) return;
        mode = m;
        envoyer(Protocol.mode(m));
    }

    public void setPhares(boolean allumes) {
        phares = allumes;
        envoyer(Protocol.phares(allumes));
    }

    public void setWarnings(boolean allumes) {
        warnings = allumes;
        envoyer(Protocol.warnings(allumes));
    }

    public void setKlaxon(boolean actif) {
        if (klaxon == actif) return;
        klaxon = actif;
        envoyer(Protocol.klaxon(actif));
    }

    /** Arrêt d'urgence : la voiture s'arrête et repasse en mode manuel. */
    public void arretUrgence() {
        arretVerrouille = true;
        pivot = 0;
        mode = DriveMode.MANUEL;
        // Envoyé deux fois : en UDP un paquet peut se perdre
        envoyer(Protocol.STOP);
        envoyer(Protocol.STOP);
        envoyer(Protocol.mode(DriveMode.MANUEL));
    }

    /** L'écran passe en arrière-plan : on arrête la voiture par sécurité. */
    public void pause() {
        enPause = true;
        joyX = 0;
        joyY = 0;
        pivot = 0;
        klaxon = false;
        mode = DriveMode.MANUEL;
        envoyer(Protocol.STOP);
        envoyer(Protocol.klaxon(false));
        envoyer(Protocol.mode(DriveMode.MANUEL));
    }

    public void reprendre() {
        enPause = false;
    }

    // ---- Boucle d'envoi ----

    private void battement() {
        try {
            if (!enPause) {
                if (mode == DriveMode.MANUEL) {
                    moteursEnvoyes = arretVerrouille
                            ? new int[]{0, 0}
                            : DriveMixer.mix(joyX, joyY, pivot, limiteVitesse);
                    envoyer(Protocol.moteurs(moteursEnvoyes[0], moteursEnvoyes[1]));
                } else {
                    moteursEnvoyes = new int[]{0, 0};
                }
                if (tick % TICKS_PAR_SECONDE == 0) {
                    envoyer(Protocol.mode(mode));
                    envoyer(Protocol.phares(phares));
                    envoyer(Protocol.warnings(warnings));
                    envoyer(Protocol.klaxon(klaxon));
                }
            }
            if (tick % TICKS_PAR_SECONDE == 0) {
                numeroPing++;
                pingAttendu = numeroPing;
                envoiPing = System.currentTimeMillis();
                envoyer(Protocol.ping(numeroPing));
            }
            tick++;
            publier();
        } catch (RuntimeException e) {
            // Une erreur ne doit pas arrêter la boucle (sinon plus de battement de cœur)
            erreur = e.getMessage();
        }
    }

    private void recevoir(String ligne) {
        long maintenant = System.currentTimeMillis();
        int pong = Protocol.lirePong(ligne);
        if (pong >= 0) {
            derniereReception = maintenant;
            if (pong == pingAttendu) latenceMs = (int) (maintenant - envoiPing);
            return;
        }
        Map<String, String> tel = Protocol.lireTelemetrie(ligne);
        if (tel == null) return;
        derniereReception = maintenant;
        erreur = null;
        distanceCm = lireEntier(tel.get("dist"), distanceCm);
        batterieV = lireReel(tel.get("bat"), batterieV);
        if (tel.containsKey("g") && tel.containsKey("d")) {
            moteurGaucheLu = lireEntier(tel.get("g"), 0);
            moteurDroitLu = lireEntier(tel.get("d"), 0);
        }
    }

    private void publier() {
        long maintenant = System.currentTimeMillis();
        CarState.Lien l;
        if (derniereReception == 0) {
            l = maintenant - debut < DELAI_PREMIERE_REPONSE_MS ? CarState.Lien.CONNEXION : CarState.Lien.PERDU;
        } else {
            l = maintenant - derniereReception < DELAI_PERDU_MS ? CarState.Lien.CONNECTE : CarState.Lien.PERDU;
        }
        // Si la voiture dit à quelle vitesse tournent ses moteurs, on la croit
        Integer g = moteurGaucheLu, d = moteurDroitLu;
        int mg = g != null ? g : moteursEnvoyes[0];
        int md = d != null ? d : moteursEnvoyes[1];
        CarState s = new CarState(l, distanceCm, batterieV, latenceMs, mg, md, mode, erreur);
        if (!s.equals(dernierEtat)) {
            dernierEtat = s;
            etat.postValue(s);
        }
    }

    private void envoyer(String commande) {
        CarLink l = lien;
        if (l != null) l.send(commande);
    }

    private static int lireEntier(String texte, int defaut) {
        if (texte == null) return defaut;
        try {
            return Math.round(Float.parseFloat(texte));
        } catch (NumberFormatException e) {
            return defaut;
        }
    }

    private static float lireReel(String texte, float defaut) {
        if (texte == null) return defaut;
        try {
            return Float.parseFloat(texte);
        } catch (NumberFormatException e) {
            return defaut;
        }
    }

    @Override
    protected void onCleared() {
        if (horloge != null) horloge.shutdownNow();
        if (lien != null) {
            lien.send(Protocol.STOP);
            lien.send(Protocol.klaxon(false));
            lien.stop();
        }
    }
}
