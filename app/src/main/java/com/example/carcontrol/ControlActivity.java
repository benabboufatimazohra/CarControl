package com.example.carcontrol;

import android.annotation.SuppressLint;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;

import androidx.annotation.ColorRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.carcontrol.databinding.ActivityControlBinding;

import java.util.function.IntConsumer;

/** Écran de pilotage de la voiture. */
public class ControlActivity extends AppCompatActivity {

    /** En dessous : rouge ; en dessous de ATTENTION : orange (en cm). */
    private static final int DISTANCE_DANGER = 20;
    private static final int DISTANCE_ATTENTION = 40;
    private static final int DISTANCE_MAX_JAUGE = 100;

    private ActivityControlBinding binding;
    private ControlViewModel vm;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityControlBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        pleinEcran();

        String hote = getIntent().getStringExtra(MainActivity.EXTRA_HOTE);
        int port = getIntent().getIntExtra(MainActivity.EXTRA_PORT, 0);
        boolean demo = getIntent().getBooleanExtra(MainActivity.EXTRA_DEMO, false);

        binding.texteAdresse.setText(demo
                ? getString(R.string.demo)
                : getString(R.string.adresse_port, hote, port));

        vm = new ViewModelProvider(this).get(ControlViewModel.class);
        vm.connecter(hote, port, demo);

        brancherCommandes();
        vm.getEtat().observe(this, this::afficher);
    }

    private void pleinEcran() {
        // L'écran reste allumé pendant qu'on pilote, et les barres système se cachent
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        WindowInsetsControllerCompat barres =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        barres.hide(WindowInsetsCompat.Type.systemBars());
        barres.setSystemBarsBehavior(WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);

        // On évite seulement l'encoche de la caméra
        ViewCompat.setOnApplyWindowInsetsListener(binding.racine, (v, insets) -> {
            Insets e = insets.getInsets(WindowInsetsCompat.Type.displayCutout());
            v.setPadding(e.left, e.top, e.right, e.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
    }

    private void brancherCommandes() {
        binding.boutonRetour.setOnClickListener(v -> finish());

        binding.joystick.setOnMoveListener((x, y) -> vm.setJoystick(x, y));

        binding.modeManuel.setOnClickListener(v -> choisirMode(DriveMode.MANUEL));
        binding.modeLigne.setOnClickListener(v -> choisirMode(DriveMode.LIGNE));
        binding.modeObstacles.setOnClickListener(v -> choisirMode(DriveMode.OBSTACLES));
        afficherMode(DriveMode.MANUEL);

        binding.boutonPhares.addOnCheckedChangeListener((b, coche) -> vm.setPhares(coche));
        binding.boutonWarnings.addOnCheckedChangeListener((b, coche) -> vm.setWarnings(coche));

        maintenir(binding.boutonKlaxon, actif -> vm.setKlaxon(actif == 1));
        maintenir(binding.boutonPivotGauche, actif -> vm.setPivot(-actif));
        maintenir(binding.boutonPivotDroite, actif -> vm.setPivot(actif));

        binding.boutonStop.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            vm.arretUrgence();
        });

        binding.curseurLimite.setValue(vm.getLimiteVitesse());
        afficherLimite(vm.getLimiteVitesse());
        binding.curseurLimite.addOnChangeListener((curseur, valeur, parUtilisateur) -> {
            vm.setLimiteVitesse(Math.round(valeur));
            afficherLimite(Math.round(valeur));
        });
    }

    /**
     * Bouton qui agit tant qu'on appuie dessus : action(1) quand le doigt se pose,
     * action(0) quand il se lève.
     */
    @SuppressLint("ClickableViewAccessibility")
    private static void maintenir(View bouton, IntConsumer action) {
        bouton.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    action.accept(1);
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    action.accept(0);
                    break;
                default:
                    break;
            }
            return false; // laisse le bouton afficher son effet d'appui
        });
    }

    private void afficherLimite(int pourcent) {
        binding.texteLimite.setText(getString(R.string.limite_vitesse, pourcent));
    }

    private void afficher(CarState s) {
        // Liaison
        @ColorRes int couleurLien;
        switch (s.lien) {
            case CONNECTE:
                couleurLien = R.color.succes;
                break;
            case PERDU:
                couleurLien = R.color.danger;
                break;
            default:
                couleurLien = R.color.attention;
                break;
        }
        binding.pointStatut.setBackgroundTintList(ColorStateList.valueOf(couleur(couleurLien)));

        if (s.lien == CarState.Lien.CONNECTE && s.latenceMs >= 0) {
            binding.texteLatence.setText(getString(R.string.latence, s.latenceMs));
        } else if (s.lien == CarState.Lien.PERDU) {
            binding.texteLatence.setText(s.erreur != null ? s.erreur : getString(R.string.lien_perdu));
        } else if (s.lien == CarState.Lien.CONNEXION) {
            binding.texteLatence.setText(R.string.lien_connexion);
        } else {
            binding.texteLatence.setText(R.string.latence_inconnue);
        }

        binding.texteBatterie.setText(Float.isNaN(s.batterieV)
                ? getString(R.string.batterie_inconnue)
                : getString(R.string.batterie, s.batterieV));

        // Distance
        if (s.distanceCm < 0) {
            binding.texteDistance.setText(R.string.distance_inconnue);
            binding.jaugeDistance.setProgressCompat(0, true);
        } else {
            binding.texteDistance.setText(String.valueOf(s.distanceCm));
            binding.jaugeDistance.setProgressCompat(Math.min(s.distanceCm, DISTANCE_MAX_JAUGE), true);
            int c = s.distanceCm < DISTANCE_DANGER ? R.color.danger
                    : s.distanceCm < DISTANCE_ATTENTION ? R.color.attention
                    : R.color.succes;
            binding.jaugeDistance.setIndicatorColor(couleur(c));
        }

        // Moteurs
        binding.texteMoteurGauche.setText(getString(R.string.pourcent, s.moteurGauche));
        binding.texteMoteurDroit.setText(getString(R.string.pourcent, s.moteurDroit));

        // Mode (peut changer tout seul, par ex. après un STOP)
        afficherMode(s.mode);
    }

    private void choisirMode(DriveMode mode) {
        vm.setMode(mode);
        afficherMode(mode);
    }

    /** Un seul segment coché : celui du mode en cours. */
    private void afficherMode(DriveMode mode) {
        binding.modeManuel.setChecked(mode == DriveMode.MANUEL);
        binding.modeLigne.setChecked(mode == DriveMode.LIGNE);
        binding.modeObstacles.setChecked(mode == DriveMode.OBSTACLES);
        boolean manuel = mode == DriveMode.MANUEL;
        binding.joystick.setEnabled(manuel);
        binding.boutonPivotGauche.setEnabled(manuel);
        binding.boutonPivotDroite.setEnabled(manuel);
        binding.texteModeAuto.setVisibility(manuel ? View.GONE : View.VISIBLE);
    }

    private int couleur(@ColorRes int id) {
        return ContextCompat.getColor(this, id);
    }

    @Override
    protected void onStart() {
        super.onStart();
        vm.reprendre();
    }

    @Override
    protected void onStop() {
        // Application en arrière-plan, appel entrant… : la voiture s'arrête
        vm.pause();
        super.onStop();
    }
}
