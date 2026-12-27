package ru.gomax;
import android.graphics.Color;

/** 0 - iOS 6, 1 - Nokia Lumia, 2 - Windows Phone 7, дальше 120 цветов. Всё в светлом и тёмном виде. */
class Theme {
    static final int COUNT = 123;
    static boolean dark;
    static String name(int i) {
        if (i == 0) return "iOS 6";
        if (i == 1) return "Nokia Lumia";
        if (i == 2) return "Windows Phone 7";
        return "Цвет " + (i - 2);
    }
    static int[] get(int i) {
        // bar, btn, bg, list, chat, text, sub, mine, mineText, theirs, radius, gloss
        int text = dark ? 0xffffffff : 0xff000000, sub = dark ? 0xff9a9a9f : 0xff666666, theirs = dark ? 0xff3a3a3e : 0xffe8e8e8;
        if (i == 0) return new int[]{dark ? 0xff3a3a3e : 0xff6d88b0, dark ? 0xff55555c : 0xff4971ab, dark ? 0xff2b2b2e : 0xffc5ccd4,
            dark ? 0xff1c1c1e : 0xffffffff, dark ? 0xff242427 : 0xffdbe2ed, text, sub,
            dark ? 0xff3d6fb6 : 0xffbdea74, text, theirs, 16, 1};
        int page = dark ? 0xff000000 : 0xffffffff;
        if (i < 3) {
            int accent = i == 1 ? 0xff1ba1e2 : 0xffd80073;
            return new int[]{page == 0xffffffff ? accent : page, accent, page, page, page, text, sub, accent, 0xffffffff, theirs, 0, 0};
        }
        int n = i - 3, kind = n % 3;
        int main = Color.HSVToColor(new float[]{(n / 3) * 9f, kind == 0 ? .75f : kind == 1 ? .6f : .9f, kind == 0 ? .6f : kind == 1 ? .75f : .4f});
        int bg = Color.HSVToColor(new float[]{(n / 3) * 9f, dark ? .4f : .1f, dark ? .14f : .98f});
        return new int[]{main, main, bg, bg, bg, text, sub, main, 0xffffffff, theirs, kind == 1 ? 18 : 8, kind == 0 ? 0 : 1};
    }
}