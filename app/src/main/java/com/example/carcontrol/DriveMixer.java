package com.example.carcontrol;

/**
 * Transforme la position du joystick en vitesses des deux moteurs
 * (conduite « différentielle », comme un char : on tourne en faisant
 * aller une roue plus vite que l'autre).
 */
public final class DriveMixer {

    /** En dessous de cette valeur, le joystick est considéré au centre. */
    static final float ZONE_MORTE = 0.08f;

    private DriveMixer() {
    }

    /**
     * @param x       direction, de -1 (gauche) à 1 (droite)
     * @param y       vitesse, de -1 (reculer) à 1 (avancer)
     * @param pivot   -1 pivoter à gauche, 1 pivoter à droite, 0 sinon (prioritaire sur le joystick)
     * @param limite  limite de vitesse en %, de 0 à 100
     * @return {moteur gauche, moteur droit}, chacun de -100 à 100 (%)
     */
    public static int[] mix(float x, float y, int pivot, int limite) {
        limite = Math.max(0, Math.min(100, limite));
        if (pivot != 0) {
            int v = Integer.signum(pivot) * limite;
            return new int[]{v, -v};
        }
        x = zoneMorte(x);
        y = zoneMorte(y);
        float gauche = y + x;
        float droite = y - x;
        float max = Math.max(1f, Math.max(Math.abs(gauche), Math.abs(droite)));
        return new int[]{
                Math.round(gauche / max * limite),
                Math.round(droite / max * limite)
        };
    }

    private static float zoneMorte(float v) {
        if (Float.isNaN(v) || Math.abs(v) < ZONE_MORTE) return 0f;
        return Math.max(-1f, Math.min(1f, v));
    }
}
