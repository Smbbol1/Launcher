package com.vincent_falzon.discreetlauncher.quickaccess ;

import android.content.Context ;
import android.content.Intent ;
import android.content.SharedPreferences ;
import android.graphics.Bitmap ;
import android.graphics.Canvas ;
import android.graphics.Color ;
import android.graphics.Paint ;
import android.graphics.Path ;
import android.graphics.PixelFormat ;
import android.graphics.PorterDuff ;
import android.graphics.PorterDuffXfermode ;
import android.graphics.Rect ;
import android.graphics.drawable.GradientDrawable ;
import android.media.MediaScannerConnection ;
import android.os.Build ;
import android.os.Environment ;
import android.os.Handler ;
import android.os.Looper ;
import android.provider.Settings ;
import android.util.TypedValue ;
import android.view.Gravity ;
import android.view.MotionEvent ;
import android.view.View ;
import android.view.WindowManager ;
import android.widget.EditText ;
import android.widget.FrameLayout ;
import android.widget.LinearLayout ;
import android.widget.TextView ;
import android.widget.Toast ;
import androidx.preference.PreferenceManager ;
import java.io.File ;
import java.io.FileOutputStream ;
import java.text.SimpleDateFormat ;
import java.util.ArrayList ;
import java.util.Date ;
import java.util.Locale ;

public class ScreenDrawOverlay
{
private static final String PREF_SAVE_FOLDER = "screen_draw_save_folder" ;
private static ScreenDrawOverlay activeInstance ;

private static class Stroke
{
final Path path ;
final int color ;
final float width ;
final boolean eraser ;
Stroke(Path p, int c, float w, boolean e) { path = p ; color = c ; width = w ; eraser = e ; }
}

private final Context context ;
private final WindowManager windowManager ;
private FrameLayout rootOverlay ;
private DrawCanvasView canvasView ;
private LinearLayout toolbar ;
private Bitmap capturedBg ;
private int currentColor = Color.rgb(244, 67, 54) ;
private float currentStrokeDp = 5f ;
private boolean isEraser = false ;

public static boolean isActive() { return activeInstance != null ; }
public static void toggle(Context ctx) { if(activeInstance != null) activeInstance.dismiss() ; else new ScreenDrawOverlay(ctx.getApplicationContext()).show() ; }
public static void setEnabled(Context ctx, boolean enable) { if(enable && activeInstance == null) new ScreenDrawOverlay(ctx.getApplicationContext()).show() ; else if(!enable && activeInstance != null) activeInstance.dismiss() ; }

private ScreenDrawOverlay(Context ctx) { this.context = ctx ; this.windowManager = (WindowManager)ctx.getSystemService(Context.WINDOW_SERVICE) ; }

public void show()
{
if(windowManager == null || activeInstance != null) return ;
if(!CleanUninstallAccessibilityService.isServiceEnabled(context))
{
Toast.makeText(context, "Activa Accesibilidad de Discreet Launcher para capturar pantalla", Toast.LENGTH_LONG).show() ;
Intent i = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS) ;
i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) ;
context.startActivity(i) ;
return ;
}
activeInstance = this ;
CleanUninstallAccessibilityService.captureScreenBitmap(bg -> {
if(bg != null) openWithBg(bg) ;
else new Handler(Looper.getMainLooper()).postDelayed(() -> CleanUninstallAccessibilityService.captureScreenBitmap(this::openWithBg), 1050L) ;
}) ;
}

private void openWithBg(Bitmap bg)
{
if(activeInstance != this || windowManager == null) { if(bg != null) bg.recycle() ; return ; }
capturedBg = bg ;
if(capturedBg == null) Toast.makeText(context, "Captura no disponible (err " + CleanUninstallAccessibilityService.lastScreenshotError + ")", Toast.LENGTH_SHORT).show() ;
rootOverlay = new FrameLayout(context) ;
canvasView = new DrawCanvasView(context) ;
rootOverlay.addView(canvasView, new FrameLayout.LayoutParams(-1, -1)) ;
toolbar = buildToolbar() ;
FrameLayout.LayoutParams tlp = new FrameLayout.LayoutParams(-2, -2) ;
tlp.setMargins(dp(12), dp(64), 0, 0) ;
rootOverlay.addView(toolbar, tlp) ;
int type = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : WindowManager.LayoutParams.TYPE_PHONE ;
int flags = WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL ;
windowManager.addView(rootOverlay, new WindowManager.LayoutParams(-1, -1, type, flags, PixelFormat.TRANSLUCENT)) ;
}

public void dismiss()
{
if(windowManager != null && rootOverlay != null) { try { windowManager.removeView(rootOverlay) ; } catch(Throwable ignored) { } }
if(capturedBg != null && !capturedBg.isRecycled()) capturedBg.recycle() ;
capturedBg = null ;
rootOverlay = null ;
canvasView = null ;
activeInstance = null ;
}

private LinearLayout buildToolbar()
{
LinearLayout container = new LinearLayout(context) ;
container.setOrientation(LinearLayout.VERTICAL) ;
container.setPadding(dp(6), dp(6), dp(6), dp(6)) ;
GradientDrawable bg = new GradientDrawable() ;
bg.setColor(Color.argb(238, 25, 28, 34)) ;
bg.setCornerRadius(dp(16)) ;
bg.setStroke(dp(1), Color.argb(100, 255, 255, 255)) ;
container.setBackground(bg) ;
final LinearLayout extraPanel = new LinearLayout(context) ;
extraPanel.setOrientation(LinearLayout.VERTICAL) ;
extraPanel.setVisibility(View.GONE) ;
final TextView btnGear = makeVChip("\u2699", Color.rgb(60, 66, 78)) ;
btnGear.setTextSize(15f) ;
btnGear.setOnClickListener(v -> extraPanel.setVisibility(extraPanel.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE)) ;
TextView btnUndo = makeVChip("\u21a9 Deshacer", Color.rgb(70, 75, 85)) ;
btnUndo.setOnClickListener(v -> canvasView.undo()) ;
TextView btnSave = makeVChip("\ud83d\udcbe Guardar", Color.rgb(46, 160, 67)) ;
btnSave.setOnClickListener(v -> saveDrawing()) ;
TextView btnExit = makeVChip("\u2715 Salir", Color.rgb(211, 47, 47)) ;
btnExit.setOnClickListener(v -> dismiss()) ;
container.addView(btnGear) ;
container.addView(btnUndo) ;
container.addView(btnSave) ;
container.addView(btnExit) ;
final TextView btnPen = makeVChip("\u270f L\u00e1piz", Color.rgb(45, 125, 210)) ;
final TextView btnEraser = makeVChip("\u232b Borrador", Color.rgb(70, 75, 85)) ;
btnPen.setOnClickListener(v -> { isEraser = false ; tintChip(btnPen, Color.rgb(45, 125, 210)) ; tintChip(btnEraser, Color.rgb(70, 75, 85)) ; }) ;
btnEraser.setOnClickListener(v -> { isEraser = true ; tintChip(btnEraser, Color.rgb(45, 125, 210)) ; tintChip(btnPen, Color.rgb(70, 75, 85)) ; }) ;
TextView btnClear = makeVChip("\ud83d\uddd1 Borrar", Color.rgb(70, 75, 85)) ;
btnClear.setOnClickListener(v -> canvasView.clearAll()) ;
TextView btnFolder = makeVChip("\ud83d\udcc1 Carpeta", Color.rgb(70, 75, 85)) ;
btnFolder.setOnClickListener(v -> showFolderSelector()) ;
extraPanel.addView(btnPen) ;
extraPanel.addView(btnEraser) ;
extraPanel.addView(btnClear) ;
extraPanel.addView(btnFolder) ;
int[] colors = { Color.rgb(244, 67, 54), Color.rgb(255, 235, 59), Color.rgb(76, 175, 80), Color.rgb(33, 150, 243), Color.WHITE, Color.BLACK, Color.rgb(255, 152, 0), Color.rgb(156, 39, 176) } ;
for(int r = 0 ; r < 2 ; r++) {
LinearLayout crow = new LinearLayout(context) ;
crow.setOrientation(LinearLayout.HORIZONTAL) ;
crow.setGravity(Gravity.CENTER) ;
crow.setPadding(0, dp(3), 0, dp(3)) ;
for(int k = 0 ; k < 4 ; k++) {
final int c = colors[r * 4 + k] ;
View dot = new View(context) ;
LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dp(18), dp(18)) ;
dlp.setMargins(dp(2), 0, dp(2), 0) ;
dot.setLayoutParams(dlp) ;
GradientDrawable gd = new GradientDrawable() ;
gd.setShape(GradientDrawable.OVAL) ;
gd.setColor(c) ;
gd.setStroke(dp(1), Color.LTGRAY) ;
dot.setBackground(gd) ;
dot.setOnClickListener(v -> { currentColor = c ; isEraser = false ; tintChip(btnPen, Color.rgb(45, 125, 210)) ; tintChip(btnEraser, Color.rgb(70, 75, 85)) ; }) ;
crow.addView(dot) ;
}
extraPanel.addView(crow) ;
}
float[] widths = {3f, 7f, 13f, 22f} ;
String[] wLabels = {"Fino", "Medio", "Grueso", "Marcador"} ;
for(int i = 0 ; i < widths.length ; i++) {
final float wVal = widths[i] ;
TextView wBtn = makeVChip(wLabels[i], Color.rgb(55, 60, 70)) ;
wBtn.setTextSize(10f) ;
wBtn.setOnClickListener(v -> currentStrokeDp = wVal) ;
extraPanel.addView(wBtn) ;
}
container.addView(extraPanel) ;
enableDrag(container, btnGear, btnUndo, btnSave, btnExit, btnPen, btnEraser, btnClear, btnFolder) ;
return container ;
}

private void enableDrag(final View box, View... handles) {
final float[] d = new float[4] ;
final boolean[] mv = new boolean[1] ;
View.OnTouchListener l = (v, e) -> {
if(e.getAction() == MotionEvent.ACTION_DOWN) { d[0] = e.getRawX() ; d[1] = e.getRawY() ; d[2] = box.getX() ; d[3] = box.getY() ; mv[0] = false ; return v == box ; }
if(e.getAction() == MotionEvent.ACTION_MOVE) {
float dx = e.getRawX() - d[0], dy = e.getRawY() - d[1] ;
if(Math.abs(dx) > 8 || Math.abs(dy) > 8) mv[0] = true ;
if(mv[0] && rootOverlay != null) {
box.setX(Math.max(0, Math.min(rootOverlay.getWidth() - box.getWidth(), d[2] + dx))) ;
box.setY(Math.max(0, Math.min(rootOverlay.getHeight() - box.getHeight(), d[3] + dy))) ;
}
return mv[0] ;
}
if(e.getAction() == MotionEvent.ACTION_UP && mv[0]) { mv[0] = false ; return true ; }
return false ;
} ;
box.setOnTouchListener(l) ;
for(View h : handles) h.setOnTouchListener(l) ;
}

private TextView makeVChip(String text, int color) { TextView tv = makeChip(text, color) ; tv.setGravity(Gravity.CENTER) ; LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2) ; lp.setMargins(0, dp(2), 0, dp(2)) ; tv.setLayoutParams(lp) ; return tv ; }
private String getSavedRelativeFolder() { return PreferenceManager.getDefaultSharedPreferences(context).getString(PREF_SAVE_FOLDER, "Pictures/DiscreetDraw") ; }

private void showFolderSelector()
{
final LinearLayout modal = new LinearLayout(context) ;
modal.setOrientation(LinearLayout.VERTICAL) ;
modal.setPadding(dp(16), dp(14), dp(16), dp(14)) ;
GradientDrawable bg = new GradientDrawable() ;
bg.setColor(Color.rgb(30, 34, 42)) ;
bg.setCornerRadius(dp(14)) ;
bg.setStroke(dp(1), Color.WHITE) ;
modal.setBackground(bg) ;
TextView title = new TextView(context) ;
title.setText("Carpeta de guardado (/sdcard/...)") ;
title.setTextColor(Color.WHITE) ;
title.setTextSize(14f) ;
title.setPadding(0, 0, 0, dp(8)) ;
modal.addView(title) ;
final EditText input = new EditText(context) ;
input.setText(getSavedRelativeFolder()) ;
input.setTextColor(Color.WHITE) ;
input.setHintTextColor(Color.GRAY) ;
input.setSingleLine(true) ;
modal.addView(input) ;
LinearLayout presets = new LinearLayout(context) ;
presets.setOrientation(LinearLayout.HORIZONTAL) ;
presets.setPadding(0, dp(6), 0, dp(8)) ;
for(String f : new String[]{"Pictures/DiscreetDraw", "Download", "DCIM/Screenshots"}) {
TextView pBtn = makeChip(f, Color.rgb(60, 66, 78)) ;
pBtn.setTextSize(10f) ;
pBtn.setOnClickListener(v -> input.setText(f)) ;
presets.addView(pBtn) ;
}
modal.addView(presets) ;
LinearLayout actions = new LinearLayout(context) ;
actions.setOrientation(LinearLayout.HORIZONTAL) ;
actions.setGravity(Gravity.END) ;
TextView cancel = makeChip("Cancelar", Color.rgb(90, 95, 105)) ;
cancel.setOnClickListener(v -> rootOverlay.removeView(modal)) ;
TextView ok = makeChip("Aplicar carpeta", Color.rgb(45, 125, 210)) ;
ok.setOnClickListener(v -> {
String chosen = input.getText().toString().trim().replaceAll("^/+|/+$", "") ;
if(chosen.isEmpty()) chosen = "Pictures/DiscreetDraw" ;
PreferenceManager.getDefaultSharedPreferences(context).edit().putString(PREF_SAVE_FOLDER, chosen).apply() ;
Toast.makeText(context, "Carpeta: /sdcard/" + chosen, Toast.LENGTH_SHORT).show() ;
rootOverlay.removeView(modal) ;
}) ;
actions.addView(cancel) ;
actions.addView(ok) ;
modal.addView(actions) ;
FrameLayout.LayoutParams mlp = new FrameLayout.LayoutParams(-1, -2) ;
mlp.gravity = Gravity.CENTER ;
mlp.setMargins(dp(20), 0, dp(20), 0) ;
rootOverlay.addView(modal, mlp) ;
}

private void saveDrawing()
{
if(canvasView == null) return ;
final Bitmap strokesLayer = canvasView.exportPureStrokes() ;
if(capturedBg != null && !capturedBg.isRecycled()) {
writeMergedFile(capturedBg, strokesLayer) ;
} else {
if(toolbar != null) toolbar.setVisibility(View.INVISIBLE) ;
new Handler(Looper.getMainLooper()).postDelayed(() -> CleanUninstallAccessibilityService.captureScreenBitmap(freshBg -> {
if(toolbar != null) toolbar.setVisibility(View.VISIBLE) ;
writeMergedFile(freshBg, strokesLayer) ;
if(freshBg != null && !freshBg.isRecycled()) freshBg.recycle() ;
}), 120L) ;
}
}

private void writeMergedFile(Bitmap bgBmp, Bitmap strokesBmp)
{
try {
int w = Math.max(1, strokesBmp.getWidth()), h = Math.max(1, strokesBmp.getHeight()) ;
Bitmap merged = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888) ;
Canvas c = new Canvas(merged) ;
if(bgBmp != null && !bgBmp.isRecycled()) c.drawBitmap(bgBmp, null, new Rect(0, 0, w, h), null) ;
else c.drawColor(Color.BLACK) ;
c.drawBitmap(strokesBmp, 0, 0, null) ;
strokesBmp.recycle() ;
File dir = new File(Environment.getExternalStorageDirectory(), getSavedRelativeFolder()) ;
if(!dir.exists()) dir.mkdirs() ;
String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date()) ;
File out = new File(dir, "nota_" + stamp + ".png") ;
try(FileOutputStream fos = new FileOutputStream(out)) { merged.compress(Bitmap.CompressFormat.PNG, 100, fos) ; }
merged.recycle() ;
MediaScannerConnection.scanFile(context, new String[]{out.getAbsolutePath()}, new String[]{"image/png"}, null) ;
Toast.makeText(context, "Guardado: " + out.getAbsolutePath(), Toast.LENGTH_LONG).show() ;
} catch(Throwable t) {
Toast.makeText(context, "Error al guardar: " + t.getMessage(), Toast.LENGTH_LONG).show() ;
}
}

private TextView makeChip(String text, int color) { TextView tv = new TextView(context) ; tv.setText(text) ; tv.setTextColor(Color.WHITE) ; tv.setTextSize(11.5f) ; tv.setPadding(dp(9), dp(5), dp(9), dp(5)) ; LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2) ; lp.setMarginEnd(dp(5)) ; tv.setLayoutParams(lp) ; tintChip(tv, color) ; return tv ; }
private void tintChip(TextView tv, int color) { GradientDrawable gd = new GradientDrawable() ; gd.setColor(color) ; gd.setCornerRadius(dp(12)) ; tv.setBackground(gd) ; }
private int dp(float v) { return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, context.getResources().getDisplayMetrics())) ; }

private class DrawCanvasView extends View
{
private final ArrayList<Stroke> strokes = new ArrayList<>() ;
private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG) ;
private Path activePath ;

DrawCanvasView(Context c) { super(c) ; setLayerType(LAYER_TYPE_SOFTWARE, null) ; paint.setStyle(Paint.Style.STROKE) ; paint.setStrokeCap(Paint.Cap.ROUND) ; paint.setStrokeJoin(Paint.Join.ROUND) ; }
void undo() { if(!strokes.isEmpty()) { strokes.remove(strokes.size() - 1) ; invalidate() ; } }
void clearAll() { strokes.clear() ; invalidate() ; }

private void drawStrokesOnly(Canvas canvas)
{
for(Stroke s : strokes) {
paint.setStrokeWidth(s.width) ;
if(s.eraser) { paint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR)) ; paint.setColor(Color.TRANSPARENT) ; }
else { paint.setXfermode(null) ; paint.setColor(s.color) ; }
canvas.drawPath(s.path, paint) ;
}
}

Bitmap exportPureStrokes()
{
Bitmap out = Bitmap.createBitmap(Math.max(1, getWidth()), Math.max(1, getHeight()), Bitmap.Config.ARGB_8888) ;
drawStrokesOnly(new Canvas(out)) ;
return out ;
}

@Override
public boolean onTouchEvent(MotionEvent e)
{
float x = e.getX(), y = e.getY() ;
switch(e.getAction()) {
case MotionEvent.ACTION_DOWN : activePath = new Path() ; activePath.moveTo(x, y) ; strokes.add(new Stroke(activePath, currentColor, dp(currentStrokeDp), isEraser)) ; invalidate() ; return true ;
case MotionEvent.ACTION_MOVE : if(activePath != null) { activePath.lineTo(x, y) ; invalidate() ; } return true ;
case MotionEvent.ACTION_UP : activePath = null ; return true ;
}
return super.onTouchEvent(e) ;
}

@Override
protected void onDraw(Canvas canvas)
{
super.onDraw(canvas) ;
if(capturedBg != null && !capturedBg.isRecycled()) canvas.drawBitmap(capturedBg, null, new Rect(0, 0, getWidth(), getHeight()), null) ;
int layer = canvas.saveLayer(0, 0, getWidth(), getHeight(), null) ;
drawStrokesOnly(canvas) ;
canvas.restoreToCount(layer) ;
}
}
}
