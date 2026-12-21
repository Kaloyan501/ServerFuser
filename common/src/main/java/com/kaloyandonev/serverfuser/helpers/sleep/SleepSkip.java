package com.kaloyandonev.serverfuser.helpers.sleep;

public class SleepSkip {
    private static volatile boolean forced = false;
    public static volatile boolean requested = false;

    public static void request() { forced = true;}
    public static void clear() { forced = false; }
    public static boolean isForced() { return forced; }


}
