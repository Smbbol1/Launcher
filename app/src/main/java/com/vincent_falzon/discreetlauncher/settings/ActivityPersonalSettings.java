package com.vincent_falzon.discreetlauncher.settings ;

import android.content.ClipData ;
import android.content.ClipboardManager ;
import android.content.Context ;
import android.content.Intent ;
import android.content.SharedPreferences ;
import android.graphics.Color ;
import android.graphics.Typeface ;
import android.graphics.drawable.GradientDrawable ;
import android.net.Uri ;
import android.os.Build ;
import android.os.Bundle ;
import android.os.Environment ;
import android.provider.Settings ;
import android.text.InputType ;
import android.util.TypedValue ;
import android.view.Gravity ;
import android.view.View ;
import android.view.ViewGroup ;
import android.widget.EditText ;
import android.widget.GridLayout ;
import android.widget.LinearLayout ;
import android.widget.ScrollView ;
import android.widget.SeekBar ;
import android.widget.TextView ;
import android.widget.Toast ;
import androidx.appcompat.app.AlertDialog ;
import androidx.appcompat.app.AppCompatActivity ;
import androidx.appcompat.widget.SwitchCompat ;
import androidx.preference.PreferenceManager ;
import com.vincent_falzon.discreetlauncher.ActivityMain ;
import com.vincent_falzon.discreetlauncher.Constants ;
import com.vincent_falzon.discreetlauncher.R ;
import com.vincent_falzon.discreetlauncher.core.Application ;
import com.vincent_falzon.discreetlauncher.core.ApplicationsList ;
import com.vincent_falzon.discreetlauncher.core.Folder ;
import com.vincent_falzon.discreetlauncher.core.Search ;
import com.vincent_falzon.discreetlauncher.core.Shortcut ;
import com.vincent_falzon.discreetlauncher.quickaccess.CleanUninstallAccessibilityService ;
import com.vincent_falzon.discreetlauncher.quickaccess.FloatingHandleService ;
import com.vincent_falzon.discreetlauncher.quickaccess.GestureActionExecutor ;
import com.vincent_falzon.discreetlauncher.quickaccess.QuickLaunchHelper ;
import java.io.File ;
import java.io.FileWriter ;
import java.io.PrintWriter ;
import java.io.StringWriter ;
import java.util.ArrayList ;

public class ActivityPersonalSettings extends AppCompatActivity
{
private static final int REQUEST_OVERLAY_PERMISSION = 4010 ;

private SharedPreferences prefs ;
private SwitchCompat switchEnabled, switchLocked, switchBackBtn ; private TextView btnBackColor ;
private SeekBar seekWidth, seekHeight, seekSensitivity, seekOpacity, seekPanelWidth ;
private SeekBar seekTopPct, seekMidPct, seekBotPct, seekMultiTapMs ;
private TextView labelWidth, labelHeight, labelSensitivity, labelOpacity, labelPanelWidth ;
private TextView labelTopPct, labelMidPct, labelBotPct, labelMultiTapMs ;
private TextView btnTopColor, btnMidColor, btnBotColor ;
private final TextView[] colButtons = new TextView[4] ;
private final TextView[] zoneTabs = new TextView[3] ;
private LinearLayout gestureCardsContainer ;
private String selectedGestureZone = "top" ;
private SeekBar seekIconSize ; private TextView labelIconSize ;

private int dp(int value)
{
return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, getResources().getDisplayMetrics())) ;
}

@Override
protected void onCreate(Bundle savedInstanceState)
{
super.onCreate(savedInstanceState) ;
try
{
setTitle(R.string.floating_icon_title) ;
prefs = PreferenceManager.getDefaultSharedPreferences(this) ;

ScrollView scroll = new ScrollView(this) ;
scroll.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)) ;

LinearLayout root = new LinearLayout(this) ;
root.setOrientation(LinearLayout.VERTICAL) ;
root.setPadding(dp(16), dp(16), dp(16), dp(28)) ;
root.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)) ;
scroll.addView(root) ;

switchEnabled = new SwitchCompat(this) ;
switchEnabled.setText(R.string.floating_enable) ;
switchEnabled.setTextSize(16) ;
switchEnabled.setTypeface(null, Typeface.BOLD) ;
root.addView(switchEnabled) ;

TextView helpEnabled = addSubText(root, getString(R.string.floating_enable_help)) ;
helpEnabled.setPadding(0, dp(4), 0, dp(14)) ;

switchLocked = new SwitchCompat(this) ;
switchLocked.setText(R.string.floating_lock_position) ;
switchLocked.setTextSize(16) ;
switchLocked.setTypeface(null, Typeface.BOLD) ;
root.addView(switchLocked) ;

TextView helpLocked = addSubText(root, getString(R.string.floating_lock_help)) ;
helpLocked.setPadding(0, dp(4), 0, dp(16)) ;
switchBackBtn = new SwitchCompat(this) ; switchBackBtn.setText("Botón atrás") ; switchBackBtn.setTextSize(16) ; switchBackBtn.setTypeface(null, Typeface.BOLD) ; root.addView(switchBackBtn) ;
addSubText(root, "Muestra un botón flotante con flecha a la izquierda (<) arrastrable a cualquier lugar; se ilumina 2s al tocarlo.") ;
btnBackColor = addColorButton(root, Constants.FLOATING_BACK_COLOR, Color.rgb(45, 125, 210)) ;
int savedBackSz = Math.max(28, Math.min(80, prefs.getInt(Constants.FLOATING_BACK_SIZE_DP, 44))) ;
final TextView labelBackSz = addBoldLabel(root) ; labelBackSz.setText("Tamaño de la flecha Atrás (" + savedBackSz + " dp)") ;
SeekBar seekBackSz = addSeekBar(root, 52) ; seekBackSz.setProgress(savedBackSz - 28) ;
seekBackSz.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() { @Override public void onProgressChanged(SeekBar sb, int prog, boolean u) { int sz = prog + 28 ; labelBackSz.setText("Tamaño de la flecha Atrás (" + sz + " dp)") ; prefs.edit().putInt(Constants.FLOATING_BACK_SIZE_DP, sz).apply() ; if(prefs.getBoolean(Constants.FLOATING_BACK_ENABLED, false)) com.vincent_falzon.discreetlauncher.quickaccess.FloatingBackButtonService.syncServiceState(ActivityPersonalSettings.this) ; } @Override public void onStartTrackingTouch(SeekBar sb) { } @Override public void onStopTrackingTouch(SeekBar sb) { } }) ;
labelIconSize = addBoldLabel(root) ;
seekIconSize = addSeekBar(root, 44) ;

labelTopPct = addBoldLabel(root) ;
btnTopColor = addColorButton(root, Constants.FLOATING_TOP_COLOR, Color.WHITE) ;
seekTopPct = addSeekBar(root, 100) ;

labelMidPct = addBoldLabel(root) ;
btnMidColor = addColorButton(root, Constants.FLOATING_MID_COLOR, Color.rgb(45, 125, 210)) ;
seekMidPct = addSeekBar(root, 100) ;

labelBotPct = addBoldLabel(root) ;
btnBotColor = addColorButton(root, Constants.FLOATING_BOT_COLOR, Color.WHITE) ;
seekBotPct = addSeekBar(root, 100) ;

TextView labelColumns = addBoldLabel(root) ;
labelColumns.setText(R.string.floating_columns) ;

LinearLayout colRow = new LinearLayout(this) ;
colRow.setOrientation(LinearLayout.HORIZONTAL) ;
colRow.setPadding(0, dp(6), 0, dp(14)) ;
root.addView(colRow) ;

int savedColumns = Math.max(1, Math.min(4, prefs.getInt(Constants.FLOATING_COLUMNS, 2))) ;
for(int i = 0 ; i < 4 ; i++)
{
final int colCount = i + 1 ;
TextView btn = buildPillButton(String.valueOf(colCount)) ;
LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f) ;
if(i < 3) lp.setMarginEnd(dp(8)) ;
btn.setLayoutParams(lp) ;
btn.setOnClickListener(v -> {
prefs.edit().putInt(Constants.FLOATING_COLUMNS, colCount).apply() ;
updatePillRow(colButtons, colCount - 1) ;
if(prefs.getBoolean(Constants.FLOATING_ENABLED, false)) FloatingHandleService.syncServiceState(this) ; if(prefs.getBoolean(Constants.FLOATING_BACK_ENABLED, false)) com.vincent_falzon.discreetlauncher.quickaccess.FloatingBackButtonService.syncServiceState(this) ;
}) ;
colButtons[i] = btn ;
colRow.addView(btn) ;
}
updatePillRow(colButtons, savedColumns - 1) ;

labelPanelWidth = addBoldLabel(root) ;
seekPanelWidth = addSeekBar(root, 264) ;
labelWidth = addBoldLabel(root) ;
seekWidth = addSeekBar(root, 18) ;
labelHeight = addBoldLabel(root) ;
seekHeight = addSeekBar(root, 260) ;
labelSensitivity = addBoldLabel(root) ;
seekSensitivity = addSeekBar(root, 64) ;
labelOpacity = addBoldLabel(root) ;
seekOpacity = addSeekBar(root, 90) ;

// Quick Launch Section (Pantalla de inicio)
TextView qlHeader = new TextView(this) ;
qlHeader.setText("Inicio rápido (Pantalla de inicio)") ;
qlHeader.setTextSize(18) ;
qlHeader.setTypeface(null, Typeface.BOLD) ;
qlHeader.setPadding(0, dp(22), 0, dp(6)) ;
root.addView(qlHeader) ;

addSubText(root, "Selecciona varias apps con palomita para fijarlas abajo en el inicio (sin consumo de batería). Mantén presionado un ícono para retirarlo, desinstalar limpio o intercambiarlo con otro.") ;

final TextView btnQuickLaunch = new TextView(this) ;
int initialQlCount = QuickLaunchHelper.getSavedComponents(prefs).size() ;
btnQuickLaunch.setText("Inicio rápido — Elegir aplicaciones (" + initialQlCount + ")") ;
btnQuickLaunch.setTextColor(Color.WHITE) ;
btnQuickLaunch.setTextSize(14.5f) ;
btnQuickLaunch.setTypeface(null, Typeface.BOLD) ;
btnQuickLaunch.setGravity(Gravity.CENTER) ;
btnQuickLaunch.setPadding(dp(14), dp(11), dp(14), dp(11)) ;
GradientDrawable qlBtnBg = new GradientDrawable() ;
qlBtnBg.setCornerRadius(dp(12)) ;
qlBtnBg.setColor(Color.rgb(45, 125, 210)) ;
btnQuickLaunch.setBackground(qlBtnBg) ;
LinearLayout.LayoutParams qlBtnLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT) ;
qlBtnLp.setMargins(0, dp(10), 0, dp(12)) ;
btnQuickLaunch.setLayoutParams(qlBtnLp) ;
btnQuickLaunch.setOnClickListener(v -> QuickLaunchHelper.showMultiAppPicker(this, () -> {
int cnt = QuickLaunchHelper.getSavedComponents(prefs).size() ;
btnQuickLaunch.setText("Inicio rápido — Elegir aplicaciones (" + cnt + ")") ;
})) ;
root.addView(btnQuickLaunch) ;

int savedQlSize = prefs.getInt(Constants.QUICK_LAUNCH_ICON_SIZE, 48) ;
final TextView labelQlSize = addBoldLabel(root) ;
labelQlSize.setText("Tamaño de íconos de Inicio rápido (" + savedQlSize + " dp)") ;
SeekBar seekQlSize = addSeekBar(root, 68) ;
seekQlSize.setProgress(Math.max(0, Math.min(68, savedQlSize - 28))) ;
seekQlSize.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener()
{
@Override
public void onProgressChanged(SeekBar sb, int progress, boolean fromUser)
{
int sz = progress + 28 ;
labelQlSize.setText("Tamaño de íconos de Inicio rápido (" + sz + " dp)") ;
prefs.edit().putInt(Constants.QUICK_LAUNCH_ICON_SIZE, sz).apply() ;
}
@Override public void onStartTrackingTouch(SeekBar sb) { }
@Override public void onStopTrackingTouch(SeekBar sb) { }
}) ;

int savedQlRows = Math.max(1, Math.min(10, prefs.getInt(Constants.QUICK_LAUNCH_ROWS, 2))) ;
final TextView labelQlRows = addBoldLabel(root) ;
labelQlRows.setText("Número de filas (" + savedQlRows + ")") ;
SeekBar seekQlRows = addSeekBar(root, 9) ;
seekQlRows.setProgress(savedQlRows - 1) ;
seekQlRows.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener()
{
@Override
public void onProgressChanged(SeekBar sb, int progress, boolean fromUser)
{
int r = progress + 1 ;
labelQlRows.setText("Número de filas (" + r + ")") ;
prefs.edit().putInt(Constants.QUICK_LAUNCH_ROWS, r).apply() ;
}
@Override public void onStartTrackingTouch(SeekBar sb) { }
@Override public void onStopTrackingTouch(SeekBar sb) { }
}) ;

int savedQlCols = Math.max(1, Math.min(10, prefs.getInt(Constants.QUICK_LAUNCH_COLS, 4))) ;
final TextView labelQlCols = addBoldLabel(root) ;
labelQlCols.setText("Número de columnas (" + savedQlCols + ")") ;
SeekBar seekQlCols = addSeekBar(root, 9) ;
seekQlCols.setProgress(savedQlCols - 1) ;
seekQlCols.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener()
{
@Override
public void onProgressChanged(SeekBar sb, int progress, boolean fromUser)
{
int c = progress + 1 ;
labelQlCols.setText("Número de columnas (" + c + ")") ;
prefs.edit().putInt(Constants.QUICK_LAUNCH_COLS, c).apply() ;
}
@Override public void onStartTrackingTouch(SeekBar sb) { }
@Override public void onStopTrackingTouch(SeekBar sb) { }
}) ;

int savedQlSpace = Math.max(0, Math.min(24, prefs.getInt(Constants.QUICK_LAUNCH_SPACING, 4))) ;
final TextView labelQlSpace = addBoldLabel(root) ;
labelQlSpace.setText("Separación entre íconos (" + savedQlSpace + " dp)") ;
SeekBar seekQlSpace = addSeekBar(root, 24) ;
seekQlSpace.setProgress(savedQlSpace) ;
seekQlSpace.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener()
{
@Override
public void onProgressChanged(SeekBar sb, int progress, boolean fromUser)
{
labelQlSpace.setText("Separación entre íconos (" + progress + " dp)") ;
prefs.edit().putInt(Constants.QUICK_LAUNCH_SPACING, progress).apply() ;
}
@Override public void onStartTrackingTouch(SeekBar sb) { }
@Override public void onStopTrackingTouch(SeekBar sb) { }
}) ;

// Gesture Actions Section
TextView gestureHeader = new TextView(this) ;
gestureHeader.setText("Acciones de los gestos") ;
gestureHeader.setTextSize(18) ;
gestureHeader.setTypeface(null, Typeface.BOLD) ;
gestureHeader.setPadding(0, dp(20), 0, dp(8)) ;
root.addView(gestureHeader) ;

labelMultiTapMs = addBoldLabel(root) ;
seekMultiTapMs = addSeekBar(root, 40) ;
addSubText(root, "Si doble y triple toque están en «Sin acción», el toque simple se ejecuta inmediatamente.") ;

LinearLayout zoneRow = new LinearLayout(this) ;
zoneRow.setOrientation(LinearLayout.HORIZONTAL) ;
zoneRow.setPadding(0, dp(12), 0, dp(10)) ;
root.addView(zoneRow) ;

String[] zoneTitles = {"Superior", "Media", "Inferior"} ;
final String[] zoneKeys = {"top", "mid", "bot"} ;
for(int i = 0 ; i < 3 ; i++)
{
final int idx = i ;
TextView tab = buildPillButton(zoneTitles[i]) ;
LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f) ;
if(i < 2) lp.setMarginEnd(dp(8)) ;
tab.setLayoutParams(lp) ;
tab.setOnClickListener(v -> {
selectedGestureZone = zoneKeys[idx] ;
updatePillRow(zoneTabs, idx) ;
rebuildGestureCards() ;
}) ;
zoneTabs[i] = tab ;
zoneRow.addView(tab) ;
}
updatePillRow(zoneTabs, 0) ;

TextView wq=addBoldLabel(root);wq.setText("Calidad captura interna (WebP)");TextView wqb=buildPillButton(com.vincent_falzon.discreetlauncher.quickaccess.WebpScreenshotHelper.getQualityLabel(prefs.getInt("webp_screenshot_quality",85)));wqb.setTextColor(Color.rgb(66,165,245));wqb.setOnClickListener(v->askWebpQuality(wqb));root.addView(wqb);gestureCardsContainer = new LinearLayout(this) ;
gestureCardsContainer.setOrientation(LinearLayout.VERTICAL) ;
root.addView(gestureCardsContainer) ;
rebuildGestureCards() ;

setContentView(scroll) ;

int iconSizeDp = prefs.getInt(Constants.FLOATING_ICON_SIZE_DP, 40) ;
int topPct = prefs.getInt(Constants.FLOATING_TOP_PCT, 33) ;
int midPct = prefs.getInt(Constants.FLOATING_MID_PCT, 34) ;
int botPct = prefs.getInt(Constants.FLOATING_BOT_PCT, 33) ;
int panelWidthDp = prefs.getInt(Constants.FLOATING_PANEL_WIDTH_DP, 168) ;
int widthDp = prefs.getInt(Constants.FLOATING_WIDTH_DP, 4) ;
int heightDp = prefs.getInt(Constants.FLOATING_HEIGHT_DP, 110) ;
int sensitivityDp = prefs.getInt(Constants.FLOATING_SENSITIVITY_DP, 24) ;
int opacity = prefs.getInt(Constants.FLOATING_OPACITY, 80) ;
int multiTapMs = prefs.getInt("floating_multi_tap_ms", 180) ;

switchEnabled.setChecked(prefs.getBoolean(Constants.FLOATING_ENABLED, false)) ;
switchLocked.setChecked(prefs.getBoolean(Constants.FLOATING_LOCKED, false)) ;
switchBackBtn.setChecked(prefs.getBoolean(Constants.FLOATING_BACK_ENABLED, false)) ; switchBackBtn.setOnCheckedChangeListener((bv, chk) -> { if(chk && Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) { switchBackBtn.setChecked(false) ; Toast.makeText(this, R.string.floating_permission_required, Toast.LENGTH_LONG).show() ; startActivityForResult(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())), REQUEST_OVERLAY_PERMISSION) ; return ; } prefs.edit().putBoolean(Constants.FLOATING_BACK_ENABLED, chk).apply() ; com.vincent_falzon.discreetlauncher.quickaccess.FloatingBackButtonService.syncServiceState(this) ; }) ;

seekIconSize.setProgress(Math.max(0, iconSizeDp - 24)) ;
labelIconSize.setText("Tamaño de íconos y etiquetas (" + iconSizeDp + " dp)") ;
seekTopPct.setProgress(topPct) ;
seekMidPct.setProgress(midPct) ;
seekBotPct.setProgress(botPct) ;
seekPanelWidth.setProgress(Math.max(0, panelWidthDp - 76)) ;
seekWidth.setProgress(Math.max(0, widthDp - 2)) ;
seekHeight.setProgress(Math.max(0, heightDp - 40)) ;
seekSensitivity.setProgress(Math.max(0, sensitivityDp - 8)) ;
seekOpacity.setProgress(Math.max(0, opacity - 10)) ;
seekMultiTapMs.setProgress(Math.max(0, Math.min(40, multiTapMs / 10))) ;

updateLabels(topPct, midPct, botPct, panelWidthDp, widthDp, heightDp, sensitivityDp, opacity, multiTapMs) ;

switchEnabled.setOnCheckedChangeListener((buttonView, isChecked) -> {
try
{
if(isChecked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this))
{
switchEnabled.setChecked(false) ;
Toast.makeText(this, R.string.floating_permission_required, Toast.LENGTH_LONG).show() ;
Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())) ;
startActivityForResult(intent, REQUEST_OVERLAY_PERMISSION) ;
return ;
}
prefs.edit().putBoolean(Constants.FLOATING_ENABLED, isChecked).apply() ;
FloatingHandleService.syncServiceState(this) ;
}
catch(Throwable t) { logAndShowCrash(t) ; }
}) ;

switchLocked.setOnCheckedChangeListener((buttonView, isChecked) -> {
prefs.edit().putBoolean(Constants.FLOATING_LOCKED, isChecked).apply() ;
FloatingHandleService.syncServiceState(this) ;
}) ;

SeekBar.OnSeekBarChangeListener seekListener = new SeekBar.OnSeekBarChangeListener()
{
@Override
public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser)
{
int icZ = seekIconSize.getProgress() + 24 ; labelIconSize.setText("Tamaño de íconos y etiquetas (" + icZ + " dp)") ;
int tp = seekTopPct.getProgress() ;
int mp = seekMidPct.getProgress() ;
int bp = seekBotPct.getProgress() ;
int pw = seekPanelWidth.getProgress() + 76 ;
int w = seekWidth.getProgress() + 2 ;
int h = seekHeight.getProgress() + 40 ;
int s = seekSensitivity.getProgress() + 8 ;
int o = seekOpacity.getProgress() + 10 ;
int mt = seekMultiTapMs.getProgress() * 10 ;

updateLabels(tp, mp, bp, pw, w, h, s, o, mt) ;
prefs.edit()
.putInt(Constants.FLOATING_ICON_SIZE_DP, icZ).putInt(Constants.FLOATING_TOP_PCT, tp)
.putInt(Constants.FLOATING_MID_PCT, mp)
.putInt(Constants.FLOATING_BOT_PCT, bp)
.putInt(Constants.FLOATING_PANEL_WIDTH_DP, pw)
.putInt(Constants.FLOATING_WIDTH_DP, w)
.putInt(Constants.FLOATING_HEIGHT_DP, h)
.putInt(Constants.FLOATING_SENSITIVITY_DP, s)
.putInt(Constants.FLOATING_OPACITY, o)
.putInt("floating_multi_tap_ms", mt)
.apply() ;

if(prefs.getBoolean(Constants.FLOATING_ENABLED, false))
FloatingHandleService.syncServiceState(ActivityPersonalSettings.this) ;
}
@Override public void onStartTrackingTouch(SeekBar seekBar) { }
@Override public void onStopTrackingTouch(SeekBar seekBar) { }
} ;

seekTopPct.setOnSeekBarChangeListener(seekListener) ;
seekMidPct.setOnSeekBarChangeListener(seekListener) ;
seekBotPct.setOnSeekBarChangeListener(seekListener) ;
seekPanelWidth.setOnSeekBarChangeListener(seekListener) ;
seekWidth.setOnSeekBarChangeListener(seekListener) ;
seekHeight.setOnSeekBarChangeListener(seekListener) ;
seekSensitivity.setOnSeekBarChangeListener(seekListener) ;
seekOpacity.setOnSeekBarChangeListener(seekListener) ;
seekMultiTapMs.setOnSeekBarChangeListener(seekListener) ;
}
catch(Throwable t) { logAndShowCrash(t) ; }
}

private void askWebpQuality(TextView b){int[] qs={100,90,85,70};String[] ls={"100% - Sin perdida","90% - Alta calidad","85% - Equilibrada (Recomendado)","70% - Ahorro maximo"};new AlertDialog.Builder(this).setTitle("Calidad captura WebP").setItems(ls,(d,w)->{prefs.edit().putInt("webp_screenshot_quality",qs[w]).apply();b.setText(com.vincent_falzon.discreetlauncher.quickaccess.WebpScreenshotHelper.getQualityLabel(qs[w]));}).show();}
private void rebuildGestureCards()
{
if(gestureCardsContainer == null) return ;
gestureCardsContainer.removeAllViews() ;

String[] gestureTypes = {"tap1", "tap2", "tap3", "swipe_left", "swipe_right", "swipe_up", "swipe_down"} ;
String[] gestureTitles = {
"Un toque",
"Doble toque",
"Triple toque",
"Deslizar derecha a izquierda",
"Deslizar izquierda a derecha",
"Deslizar hacia arriba",
"Deslizar hacia abajo"
} ;

for(int i = 0 ; i < gestureTypes.length ; i++)
{
final String gType = gestureTypes[i] ; final String gTitle = gestureTitles[i] ;
final String baseKey = "fg_" + selectedGestureZone + "_" + gType ;
final String defaultAct = ("tap1".equals(gType) || "swipe_left".equals(gType)) ? "toggle_panel" : "none" ;

TextView title = addBoldLabel(gestureCardsContainer) ;
title.setText(gestureTitles[i]) ;

final TextView actionBtn = new TextView(this) ;
actionBtn.setTextSize(14) ;
actionBtn.setTypeface(null, Typeface.BOLD) ;
actionBtn.setGravity(Gravity.CENTER) ;
actionBtn.setPadding(dp(14), dp(10), dp(14), dp(10)) ;
GradientDrawable pill = new GradientDrawable() ;
pill.setCornerRadius(dp(20)) ;
pill.setColor(Color.argb(40, 45, 125, 210)) ;
pill.setStroke(dp(1), Color.rgb(45, 125, 210)) ;
actionBtn.setBackground(pill) ;

LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT) ;
alp.setMargins(0, dp(4), 0, dp(6)) ;
actionBtn.setLayoutParams(alp) ;
refreshGestureActionButton(actionBtn, baseKey, defaultAct) ;

actionBtn.setOnClickListener(v -> {
new AlertDialog.Builder(this)
.setTitle(gTitle)
.setItems(GestureActionExecutor.ACTION_LABELS_ES, (d, which) -> {
String chosenKey = GestureActionExecutor.ACTION_KEYS[which] ;
prefs.edit().putString(baseKey, chosenKey).apply() ;
refreshGestureActionButton(actionBtn, baseKey, defaultAct) ;

if("open_app".equals(chosenKey))
{
showAppPickerForGesture(baseKey, actionBtn, defaultAct) ;
}
else if(GestureActionExecutor.requiresAccessibility(chosenKey) && !CleanUninstallAccessibilityService.isServiceEnabled(this))
{
Toast.makeText(this, R.string.accessibility_required_msg, Toast.LENGTH_LONG).show() ;
startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) ;
}
})
.show() ;
}) ;
gestureCardsContainer.addView(actionBtn) ;

int savedDelay = prefs.getInt(baseKey + "_delay", 0) ;
final TextView delayLabel = addSubText(gestureCardsContainer, "Demora de ejecución: " + savedDelay + " ms") ;

SeekBar delaySeek = addSeekBar(gestureCardsContainer, 100) ;
delaySeek.setProgress(Math.max(0, Math.min(100, savedDelay / 10))) ;
delaySeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener()
{
@Override
public void onProgressChanged(SeekBar sb, int progress, boolean fromUser)
{
int ms = progress * 10 ;
delayLabel.setText("Demora de ejecución: " + ms + " ms") ;
prefs.edit().putInt(baseKey + "_delay", ms).apply() ;
}
@Override public void onStartTrackingTouch(SeekBar sb) { }
@Override public void onStopTrackingTouch(SeekBar sb) { }
}) ;
}
}

private void refreshGestureActionButton(TextView btn, String baseKey, String defaultAct)
{
String act = prefs.getString(baseKey, defaultAct) ;
String label = GestureActionExecutor.getActionLabel(act) ;
if("open_app".equals(act))
{
String appName = prefs.getString(baseKey + "_app_name", "") ;
if(!appName.isEmpty()) label = label + ": " + appName ;
}
btn.setText(label) ;
btn.setTextColor("none".equals(act) ? Color.GRAY : Color.rgb(66, 165, 245)) ;
}

private void showAppPickerForGesture(final String baseKey, final TextView actionBtn, final String defaultAct)
{
ApplicationsList list = ActivityMain.getApplicationsList() ;
if(list == null) { list = new ApplicationsList() ; list.update(this) ; }
final ArrayList<Application> apps = new ArrayList<>() ;
for(Application a : list.getApplications(true))
{
if(!(a instanceof Folder) && !(a instanceof Search) && !(a instanceof Shortcut)) apps.add(a) ;
}
String[] names = new String[apps.size()] ;
for(int i = 0 ; i < apps.size() ; i++) names[i] = apps.get(i).getDisplayName() ;

new AlertDialog.Builder(this)
.setTitle("Elegir aplicación")
.setItems(names, (d, which) -> {
Application chosen = apps.get(which) ;
prefs.edit()
.putString(baseKey + "_app", chosen.getApk())
.putString(baseKey + "_app_name", chosen.getDisplayName())
.apply() ;
refreshGestureActionButton(actionBtn, baseKey, defaultAct) ;
})
.show() ;
}

private TextView addColorButton(LinearLayout parent, final String prefKey, final int defaultColor)
{
final TextView btn = new TextView(this) ;
btn.setTextSize(13.5f) ;
btn.setTypeface(null, Typeface.BOLD) ;
btn.setGravity(Gravity.CENTER) ;
btn.setPadding(dp(12), dp(8), dp(12), dp(8)) ;
LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT) ;
lp.setMargins(0, dp(4), 0, dp(4)) ;
btn.setLayoutParams(lp) ;
refreshColorButton(btn, prefs.getInt(prefKey, defaultColor)) ;
btn.setOnClickListener(v -> showColorPaletteDialog(btn, prefKey, defaultColor)) ;
parent.addView(btn) ;
return btn ;
}

private void refreshColorButton(TextView btn, int color)
{
String hex = String.format("#%06X", (0xFFFFFF & color)) ;
btn.setText(getString(R.string.floating_pick_color) + "  [" + hex + "]") ;
GradientDrawable bg = new GradientDrawable() ;
bg.setCornerRadius(dp(8)) ;
bg.setColor(color) ;
bg.setStroke(dp(1), Color.GRAY) ;
btn.setBackground(bg) ;
double lum = (0.299 * Color.red(color) + 0.587 * Color.green(color) + 0.114 * Color.blue(color)) ;
btn.setTextColor(lum > 145 ? Color.BLACK : Color.WHITE) ;
}

private void showColorPaletteDialog(final TextView targetBtn, final String prefKey, final int defaultColor)
{
int currentColor = prefs.getInt(prefKey, defaultColor) ;
int[] palette = {
Color.WHITE, Color.LTGRAY, Color.GRAY, Color.BLACK,
Color.rgb(45, 125, 210), Color.rgb(0, 188, 212), Color.rgb(0, 150, 136), Color.rgb(76, 175, 80),
Color.rgb(255, 235, 59), Color.rgb(255, 152, 0), Color.rgb(244, 67, 54), Color.rgb(156, 39, 176)
} ;

LinearLayout box = new LinearLayout(this) ;
box.setOrientation(LinearLayout.VERTICAL) ;
box.setPadding(dp(16), dp(12), dp(16), dp(8)) ;

GridLayout grid = new GridLayout(this) ;
grid.setColumnCount(4) ;
final EditText hexInput = new EditText(this) ;
hexInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS) ;
hexInput.setText(String.format("#%06X", (0xFFFFFF & currentColor))) ;

for(int c : palette)
{
View swatch = new View(this) ;
GridLayout.LayoutParams glp = new GridLayout.LayoutParams() ;
glp.width = dp(48) ;
glp.height = dp(38) ;
glp.setMargins(dp(6), dp(6), dp(6), dp(6)) ;
swatch.setLayoutParams(glp) ;
GradientDrawable sd = new GradientDrawable() ;
sd.setCornerRadius(dp(20)) ;
sd.setColor(c) ;
sd.setStroke(dp(1), Color.GRAY) ;
swatch.setBackground(sd) ;
swatch.setOnClickListener(v -> hexInput.setText(String.format("#%06X", (0xFFFFFF & c)))) ;
grid.addView(swatch) ;
}
box.addView(grid) ;
box.addView(hexInput) ;

new AlertDialog.Builder(this)
.setTitle(R.string.floating_pick_color)
.setView(box)
.setPositiveButton(R.string.button_apply, (d, w) -> {
try
{
String raw = hexInput.getText().toString().trim() ;
if(!raw.startsWith("#")) raw = "#" + raw ;
int parsed = Color.parseColor(raw) ;
prefs.edit().putInt(prefKey, parsed).apply() ;
refreshColorButton(targetBtn, parsed) ;
if(prefs.getBoolean(Constants.FLOATING_ENABLED, false)) FloatingHandleService.syncServiceState(this) ;
}
catch(Exception e)
{
Toast.makeText(this, "HEX inválido (ej: #2D7DD2)", Toast.LENGTH_SHORT).show() ;
}
})
.setNegativeButton(R.string.button_cancel, null)
.show() ;
}

private TextView buildPillButton(String text)
{
TextView btn = new TextView(this) ;
btn.setText(text) ;
btn.setTextSize(14.5f) ;
btn.setTypeface(null, Typeface.BOLD) ;
btn.setGravity(Gravity.CENTER) ;
btn.setPadding(0, dp(10), 0, dp(10)) ;
return btn ;
}

private void updatePillRow(TextView[] buttons, int activeIndex)
{
for(int i = 0 ; i < buttons.length ; i++)
{
boolean active = (i == activeIndex) ;
GradientDrawable bg = new GradientDrawable() ;
bg.setCornerRadius(dp(10)) ;
if(active)
{
bg.setColor(Color.rgb(45, 125, 210)) ;
buttons[i].setTextColor(Color.WHITE) ;
}
else
{
bg.setColor(Color.argb(35, 128, 128, 128)) ;
bg.setStroke(dp(1), Color.argb(90, 128, 128, 128)) ;
buttons[i].setTextColor(Color.GRAY) ;
}
buttons[i].setBackground(bg) ;
}
}

private TextView addBoldLabel(LinearLayout parent)
{
TextView tv = new TextView(this) ;
tv.setTextSize(15) ;
tv.setTypeface(null, Typeface.BOLD) ;
tv.setPadding(0, dp(8), 0, dp(4)) ;
parent.addView(tv) ;
return tv ;
}

private TextView addSubText(LinearLayout parent, String text)
{
TextView tv = new TextView(this) ;
tv.setText(text) ;
tv.setTextSize(12.5f) ;
tv.setAlpha(0.75f) ;
parent.addView(tv) ;
return tv ;
}

private SeekBar addSeekBar(LinearLayout parent, int max)
{
SeekBar sb = new SeekBar(this) ;
sb.setMax(max) ;
sb.setPadding(0, dp(6), 0, dp(10)) ;
parent.addView(sb) ;
return sb ;
}

private void logAndShowCrash(Throwable t)
{
StringWriter sw = new StringWriter() ;
t.printStackTrace(new PrintWriter(sw)) ;
String report = "CRASH EN ActivityPersonalSettings:\n" + sw.toString() ;
try
{
File file = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "crash_report.txt") ;
FileWriter fw = new FileWriter(file, false) ;
fw.write(report) ;
fw.close() ;
}
catch(Exception ignored) { }

new AlertDialog.Builder(this)
.setTitle("Error en Ajustes personales")
.setMessage(report)
.setNeutralButton("Copiar", (d, w) -> {
ClipboardManager cm = (ClipboardManager)getSystemService(Context.CLIPBOARD_SERVICE) ;
if(cm != null) cm.setPrimaryClip(ClipData.newPlainText("CrashReport", report)) ;
Toast.makeText(this, "Reporte copiado", Toast.LENGTH_SHORT).show() ;
})
.setPositiveButton(android.R.string.ok, null)
.show() ;
}

private void updateLabels(int topPct, int midPct, int botPct, int panelWidthDp, int widthDp, int heightDp, int sensitivityDp, int opacity, int multiTapMs)
{
int sum = Math.max(1, topPct + midPct + botPct) ;
int rTop = Math.round((topPct * 100f) / sum) ;
int rMid = Math.round((midPct * 100f) / sum) ;
int rBot = Math.max(0, 100 - rTop - rMid) ;
labelTopPct.setText(getString(R.string.floating_sec_top) + " (" + rTop + "%)") ;
labelMidPct.setText(getString(R.string.floating_sec_mid) + " (" + rMid + "%)") ;
labelBotPct.setText(getString(R.string.floating_sec_bot) + " (" + rBot + "%)") ;
labelPanelWidth.setText(getString(R.string.floating_panel_width) + " (" + panelWidthDp + " dp)") ;
labelWidth.setText(getString(R.string.floating_width) + " (" + widthDp + " dp)") ;
labelHeight.setText(getString(R.string.floating_height) + " (" + heightDp + " dp)") ;
labelSensitivity.setText(getString(R.string.floating_sensitivity) + " (" + sensitivityDp + " dp)") ;
labelOpacity.setText(getString(R.string.floating_opacity) + " (" + opacity + "%)") ;
labelMultiTapMs.setText("Espera para reconocer doble/triple toque: " + multiTapMs + " ms") ;
}

@Override
protected void onActivityResult(int requestCode, int resultCode, Intent data)
{
super.onActivityResult(requestCode, resultCode, data) ;
if(requestCode == REQUEST_OVERLAY_PERMISSION)
{
if(Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(this))
{
switchEnabled.setChecked(true) ;
prefs.edit().putBoolean(Constants.FLOATING_ENABLED, true).apply() ;
FloatingHandleService.syncServiceState(this) ;
}
}
}
}
