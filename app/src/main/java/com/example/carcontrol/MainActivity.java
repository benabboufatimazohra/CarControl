package com.example.carcontrol;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.inputmethod.EditorInfo;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.carcontrol.databinding.ActivityMainBinding;

/** Accueil : on règle l'adresse de la voiture puis on lance le pilotage. */
public class MainActivity extends AppCompatActivity {

    static final String EXTRA_HOTE = "hote";
    static final String EXTRA_PORT = "port";
    static final String EXTRA_DEMO = "demo";

    private static final String PREFS = "connexion";
    /** Adresse habituelle d'un ESP32 en point d'accès Wi-Fi. */
    private static final String HOTE_PAR_DEFAUT = "192.168.4.1";
    private static final int PORT_PAR_DEFAUT = 4210;

    private ActivityMainBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Fond toujours sombre : icônes de la barre d'état en clair
        EdgeToEdge.enable(this,
                SystemBarStyle.dark(Color.TRANSPARENT),
                SystemBarStyle.dark(Color.TRANSPARENT));
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.racine, (v, insets) -> {
            Insets b = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout()
                    | WindowInsetsCompat.Type.ime());
            v.setPadding(b.left, b.top, b.right, b.bottom);
            return WindowInsetsCompat.CONSUMED;
        });

        if (savedInstanceState == null) {
            SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
            binding.saisieIp.setText(prefs.getString(EXTRA_HOTE, HOTE_PAR_DEFAUT));
            binding.saisiePort.setText(String.valueOf(prefs.getInt(EXTRA_PORT, PORT_PAR_DEFAUT)));
            binding.interrupteurDemo.setChecked(prefs.getBoolean(EXTRA_DEMO, false));
        }

        binding.saisiePort.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                connecter();
                return true;
            }
            return false;
        });
        binding.boutonConnecter.setOnClickListener(v -> connecter());
    }

    private void connecter() {
        boolean demo = binding.interrupteurDemo.isChecked();
        String hote = texte(binding.saisieIp.getText());
        int port = lirePort(texte(binding.saisiePort.getText()));

        boolean ipOk = demo || Patterns.IP_ADDRESS.matcher(hote).matches();
        boolean portOk = demo || port > 0;
        binding.champIp.setError(ipOk ? null : getString(R.string.erreur_ip));
        binding.champPort.setError(portOk ? null : getString(R.string.erreur_port));
        if (!ipOk || !portOk) return;

        SharedPreferences.Editor prefs = getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                .putString(EXTRA_HOTE, hote)
                .putBoolean(EXTRA_DEMO, demo);
        if (port > 0) prefs.putInt(EXTRA_PORT, port);
        prefs.apply();

        Intent intent = new Intent(this, ControlActivity.class)
                .putExtra(EXTRA_HOTE, hote)
                .putExtra(EXTRA_PORT, port)
                .putExtra(EXTRA_DEMO, demo);
        startActivity(intent);
    }

    private static String texte(CharSequence s) {
        return s == null ? "" : s.toString().trim();
    }

    /** Port entre 1 et 65535, ou -1 si la saisie est invalide. */
    private static int lirePort(String s) {
        if (TextUtils.isEmpty(s)) return -1;
        try {
            int p = Integer.parseInt(s);
            return p >= 1 && p <= 65535 ? p : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
