package com.vincent_falzon.discreetlauncher.quickaccess ;

import android.accessibilityservice.AccessibilityService ;
import android.content.* ;
import android.content.pm.PackageManager ;
import android.graphics.* ;
import android.graphics.drawable.* ;
import android.os.* ;
import android.provider.Settings ;
import android.view.* ;
import android.widget.* ;
import androidx.preference.PreferenceManager ;
import com.vincent_falzon.discreetlauncher.ActivityMain ;
import com.vincent_falzon.discreetlauncher.R ;
import com.vincent_falzon.discreetlauncher.core.* ;
import java.util.ArrayList ;

public class SplitScreenHelper {
    public static final String PREF_SPLIT_PKG1 = "floating_split_pkg1" ;
    public static final String PREF_SPLIT_PKG2 = "floating_split_pkg2" ;
    public static final String PREF_SPLIT_NAME1 = "floating_split_name1" ;
    public static final String PREF_SPLIT_NAME2 = "floating_split_name2" ;

    public static boolean isConfigured(SharedPreferences p) {
        return !p.getString(PREF_SPLIT_PKG1, "").isEmpty() && !p.getString(PREF_SPLIT_PKG2, "").isEmpty() ;
    }

    public static String getDisplayLabel(SharedPreferences p) {
        return isConfigured(p)
            ? (p.getString(PREF_SPLIT_NAME1, "Dividir") + " / " + p.getString(PREF_SPLIT_NAME2, ""))
            : "Dividir" ;
    }

    public static Drawable buildSplitIcon(Context ctx, SharedPreferences prefs, int sz) {
        sz = Math.max(32, sz) ;
        Bitmap bmp = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888) ;
        Canvas c = new Canvas(bmp) ;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG) ;
        p.setColor(Color.argb(230, 45, 125, 210)) ;
        c.drawRoundRect(new RectF(3, sz * 0.08f, sz - 3, sz * 0.47f), sz * 0.18f, sz * 0.18f, p) ;
        p.setColor(Color.argb(230, 46, 160, 67)) ;
        c.drawRoundRect(new RectF(3, sz * 0.53f, sz - 3, sz * 0.92f), sz * 0.18f, sz * 0.18f, p) ;
        PackageManager pm = ctx.getPackageManager() ;
        int h = Math.max(8, Math.round(sz * 0.18f)) ;
        try {
            Drawable d1 = pm.getApplicationIcon(prefs.getString(PREF_SPLIT_PKG1, "")) ;
            d1.setBounds(sz / 2 - h, sz / 4 - h, sz / 2 + h, sz / 4 + h) ;
            d1.draw(c) ;
        } catch(Throwable t) {}
        try {
            Drawable d2 = pm.getApplicationIcon(prefs.getString(PREF_SPLIT_PKG2, "")) ;
            d2.setBounds(sz / 2 - h, 3 * sz / 4 - h, sz / 2 + h, 3 * sz / 4 + h) ;
            d2.draw(c) ;
        } catch(Throwable t) {}
        return new BitmapDrawable(ctx.getResources(), bmp) ;
    }

    public static void launchSplitPairCore(Context ctx) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(ctx) ;
        String p1 = prefs.getString(PREF_SPLIT_PKG1, "") ;
        String p2 = prefs.getString(PREF_SPLIT_PKG2, "") ;
        if(p1.isEmpty() || p2.isEmpty()) {
            showOverlayConfigDialog(ctx, null) ;
            return ;
        }
        if(!CleanUninstallAccessibilityService.isServiceEnabled(ctx)) {
            Toast.makeText(ctx, R.string.accessibility_required_msg, Toast.LENGTH_LONG).show() ;
            Intent a = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS) ;
            a.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) ;
            ctx.startActivity(a) ;
            return ;
        }
        PackageManager pm = ctx.getPackageManager() ;
        Intent i1 = pm.getLaunchIntentForPackage(p1) ;
        Intent i2 = pm.getLaunchIntentForPackage(p2) ;
        if(i1 == null || i2 == null) {
            showOverlayConfigDialog(ctx, null) ;
            return ;
        }
        i1.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED) ;
        i2.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT | Intent.FLAG_ACTIVITY_MULTIPLE_TASK) ;
        Handler h = new Handler(Looper.getMainLooper()) ;
        ctx.startActivity(i1) ;
        h.postDelayed(() -> {
            if(!CleanUninstallAccessibilityService.isInSplitScreenMode()) {
                CleanUninstallAccessibilityService.triggerGlobalSystemAction(AccessibilityService.GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN) ;
            }
        }, 320L) ;
        h.postDelayed(() -> {
            try {
                ctx.startActivity(i2) ;
            } catch(Throwable t) {
                i2.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) ;
                ctx.startActivity(i2) ;
            }
        }, 780L) ;
    }

    public static void showOverlayConfigDialog(final Context ctx, final Runnable onSaved) {
        final WindowManager wm = (WindowManager)ctx.getSystemService(Context.WINDOW_SERVICE) ;
        if(wm == null) return ;
        final SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(ctx) ;
        ApplicationsList list = ActivityMain.getApplicationsList() ;
        if(list == null) { list = new ApplicationsList() ; list.update(ctx) ; }
        final ArrayList<Application> apps = new ArrayList<>() ;
        for(Application a : list.getApplications(true)) {
            if(!(a instanceof Folder) && !(a instanceof Search) && !(a instanceof Shortcut)) apps.add(a) ;
        }
        final int[] step = {1} ;
        final String[] selPkg = {prefs.getString(PREF_SPLIT_PKG1, ""), prefs.getString(PREF_SPLIT_PKG2, "")} ;
        final String[] selName = {prefs.getString(PREF_SPLIT_NAME1, ""), prefs.getString(PREF_SPLIT_NAME2, "")} ;
        float d = ctx.getResources().getDisplayMetrics().density ;
        int p12 = Math.round(12 * d), p6 = Math.round(6 * d), iconSz = Math.round(26 * d) ;

        final LinearLayout card = new LinearLayout(ctx) ;
        card.setOrientation(LinearLayout.VERTICAL) ;
        card.setPadding(p12, p12, p12, p12) ;
        GradientDrawable bg = new GradientDrawable() ;
        bg.setColor(Color.argb(242, 22, 25, 32)) ;
        bg.setCornerRadius(24 * d) ;
        bg.setStroke(Math.max(1, Math.round(d)), Color.argb(70, 255, 255, 255)) ;
        card.setBackground(bg) ;

        final TextView title = new TextView(ctx) ;
        title.setText("Elige App 1 (Superior)") ;
        title.setTextColor(Color.WHITE) ;
        title.setTextSize(14f) ;
        title.setGravity(Gravity.CENTER) ;
        title.setPadding(0, 0, 0, p6) ;
        card.addView(title) ;

        ScrollView sv = new ScrollView(ctx) ;
        sv.setVerticalScrollBarEnabled(false) ;
        sv.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, Math.round(200 * d))) ;
        LinearLayout box = new LinearLayout(ctx) ;
        box.setOrientation(LinearLayout.VERTICAL) ;
        sv.addView(box) ;

        for(final Application a : apps) {
            LinearLayout row = new LinearLayout(ctx) ;
            row.setOrientation(LinearLayout.HORIZONTAL) ;
            row.setGravity(Gravity.CENTER_VERTICAL) ;
            row.setPadding(p6, p6, p6, p6) ;
            ImageView iv = new ImageView(ctx) ;
            LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(iconSz, iconSz) ;
            ilp.setMarginEnd(Math.round(10 * d)) ;
            iv.setLayoutParams(ilp) ;
            Drawable ic = a.getIcon() ;
            if(ic != null) iv.setImageDrawable(ic) ;
            row.addView(iv) ;

            TextView r = new TextView(ctx) ;
            r.setText(a.getDisplayName()) ;
            r.setTextColor(Color.WHITE) ;
            r.setTextSize(13.5f) ;
            r.setMaxLines(1) ;
            row.addView(r) ;

            row.setOnClickListener(v -> {
                if(step[0] == 1) {
                    selPkg[0] = a.getApk() ; selName[0] = a.getDisplayName() ; step[0] = 2 ;
                    title.setText("Elige App 2 (Inferior)") ;
                } else {
                    selPkg[1] = a.getApk() ; selName[1] = a.getDisplayName() ;
                    prefs.edit()
                        .putString(PREF_SPLIT_PKG1, selPkg[0]).putString(PREF_SPLIT_NAME1, selName[0])
                        .putString(PREF_SPLIT_PKG2, selPkg[1]).putString(PREF_SPLIT_NAME2, selName[1]).apply() ;
                    try { wm.removeView(card) ; } catch(Throwable t) {}
                    if(onSaved != null) onSaved.run() ;
                }
            }) ;
            box.addView(row) ;
        }

        TextView x = new TextView(ctx) ;
        x.setText("Cerrar") ;
        x.setTextColor(Color.rgb(255, 120, 120)) ;
        x.setTextSize(13f) ;
        x.setGravity(Gravity.CENTER) ;
        x.setPadding(p12, p6, p12, p6) ;
        GradientDrawable xBg = new GradientDrawable() ;
        xBg.setColor(Color.argb(60, 255, 80, 80)) ;
        xBg.setCornerRadius(16 * d) ;
        x.setBackground(xBg) ;
        LinearLayout.LayoutParams xlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT) ;
        xlp.gravity = Gravity.CENTER ;
        xlp.topMargin = p6 ;
        x.setLayoutParams(xlp) ;
        x.setOnClickListener(v -> { try { wm.removeView(card) ; } catch(Throwable t) {} }) ;

        card.addView(sv) ;
        card.addView(x) ;
        wm.addView(card, new WindowManager.LayoutParams(
            Math.round(220 * d), WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT)) ;
    }
}
