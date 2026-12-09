package com.vincent_falzon.discreetlauncher.settings ;

import android.content.ClipData ;
import android.content.ClipboardManager ;
import android.content.Context ;
import android.content.Intent ;
import android.content.SharedPreferences ;
import android.graphics.Typeface ;
import android.net.Uri ;
import android.os.Build ;
import android.os.Bundle ;
import android.os.Environment ;
import android.provider.Settings ;
import android.util.TypedValue ;
import android.view.ViewGroup ;
import android.widget.LinearLayout ;
import android.widget.ScrollView ;
import android.widget.SeekBar ;
import android.widget.TextView ;
import android.widget.Toast ;
import androidx.appcompat.app.AlertDialog ;
import androidx.appcompat.app.AppCompatActivity ;
import androidx.appcompat.widget.SwitchCompat ;
import androidx.preference.PreferenceManager ;
import com.vincent_falzon.discreetlauncher.Constants ;
import com.vincent_falzon.discreetlauncher.R ;
import com.vincent_falzon.discreetlauncher.quickaccess.FloatingHandleService ;
import java.io.File ;
import java.io.FileWriter ;
import java.io.PrintWriter ;
import java.io.StringWriter ;

public class ActivityPersonalSettings extends AppCompatActivity
{
private static final int REQUEST_OVERLAY_PERMISSION = 4010 ;

private SharedPreferences prefs ;
private SwitchCompat switchEnabled ;
private SwitchCompat switchLocked ;
private SeekBar seekWidth ;
private SeekBar seekHeight ;
private SeekBar seekSensitivity ;
private SeekBar seekOpacity ;
private TextView labelWidth ;
private TextView labelHeight ;
private TextView labelSensitivity ;
private TextView labelOpacity ;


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
root.setPadding(dp(16), dp(16), dp(16), dp(16)) ;
root.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)) ;
scroll.addView(root) ;

switchEnabled = new SwitchCompat(this) ;
switchEnabled.setText(R.string.floating_enable) ;
switchEnabled.setTextSize(16) ;
switchEnabled.setTypeface(null, Typeface.BOLD) ;
root.addView(switchEnabled) ;

TextView helpEnabled = new TextView(this) ;
helpEnabled.setText(R.string.floating_enable_help) ;
helpEnabled.setTextSize(13) ;
helpEnabled.setAlpha(0.75f) ;
helpEnabled.setPadding(0, dp(4), 0, dp(16)) ;
root.addView(helpEnabled) ;

switchLocked = new SwitchCompat(this) ;
switchLocked.setText(R.string.floating_lock_position) ;
switchLocked.setTextSize(16) ;
switchLocked.setTypeface(null, Typeface.BOLD) ;
root.addView(switchLocked) ;

TextView helpLocked = new TextView(this) ;
helpLocked.setText(R.string.floating_lock_help) ;
helpLocked.setTextSize(13) ;
helpLocked.setAlpha(0.75f) ;
helpLocked.setPadding(0, dp(4), 0, dp(20)) ;
root.addView(helpLocked) ;

labelWidth = addBoldLabel(root) ;
seekWidth = addSeekBar(root, 18) ;

labelHeight = addBoldLabel(root) ;
seekHeight = addSeekBar(root, 260) ;

labelSensitivity = addBoldLabel(root) ;
seekSensitivity = addSeekBar(root, 64) ;

labelOpacity = addBoldLabel(root) ;
seekOpacity = addSeekBar(root, 90) ;

setContentView(scroll) ;

int widthDp = prefs.getInt(Constants.FLOATING_WIDTH_DP, 4) ;
int heightDp = prefs.getInt(Constants.FLOATING_HEIGHT_DP, 110) ;
int sensitivityDp = prefs.getInt(Constants.FLOATING_SENSITIVITY_DP, 24) ;
int opacity = prefs.getInt(Constants.FLOATING_OPACITY, 80) ;

switchEnabled.setChecked(prefs.getBoolean(Constants.FLOATING_ENABLED, false)) ;
switchLocked.setChecked(prefs.getBoolean(Constants.FLOATING_LOCKED, false)) ;

seekWidth.setProgress(Math.max(0, widthDp - 2)) ;
seekHeight.setProgress(Math.max(0, heightDp - 40)) ;
seekSensitivity.setProgress(Math.max(0, sensitivityDp - 8)) ;
seekOpacity.setProgress(Math.max(0, opacity - 10)) ;

updateLabels(widthDp, heightDp, sensitivityDp, opacity) ;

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
catch(Throwable t)
{
logAndShowCrash(t) ;
}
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
int w = seekWidth.getProgress() + 2 ;
int h = seekHeight.getProgress() + 40 ;
int s = seekSensitivity.getProgress() + 8 ;
int o = seekOpacity.getProgress() + 10 ;

updateLabels(w, h, s, o) ;

prefs.edit()
.putInt(Constants.FLOATING_WIDTH_DP, w)
.putInt(Constants.FLOATING_HEIGHT_DP, h)
.putInt(Constants.FLOATING_SENSITIVITY_DP, s)
.putInt(Constants.FLOATING_OPACITY, o)
.apply() ;

if(prefs.getBoolean(Constants.FLOATING_ENABLED, false))
{
FloatingHandleService.syncServiceState(ActivityPersonalSettings.this) ;
}
}

@Override
public void onStartTrackingTouch(SeekBar seekBar) { }

@Override
public void onStopTrackingTouch(SeekBar seekBar) { }
} ;

seekWidth.setOnSeekBarChangeListener(seekListener) ;
seekHeight.setOnSeekBarChangeListener(seekListener) ;
seekSensitivity.setOnSeekBarChangeListener(seekListener) ;
seekOpacity.setOnSeekBarChangeListener(seekListener) ;
}
catch(Throwable t)
{
logAndShowCrash(t) ;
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


private SeekBar addSeekBar(LinearLayout parent, int max)
{
SeekBar sb = new SeekBar(this) ;
sb.setMax(max) ;
sb.setPadding(0, dp(8), 0, dp(12)) ;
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
File dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS) ;
File file = new File(dir, "crash_report.txt") ;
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


private void updateLabels(int widthDp, int heightDp, int sensitivityDp, int opacity)
{
labelWidth.setText(getString(R.string.floating_width) + " (" + widthDp + " dp)") ;
labelHeight.setText(getString(R.string.floating_height) + " (" + heightDp + " dp)") ;
labelSensitivity.setText(getString(R.string.floating_sensitivity) + " (" + sensitivityDp + " dp)") ;
labelOpacity.setText(getString(R.string.floating_opacity) + " (" + opacity + "%)") ;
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
