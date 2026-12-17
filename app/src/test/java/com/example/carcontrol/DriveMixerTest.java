package com.example.carcontrol;

import static org.junit.Assert.assertArrayEquals;

import org.junit.Test;

public class DriveMixerTest {

    @Test
    public void auCentre_lesMoteursSontArretes() {
        assertArrayEquals(new int[]{0, 0}, DriveMixer.mix(0f, 0f, 0, 100));
    }

    @Test
    public void toutDroit_lesDeuxMoteursALaLimite() {
        assertArrayEquals(new int[]{60, 60}, DriveMixer.mix(0f, 1f, 0, 60));
        assertArrayEquals(new int[]{-60, -60}, DriveMixer.mix(0f, -1f, 0, 60));
    }

    @Test
    public void tournerADroite_laRoueGaucheVaPlusVite() {
        int[] m = DriveMixer.mix(0.5f, 1f, 0, 100);
        assertArrayEquals(new int[]{100, 33}, m);
    }

    @Test
    public void pivot_lesRouesTournentEnSensInverse() {
        assertArrayEquals(new int[]{-50, 50}, DriveMixer.mix(0f, 1f, -1, 50));
        assertArrayEquals(new int[]{50, -50}, DriveMixer.mix(0f, 0f, 1, 50));
    }

    @Test
    public void zoneMorte_petitsMouvementsIgnores() {
        assertArrayEquals(new int[]{0, 0}, DriveMixer.mix(0.05f, -0.05f, 0, 100));
    }

    @Test
    public void limiteBornee() {
        assertArrayEquals(new int[]{100, 100}, DriveMixer.mix(0f, 1f, 0, 250));
    }
}
