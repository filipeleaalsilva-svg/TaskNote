package com.leal.tasknote.common.data;

/**
 * Paletas de cores por prancheta (destaque/clipe, papel e textos),
 * mantidas em Java puro para consistencia entre GUI, HUD e testes.
 */
public final class ClipboardPalette {

    public static final int ACCENT_COUNT = 7;
    public static final int PAPER_STYLE_COUNT = 4;
    public static final int TEXT_COLOR_COUNT = 6;

    // 0: Blue, 1: Emerald, 2: Crimson, 3: Purple, 4: Amber, 5: Cyan, 6: Gold
    private static final int[] ACCENT_PRIMARY = new int[]{
        0xFF2185D0, 0xFF27AE60, 0xFFC0392B, 0xFF8E44AD, 0xFFD35400, 0xFF0097A7, 0xFFB7950B
    };
    private static final int[] ACCENT_LIGHT = new int[]{
        0xFF54A8E8, 0xFF58D68D, 0xFFEC7063, 0xFFBB8FCE, 0xFFF0B27A, 0xFF4DD0E1, 0xFFF4D03F
    };
    private static final int[] ACCENT_DARK = new int[]{
        0xFF165C96, 0xFF1E8449, 0xFF922B21, 0xFF6C3483, 0xFFA04000, 0xFF006064, 0xFF7D6608
    };

    // Textos para fundo claro vs fundo escuro (0 = Padrao, 1 = Azul, 2 = Verde, 3 = Vermelho, 4 = Roxo, 5 = Ambar)
    private static final int[] TEXT_ON_LIGHT = new int[]{
        0xFF22252A, 0xFF155A8A, 0xFF1B6B3A, 0xFF8E241B, 0xFF5B2C6F, 0xFF874A00
    };
    private static final int[] TEXT_ON_DARK = new int[]{
        0xFFE6E9EF, 0xFF7CC4F8, 0xFF7DCEA0, 0xFFF1948A, 0xFFD2B4DE, 0xFFF8C471
    };

    private ClipboardPalette() {
    }

    public static int clampAccent(int index) {
        if (index < 0 || index >= ACCENT_COUNT) {
            return 0;
        }
        return index;
    }

    public static int clampPaperStyle(int index) {
        if (index < 0 || index >= PAPER_STYLE_COUNT) {
            return 0;
        }
        return index;
    }

    public static int clampTextColor(int index) {
        if (index < 0 || index >= TEXT_COLOR_COUNT) {
            return 0;
        }
        return index;
    }

    public static int getAccentPrimary(int index) {
        return ACCENT_PRIMARY[clampAccent(index)];
    }

    public static int getAccentLight(int index) {
        return ACCENT_LIGHT[clampAccent(index)];
    }

    public static int getAccentDark(int index) {
        return ACCENT_DARK[clampAccent(index)];
    }

    /**
     * PaperStyle: 0 = seguir config global, 1 = claro, 2 = escuro, 3 = sepia/pergaminho.
     */
    public static boolean isDarkPaper(int paperStyle, boolean globalDark) {
        int style = clampPaperStyle(paperStyle);
        if (style == 2) {
            return true;
        }
        if (style == 1 || style == 3) {
            return false;
        }
        return globalDark;
    }

    public static int getPaperBackground(int paperStyle, boolean globalDark) {
        int style = clampPaperStyle(paperStyle);
        if (style == 3) {
            return 0xFFEFE4CE;
        }
        return isDarkPaper(style, globalDark) ? 0xFF1C2026 : 0xFFF7F4EB;
    }

    public static int getPaperLineColor(int paperStyle, boolean globalDark) {
        int style = clampPaperStyle(paperStyle);
        if (style == 3) {
            return 0xFFD9C9AA;
        }
        return isDarkPaper(style, globalDark) ? 0xFF272D36 : 0xFFE5DFCE;
    }

    public static int getTextColor(int textColorIndex, boolean darkPaper) {
        int idx = clampTextColor(textColorIndex);
        return darkPaper ? TEXT_ON_DARK[idx] : TEXT_ON_LIGHT[idx];
    }
}
