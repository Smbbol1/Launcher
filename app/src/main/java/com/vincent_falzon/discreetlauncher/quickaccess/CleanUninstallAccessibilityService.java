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
private static CleanUninstallAccessibilityService instance ; private static String lastAppPkg = null ;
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

public static void enqueuePackages(Context context, List<String> packages)
{
uninstallQueue.clear() ;
for(String pkg : packages)
{
if(pkg != null && !pkg.equals(context.getPackageName()) && !uninstallQueue.contains(pkg))
uninstallQueue.add(pkg) ;
}
currentStep = 0 ;
launchNextPackage(context) ;
}

private static void launchNextPackage(Context context)
{
if(uninstallQueue.isEmpty())
{
currentStep = 0 ;
return ;
}
currentStep = 1 ;
String pkg = uninstallQueue.get(0) ;
Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + pkg)) ;
intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP) ;
context.startActivity(intent) ;
}

@Override
protected void onServiceConnected()
{
super.onServiceConnected() ;
instance = this ;
if(!uninstallQueue.isEmpty() && currentStep == 0) launchNextPackage(this) ;
}

@Override
public void onDestroy()
{
instance = null ;
super.onDestroy() ;
}

@Override
public void onInterrupt() { }

@Override
public void onAccessibilityEvent(AccessibilityEvent event)
{
if(event!=null&&event.getEventType()==AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED&&event.getPackageName()!=null){String ep=event.getPackageName().toString();if(!ep.equals(getPackageName())&&!ep.startsWith("com.android.systemui")&&!ep.contains("inputmethod"))lastAppPkg=ep;}
if(uninstallQueue.isEmpty() || currentStep == 0) return ;
long now = System.currentTimeMillis() ;
if(now - lastActionTime < 550L) return ;

AccessibilityNodeInfo root = getRootInActiveWindow() ;
if(root == null) return ;

if(currentStep == 1)
{
// Step 1: Open Storage ("Almacenamiento" / "Storage")
if(clickNodeByText(root, new String[]{"almacenamiento", "storage", "uso de almacenamiento"}))
{
lastActionTime = now ;
currentStep = 2 ;
}
}
else if(currentStep == 2)
{
// Step 2: Clear Cache ("Eliminar caché" / "Borrar caché" / "Clear cache")
clickNodeByText(root, new String[]{"eliminar caché", "borrar caché", "limpiar caché", "clear cache"}) ;
lastActionTime = now ;
currentStep = 3 ;
}
else if(currentStep == 3)
{
// Step 3: Clear Data ("Eliminar datos" / "Borrar datos" / "Clear data" / "Clear storage")
if(clickNodeByText(root, new String[]{"eliminar datos", "borrar datos", "clear data", "clear storage"}))
{
lastActionTime = now ;
currentStep = 4 ;
}
else
{
lastActionTime = now ;
currentStep = 5 ;
performGlobalAction(GLOBAL_ACTION_BACK) ;
}
}
else if(currentStep == 4)
{
// Step 4: Confirm dialog ("Aceptar" / "Eliminar" / "OK" / "Delete") and go back
clickNodeByText(root, new String[]{"aceptar", "eliminar", "borrar", "ok", "delete"}) ;
lastActionTime = now ;
currentStep = 5 ;
handler.postDelayed(() -> performGlobalAction(GLOBAL_ACTION_BACK), 500L) ;
}
else if(currentStep == 5)
{
// Step 5: Force Stop ("Forzar cierre" / "Forzar detención" / "Force stop")
if(clickNodeByText(root, new String[]{"forzar cierre", "forzar detención", "force stop"}))
{
lastActionTime = now ;
currentStep = 6 ;
}
else
{
lastActionTime = now ;
currentStep = 7 ;
}
}
else if(currentStep == 6)
{
// Step 6: Confirm Force Stop dialog
clickNodeByText(root, new String[]{"aceptar", "forzar", "ok", "force stop"}) ;
lastActionTime = now ;
currentStep = 7 ;
}
else if(currentStep == 7)
{
// Step 7: Click Uninstall ("Desinstalar" / "Uninstall")
if(clickNodeByText(root, new String[]{"desinstalar", "uninstall"}))
{
lastActionTime = now ;
currentStep = 8 ;
}
}
else if(currentStep == 8)
{
// Step 8: Confirm Uninstall dialog ("Aceptar" / "Desinstalar" / "OK") and advance queue
if(clickNodeByText(root, new String[]{"aceptar", "desinstalar", "ok", "uninstall"}))
{
lastActionTime = now ;
if(!uninstallQueue.isEmpty()) uninstallQueue.remove(0) ;
currentStep = 0 ;
handler.postDelayed(() -> launchNextPackage(this), 1100L) ;
}
}
}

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
