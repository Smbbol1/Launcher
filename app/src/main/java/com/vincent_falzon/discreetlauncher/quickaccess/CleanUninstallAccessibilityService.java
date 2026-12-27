package com.vincent_falzon.discreetlauncher.quickaccess ;

import android.accessibilityservice.AccessibilityService ;
import android.content.ComponentName ;
import android.content.Context ;
import android.content.Intent ;
import android.net.Uri ;
import android.os.Handler ;
import android.os.Looper ;
import android.provider.Settings ;
import android.text.TextUtils ;
import android.view.accessibility.AccessibilityEvent ;
import android.view.accessibility.AccessibilityNodeInfo ;
import java.util.ArrayList ;
import java.util.List ;

public class CleanUninstallAccessibilityService extends AccessibilityService
{
private static final ArrayList<String> uninstallQueue = new ArrayList<>() ;
private static int currentStep = 0 ;
private static long lastActionTime = 0L ;
private static CleanUninstallAccessibilityService instance ; private static String lastAppPkg = null ;private static final ArrayList<String> doneNames=new ArrayList<>();private static int totalBatch=0,stepTries=0;private static long appStartMs=0L;private static android.view.View shieldView;private static android.widget.TextView shieldTxt;private static Runnable turboTick;private static final Object SHIELD_TOK=new Object();
private final Handler handler = new Handler(Looper.getMainLooper()) ;

public static int lastScreenshotError=0;private static long lastMs=0L;private static boolean busy=false;
public static void captureScreenBitmap(final java.util.function.Consumer<android.graphics.Bitmap> cb){cap(cb,0);}
private static void cap(final java.util.function.Consumer<android.graphics.Bitmap> cb,final int t){
if(busy){lastScreenshotError=-4;cb.accept(null);return;}lastScreenshotError=0;
if(instance==null){lastScreenshotError=-1;cb.accept(null);return;}
if(android.os.Build.VERSION.SDK_INT<30){lastScreenshotError=-2;cb.accept(null);return;}
long w=Math.max(0L,1150L-(android.os.SystemClock.uptimeMillis()-lastMs));busy=true;
instance.handler.postDelayed(()->{if(instance==null){busy=false;cb.accept(null);return;}
try{instance.takeScreenshot(0,instance.getMainExecutor(),new AccessibilityService.TakeScreenshotCallback(){
@Override public void onSuccess(AccessibilityService.ScreenshotResult r){try{android.graphics.Bitmap hw=android.graphics.Bitmap.wrapHardwareBuffer(r.getHardwareBuffer(),r.getColorSpace());android.graphics.Bitmap sw=hw!=null?hw.copy(android.graphics.Bitmap.Config.ARGB_8888,false):null;if(hw!=null)hw.recycle();r.getHardwareBuffer().close();busy=false;lastMs=android.os.SystemClock.uptimeMillis();cb.accept(sw);}catch(Throwable x){busy=false;lastScreenshotError=-3;cb.accept(null);}}
@Override public void onFailure(int e){busy=false;lastMs=android.os.SystemClock.uptimeMillis();if(e==-4&&t>0&&instance!=null)instance.handler.postDelayed(()->cap(cb,t-1),1200L);else{lastScreenshotError=e;cb.accept(null);}}
});}catch(Throwable x){busy=false;lastScreenshotError=-4;cb.accept(null);}},w);}
public static boolean triggerForwardOrUndoBack(Context c){if(instance==null)return false;try{AccessibilityNodeInfo r=instance.getRootInActiveWindow();if(r!=null){if(instance.clickNodeByText(r,new String[]{"adelante","forward","ir adelante","go forward","página siguiente","siguiente","next"}))return true;CharSequence cur=r.getPackageName();if(lastAppPkg!=null&&(cur==null||!lastAppPkg.equals(cur.toString()))){Intent li=c.getPackageManager().getLaunchIntentForPackage(lastAppPkg);if(li!=null){li.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);c.startActivity(li);return true;}}}}catch(Throwable ignored){}instance.performGlobalAction(GLOBAL_ACTION_RECENTS);instance.handler.postDelayed(()->instance.performGlobalAction(GLOBAL_ACTION_RECENTS),650L);return true;}
public static boolean triggerGlobalSystemAction(int actionId)
{
if(instance == null) return false ;
return instance.performGlobalAction(actionId) ;
}

public static boolean focusIfAlreadyInSplitScreen(String targetPkg)
{
if(instance == null || targetPkg == null) return false ;
try
{
java.util.List<android.view.accessibility.AccessibilityWindowInfo> wins = instance.getWindows() ;
if(wins == null) return false ;
boolean hasDivider = false ;
java.util.ArrayList<android.view.accessibility.AccessibilityWindowInfo> appWins = new java.util.ArrayList<>() ;
for(android.view.accessibility.AccessibilityWindowInfo w : wins)
{
if(w == null) continue ;
if(w.getType() == android.view.accessibility.AccessibilityWindowInfo.TYPE_SPLIT_SCREEN_DIVIDER) hasDivider = true ;
else if(w.getType() == android.view.accessibility.AccessibilityWindowInfo.TYPE_APPLICATION) appWins.add(w) ;
}
if(!hasDivider && appWins.size() < 2) return false ;
for(android.view.accessibility.AccessibilityWindowInfo w : appWins)
{
android.view.accessibility.AccessibilityNodeInfo root = w.getRoot() ;
CharSequence pkg = (root != null) ? root.getPackageName() : null ;
if(pkg != null && targetPkg.equals(pkg.toString()))
{
if(root != null) root.performAction(AccessibilityNodeInfo.ACTION_FOCUS) ;
return true ;
}
}
}
catch(Throwable ignored) { }
return false ;
}

public static boolean isInSplitScreenMode()
{
if(instance == null) return false ;
try
{
java.util.List<android.view.accessibility.AccessibilityWindowInfo> wins = instance.getWindows() ;
if(wins == null) return false ;
int appCount = 0 ;
boolean hasDivider = false ;
for(android.view.accessibility.AccessibilityWindowInfo w : wins)
{
if(w == null) continue ;
if(w.getType() == android.view.accessibility.AccessibilityWindowInfo.TYPE_SPLIT_SCREEN_DIVIDER) hasDivider = true ;
else if(w.getType() == android.view.accessibility.AccessibilityWindowInfo.TYPE_APPLICATION) appCount++ ;
}
return hasDivider ;
}
catch(Throwable ignored) { }
return false ;
}

public static boolean disableService(){if(instance!=null&&android.os.Build.VERSION.SDK_INT>=24){instance.disableSelf();instance=null;return true;}return false;}
    public static boolean isServiceEnabled(Context context)
{
ComponentName expected = new ComponentName(context, CleanUninstallAccessibilityService.class) ;
String enabledServices = Settings.Secure.getString(context.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ;
if(enabledServices == null) return false ;
TextUtils.SimpleStringSplitter splitter = new TextUtils.SimpleStringSplitter(':') ;
splitter.setString(enabledServices) ;
while(splitter.hasNext())
{
ComponentName comp = ComponentName.unflattenFromString(splitter.next()) ;
if(comp != null && comp.equals(expected)) return true ;
}
return false ;
}

private static String appLabel(Context c,String pkg){try{android.content.pm.PackageManager pm=c.getPackageManager();return pm.getApplicationLabel(pm.getApplicationInfo(pkg,0)).toString();}catch(Exception e){return pkg;}}private static boolean isPkgGone(Context c,String pkg){try{c.getPackageManager().getPackageInfo(pkg,0);return false;}catch(Exception e){return true;}}private static void updShield(String msg){if(instance==null)return;instance.handler.removeCallbacksAndMessages(SHIELD_TOK);instance.handler.postAtTime(()->{try{android.view.WindowManager wm=(android.view.WindowManager)instance.getSystemService(WINDOW_SERVICE);if(shieldView==null){android.widget.LinearLayout box=new android.widget.LinearLayout(instance);box.setOrientation(android.widget.LinearLayout.VERTICAL);box.setGravity(17);box.setBackgroundColor(0xF210141C);box.setPadding(48,48,48,48);shieldTxt=new android.widget.TextView(instance);shieldTxt.setTextColor(-1);shieldTxt.setTextSize(16f);shieldTxt.setGravity(17);box.addView(shieldTxt);android.widget.Button btn=new android.widget.Button(instance);btn.setText("Cancelar");btn.setTextColor(-1);btn.setBackgroundColor(0xFFC62828);android.widget.LinearLayout.LayoutParams bp=new android.widget.LinearLayout.LayoutParams(-2,-2);bp.topMargin=40;btn.setPadding(48,20,48,20);btn.setOnClickListener(v->{uninstallQueue.clear();currentStep=0;stepTries=0;if(turboTick!=null)instance.handler.removeCallbacks(turboTick);hideShield();});box.addView(btn,bp);android.view.WindowManager.LayoutParams lp=new android.view.WindowManager.LayoutParams(-1,-1,android.view.WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,24,-3);wm.addView(box,lp);shieldView=box;}if(shieldTxt!=null)shieldTxt.setText(msg);}catch(Exception ignored){}},SHIELD_TOK,android.os.SystemClock.uptimeMillis());}private static void hideShield(){if(instance==null)return;instance.handler.removeCallbacksAndMessages(SHIELD_TOK);if(turboTick!=null)instance.handler.removeCallbacks(turboTick);instance.handler.postAtTime(()->{try{if(shieldView!=null){((android.view.WindowManager)instance.getSystemService(WINDOW_SERVICE)).removeViewImmediate(shieldView);shieldView=null;shieldTxt=null;}}catch(Exception ignored){shieldView=null;shieldTxt=null;}},SHIELD_TOK,android.os.SystemClock.uptimeMillis());}public static void enqueuePackages(Context c,List<String> pkgs){uninstallQueue.clear();doneNames.clear();for(String x:pkgs)if(x!=null&&!x.equals(c.getPackageName())&&!uninstallQueue.contains(x))uninstallQueue.add(x);totalBatch=uninstallQueue.size();currentStep=0;stepTries=0;appStartMs=System.currentTimeMillis();if(totalBatch>0){updShield("Limpiando y desinstalando (1/"+totalBatch+")...");launchNextPackage(c);}}private static void launchNextPackage(Context c){if(uninstallQueue.isEmpty()){currentStep=0;hideShield();if(!doneNames.isEmpty()){com.vincent_falzon.discreetlauncher.core.ApplicationsList al=com.vincent_falzon.discreetlauncher.ActivityMain.getApplicationsList();if(al!=null)al.update(c);SidebarAllAppsHelper.refreshNow();String res="Desinstaladas ("+doneNames.size()+"): "+android.text.TextUtils.join(", ",doneNames);android.widget.Toast.makeText(c,res,1).show();}return;}String pkg=uninstallQueue.get(0);if(isPkgGone(c,pkg)){uninstallQueue.remove(0);launchNextPackage(c);return;}appStartMs=System.currentTimeMillis();int idx=totalBatch-uninstallQueue.size()+1;updShield("Limpiando y desinstalando ("+idx+"/"+totalBatch+"): "+appLabel(c,pkg));currentStep=1;stepTries=0;Intent i=new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+pkg));i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);c.startActivity(i);}
@Override
protected void onServiceConnected()
{
super.onServiceConnected() ;
instance = this ;
if(!uninstallQueue.isEmpty() && currentStep == 0) launchNextPackage(this) ;
}

@Override public void onDestroy(){hideShield();instance=null;super.onDestroy();}@Override public void onInterrupt(){uninstallQueue.clear();currentStep=0;hideShield();}private void schedulePulse(){if(turboTick==null)turboTick=()->{if(!uninstallQueue.isEmpty())stepTurbo();};handler.removeCallbacks(turboTick);handler.postDelayed(turboTick,110L);}@Override public void onAccessibilityEvent(AccessibilityEvent e){if(e!=null&&e.getEventType()==AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED&&e.getPackageName()!=null){String op=e.getPackageName().toString();if(!op.equals(getPackageName())&&!op.startsWith("com.android.systemui")&&!op.contains("inputmethod"))lastAppPkg=op;}if(uninstallQueue.isEmpty()){currentStep=0;return;}stepTurbo();}
private void stepTurbo(){if(uninstallQueue.isEmpty()){currentStep=0;hideShield();return;}if(appStartMs>0&&System.currentTimeMillis()-appStartMs>12000L){uninstallQueue.remove(0);currentStep=0;stepTries=0;launchNextPackage(this);return;}String pkg=uninstallQueue.get(0);if(isPkgGone(this,pkg)){uninstallQueue.remove(0);currentStep=0;launchNextPackage(this);return;}long now=System.currentTimeMillis();if(now-lastActionTime<95L){schedulePulse();return;}AccessibilityNodeInfo r=getRootInActiveWindow();if(r==null){schedulePulse();return;}stepTries++;if(currentStep==1){if(clickNodeByText(r,new String[]{"almacenamiento","storage","uso de almacenamiento"})){lastActionTime=now;currentStep=2;stepTries=0;}else if(stepTries>14){currentStep=5;stepTries=0;}}else if(currentStep==2){clickNodeByText(r,new String[]{"eliminar cache","eliminar cach\u00e9","borrar cache","borrar cach\u00e9","limpiar cache","clear cache"});lastActionTime=now;currentStep=3;stepTries=0;}else if(currentStep==3){if(clickNodeByText(r,new String[]{"eliminar datos","borrar datos","clear data","clear storage"})){lastActionTime=now;currentStep=4;stepTries=0;}else if(stepTries>4){lastActionTime=now;currentStep=5;stepTries=0;performGlobalAction(GLOBAL_ACTION_BACK);}}else if(currentStep==4){if(clickNodeByText(r,new String[]{"aceptar","eliminar","borrar","ok","delete"})||stepTries>5){lastActionTime=now;currentStep=5;stepTries=0;handler.postDelayed(()->performGlobalAction(GLOBAL_ACTION_BACK),130L);}}else if(currentStep==5){if(clickNodeByText(r,new String[]{"forzar cierre","forzar detencion","forzar detenci\u00f3n","force stop"})){lastActionTime=now;currentStep=6;stepTries=0;}else if(stepTries>4){lastActionTime=now;currentStep=7;stepTries=0;}}else if(currentStep==6){clickNodeByText(r,new String[]{"aceptar","forzar","forzar detencion","forzar detenci\u00f3n","ok","force stop"});lastActionTime=now;currentStep=7;stepTries=0;}else if(currentStep==7){if(clickNodeByText(r,new String[]{"desinstalar","uninstall"})){lastActionTime=now;currentStep=8;stepTries=0;}else if(stepTries>12){String nm=appLabel(this,pkg);if(!doneNames.contains(nm))doneNames.add(nm);uninstallQueue.remove(0);currentStep=0;launchNextPackage(this);return;}}else if(currentStep==8){if(clickNodeByText(r,new String[]{"aceptar","desinstalar","ok","uninstall"})||stepTries>12){lastActionTime=now;String nm=appLabel(this,pkg);if(!doneNames.contains(nm))doneNames.add(nm);uninstallQueue.remove(0);currentStep=0;handler.postDelayed(()->launchNextPackage(this),260L);return;}}schedulePulse();}
private boolean clickNodeByText(AccessibilityNodeInfo node, String[] targets)
{
if(node == null) return false ;
CharSequence text = node.getText() ;
CharSequence desc = node.getContentDescription() ;
String combined = ((text != null ? text.toString() : "") + " " + (desc != null ? desc.toString() : "")).toLowerCase().trim() ;

if(!combined.isEmpty())
{
for(String target : targets)
{
if(combined.equals(target) || combined.contains(target))
{
AccessibilityNodeInfo clickable = findClickableParent(node) ;
if(clickable != null && clickable.isEnabled())
{
return clickable.performAction(AccessibilityNodeInfo.ACTION_CLICK) ;
}
}
}
}

for(int i = 0 ; i < node.getChildCount() ; i++)
{
if(clickNodeByText(node.getChild(i), targets)) return true ;
}
return false ;
}

private AccessibilityNodeInfo findClickableParent(AccessibilityNodeInfo node)
{
AccessibilityNodeInfo current = node ;
int depth = 0 ;
while(current != null && depth < 6)
{
if(current.isClickable()) return current ;
current = current.getParent() ;
depth++ ;
}
return null ;
}
}
