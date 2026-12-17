package com.example.carcontrol.net;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;

/**
 * Liaison Wi-Fi en UDP : un datagramme par commande.
 * La voiture répond à l'adresse et au port d'où viennent les datagrammes.
 */
public final class UdpCarLink implements CarLink {

    private final String hote;
    private final int port;

    private final ExecutorService envoi = Executors.newSingleThreadExecutor();
    private volatile DatagramSocket socket;
    private volatile InetAddress adresse;
    private volatile boolean actif;

    public UdpCarLink(String hote, int port) {
        this.hote = hote;
        this.port = port;
    }

    @Override
    public void start(Listener listener) {
        actif = true;
        executer(() -> {
            try {
                adresse = InetAddress.getByName(hote);
                DatagramSocket s = new DatagramSocket();
                s.setSoTimeout(500);
                socket = s;
                Thread reception = new Thread(() -> recevoir(s, listener), "udp-reception");
                reception.setDaemon(true);
                reception.start();
            } catch (IOException e) {
                listener.onError("Connexion impossible : " + e.getMessage());
            }
        });
    }

    private void recevoir(DatagramSocket s, Listener listener) {
        byte[] tampon = new byte[512];
        while (actif && !s.isClosed()) {
            DatagramPacket paquet = new DatagramPacket(tampon, tampon.length);
            try {
                s.receive(paquet);
                String texte = new String(paquet.getData(), 0, paquet.getLength(), StandardCharsets.US_ASCII);
                for (String ligne : texte.split("\n")) {
                    ligne = ligne.trim();
                    if (!ligne.isEmpty()) listener.onLine(ligne);
                }
            } catch (SocketTimeoutException e) {
                // rien reçu : on reboucle pour vérifier « actif »
            } catch (IOException e) {
                if (actif) listener.onError("Réception : " + e.getMessage());
                return;
            }
        }
    }

    @Override
    public void send(String commande) {
        if (!actif) return;
        executer(() -> {
            DatagramSocket s = socket;
            if (s == null || s.isClosed()) return;
            byte[] octets = (commande + "\n").getBytes(StandardCharsets.US_ASCII);
            try {
                s.send(new DatagramPacket(octets, octets.length, adresse, port));
            } catch (IOException e) {
                // Wi-Fi coupé, réseau injoignable… : l'écran le verra (plus de réponse)
            }
        });
    }

    @Override
    public void stop() {
        executer(() -> {
            actif = false;
            DatagramSocket s = socket;
            if (s != null) s.close();
        });
        envoi.shutdown();
    }

    private void executer(Runnable r) {
        try {
            envoi.execute(r);
        } catch (RejectedExecutionException ignored) {
            // liaison déjà fermée
        }
    }
}
