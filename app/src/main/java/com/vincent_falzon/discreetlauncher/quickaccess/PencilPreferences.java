package com.vincent_falzon.discreetlauncher.quickaccess;
import android.content.*;import android.net.Uri;
public final class PencilPreferences{
private static final String F="smart_edge_pencil";
private static SharedPreferences p(Context c){return c.getApplicationContext().getSharedPreferences(F,0);}
public static boolean isEnabled(Context c){return p(c).getBoolean("pencil_enabled",false);}
public static void setEnabled(Context c,boolean v){p(c).edit().putBoolean("pencil_enabled",v).apply();}
public static int getColor(Context c){return p(c).getInt("pencil_color",0xFFFF3B30);}
public static void setColor(Context c,int v){p(c).edit().putInt("pencil_color",v).apply();}
public static float getWidth(Context c){return Math.max(1f,Math.min(24f,p(c).getFloat("pencil_width_dp",5f)));}
public static int getColor(Context c){return p(c).getInt("pencil_color",0xFFFF3B30);}
public static void setColor(Context c,int v){p(c).edit().putInt("pencil_color",v).apply();}
public static float getWidth(Context c){return Math.max(1f,Math.min(24f,p(c).getFloat("pencil_width_dp",5f)));}
public static void setWidth(Context c,float v){p(c).edit().putFloat("pencil_width_dp",Math.max(1f,Math.min(24f,v))).apply();}
public static Uri getFolder(Context c){String s=p(c).getString("pencil_tree_uri",null);return s!=null?Uri.parse(s):null;}
public static void setFolder(Context c,Uri u){p(c).edit().putString("pencil_tree_uri",u!=null?u.toString():null).apply();}
}
