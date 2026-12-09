package com.vincent_falzon.discreetlauncher.settings ;

import android.content.Intent ;
import android.content.SharedPreferences ;
import android.net.Uri ;
import android.os.Build ;
import android.os.Bundle ;
import android.provider.Settings ;
import android.widget.SeekBar ;
import android.widget.Switch ;
import android.widget.TextView ;
import android.widget.Toast ;
import androidx.appcompat.app.AppCompatActivity ;
import androidx.preference.PreferenceManager ;
import com.vincent_falzon.discreetlauncher.Constants ;
import com.vincent_falzon.discreetlauncher.R ;
import com.vincent_falzon.discreetlauncher.quickaccess.FloatingHandleService ;

public class ActivityPersonalSettings extends AppCompatActivity
{
private static final int REQUEST_OVERLAY_PERMISSION = 4010 ;

private SharedPreferences prefs ;
private Switch switchEnabled ;
private Switch switchLocked ;
private SeekBar seekWidth ;
private SeekBar seekHeight ;
private SeekBar seekSensitivity ;
private SeekBar seekOpacity ;
private TextView labelWidth ;
private TextView labelHeight ;
private TextView labelSensitivity ;
private TextView labelOpacity ;


@Override
protected void onCreate(Bundle savedInstanceState)
{
super.onCreate(savedInstanceState) ;
setContentView(R.layout.activity_personal_settings) ;
setTitle(R.string.floating_icon_title) ;

prefs = PreferenceManager.getDefaultSharedPreferences(this) ;

switchEnabled = findViewById(R.id.switch_floating_enabled) ;
switchLocked = findViewById(R.id.switch_floating_locked) ;
seekWidth = findViewById(R.id.seek_floating_width) ;
seekHeight = findViewById(R.id.seek_floating_height) ;
seekSensitivity = findViewById(R.id.seek_floating_sensitivity) ;
seekOpacity = findViewById(R.id.seek_floating_opacity) ;

labelWidth = findViewById(R.id.label_floating_width) ;
labelHeight = findViewById(R.id.label_floating_height) ;
labelSensitivity = findViewById(R.id.label_floating_sensitivity) ;
labelOpacity = findViewById(R.id.label_floating_opacity) ;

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
