package com.vincent_falzon.discreetlauncher.quickaccess;
import android.content.*;import android.content.pm.*;import android.os.*;import android.provider.*;import java.lang.reflect.*;import rikka.shizuku.Shizuku;
public class DeviceToolsHelper{
public static void openOptimizer(Context c){
String[][] t={{"com.samsung.android.lool","com.samsung.android.sm.ui.ram.RamActivity"},{"com.samsung.android.lool","com.samsung.android.sm.score.ui.ScoreBoardActivity"},{"com.miui.securitycenter","com.miui.optimizecenter.MainActivity"},{"com.miui.cleanmaster","com.miui.optimizecenter.MainActivity"}};
for(String[] x:t){if(tryComp(c,x[0],x[1]))return;}
for(String p:new String[]{"com.samsung.android.lool","com.samsung.android.sm","com.miui.securitycenter","com.google.android.apps.nbu.files"}){if(tryPkg(c,p))return;}
for(String a:new String[]{Settings.ACTION_INTERNAL_STORAGE_SETTINGS,Settings.ACTION_SETTINGS}){try{c.startActivity(new Intent(a).addFlags(268435456));return;}catch(Exception e){}}
}
static boolean tryComp(Context c,String pkg,String cls){try{c.startActivity(new Intent().setComponent(new ComponentName(pkg,cls)).addFlags(268435456));return true;}catch(Exception e){return false;}}
static boolean tryPkg(Context c,String pkg){try{Intent i=c.getPackageManager().getLaunchIntentForPackage(pkg);if(i!=null){c.startActivity(i.addFlags(268435456));return true;}}catch(Exception e){}return false;}
public static boolean isPlayStoreFrozen(Context c){try{int st=c.getPackageManager().getApplicationEnabledSetting("com.android.vending");return st==PackageManager.COMPONENT_ENABLED_STATE_DISABLED||st==PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER;}catch(Exception e){return false;}}
public static void togglePlayStore(Context c,boolean freeze,Runnable cb){new Thread(()->{String cmd=freeze?"pm disable-user --user 0 com.android.vending":"pm enable com.android.vending";int res=runSu(cmd)?1:runShizuku(cmd);new Handler(Looper.getMainLooper()).post(()->{if(res==2)android.widget.Toast.makeText(c,"Autoriza Discreet Launcher en Shizuku y vuelve a tocar",1).show();else if(res==0)android.widget.Toast.makeText(c,"Requiere Magisk Root o Shizuku activo",1).show();if(cb!=null)cb.run();});}).start();}
static boolean runSu(String cmd){try{java.lang.Process p=Runtime.getRuntime().exec(new String[]{"su","-c",cmd});return p.waitFor()==0;}catch(Exception e){return false;}}
static int runShizuku(String cmd){try{if(!Shizuku.pingBinder())return 0;if(Shizuku.checkSelfPermission()!=0){Shizuku.requestPermission(9042);return 2;}Method m=Shizuku.class.getDeclaredMethod("newProcess",String[].class,String[].class,String.class);m.setAccessible(true);java.lang.Process p=(java.lang.Process)m.invoke(null,new Object[]{new String[]{"sh","-c",cmd},null,null});return p.waitFor()==0?1:0;}catch(Exception e){return 0;}}
}
