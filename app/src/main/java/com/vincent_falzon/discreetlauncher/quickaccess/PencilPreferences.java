package com.vincent_falzon.discreetlauncher.quickaccess;
import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
public final class PencilPreferences {
    private static final String FILE = "smart_edge_pencil";
    private static final String KEY_COLOR = "pencil_color";
    private static final String KEY_WIDTH = "pencil_width_dp";
    private static final String KEY_TREE_URI  = "pencil_tree_uri";
    private SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(FILE, 0);
    }
    public static int getColor(Context c) {
        return c.getApplicationContext().getSharedPreferences(FILE, 0).getInt(KEY_COLOR, 0xFFFF3B30);
    }
    public static void setColor(Context c, int color) {
        c.getApplicationContext().getSharedPreferences(FILE, 0).edit().putInt(KEY_COLOR, color).apply();
    }
    public static float getWidth(Context c) {
        float w = c.getApplicationContext().getSharedPreferences(FILE, 0).getFloat(KEY_WIDTH , 5.0f);
        return Math.max(1.0f, Math.min(24.0f, w));
    }
    public static void setWidth(Context c, float w) {
        float cv = Math.max(1.0f, Math.min(24.0f, w));
        c.getApplicationContext().getSharedPreferences(FILE, 0).edit().putFloat(KEY_WIDTH, cv).apply();
    }
    public static Uri getFolder(Context c) {
        String s = c.getApplicationContext().getSharedPreferences(FILE, 0).getString(KEY_TREE_URI , null);
        return s != null ? Uri.parse(s) : null;
    }
    public static void setFolder(Context c, Uri uri) {
        c.getApplicationContext().getSharedPreferences(FILE, 0).edit().putString(KEY_TREE_URI, uri != null ? uri.toString() : null).apply();
    }
}
