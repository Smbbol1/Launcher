package com.vincent_falzon.discreetlauncher.quickaccess ;

import android.app.Service ;
import android.content.Context ;
import android.content.Intent ;
import android.content.SharedPreferences ;
import android.graphics.Color ;
import android.graphics.PixelFormat ;
import android.net.Uri ;
import android.graphics.drawable.Drawable ;
import android.graphics.drawable.GradientDrawable ;
import android.os.Build ;
import android.os.Handler ;
import android.os.IBinder ;
import android.os.Looper ;
import android.provider.Settings ;
import android.text.TextUtils ;
import android.util.DisplayMetrics ;
import android.util.TypedValue ;
import android.view.Gravity ;
import android.view.HapticFeedbackConstants ;
import android.view.MotionEvent ;
import android.view.View ;
import android.view.ViewConfiguration ;
import android.view.WindowManager ;
import android.widget.FrameLayout ;
import android.widget.GridLayout ;
import android.widget.ImageView ;
import android.widget.LinearLayout ;
import android.widget.ScrollView ;
import android.widget.TextView ;
import androidx.preference.PreferenceManager ;
import com.vincent_falzon.discreetlauncher.ActivityMain ;
import com.vincent_falzon.discreetlauncher.Constants ;
import com.vincent_falzon.discreetlauncher.R ;
import com.vincent_falzon.discreetlauncher.Utils ;
import com.vincent_falzon.discreetlauncher.core.Application ;
import com.vincent_falzon.discreetlauncher.core.ApplicationsList ;
import com.vincent_falzon.discreetlauncher.settings.ActivityPersonalSettings ;
import com.vincent_falzon.discreetlauncher.storage.InternalFileTXT ;
import java.util.ArrayList ;
import java.util.Collections ;

public class FloatingHandleService extends Service
{
private WindowManager windowManager ;private static FloatingHandleService activeInst;
private FrameLayout handleContainer ;
private LinearLayout lineContainer ;
private View topSegView, midSegView, botSegView ;
private WindowManager.LayoutParams handleParams ;

private LinearLayout sidebarPanel ;
private WindowManager.LayoutParams sidebarParams ;

private int initialY ;
private float initialTouchX, initialTouchY, downLocalY ;
private boolean isDragging ;
private int touchSlop ;
private int swapSourceIndex = -1 ;

private final Handler gestureHandler = new Handler(Looper.getMainLooper()) ;
private int tapCounter = 0 ;
private String pendingTapZone = "mid" ;
private Runnable pendingTapRunnable ;

@Override public IBinder onBind(Intent intent) { return null ; }

@Override
public void onCreate()
{
super.onCreate() ;activeInst=this;
windowManager = (WindowManager)getSystemService(WINDOW_SERVICE) ;
touchSlop = ViewConfiguration.get(this).getScaledTouchSlop() ;
createOrUpdateHandle() ;
}

@Override
public int onStartCommand(Intent intent, int flags, int startId)
{
SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(this) ;
boolean enabled = prefs.getBoolean(Constants.FLOATING_ENABLED, false) ;
if(!enabled || (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)))
{
stopSelf() ;
return START_NOT_STICKY ;
}
createOrUpdateHandle() ;
if(sidebarPanel != null) showFavoritesSidebar() ;
return START_STICKY ;
}

private int dpToPx(int dp)
{
DisplayMetrics metrics = getResources().getDisplayMetrics() ;
return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, metrics)) ;
}

private int getOverlayWindowType()
{
return (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
: WindowManager.LayoutParams.TYPE_PHONE ;
}

private void createOrUpdateHandle()
{
if(windowManager == null) return ;
SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(this) ;
int widthDp = prefs.getInt(Constants.FLOATING_WIDTH_DP, 4) ;
int heightDp = prefs.getInt(Constants.FLOATING_HEIGHT_DP, 110) ;
int sensitivityDp = prefs.getInt(Constants.FLOATING_SENSITIVITY_DP, 24) ;
int opacity = prefs.getInt(Constants.FLOATING_OPACITY, 80) ;
int savedY = prefs.getInt(Constants.FLOATING_POS_Y, 0) ;

int visualWidthPx = Math.max(2, dpToPx(widthDp)) ;
int heightPx = Math.max(20, dpToPx(heightDp)) ;
int touchWidthPx = Math.max(visualWidthPx, dpToPx(sensitivityDp)) ;

if(handleContainer == null)
{
handleContainer = new FrameLayout(this) ;
lineContainer = new LinearLayout(this) ;
lineContainer.setOrientation(LinearLayout.VERTICAL) ;
topSegView = new View(this) ;
midSegView = new View(this) ;
botSegView = new View(this) ;
lineContainer.addView(topSegView) ;
lineContainer.addView(midSegView) ;
lineContainer.addView(botSegView) ;
handleContainer.addView(lineContainer) ;

handleParams = new WindowManager.LayoutParams(
touchWidthPx, heightPx, getOverlayWindowType(),
WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
PixelFormat.TRANSLUCENT) ;
handleParams.gravity = Gravity.END | Gravity.CENTER_VERTICAL ;handleParams.windowAnimations = 0 ;
handleParams.y = savedY ;
setupHandleTouchListener() ;
windowManager.addView(handleContainer, handleParams) ;
}

FrameLayout.LayoutParams lineParams = new FrameLayout.LayoutParams(visualWidthPx, heightPx) ;
lineParams.gravity = Gravity.END | Gravity.CENTER_VERTICAL ;
lineContainer.setLayoutParams(lineParams) ;

int topPct = Math.max(0, prefs.getInt(Constants.FLOATING_TOP_PCT, 33)) ;
int midPct = Math.max(0, prefs.getInt(Constants.FLOATING_MID_PCT, 34)) ;
int botPct = Math.max(0, prefs.getInt(Constants.FLOATING_BOT_PCT, 33)) ;
int totalPct = topPct + midPct + botPct ;
if(totalPct <= 0) { topPct = 33 ; midPct = 34 ; botPct = 33 ; totalPct = 100 ; }

int topH = Math.round(heightPx * (topPct / (float)totalPct)) ;
int midH = Math.round(heightPx * (midPct / (float)totalPct)) ;
int botH = Math.max(0, heightPx - topH - midH) ;

topSegView.setLayoutParams(new LinearLayout.LayoutParams(visualWidthPx, topH)) ;
midSegView.setLayoutParams(new LinearLayout.LayoutParams(visualWidthPx, midH)) ;
botSegView.setLayoutParams(new LinearLayout.LayoutParams(visualWidthPx, botH)) ;

int alpha = Math.round((opacity / 100f) * 255f) ;
float r = visualWidthPx / 2f ;
int cTop = applyAlpha(prefs.getInt(Constants.FLOATING_TOP_COLOR, Color.WHITE), alpha) ;
int cMid = applyAlpha(prefs.getInt(Constants.FLOATING_MID_COLOR, Color.rgb(45, 125, 210)), alpha) ;
int cBot = applyAlpha(prefs.getInt(Constants.FLOATING_BOT_COLOR, Color.WHITE), alpha) ;

topSegView.setBackground(makeSegDrawable(cTop, new float[]{r, r, 0f, 0f, 0f, 0f, 0f, 0f})) ;
midSegView.setBackground(makeSegDrawable(cMid, new float[]{0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f})) ;
botSegView.setBackground(makeSegDrawable(cBot, new float[]{0f, 0f, 0f, 0f, 0f, 0f, r, r})) ;

handleParams.width = touchWidthPx ;
handleParams.height = heightPx ;
handleParams.y = clampY(savedY, heightPx) ;
windowManager.updateViewLayout(handleContainer, handleParams) ;
}

private int applyAlpha(int color, int alpha)
{
return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color)) ;
}

private GradientDrawable makeSegDrawable(int color, float[] radii)
{
GradientDrawable d = new GradientDrawable() ;
d.setColor(color) ;
d.setCornerRadii(radii) ;
return d ;
}

private int clampY(int targetY, int handleHeightPx)
{
int screenH = getResources().getDisplayMetrics().heightPixels ;
int maxOffset = Math.max(0, (screenH - handleHeightPx) / 2 - dpToPx(16)) ;
return Math.max(-maxOffset, Math.min(maxOffset, targetY)) ;
}

private String detectTouchZone(float localY, int totalHeight)
{
if(totalHeight <= 0) return "mid" ;
SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(this) ;
int topPct = Math.max(0, prefs.getInt(Constants.FLOATING_TOP_PCT, 33)) ;
int midPct = Math.max(0, prefs.getInt(Constants.FLOATING_MID_PCT, 34)) ;
int botPct = Math.max(0, prefs.getInt(Constants.FLOATING_BOT_PCT, 33)) ;
int totalPct = topPct + midPct + botPct ;
if(totalPct <= 0) { topPct = 33 ; midPct = 34 ; botPct = 33 ; totalPct = 100 ; }

float ratio = Math.max(0f, Math.min(1f, localY / (float)totalHeight)) ;
float topEnd = topPct / (float)totalPct ;
float midEnd = (topPct + midPct) / (float)totalPct ;

if(ratio < topEnd) return "top" ;
if(ratio < midEnd) return "mid" ;
return "bot" ;
}

private void dispatchZoneGesture(View view, String zone, String gestureType)
{
SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(this) ;
String baseKey = "fg_" + zone + "_" + gestureType ;
String defaultAction = ("tap1".equals(gestureType) || "swipe_left".equals(gestureType)) ? "toggle_panel" : "none" ;
String action = prefs.getString(baseKey, defaultAction) ;
if("none".equals(action)) return ;

view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY) ;
int delayMs = prefs.getInt(baseKey + "_delay", 0) ;
String targetPkg = prefs.getString(baseKey + "_app", "") ;

if(delayMs > 0) gestureHandler.postDelayed(() -> GestureActionExecutor.execute(this, action, targetPkg), delayMs) ;
else GestureActionExecutor.execute(this, action, targetPkg) ;
}

private void handleTapInZone(final View view, final String zone)
{
SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(this) ;
String act2 = prefs.getString("fg_" + zone + "_tap2", "none") ;
String act3 = prefs.getString("fg_" + zone + "_tap3", "none") ;
int waitMs = prefs.getInt("floating_multi_tap_ms", 180) ;

if("none".equals(act2) && "none".equals(act3))
{
tapCounter = 0 ;
dispatchZoneGesture(view, zone, "tap1") ;
return ;
}

if(pendingTapRunnable != null) gestureHandler.removeCallbacks(pendingTapRunnable) ;
if(!zone.equals(pendingTapZone)) tapCounter = 0 ;
pendingTapZone = zone ;
tapCounter++ ;

if(tapCounter >= 3 && !"none".equals(act3))
{
tapCounter = 0 ;
dispatchZoneGesture(view, zone, "tap3") ;
return ;
}

pendingTapRunnable = () -> {
int count = tapCounter ;
tapCounter = 0 ;
if(count == 1) dispatchZoneGesture(view, zone, "tap1") ;
else if(count == 2) dispatchZoneGesture(view, zone, !"none".equals(act2) ? "tap2" : "tap1") ;
else dispatchZoneGesture(view, zone, !"none".equals(act3) ? "tap3" : (!"none".equals(act2) ? "tap2" : "tap1")) ;
} ;
gestureHandler.postDelayed(pendingTapRunnable, waitMs) ;
}

private void setupHandleTouchListener()
{
handleContainer.setOnTouchListener((view, event) -> {
SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(this) ;
boolean locked = prefs.getBoolean(Constants.FLOATING_LOCKED, false) ;
switch(event.getAction())
{
case MotionEvent.ACTION_DOWN :
initialY = handleParams.y ;
initialTouchX = event.getRawX() ;
initialTouchY = event.getRawY() ;
downLocalY = event.getY() ;
isDragging = false ;
return true ;

case MotionEvent.ACTION_MOVE :
float moveDy = event.getRawY() - initialTouchY ;
if(!locked && Math.abs(moveDy) > touchSlop) isDragging = true ;
if(isDragging && !locked)
{
handleParams.y = clampY(initialY + Math.round(moveDy), handleParams.height) ;
windowManager.updateViewLayout(handleContainer, handleParams) ;
}
return true ;

case MotionEvent.ACTION_UP :
if(isDragging)
{
prefs.edit().putInt(Constants.FLOATING_POS_Y, handleParams.y).apply() ;
return true ;
}
String zone = detectTouchZone(downLocalY, handleParams.height) ;
float dx = event.getRawX() - initialTouchX ;
float dy = event.getRawY() - initialTouchY ;
int swipeThreshold = dpToPx(20) ;

if(Math.abs(dx) > swipeThreshold || Math.abs(dy) > swipeThreshold)
{
if(Math.abs(dx) >= Math.abs(dy))
dispatchZoneGesture(view, zone, dx < 0 ? "swipe_left" : "swipe_right") ;
else
dispatchZoneGesture(view, zone, dy < 0 ? "swipe_up" : "swipe_down") ;
}
else
{
handleTapInZone(view, zone) ;
}
return true ;
}
return false ;
}) ;
}

public void toggleFavoritesSidebar()
{
if(sidebarPanel != null) hideFavoritesSidebar() ;
else showFavoritesSidebar() ;
}

public void hideFavoritesSidebar()
{
swapSourceIndex = -1 ;
if(windowManager != null && sidebarPanel != null)
{
windowManager.removeView(sidebarPanel) ;
sidebarPanel = null ;
}
if(handleContainer != null) handleContainer.setVisibility(View.VISIBLE) ;
}

public void showFavoritesSidebar()
{
if(windowManager == null) return ;
if(sidebarPanel != null) { windowManager.removeView(sidebarPanel) ; sidebarPanel = null ; }

SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(this) ;
int columns = Math.max(1, Math.min(4, prefs.getInt(Constants.FLOATING_COLUMNS, 2))) ;
int panelWidthDp = Math.max(76, Math.min(340, prefs.getInt(Constants.FLOATING_PANEL_WIDTH_DP, 168))) ;
int panelWidthPx = dpToPx(panelWidthDp) ;
int maxPanelHeightPx = Math.round(getResources().getDisplayMetrics().heightPixels * 0.78f) ;

ApplicationsList appsList = ActivityMain.getApplicationsList() ;
ArrayList<Application> favorites = (appsList != null) ? appsList.getFavorites() : null ;
if(favorites == null || favorites.isEmpty())
{
ApplicationsList fallbackList = new ApplicationsList() ;
if(fallbackList.getFavorites().isEmpty()) fallbackList.update(this) ;
favorites = fallbackList.getFavorites() ;
}

sidebarPanel = new LinearLayout(this) ;
sidebarPanel.setOrientation(LinearLayout.VERTICAL) ;
int sbH=dpToPx(28);int rid=getResources().getIdentifier("status_bar_height","dimen","android");if(rid>0)sbH=Math.max(sbH,getResources().getDimensionPixelSize(rid));sidebarPanel.setPadding(dpToPx(6),sbH+dpToPx(6),dpToPx(6),dpToPx(10));

GradientDrawable bg = new GradientDrawable() ;
bg.setColor(Color.argb(232, 24, 26, 31)) ;
float r = dpToPx(18) ;
bg.setCornerRadii(new float[]{r, r, 0f, 0f, 0f, 0f, r, r}) ;
bg.setStroke(dpToPx(1), Color.argb(55, 255, 255, 255)) ;
sidebarPanel.setBackground(bg) ;

LinearLayout header = new LinearLayout(this) ;
header.setOrientation(LinearLayout.HORIZONTAL) ;
header.setGravity(Gravity.CENTER_VERTICAL) ;
header.setPadding(dpToPx(4), 0, dpToPx(4), dpToPx(6)) ;

TextView btnSettings = new TextView(this) ;
btnSettings.setText("⚙") ;
btnSettings.setTextColor(Color.WHITE) ;
btnSettings.setTextSize(16) ;
btnSettings.setPadding(dpToPx(6), dpToPx(2), dpToPx(6), dpToPx(2)) ;
btnSettings.setOnClickListener(v -> {
hideFavoritesSidebar() ;
Intent intent = new Intent(this, ActivityPersonalSettings.class) ;
intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP) ;
startActivity(intent) ;
}) ;

ImageView btnLauncherMenu = new ImageView(this) ;
btnLauncherMenu.setImageResource(R.drawable.ic_menu_preferences) ;
btnLauncherMenu.setColorFilter(Color.WHITE) ;
LinearLayout.LayoutParams wp = new LinearLayout.LayoutParams(dpToPx(28), dpToPx(28)) ;
wp.setMarginStart(dpToPx(6)) ;
btnLauncherMenu.setLayoutParams(wp) ;
btnLauncherMenu.setPadding(dpToPx(4), dpToPx(4), dpToPx(4), dpToPx(4)) ;
btnLauncherMenu.setOnClickListener(v -> {
hideFavoritesSidebar() ;
Intent intent = new Intent(this, ActivityMain.class) ;
intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP) ;
intent.putExtra("open_menu", true) ;
startActivity(intent) ;
}) ;

TextView btnClose = new TextView(this) ;
btnClose.setText("✕") ;
btnClose.setTextColor(Color.argb(200, 255, 255, 255)) ;
btnClose.setTextSize(15) ;
btnClose.setPadding(dpToPx(6), dpToPx(2), dpToPx(6), dpToPx(2)) ;
btnClose.setOnClickListener(v -> hideFavoritesSidebar()) ;

final TextView btnCustomTools = new TextView(this) ;
btnCustomTools.setText("❖") ;
btnCustomTools.setTextColor(PencilDrawingActivity.isActive() ? Color.rgb(76, 175, 80) : Color.WHITE) ;
btnCustomTools.setTextSize(17) ;
btnCustomTools.setPadding(dpToPx(6), dpToPx(2), dpToPx(6), dpToPx(2)) ;
final LinearLayout toolsTabPanel = new LinearLayout(this) ;
toolsTabPanel.setOrientation(LinearLayout.VERTICAL) ;
toolsTabPanel.setPadding(dpToPx(10), dpToPx(8), dpToPx(10), dpToPx(8)) ;
GradientDrawable toolsTabBg = new GradientDrawable() ;
toolsTabBg.setColor(Color.argb(235, 34, 38, 46)) ;
toolsTabBg.setCornerRadius(dpToPx(12)) ;
toolsTabBg.setStroke(dpToPx(1), Color.argb(90, 255, 255, 255)) ;
toolsTabPanel.setBackground(toolsTabBg) ;
LinearLayout.LayoutParams toolsTabLp = new LinearLayout.LayoutParams(
    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT) ;
toolsTabLp.bottomMargin = dpToPx(6) ;
toolsTabPanel.setLayoutParams(toolsTabLp) ;
toolsTabPanel.setVisibility(View.GONE) ;
final TextView btnBolt=new TextView(this);btnBolt.setText(new String(Character.toChars(0x26A1)));btnBolt.setTextColor(-1);btnBolt.setTextSize(16);btnBolt.setPadding(dpToPx(6),dpToPx(2),dpToPx(6),dpToPx(2));final LinearLayout boltPanel=new LinearLayout(this);boltPanel.setOrientation(1);boltPanel.setPadding(dpToPx(10),dpToPx(8),dpToPx(10),dpToPx(8));boltPanel.setBackground(toolsTabBg);boltPanel.setLayoutParams(toolsTabLp);boltPanel.setVisibility(8);
TextView optRow=new TextView(this);optRow.setText("Optimizar");optRow.setTextColor(-1);optRow.setTextSize(13.5f);optRow.setPadding(0,dpToPx(2),0,dpToPx(8));optRow.setOnClickListener(v->{hideFavoritesSidebar();DeviceToolsHelper.openOptimizer(this);});boltPanel.addView(optRow);LinearLayout psRow=new LinearLayout(this);psRow.setGravity(16);TextView psLbl=new TextView(this);psLbl.setText("Congelar Play Store");psLbl.setTextColor(-1);psLbl.setTextSize(13f);psLbl.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1f));psRow.addView(psLbl);TextView psSw=new TextView(this);psSw.setTextColor(-1);psSw.setTextSize(11f);psSw.setPadding(dpToPx(12),dpToPx(4),dpToPx(12),dpToPx(4));Runnable syncPs=()->{boolean fr=DeviceToolsHelper.isPlayStoreFrozen(this);psSw.setText(fr?"ON":"OFF");GradientDrawable g=new GradientDrawable();g.setCornerRadius(dpToPx(14));g.setColor(fr?Color.rgb(46,160,67):Color.rgb(75,80,90));psSw.setBackground(g);btnBolt.setTextColor(fr?Color.rgb(76,175,80):-1);};syncPs.run();psSw.setOnClickListener(v->DeviceToolsHelper.togglePlayStore(this,!DeviceToolsHelper.isPlayStoreFrozen(this),syncPs));psRow.addView(psSw);boltPanel.addView(psRow);btnBolt.setOnClickListener(v->{syncPs.run();toolsTabPanel.setVisibility(8);boltPanel.setVisibility(boltPanel.getVisibility()==8?0:8);});

LinearLayout accRow=new LinearLayout(this);accRow.setGravity(Gravity.CENTER_VERTICAL);accRow.setPadding(0,0,0,dpToPx(8));TextView accLbl=new TextView(this);accLbl.setText("Accesibilidad");accLbl.setTextColor(-1);accLbl.setTextSize(13.5f);accLbl.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1f));accRow.addView(accLbl);TextView accSw=new TextView(this);accSw.setTextColor(-1);accSw.setTextSize(11f);accSw.setPadding(dpToPx(12),dpToPx(4),dpToPx(12),dpToPx(4));Runnable syncAcc=()->{boolean on=CleanUninstallAccessibilityService.isServiceEnabled(this);accSw.setText(on?"ON":"OFF");GradientDrawable g=new GradientDrawable();g.setCornerRadius(dpToPx(14));g.setColor(on?Color.rgb(46,160,67):Color.rgb(75,80,90));accSw.setBackground(g);};syncAcc.run();accSw.setOnClickListener(v->{if(CleanUninstallAccessibilityService.isServiceEnabled(this)){CleanUninstallAccessibilityService.disableService();accSw.postDelayed(syncAcc,250);}else{hideFavoritesSidebar();Intent it=new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);startActivity(it);}});accRow.addView(accSw);toolsTabPanel.addView(accRow);
        LinearLayout penRow = new LinearLayout(this) ;
penRow.setOrientation(LinearLayout.HORIZONTAL) ;
penRow.setGravity(Gravity.CENTER_VERTICAL) ;
TextView penLabel = new TextView(this) ;
penLabel.setText("✏ Lápiz") ;
penLabel.setTextColor(Color.WHITE) ;
penLabel.setTextSize(13.5f) ;
penLabel.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)) ;
penRow.addView(penLabel) ;
final TextView penSwitch = new TextView(this) ;
penSwitch.setTextColor(Color.WHITE) ;
penSwitch.setTextSize(11f) ;
penSwitch.setGravity(Gravity.CENTER) ;
penSwitch.setPadding(dpToPx(12), dpToPx(4), dpToPx(12), dpToPx(4)) ;
Runnable syncPenUI = () -> {
boolean active = PencilDrawingActivity.isActive() ;
penSwitch.setText(active ? "ON" : "OFF") ;
GradientDrawable swBg = new GradientDrawable() ;
swBg.setCornerRadius(dpToPx(14)) ;
swBg.setColor(active ? Color.rgb(46, 160, 67) : Color.rgb(75, 80, 90)) ;
swBg.setStroke(dpToPx(1), active ? Color.rgb(130, 235, 165) : Color.argb(80, 255, 255, 255)) ;
penSwitch.setBackground(swBg) ;
btnCustomTools.setTextColor(active ? Color.rgb(76, 175, 80) : Color.WHITE) ;
} ;
syncPenUI.run() ;
penSwitch.setOnClickListener(v -> {
boolean nextState = !PencilDrawingActivity.isActive() ;
if(nextState){hideFavoritesSidebar();PencilCaptureActivity.launch(this);}else{;syncPenUI.run();}
}) ;
penRow.addView(penSwitch) ;
toolsTabPanel.addView(penRow) ;
LinearLayout lockRow=new LinearLayout(this);lockRow.setGravity(Gravity.CENTER_VERTICAL);lockRow.setPadding(0,dpToPx(8),0,0);TextView lockLbl=new TextView(this);lockLbl.setText(new String(Character.toChars(0x1F512))+new String(" Bloquear pantalla"));lockLbl.setTextColor(Color.WHITE);lockLbl.setTextSize(13f);lockLbl.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1f));lockRow.addView(lockLbl);
TextView lockSw=new TextView(this);lockSw.setTextColor(Color.WHITE);lockSw.setTextSize(11f);lockSw.setPadding(dpToPx(12),dpToPx(4),dpToPx(12),dpToPx(4));Runnable syncLk=()->{boolean lk=TouchLockOverlay.isActive();lockSw.setText(lk?new String("ON"):new String("OFF"));GradientDrawable g=new GradientDrawable();g.setCornerRadius(dpToPx(14));g.setColor(lk?Color.rgb(46,160,67):Color.rgb(75,80,90));lockSw.setBackground(g);btnCustomTools.setTextColor((PencilDrawingActivity.isActive()||lk)?Color.rgb(76,175,80):Color.WHITE);};syncLk.run();lockSw.setOnClickListener(v->{boolean nx=!TouchLockOverlay.isActive();TouchLockOverlay.setEnabled(this,nx);syncLk.run();if(nx)hideFavoritesSidebar();});lockRow.addView(lockSw);toolsTabPanel.addView(lockRow);TextView wBtn=new TextView(this);wBtn.setText("+ Widgets (Favoritos)");wBtn.setTextColor(Color.rgb(130,220,255));wBtn.setTextSize(13f);wBtn.setPadding(0,dpToPx(8),0,dpToPx(4));wBtn.setOnClickListener(v->{hideFavoritesSidebar();WidgetShortcutHelper.showPickerAndAddToFavorites(this);});toolsTabPanel.addView(wBtn);
btnCustomTools.setOnClickListener(v -> {
        boltPanel.setVisibility(View.GONE);
syncAcc.run();syncPenUI.run();syncLk.run();
toolsTabPanel.setVisibility(toolsTabPanel.getVisibility() == View.GONE ? View.VISIBLE : View.GONE) ;
}) ;
header.addView(btnSettings) ;
header.addView(btnLauncherMenu) ;
header.addView(btnCustomTools) ;
header.addView(btnBolt);
TextView bAll=new TextView(this);bAll.setText("[+]");bAll.setTextColor(-1);bAll.setTextSize(15);bAll.setPadding(dpToPx(6),2,dpToPx(6),2);bAll.setOnClickListener(v->{sidebarParams.width=Math.max(dpToPx(250),Math.round(getResources().getDisplayMetrics().widthPixels*0.74f));windowManager.updateViewLayout(sidebarPanel,sidebarParams);SidebarAllAppsHelper.render(this,sidebarPanel,()->hideFavoritesSidebar(),()->showFavoritesSidebar());});header.addView(bAll);
header.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f)) ;
header.addView(btnClose) ;
sidebarPanel.addView(header) ;
sidebarPanel.addView(toolsTabPanel) ;
sidebarPanel.addView(boltPanel);

LinearLayout actionTopBar = new LinearLayout(this) ;
actionTopBar.setOrientation(LinearLayout.HORIZONTAL) ;
actionTopBar.setGravity(Gravity.CENTER) ;
actionTopBar.setPadding(dpToPx(2), dpToPx(4), dpToPx(2), dpToPx(6)) ;
GradientDrawable actionBarBg = new GradientDrawable() ;
actionBarBg.setColor(Color.argb(210, 38, 42, 50)) ;
actionBarBg.setCornerRadius(dpToPx(10)) ;
actionBarBg.setStroke(dpToPx(1), Color.argb(80, 255, 255, 255)) ;
actionTopBar.setBackground(actionBarBg) ;
LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(
    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT) ;
barLp.bottomMargin = dpToPx(6) ;
actionTopBar.setLayoutParams(barLp) ;
actionTopBar.setVisibility(View.GONE) ;
sidebarPanel.addView(actionTopBar) ;

ScrollView scrollView = new ScrollView(this) ;
scrollView.setVerticalScrollBarEnabled(false) ;
GridLayout grid = new GridLayout(this) ;
grid.setColumnCount(columns) ;

 int iconSizeDp = Math.max(24, Math.min(68, prefs.getInt(Constants.FLOATING_ICON_SIZE_DP, 40))) ;
int iconSizePx = dpToPx(iconSizeDp) ;
int innerWidthPx = panelWidthPx - dpToPx(12) ;
int cellWidthPx = Math.max(iconSizePx + dpToPx(8), innerWidthPx / columns) ;
float labelTextSp = Math.max(8.5f, Math.min(13.5f, iconSizeDp * 0.263f)) ;
boolean showLabels = cellWidthPx >= dpToPx(44) ;

if(favorites == null || favorites.isEmpty())
{
TextView emptyMsg = new TextView(this) ;
emptyMsg.setText(R.string.menu_favorites) ;
emptyMsg.setTextColor(Color.LTGRAY) ;
emptyMsg.setTextSize(12) ;
emptyMsg.setGravity(Gravity.CENTER) ;
emptyMsg.setPadding(dpToPx(8), dpToPx(16), dpToPx(8), dpToPx(16)) ;
grid.addView(emptyMsg) ;
}
else
{
final ArrayList<Application> favList = favorites ;
if(swapSourceIndex >= 0 && swapSourceIndex < favList.size())
{
final Application selectedApp = favList.get(swapSourceIndex) ;
actionTopBar.setVisibility(View.VISIBLE) ;
actionTopBar.removeAllViews() ;

TextView btnInfo = createTopActionBtn("Info", Color.rgb(120, 190, 255)) ;
btnInfo.setOnClickListener(v -> {
hideFavoritesSidebar() ;
selectedApp.showSettings(this) ;
}) ;

TextView btnRemove = createTopActionBtn("Retirar", Color.rgb(255, 200, 110)) ;
btnRemove.setOnClickListener(v -> {
InternalFileTXT file = new InternalFileTXT(Constants.FILE_FAVORITES) ;
file.removeLine(selectedApp.getComponentInfo()) ;
ActivityMain.updateFavorites(this) ;
swapSourceIndex = -1 ;
showFavoritesSidebar() ;
}) ;

TextView btnUninstall = createTopActionBtn("Desinstalar", Color.rgb(255, 115, 115)) ;
btnUninstall.setOnClickListener(v -> {
String pkg = selectedApp.getApk() ;
InternalFileTXT file = new InternalFileTXT(Constants.FILE_FAVORITES) ;
file.removeLine(selectedApp.getComponentInfo()) ;
ActivityMain.updateFavorites(this) ;
hideFavoritesSidebar() ;
performCleanUninstallFromSidebar(pkg, selectedApp.getDisplayName()) ;
}) ;

TextView btnQuickLaunch = createTopActionBtn("Inicio rápido", Color.rgb(130, 235, 165)) ;
btnQuickLaunch.setOnClickListener(v -> {
String comp = selectedApp.getComponentInfo() ;
java.util.List<String> ql = QuickLaunchHelper.getSavedComponents(prefs) ;
if(!ql.contains(comp)) { ql.add(comp) ; QuickLaunchHelper.saveComponents(prefs, ql) ; Utils.displayLongToast(this, selectedApp.getDisplayName() + " añadido a Inicio rápido") ; }
else Utils.displayLongToast(this, selectedApp.getDisplayName() + " ya está en Inicio rápido") ;
swapSourceIndex = -1 ; showFavoritesSidebar() ;
}) ;
actionTopBar.addView(btnInfo) ;
actionTopBar.addView(btnRemove) ;
actionTopBar.addView(btnQuickLaunch) ;
actionTopBar.addView(btnUninstall) ;
}

LinearLayout splitItem = new LinearLayout(this) ;
splitItem.setOrientation(LinearLayout.VERTICAL) ;
splitItem.setGravity(Gravity.CENTER_HORIZONTAL) ;
splitItem.setPadding(dpToPx(2), dpToPx(6), dpToPx(2), dpToPx(6)) ;
GridLayout.LayoutParams splitLP = new GridLayout.LayoutParams() ;
splitLP.width = cellWidthPx ;
splitItem.setLayoutParams(splitLP); 
ImageView splitIcon = new ImageView(this) ;
splitIcon.setLayoutParams(new LinearLayout.LayoutParams(iconSizePx, iconSizePx)) ;
splitIcon.setImageDrawable(SplitScreenHelper.buildSplitIcon(this, prefs, iconSizePx)) ;
splitItem.addView(splitIcon) ;
if(showLabels)
{
TextView splitLabel = new TextView(this) ;
splitLabel.setText(SplitScreenHelper.getDisplayLabel(prefs)) ;
splitLabel.setTextColor(Color.WHITE) ;
splitLabel.setTextSize(labelTextSp) ;
splitLabel.setMaxLines(1) ;
splitLabel.setEllipsize(TextUtils.TruncateAt.END) ;
splitLabel.setGravity(Gravity.CENTER) ;
splitLabel.setPadding(dpToPx(2), dpToPx(3), dpToPx(2), 0) ;
splitItem.addView(splitLabel) ;
}
splitItem.setOnClickListener(v -> { hideFavoritesSidebar() ; SplitScreenHelper.launchSplitPairCore(this) ; }) ;
splitItem.setOnLongClickListener(v -> { splitItem.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS) ; hideFavoritesSidebar() ; SplitScreenHelper.showOverlayConfigDialog(this, null) ; return true ;
}) ;
grid.addView(splitItem) ;
for(int idx = 0 ; idx < favList.size() ; idx++)

{
final int itemIndex = idx ;
final Application app = favList.get(idx) ;
LinearLayout item = new LinearLayout(this) ;
item.setOrientation(LinearLayout.VERTICAL) ;
item.setGravity(Gravity.CENTER_HORIZONTAL) ;
item.setPadding(dpToPx(2), dpToPx(6), dpToPx(2), dpToPx(6)) ;
GridLayout.LayoutParams cellParams = new GridLayout.LayoutParams() ;
cellParams.width = cellWidthPx ;
item.setLayoutParams(cellParams) ;

ImageView iconView = new ImageView(this) ;
iconView.setLayoutParams(new LinearLayout.LayoutParams(iconSizePx, iconSizePx)) ;
Drawable rawIcon = app.getIcon() ;
if(rawIcon != null && rawIcon.getConstantState() != null)
iconView.setImageDrawable(rawIcon.getConstantState().newDrawable(getResources()).mutate()) ;
else if(rawIcon != null)
iconView.setImageDrawable(rawIcon) ;
item.addView(iconView) ;

if(showLabels)
{
TextView label = new TextView(this) ;
label.setText(app.getDisplayName()) ;
label.setTextColor(Color.WHITE) ;
label.setTextSize(labelTextSp) ;
label.setMaxLines(1) ;
label.setEllipsize(TextUtils.TruncateAt.END) ;
label.setGravity(Gravity.CENTER) ;
label.setPadding(dpToPx(2), dpToPx(3), dpToPx(2), 0) ;
item.addView(label) ;
}

if(itemIndex == swapSourceIndex)
{
GradientDrawable selBg = new GradientDrawable() ;
selBg.setCornerRadius(dpToPx(12)) ;
selBg.setColor(Color.argb(70, 45, 125, 210)) ;
selBg.setStroke(dpToPx(2), Color.rgb(45, 125, 210)) ;
item.setBackground(selBg) ;
}

item.setOnLongClickListener(v -> {
v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS) ;
swapSourceIndex = (swapSourceIndex == itemIndex) ? -1 : itemIndex ;
showFavoritesSidebar() ;
return true ;
}) ;

item.setOnClickListener(v -> {
if(swapSourceIndex >= 0 && swapSourceIndex < favList.size())
{
if(swapSourceIndex != itemIndex)
{
Collections.swap(favList, swapSourceIndex, itemIndex) ;
InternalFileTXT file = new InternalFileTXT(Constants.FILE_FAVORITES) ;
if(file.remove())
{
for(Application fav : favList) file.writeLine(fav.getComponentInfo()) ;
}
ActivityMain.updateFavorites(this) ;
}
swapSourceIndex = -1 ;
showFavoritesSidebar() ;
return ;
}
hideFavoritesSidebar() ;
if(!app.start(v)) Utils.displayLongToast(this, getString(R.string.error_app_not_found, app.getDisplayName())) ;
}) ;
grid.addView(item) ;
}
}

scrollView.addView(grid) ;
sidebarPanel.addView(scrollView) ;

int flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS
| WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
| WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
| WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS ;

sidebarParams = new WindowManager.LayoutParams(
panelWidthPx, WindowManager.LayoutParams.MATCH_PARENT, getOverlayWindowType(), flags, PixelFormat.TRANSLUCENT) ;
sidebarParams.gravity = Gravity.END | Gravity.TOP ;sidebarParams.windowAnimations = 0 ;
sidebarParams.y = 0 ;if(Build.VERSION.SDK_INT>=28)sidebarParams.layoutInDisplayCutoutMode=WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;

sidebarPanel.setOnTouchListener((v, event) -> {
if(event.getAction() == MotionEvent.ACTION_OUTSIDE) { hideFavoritesSidebar() ; return true ; }
return false ;
}) ;

if(handleContainer != null) handleContainer.setVisibility(View.GONE) ;
windowManager.addView(sidebarPanel, sidebarParams) ;

}

@Override
public void onDestroy()
{
hideFavoritesSidebar() ;
if(windowManager != null && handleContainer != null)
{
windowManager.removeView(handleContainer) ;
handleContainer = null ;
}
activeInst=null;super.onDestroy() ;
}
public static boolean isRunning(){return activeInst!=null;}
	public static void setHandleVisible(boolean v){if(activeInst!=null&&activeInst.handleContainer!=null)activeInst.handleContainer.setVisibility(v?0:4);}

private TextView createTopActionBtn(String label, int textColor)
{
TextView btn = new TextView(this) ;
btn.setText(label) ;
btn.setTextColor(textColor) ;
btn.setTextSize(9.5f) ;
btn.setMaxLines(1) ;
btn.setEllipsize(TextUtils.TruncateAt.END) ;
btn.setGravity(Gravity.CENTER) ;
btn.setPadding(dpToPx(2), dpToPx(4), dpToPx(2), dpToPx(4)) ;
LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f) ;
btn.setLayoutParams(lp) ;
return btn ;
}

private void performCleanUninstallFromSidebar(String pkg, String appName)
{
if(pkg == null || pkg.isEmpty() || pkg.startsWith("discreetlauncher."))
{
Utils.displayLongToast(this, appName + " retirado de la barra") ;
return ;
}
if(CleanUninstallAccessibilityService.isServiceEnabled(this))
{
CleanUninstallAccessibilityService.enqueuePackages(this, Collections.singletonList(pkg)) ;
}
else
{
Intent delIntent = new Intent(Intent.ACTION_DELETE, Uri.parse("package:" + pkg)) ;
delIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) ;
startActivity(delIntent) ;
}
}

public static void syncServiceState(Context context)
{
SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context) ;
boolean enabled = prefs.getBoolean(Constants.FLOATING_ENABLED, false) ;
Intent intent = new Intent(context, FloatingHandleService.class) ;
if(enabled)
{
if(Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context))
context.startService(intent) ;
}
else context.stopService(intent) ;
}
}
