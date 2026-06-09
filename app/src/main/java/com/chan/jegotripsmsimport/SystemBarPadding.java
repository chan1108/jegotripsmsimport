package com.chan.jegotripsmsimport;

final class SystemBarPadding {
    private SystemBarPadding() {
    }

    static Padding scrollViewport(int left, int top, int right, int bottom) {
        return new Padding(
                nonNegative(left),
                nonNegative(top),
                nonNegative(right),
                nonNegative(bottom));
    }

    static Padding contentRoot(int pagePadding) {
        int padding = nonNegative(pagePadding);
        return new Padding(padding, padding, padding, padding);
    }

    private static int nonNegative(int value) {
        return Math.max(0, value);
    }

    static final class Padding {
        final int left;
        final int top;
        final int right;
        final int bottom;

        Padding(int left, int top, int right, int bottom) {
            this.left = left;
            this.top = top;
            this.right = right;
            this.bottom = bottom;
        }
    }
}
