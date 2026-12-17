package com.example.carcontrol.net;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.example.carcontrol.DriveMode;

import org.junit.Test;

import java.util.Map;

public class ProtocolTest {

    @Test
    public void commandes() {
        assertEquals("MOT 60 -20", Protocol.moteurs(60, -20));
        assertEquals("MODE OBST", Protocol.mode(DriveMode.OBSTACLES));
        assertEquals("PHARES 1", Protocol.phares(true));
        assertEquals("KLAXON 0", Protocol.klaxon(false));
    }

    @Test
    public void pong() {
        assertEquals(12, Protocol.lirePong("PONG 12"));
        assertEquals(-1, Protocol.lirePong("PONG x"));
        assertEquals(-1, Protocol.lirePong("TEL dist=3"));
    }

    @Test
    public void telemetrie() {
        Map<String, String> t = Protocol.lireTelemetrie("TEL dist=42 BAT=7.6  g=60 bizarre");
        assertEquals("42", t.get("dist"));
        assertEquals("7.6", t.get("bat"));
        assertEquals("60", t.get("g"));
        assertEquals(3, t.size());
        assertNull(Protocol.lireTelemetrie("PONG 1"));
        assertNull(Protocol.lireTelemetrie("TELEPHONE"));
    }
}
