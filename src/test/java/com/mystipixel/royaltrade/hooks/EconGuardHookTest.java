package com.mystipixel.royaltrade.hooks;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EconGuardHookTest {

    @Test
    void aShortItemTextIsKeptWhole() {
        assertEquals("1x DIAMOND", EconGuardHook.fit("1x DIAMOND"));
        assertEquals(255, EconGuardHook.fit("x".repeat(255)).length());
    }

    @Test
    void aLongItemTextIsCutToTheLedgerColumnWithAMarker() {
        String cut = EconGuardHook.fit("x".repeat(400));
        assertEquals(255, cut.length());
        assertTrue(cut.endsWith("..."));
    }

    @Test
    void theCutNeverSplitsASurrogatePair() {
        // the pair straddles the cut point
        String cut = EconGuardHook.fit("x".repeat(251) + "💎" + "x".repeat(100));
        assertTrue(cut.endsWith("..."));
        assertFalse(Character.isHighSurrogate(cut.charAt(cut.length() - 4)));
        assertTrue(cut.length() <= 255);
    }
}
