package org.telegram.messenger;

import android.content.SharedPreferences;

import java.util.ArrayList;

/** Keeps messages that others delete and remembers them so they get a trash mark. */
public class HoneyDeleted {
    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("honeygram_deleted", 0);
    }

    public static boolean isEnabled() {
        return prefs().getBoolean("enabled", true);
    }

    public static void setEnabled(boolean value) {
        prefs().edit().putBoolean("enabled", value).apply();
    }

    /** Returns the ids that should really be removed. */
    public static ArrayList<Integer> filter(int account, long channelId, ArrayList<Integer> ids) {
        if (!isEnabled()) return ids;
        final SharedPreferences.Editor editor = prefs().edit();
        for (Integer id : ids) {
            editor.putBoolean(account + ":" + channelId + ":" + id, true);
        }
        editor.apply();
        return new ArrayList<>();
    }

    public static boolean isDeleted(int account, long channelId, int id) {
        return prefs().contains(account + ":" + channelId + ":" + id);
    }
}
