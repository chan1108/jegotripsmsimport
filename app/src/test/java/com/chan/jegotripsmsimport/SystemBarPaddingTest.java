package com.chan.jegotripsmsimport;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class SystemBarPaddingTest {
    @Test
    public void scrollViewportUsesSystemBarInsets() {
        SystemBarPadding.Padding padding = SystemBarPadding.scrollViewport(2, 24, 3, 48);

        assertEquals(2, padding.left);
        assertEquals(24, padding.top);
        assertEquals(3, padding.right);
        assertEquals(48, padding.bottom);
    }

    @Test
    public void contentRootKeepsOnlyPagePadding() {
        SystemBarPadding.Padding padding = SystemBarPadding.contentRoot(20);

        assertEquals(20, padding.left);
        assertEquals(20, padding.top);
        assertEquals(20, padding.right);
        assertEquals(20, padding.bottom);
    }

    @Test
    public void paddingValuesAreNeverNegative() {
        SystemBarPadding.Padding viewportPadding = SystemBarPadding.scrollViewport(-1, -2, -3, -4);
        SystemBarPadding.Padding contentPadding = SystemBarPadding.contentRoot(-20);

        assertEquals(0, viewportPadding.left);
        assertEquals(0, viewportPadding.top);
        assertEquals(0, viewportPadding.right);
        assertEquals(0, viewportPadding.bottom);
        assertEquals(0, contentPadding.left);
        assertEquals(0, contentPadding.top);
        assertEquals(0, contentPadding.right);
        assertEquals(0, contentPadding.bottom);
    }
}
