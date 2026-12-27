package com.vincent_falzon.discreetlauncher.quickaccess ;
import android.accessibilityservice.AccessibilityService ;
import android.content.* ;
import android.content.pm.PackageManager ;
import android.graphics.* ;
import android.graphics.drawable.* ;
import android.os.* ;
import android.provider.Settings ;
import android.text.TextUtils ;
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
    public static boolean isConfigured(SharedPreferences p) { return !p.getString(PREF_SPLIT_PKG1, "").isEmpty() && !p.getString(PREF_SPLIT_PKG2, "").isEmpty() ; }
    public static String getDisplayLabel(SharedPreferences p) { return isConfigured(p) ? (p.getString(PREF_SPLIT_NAME1, "Dividir") + " / " + p.getString(PREF_SPLIT_NAME2, "")) : "Dividir" ; }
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
        try { Drawable d1 = pm.getApplicationIcon(prefs.getString(PREF_SPLIT_PKG1, "")) ; d1.setBounds(sz / 2 - h, sz / 4 - h, sz / 2 + h, sz / 4 + h) ; d1.draw(c) ; } catch(Throwable t) {}
        try { Drawable d2 = pm.getApplicationIcon(prefs.getString(PREF_SPLIT_PKG2, "")) ; d2.setBounds(sz / 2 - h, 3 * sz / 4 - h, sz / 2 + h, 3 * sz / 4 + h) ; d2.draw(c) ; } catch(Throwable t) {}
        return new BitmapDrawable(ctx.getResources(), bmp) ;
    }
    public static void launchFullScreenFront(Context ctx, Intent it) {
        android.util.DisplayMetrics dm = ctx.getResources().getDisplayMetrics() ;
        Rect full = new Rect(0, 0, dm.widthPixels, dm.heightPixels) ;
        it.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT) ;
        Bundle b = Build.VERSION.SDK_INT >= 24 ? android.app.ActivityOptions.makeBasic().setLaunchBounds(full).toBundle() : null ;
        try { ctx.startActivity(it, b) ; } catch(Throwable t) { ctx.startActivity(it) ; }
    }
    public static void launchSplitPairCore(Context ctx){
        SharedPreferences prefs=PreferenceManager.getDefaultSharedPreferences(ctx);
        String p1=prefs.getString(PREF_SPLIT_PKG1,""),p2=prefs.getString(PREF_SPLIT_PKG2,"");
        if(p1.isEmpty()||p2.isEmpty()){showOverlayConfigDialog(ctx,null);return;}
        if(!CleanUninstallAccessibilityService.isServiceEnabled(ctx)){Toast.makeText(ctx,R.string.accessibility_required_msg,Toast.LENGTH_LONG).show();Intent a=new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);a.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);ctx.startActivity(a);return;}
        PackageManager pm=ctx.getPackageManager();Intent i1=pm.getLaunchIntentForPackage(p1),i2=pm.getLaunchIntentForPackage(p2);
        if(i1==null||i2==null){showOverlayConfigDialog(ctx,null);return;}
        android.util.DisplayMetrics dm=ctx.getResources().getDisplayMetrics();
        Rect rTop=new Rect(0,0,dm.widthPixels,dm.heightPixels/2),rBot=new Rect(0,dm.heightPixels/2,dm.widthPixels,dm.heightPixels);
        i1.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
        Bundle bTop=Build.VERSION.SDK_INT>=24?android.app.ActivityOptions.makeBasic().setLaunchBounds(rTop).toBundle():null;
        if(!resumeExistingTask(ctx,p1)){ctx.startActivity(i1,bTop);}
        Handler h=new Handler(Looper.getMainLooper());
        h.postDelayed(()->{if(!CleanUninstallAccessibilityService.isInSplitScreenMode())CleanUninstallAccessibilityService.triggerGlobalSystemAction(AccessibilityService.GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN);},320L);
        h.postDelayed(()->{
            i2.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_REORDER_TO_FRONT|Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT);
            Bundle bBot=Build.VERSION.SDK_INT>=24?android.app.ActivityOptions.makeBasic().setLaunchBounds(rBot).toBundle():null;
            try{ctx.startActivity(i2,bBot);}catch(Throwable t){ctx.startActivity(i2);}
            h.postDelayed(()->{if(!CleanUninstallAccessibilityService.isInSplitScreenMode())showSplitFallbackPill(ctx,p2,prefs.getString(PREF_SPLIT_NAME2,"App 2"),rBot);},520L);
        },680L);
    }
static void showSplitFallbackPill(Context ctx,String pkg2,String name2,Rect rBot){
WindowManager wm=(WindowManager)ctx.getSystemService(Context.WINDOW_SERVICE);if(wm==null)return;
float d=ctx.getResources().getDisplayMetrics().density;
TextView pill=new TextView(ctx);
pill.setText(new String("Dividir: abrir ")+name2+new String(" abajo"));
pill.setTextColor(Color.WHITE);pill.setTextSize(12.5f);
pill.setPadding(Math.round(14*d),Math.round(9*d),Math.round(14*d),Math.round(9*d));
GradientDrawable gd=new GradientDrawable();gd.setColor(Color.argb(238,30,115,190));gd.setCornerRadius(20*d);gd.setStroke(Math.round(d),Color.WHITE);pill.setBackground(gd);
WindowManager.LayoutParams lp=new WindowManager.LayoutParams(-2,-2,Build.VERSION.SDK_INT>=26?2038:2002,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT);
lp.gravity=Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL;lp.y=Math.round(72*d);
Handler h=new Handler(Looper.getMainLooper());
Runnable rm=()->{try{wm.removeView(pill);}catch(Throwable ignored){}};
pill.setOnClickListener(v->{rm.run();CleanUninstallAccessibilityService.triggerGlobalSystemAction(AccessibilityService.GLOBAL_ACTION_RECENTS);h.postDelayed(()->{Intent it=ctx.getPackageManager().getLaunchIntentForPackage(pkg2);if(it!=null){it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT);ctx.startActivity(it);}},450L);});
wm.addView(pill,lp);h.postDelayed(rm,7000L);
}
public static void showOverlayConfigDialog(final Context ctx, final Runnable onSaved) {
        final WindowManager wm = (WindowManager)ctx.getSystemService(Context.WINDOW_SERVICE) ;
        if(wm == null) return ;
        final SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(ctx) ;
        ApplicationsList list = ActivityMain.getApplicationsList() ;
        if(list == null) { list = new ApplicationsList() ; list.update(ctx) ; }
        final ArrayList<Application> apps = new ArrayList<>() ;
        for(Application a : list.getApplications(true)) { if(!(a instanceof Folder) && !(a instanceof Search) && !(a instanceof Shortcut)) apps.add(a) ; }
        final int[] step = {1} ;
        final String[] selPkg = {prefs.getString(PREF_SPLIT_PKG1, ""), prefs.getString(PREF_SPLIT_PKG2, "")} ;
        final String[] selName = {prefs.getString(PREF_SPLIT_NAME1, ""), prefs.getString(PREF_SPLIT_NAME2, "")} ;
        float d = ctx.getResources().getDisplayMetrics().density ;
        int p10 = Math.round(10 * d), p6 = Math.round(6 * d), p4 = Math.round(4 * d), iconSz = Math.round(34 * d) ;
        final LinearLayout card = new LinearLayout(ctx) ;
        card.setOrientation(LinearLayout.VERTICAL) ;
        card.setPadding(p10, p10, p10, p10) ;
        GradientDrawable bg = new GradientDrawable() ;
        bg.setColor(Color.argb(245, 22, 25, 32)) ;
        bg.setCornerRadius(22 * d) ;
        bg.setStroke(Math.max(1, Math.round(d)), Color.argb(75, 255, 255, 255)) ;
        card.setBackground(bg) ;
        final TextView title = new TextView(ctx) ;
        title.setText("Elige App 1 (Superior)") ;
        title.setTextColor(Color.rgb(95, 195, 255)) ;
        title.setTextSize(14.5f) ;
        title.setTypeface(Typeface.DEFAULT_BOLD) ;
        title.setGravity(Gravity.CENTER) ;
        title.setPadding(0, 0, 0, p6) ;
        card.addView(title) ;
        ScrollView sv = new ScrollView(ctx) ;
        sv.setVerticalScrollBarEnabled(false) ;
        sv.setLayoutParams(new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, Math.round(380 * d))) ;
        GridLayout box = new GridLayout(ctx) ;
        box.setColumnCount(3) ;
        sv.addView(box) ;
        int cellW = Math.round(80 * d) ;
        for(final Application a : apps) {
            LinearLayout row = new LinearLayout(ctx) ;
            row.setOrientation(LinearLayout.VERTICAL) ;
            row.setGravity(Gravity.CENTER_HORIZONTAL) ;
            row.setPadding(p4, p6, p4, p6) ;
            GridLayout.LayoutParams glp = new GridLayout.LayoutParams() ;
            glp.width = cellW ;
            row.setLayoutParams(glp) ;
            ImageView iv = new ImageView(ctx) ;
            iv.setLayoutParams(new LinearLayout.LayoutParams(iconSz, iconSz)) ;
            Drawable ic = a.getIcon() ;
            if(ic != null) iv.setImageDrawable(ic) ;
            row.addView(iv) ;
            TextView r = new TextView(ctx) ;
            r.setText(a.getDisplayName()) ;
            r.setTextColor(Color.WHITE) ;
            r.setTextSize(11.5f) ;
            r.setMaxLines(1) ;
            r.setEllipsize(TextUtils.TruncateAt.END) ;
            r.setGravity(Gravity.CENTER) ;
            r.setPadding(0, p4, 0, 0) ;
            row.addView(r) ;
            row.setOnClickListener(v -> {
                if(step[0] == 1) {
                    selPkg[0] = a.getApk() ; selName[0] = a.getDisplayName() ; step[0] = 2 ;
                    title.setText("Elige App 2 (Inferior)") ;
                    title.setTextColor(Color.rgb(110, 235, 155)) ;
                } else {
                    selPkg[1] = a.getApk() ; selName[1] = a.getDisplayName() ;
                    prefs.edit().putString(PREF_SPLIT_PKG1, selPkg[0]).putString(PREF_SPLIT_NAME1, selName[0]).putString(PREF_SPLIT_PKG2, selPkg[1]).putString(PREF_SPLIT_NAME2, selName[1]).apply() ;
                    try { wm.removeView(card) ; } catch(Throwable t) {}
                    if(onSaved != null) onSaved.run() ;
                }
            }) ;
            box.addView(row) ;
        }
        LinearLayout btnRow = new LinearLayout(ctx) ;
        btnRow.setOrientation(LinearLayout.HORIZONTAL) ;
        btnRow.setGravity(Gravity.CENTER) ;
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT) ;
        rlp.topMargin = p6 ;
        btnRow.setLayoutParams(rlp) ;
        TextView delBtn = new TextView(ctx) ;
        delBtn.setText("Eliminar") ;
        delBtn.setTextColor(Color.rgb(255, 200, 100)) ;
        delBtn.setTextSize(13f) ;
        delBtn.setGravity(Gravity.CENTER) ;
        delBtn.setPadding(p10, p6, p10, p6) ;
        GradientDrawable dBg = new GradientDrawable() ;
        dBg.setColor(Color.argb(65, 255, 170, 50)) ;
        dBg.setCornerRadius(16 * d) ;
        delBtn.setBackground(dBg) ;
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f) ;
        blp.setMarginEnd(p6) ;
        delBtn.setLayoutParams(blp) ;
        delBtn.setOnClickListener(v -> {
            prefs.edit().remove(PREF_SPLIT_PKG1).remove(PREF_SPLIT_NAME1).remove(PREF_SPLIT_PKG2).remove(PREF_SPLIT_NAME2).apply() ;
            Toast.makeText(ctx, "Seleccion eliminada", Toast.LENGTH_SHORT).show() ;
            try { wm.removeView(card) ; } catch(Throwable t) {}
            if(onSaved != null) onSaved.run() ;
        }) ;
        TextView x = new TextView(ctx) ;
        x.setText("Cerrar") ;
        x.setTextColor(Color.rgb(255, 120, 120)) ;
        x.setTextSize(13f) ;
        x.setGravity(Gravity.CENTER) ;
        x.setPadding(p10, p6, p10, p6) ;
        GradientDrawable xBg = new GradientDrawable() ;
        xBg.setColor(Color.argb(60, 255, 80, 80)) ;
        xBg.setCornerRadius(16 * d) ;
        x.setBackground(xBg) ;
        x.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)) ;
        x.setOnClickListener(v -> { try { wm.removeView(card) ; } catch(Throwable t) {} }) ;
        btnRow.addView(delBtn) ;
        btnRow.addView(x) ;
        card.addView(sv) ;
        card.addView(btnRow) ;
        WindowManager.LayoutParams wlp = new WindowManager.LayoutParams(Math.round(260 * d), WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT) ;
        wlp.gravity = Gravity.END | Gravity.CENTER_VERTICAL ;
        wlp.x = p10 ;
        wm.addView(card, wlp) ;
    }

private static boolean resumeExistingTask(Context ctx,String pkg){try{android.app.ActivityManager am=(android.app.ActivityManager)ctx.getSystemService(Context.ACTIVITY_SERVICE);if(am==null)return false;for(android.app.ActivityManager.RunningTaskInfo t:am.getRunningTasks(15)){if(t.topActivity!=null&&pkg.equals(t.topActivity.getPackageName())){am.moveTaskToFront(t.id,android.app.ActivityManager.MOVE_TASK_WITH_HOME);return true;}}}catch(Throwable ignored){}return false;}
}
