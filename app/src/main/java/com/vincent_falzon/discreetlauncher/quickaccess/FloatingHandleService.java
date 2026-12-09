package com.vincent_falzon.discreetlauncher.quickaccess ;

// Imports
import android.app.Service ;
import android.content.Context ;
import android.content.Intent ;
import android.content.SharedPreferences ;
import android.graphics.Color ;
import android.graphics.PixelFormat ;
import android.graphics.drawable.GradientDrawable ;
import android.os.Build ;
import android.os.IBinder ;
import android.provider.Settings ;
import android.util.DisplayMetrics ;
import android.util.TypedValue ;
import android.view.Gravity ;
import android.view.MotionEvent ;
import android.view.View ;
import android.view.ViewConfiguration ;
import android.view.WindowManager ;
import android.widget.FrameLayout ;
import androidx.preference.PreferenceManager ;
import com.vincent_falzon.discreetlauncher.Constants ;

/**
 * Display a floating edge line on the right border to open PopupFavorites.
 */
public class FloatingHandleService extends Service
{
public static final String ACTION_UPDATE = "com.vincent_falzon.discreetlauncher.ACTION_UPDATE_FLOATING" ;

private WindowManager windowManager ;
private FrameLayout containerView ;
private View lineView ;
private WindowManager.LayoutParams layoutParams ;

private int initialY ;
private float initialTouchY ;
private boolean isDragging ;
private int touchSlop ;


@Override
public IBinder onBind(Intent intent)
{
return null ;
}


@Override
public void onCreate()
{
super.onCreate() ;
windowManager = (WindowManager)getSystemService(WINDOW_SERVICE) ;
touchSlop = ViewConfiguration.get(this).getScaledTouchSlop() ;
createOrUpdateOverlay() ;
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
createOrUpdateOverlay() ;
return START_STICKY ;
}


private int dpToPx(int dp)
{
DisplayMetrics metrics = getResources().getDisplayMetrics() ;
return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, metrics)) ;
}


private void createOrUpdateOverlay()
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

if(containerView == null)
{
containerView = new FrameLayout(this) ;
lineView = new View(this) ;
containerView.addView(lineView) ;

int layoutType = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
: WindowManager.LayoutParams.TYPE_PHONE ;

layoutParams = new WindowManager.LayoutParams(
touchWidthPx,
heightPx,
layoutType,
WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
PixelFormat.TRANSLUCENT
) ;
layoutParams.gravity = Gravity.END | Gravity.CENTER_VERTICAL ;
layoutParams.y = savedY ;

setupTouchListener() ;
windowManager.addView(containerView, layoutParams) ;
}

// Update visual line dimensions and rounded inner corner
FrameLayout.LayoutParams lineParams = new FrameLayout.LayoutParams(visualWidthPx, heightPx) ;
lineParams.gravity = Gravity.END | Gravity.CENTER_VERTICAL ;
lineView.setLayoutParams(lineParams) ;

int alpha = Math.round((opacity / 100f) * 255f) ;
GradientDrawable shape = new GradientDrawable() ;
shape.setColor(Color.argb(alpha, 255, 255, 255)) ;
float radius = visualWidthPx / 2f ;
shape.setCornerRadii(new float[]{radius, radius, 0f, 0f, 0f, 0f, radius, radius}) ;
lineView.setBackground(shape) ;

// Update touchable area width & height
layoutParams.width = touchWidthPx ;
layoutParams.height = heightPx ;
layoutParams.y = savedY ;
windowManager.updateViewLayout(containerView, layoutParams) ;
}


private void setupTouchListener()
{
containerView.setOnTouchListener((view, event) -> {
SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(this) ;
boolean locked = prefs.getBoolean(Constants.FLOATING_LOCKED, false) ;

switch(event.getAction())
{
case MotionEvent.ACTION_DOWN :
initialY = layoutParams.y ;
initialTouchY = event.getRawY() ;
isDragging = false ;
return true ;

case MotionEvent.ACTION_MOVE :
float deltaY = event.getRawY() - initialTouchY ;
if(!locked && Math.abs(deltaY) > touchSlop)
{
isDragging = true ;
}
if(isDragging && !locked)
{
layoutParams.y = initialY + Math.round(deltaY) ;
windowManager.updateViewLayout(containerView, layoutParams) ;
}
return true ;

case MotionEvent.ACTION_UP :
if(isDragging)
{
prefs.edit().putInt(Constants.FLOATING_POS_Y, layoutParams.y).apply() ;
}
else
{
openFavoritesPopup() ;
}
return true ;
}
return false ;
}) ;
}


private void openFavoritesPopup()
{
Intent intent = new Intent(this, PopupFavorites.class) ;
intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP) ;
startActivity(intent) ;
}


@Override
public void onDestroy()
{
if(windowManager != null && containerView != null)
{
windowManager.removeView(containerView) ;
containerView = null ;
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
{
context.startService(intent) ;
}
}
else
{
context.stopService(intent) ;
}
}
}
