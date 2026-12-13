package com.vincent_falzon.discreetlauncher.quickaccess ;

import android.accessibilityservice.AccessibilityService ;
import android.content.Context ;
import android.content.Intent ;
import android.hardware.camera2.CameraCharacteristics ;
import android.hardware.camera2.CameraManager ;
import android.media.AudioManager ;
import android.os.Build ;
import android.os.SystemClock ;
import android.provider.Settings ;
import android.view.KeyEvent ;
import android.widget.Toast ;
import com.vincent_falzon.discreetlauncher.R ;
import com.vincent_falzon.discreetlauncher.settings.ActivityPersonalSettings ;

public class GestureActionExecutor
{
public static final String[] ACTION_KEYS = {
"none",
"toggle_panel",
"open_panel",
"close_panel",
"open_settings",
"open_app",
"vol_up",
"vol_down",
"vol_mute",
"vol_max",
"flashlight",
"calculator",
"media_play_pause",
"media_next",
"media_prev",
"screenshot","screenshot_webp",
"notifications",
"quick_settings",
"home",
"recents",
"back",
"lock_screen"
} ;

public static final String[] ACTION_LABELS_ES = {
"Sin acción",
"Abrir/cerrar panel",
"Abrir panel",
"Cerrar panel",
"Abrir ajustes",
"Abrir app seleccionada",
"Subir volumen",
"Bajar volumen",
"Silenciar/restaurar medios",
"Volumen máximo",
"Alternar linterna",
"Abrir calculadora",
"Reproducir/pausar medios",
"Siguiente pista",
"Pista anterior",
"Captura de pantalla","Captura de pantalla interna (WebP)",
"Abrir notificaciones / barra superior",
"Abrir Ajustes rápidos",
"Inicio (ocultar apps abiertas)",
"Ver apps abiertas (Recientes)",
"Atrás",
"Bloquear pantalla"
} ;

private static boolean torchEnabled = false ;

public static String getActionLabel(String key)
{
if(key == null) return ACTION_LABELS_ES[0] ;
for(int i = 0 ; i < ACTION_KEYS.length ; i++)
{
if(ACTION_KEYS[i].equals(key)) return ACTION_LABELS_ES[i] ;
}
return ACTION_LABELS_ES[0] ;
}

public static boolean requiresAccessibility(String key)
{
return "screenshot".equals(key) || "notifications".equals(key) || "quick_settings".equals(key)
|| "home".equals(key) || "recents".equals(key) || "back".equals(key) || "lock_screen".equals(key) ;
}

public static void execute(FloatingHandleService service, String actionKey, String targetPackage)
{
if(actionKey == null || "none".equals(actionKey)) return ;
Context ctx = service.getApplicationContext() ;

switch(actionKey)
{
case "toggle_panel" :
service.toggleFavoritesSidebar() ;
break ;
case "open_panel" :
service.showFavoritesSidebar() ;
break ;
case "close_panel" :
service.hideFavoritesSidebar() ;
break ;
case "open_settings" :
service.hideFavoritesSidebar() ;
Intent st = new Intent(ctx, ActivityPersonalSettings.class) ;
st.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) ;
ctx.startActivity(st) ;
break ;
case "open_app" :
service.hideFavoritesSidebar() ;
if(targetPackage != null && !targetPackage.isEmpty())
{
Intent launch = ctx.getPackageManager().getLaunchIntentForPackage(targetPackage) ;
if(launch != null)
{
launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) ;
ctx.startActivity(launch) ;
}
}
break ;
case "vol_up" :
adjustVolume(ctx, AudioManager.ADJUST_RAISE) ;
break ;
case "vol_down" :
adjustVolume(ctx, AudioManager.ADJUST_LOWER) ;
break ;
case "vol_mute" :
toggleMute(ctx) ;
break ;
case "vol_max" :
setMaxVolume(ctx) ;
break ;
case "flashlight" :
toggleFlashlight(ctx) ;
break ;

case "calculator" :
service.hideFavoritesSidebar() ;
openCalculator(ctx) ;
break ;
case "media_play_pause" :
sendMediaKey(ctx, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) ;
break ;
case "media_next" :
sendMediaKey(ctx, KeyEvent.KEYCODE_MEDIA_NEXT) ;
break ;
case "media_prev" :
sendMediaKey(ctx, KeyEvent.KEYCODE_MEDIA_PREVIOUS) ;
break ;
case "screenshot_webp" : WebpScreenshotHelper.capture(ctx) ; break ;
case "screenshot" :
if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.P)
runAccessibilityAction(ctx, AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT) ;
break ;
case "notifications" :
runAccessibilityAction(ctx, AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS) ;
break ;
case "quick_settings" :
runAccessibilityAction(ctx, AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS) ;
break ;
case "home" :
service.hideFavoritesSidebar() ;
runAccessibilityAction(ctx, AccessibilityService.GLOBAL_ACTION_HOME) ;
break ;
case "recents" :
service.hideFavoritesSidebar() ;
runAccessibilityAction(ctx, AccessibilityService.GLOBAL_ACTION_RECENTS) ;
break ;
case "back" :
runAccessibilityAction(ctx, AccessibilityService.GLOBAL_ACTION_BACK) ;
break ;
case "lock_screen" :
if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.P)
runAccessibilityAction(ctx, AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN) ;
break ;
}
}

private static void adjustVolume(Context ctx, int direction)
{
AudioManager am = (AudioManager)ctx.getSystemService(Context.AUDIO_SERVICE) ;
if(am != null) am.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI) ;
}

private static void toggleMute(Context ctx)
{
AudioManager am = (AudioManager)ctx.getSystemService(Context.AUDIO_SERVICE) ;
if(am == null) return ;
int flag = am.isStreamMute(AudioManager.STREAM_MUSIC) ? AudioManager.ADJUST_UNMUTE : AudioManager.ADJUST_MUTE ;
am.adjustStreamVolume(AudioManager.STREAM_MUSIC, flag, AudioManager.FLAG_SHOW_UI) ;
}

private static void setMaxVolume(Context ctx)
{
AudioManager am = (AudioManager)ctx.getSystemService(Context.AUDIO_SERVICE) ;
if(am != null)
{
int max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ;
am.setStreamVolume(AudioManager.STREAM_MUSIC, max, AudioManager.FLAG_SHOW_UI) ;
}
}

private static void toggleFlashlight(Context ctx)
{
if(Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return ;
try
{
CameraManager cm = (CameraManager)ctx.getSystemService(Context.CAMERA_SERVICE) ;
if(cm == null) return ;
for(String id : cm.getCameraIdList())
{
Boolean hasFlash = cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) ;
if(Boolean.TRUE.equals(hasFlash))
{
torchEnabled = !torchEnabled ;
cm.setTorchMode(id, torchEnabled) ;
return ;
}
}
}
catch(Exception ignored) { }
}

private static void openCalculator(Context ctx)
{
try
{
Intent calc = new Intent(Intent.ACTION_MAIN) ;
calc.addCategory(Intent.CATEGORY_APP_CALCULATOR) ;
calc.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) ;
ctx.startActivity(calc) ;
}
catch(Exception e)
{
Toast.makeText(ctx, "Calculadora no encontrada", Toast.LENGTH_SHORT).show() ;
}
}

private static void sendMediaKey(Context ctx, int keyCode)
{
AudioManager am = (AudioManager)ctx.getSystemService(Context.AUDIO_SERVICE) ;
if(am == null) return ;
long now = SystemClock.uptimeMillis() ;
am.dispatchMediaKeyEvent(new KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0)) ;
am.dispatchMediaKeyEvent(new KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0)) ;
}

private static void runAccessibilityAction(Context ctx, int globalAction)
{
if(!CleanUninstallAccessibilityService.triggerGlobalSystemAction(globalAction))
{
Toast.makeText(ctx, R.string.accessibility_required_msg, Toast.LENGTH_LONG).show() ;
Intent acc = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS) ;
acc.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) ;
ctx.startActivity(acc) ;
}
}
}
