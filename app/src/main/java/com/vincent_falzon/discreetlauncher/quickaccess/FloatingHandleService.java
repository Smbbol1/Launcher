package com.vincent_falzon.discreetlauncher.quickaccess ;

import android.app.Service ;
import android.content.Context ;
import android.content.Intent ;
import android.content.SharedPreferences ;
import android.graphics.Color ;
import android.graphics.PixelFormat ;
import android.graphics.drawable.Drawable ;
import android.graphics.drawable.GradientDrawable ;
import android.os.Build ;
import android.os.IBinder ;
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
import java.util.ArrayList ;

public class FloatingHandleService extends Service
{
private WindowManager windowManager ;
private FrameLayout handleContainer ;
private View lineView ;
private WindowManager.LayoutParams handleParams ;

private LinearLayout sidebarPanel ;
private WindowManager.LayoutParams sidebarParams ;

private int initialY ;
private float initialTouchX ;
private float initialTouchY ;
private boolean isDragging ;
private int touchSlop ;

@Override
public IBinder onBind(Intent intent) { return null ; }

@Override
public void onCreate()
{
super.onCreate() ;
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
lineView = new View(this) ;
handleContainer.addView(lineView) ;
handleParams = new WindowManager.LayoutParams(
touchWidthPx, heightPx, getOverlayWindowType(),
WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
PixelFormat.TRANSLUCENT) ;
handleParams.gravity = Gravity.END | Gravity.CENTER_VERTICAL ;
handleParams.y = savedY ;
setupHandleTouchListener() ;
windowManager.addView(handleContainer, handleParams) ;
}

FrameLayout.LayoutParams lineParams = new FrameLayout.LayoutParams(visualWidthPx, heightPx) ;
lineParams.gravity = Gravity.END | Gravity.CENTER_VERTICAL ;
lineView.setLayoutParams(lineParams) ;

int alpha = Math.round((opacity / 100f) * 255f) ;
GradientDrawable shape = new GradientDrawable() ;
shape.setColor(Color.argb(alpha, 255, 255, 255)) ;
float radius = visualWidthPx / 2f ;
shape.setCornerRadii(new float[]{radius, radius, 0f, 0f, 0f, 0f, radius, radius}) ;
lineView.setBackground(shape) ;

handleParams.width = touchWidthPx ;
handleParams.height = heightPx ;
handleParams.y = clampY(savedY, heightPx) ;
windowManager.updateViewLayout(handleContainer, handleParams) ;
}

private int clampY(int targetY, int handleHeightPx)
{
int screenH = getResources().getDisplayMetrics().heightPixels ;
int maxOffset = Math.max(0, (screenH - handleHeightPx) / 2 - dpToPx(16)) ;
return Math.max(-maxOffset, Math.min(maxOffset, targetY)) ;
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
isDragging = false ;
return true ;
case MotionEvent.ACTION_MOVE :
float deltaY = event.getRawY() - initialTouchY ;
if(!locked && Math.abs(deltaY) > touchSlop) isDragging = true ;
if(isDragging && !locked)
{
handleParams.y = clampY(initialY + Math.round(deltaY), handleParams.height) ;
windowManager.updateViewLayout(handleContainer, handleParams) ;
}
return true ;
case MotionEvent.ACTION_UP :
float swipeLeft = initialTouchX - event.getRawX() ;
if(isDragging) prefs.edit().putInt(Constants.FLOATING_POS_Y, handleParams.y).apply() ;
else if(swipeLeft > dpToPx(18) || Math.abs(event.getRawY() - initialTouchY) <= touchSlop)
{
view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY) ;
toggleFavoritesSidebar() ;
}
return true ;
}
return false ;
}) ;
}

private void toggleFavoritesSidebar()
{
if(sidebarPanel != null) hideFavoritesSidebar() ;
else showFavoritesSidebar() ;
}

private void hideFavoritesSidebar()
{
if(windowManager != null && sidebarPanel != null)
{
windowManager.removeView(sidebarPanel) ;
sidebarPanel = null ;
}
if(handleContainer != null) handleContainer.setVisibility(View.VISIBLE) ;
}

private void showFavoritesSidebar()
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
fallbackList.update(this) ;
favorites = fallbackList.getFavorites() ;
}

sidebarPanel = new LinearLayout(this) ;
sidebarPanel.setOrientation(LinearLayout.VERTICAL) ;
sidebarPanel.setPadding(dpToPx(6), dpToPx(8), dpToPx(6), dpToPx(10)) ;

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
intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) ;
startActivity(intent) ;
}) ;

TextView btnClose = new TextView(this) ;
btnClose.setText("✕") ;
btnClose.setTextColor(Color.argb(200, 255, 255, 255)) ;
btnClose.setTextSize(15) ;
btnClose.setPadding(dpToPx(6), dpToPx(2), dpToPx(6), dpToPx(2)) ;
btnClose.setOnClickListener(v -> hideFavoritesSidebar()) ;

header.addView(btnSettings) ;
header.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f)) ;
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
		header.addView(btnLauncherMenu, 1) ;
header.addView(btnClose) ;
sidebarPanel.addView(header) ;

ScrollView scrollView = new ScrollView(this) ;
scrollView.setVerticalScrollBarEnabled(false) ;
GridLayout grid = new GridLayout(this) ;
grid.setColumnCount(columns) ;

int innerWidthPx = panelWidthPx - dpToPx(12) ;
int cellWidthPx = Math.max(dpToPx(44), innerWidthPx / columns) ;
int iconSizePx = Math.max(dpToPx(28), Math.min(dpToPx(52), Math.round(cellWidthPx * 0.62f))) ;
boolean showLabels = cellWidthPx >= dpToPx(56) ;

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
for(Application app : favorites)
{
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
label.setTextSize(10.5f) ;
label.setMaxLines(1) ;
label.setEllipsize(TextUtils.TruncateAt.END) ;
label.setGravity(Gravity.CENTER) ;
label.setPadding(dpToPx(2), dpToPx(3), dpToPx(2), 0) ;
item.addView(label) ;
}

item.setOnClickListener(v -> {
hideFavoritesSidebar() ;
if(!app.start(v)) Utils.displayLongToast(this, getString(R.string.error_app_not_found, app.getDisplayName())) ;
}) ;
grid.addView(item) ;
}
}

scrollView.addView(grid) ;
sidebarPanel.addView(scrollView) ;

int flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
| WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
| WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN ;

sidebarParams = new WindowManager.LayoutParams(
panelWidthPx, WindowManager.LayoutParams.WRAP_CONTENT, getOverlayWindowType(), flags, PixelFormat.TRANSLUCENT) ;
sidebarParams.gravity = Gravity.END | Gravity.CENTER_VERTICAL ;

sidebarPanel.setOnTouchListener((v, event) -> {
if(event.getAction() == MotionEvent.ACTION_OUTSIDE) { hideFavoritesSidebar() ; return true ; }
return false ;
}) ;

if(handleContainer != null) handleContainer.setVisibility(View.GONE) ;
windowManager.addView(sidebarPanel, sidebarParams) ;
sidebarPanel.post(() -> {
if(sidebarPanel != null && sidebarPanel.getHeight() > maxPanelHeightPx)
{
sidebarParams.height = maxPanelHeightPx ;
windowManager.updateViewLayout(sidebarPanel, sidebarParams) ;
}
}) ;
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
super.onDestroy() ;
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
