package com.example.carcontrol;

/** Modes de conduite de la voiture, avec leur code dans le protocole. */
public enum DriveMode {
    /** Le téléphone pilote la voiture avec le joystick. */
    MANUEL("MANU"),
    /** La voiture suit une ligne au sol, seule. */
    LIGNE("LIGNE"),
    /** La voiture roule seule et évite les obstacles. */
    OBSTACLES("OBST");

    public final String code;

    DriveMode(String code) {
        this.code = code;
    }
}
