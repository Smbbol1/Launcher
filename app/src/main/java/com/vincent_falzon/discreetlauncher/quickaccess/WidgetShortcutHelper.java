package com.vincent_falzon.discreetlauncher.quickaccess;

import android.app.AlertDialog;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProviderInfo;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.vincent_falzon.discreetlauncher.ActivityMain;
import com.vincent_falzon.discreetlauncher.Constants;
import com.vincent_falzon.discreetlauncher.Utils;
import com.vincent_falzon.discreetlauncher.storage.InternalFilePNG;
import com.vincent_falzon.discreetlauncher.storage.InternalFileTXT;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class WidgetShortcutHelper {
    public static void showPickerAndAddToFavorites(Context ctx) {
        AppWidgetManager mgr = AppWidgetManager.getInstance(ctx);
        PackageManager pm = ctx.getPackageManager();
        List<AppWidgetProviderInfo> providers = mgr.getInstalledProviders();
        if (providers == null || providers.isEmpty()) {
            Utils.displayLongToast(ctx, "No hay widgets disponibles");
            return;
        }
        Collections.sort(providers, Comparator.comparing(a -> a.loadLabel(pm).toString().toLowerCase()));

        float d = ctx.getResources().getDisplayMetrics().density;
        ScrollView sv = new ScrollView(ctx);
        LinearLayout list = new LinearLayout(ctx);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(Math.round(14 * d), Math.round(8 * d), Math.round(14 * d), Math.round(8 * d));
        sv.addView(list);

        AlertDialog dlg = new AlertDialog.Builder(ctx).setTitle("Seleccionar widget para Favoritos").setView(sv).create();

        for (AppWidgetProviderInfo info : providers) {
            String label = info.loadLabel(pm).toString().replace(Constants.SHORTCUT_SEPARATOR, " ").trim();
            if (label.isEmpty()) label = info.provider.getShortClassName();
            final String displayName = label;
            Drawable dr = info.loadPreviewImage(ctx, 0);
            if (dr == null) dr = info.loadIcon(ctx, 0);
            final Drawable iconDr = dr;

            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(Math.round(6 * d), Math.round(10 * d), Math.round(6 * d), Math.round(10 * d));

            ImageView iv = new ImageView(ctx);
            if (iconDr != null) iv.setImageDrawable(iconDr);
            row.addView(iv, new LinearLayout.LayoutParams(Math.round(36 * d), Math.round(36 * d)));

            TextView tv = new TextView(ctx);
            tv.setText(displayName);
            tv.setTextColor(Color.WHITE);
            tv.setTextSize(14f);
            tv.setPadding(Math.round(12 * d), 0, 0, 0);
            row.addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            row.setOnClickListener(v -> {
                dlg.dismiss();
                addWidgetShortcutToFavorites(ctx, displayName, info, iconDr);
            });
            list.addView(row);
        }
        dlg.show();
    }

    private static void addWidgetShortcutToFavorites(Context ctx, String displayName, AppWidgetProviderInfo info, Drawable iconDr) {
        try {
            Intent launch = new Intent(ctx, WidgetLauncherActivity.class);
            launch.putExtra(WidgetLauncherActivity.EXTRA_PROVIDER, info.provider.flattenToString());
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            String uri = launch.toUri(0);

            int size = 128;
            Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            if (iconDr != null) {
                Canvas c = new Canvas(bmp);
                iconDr.setBounds(0, 0, size, size);
                iconDr.draw(c);
            }
            new InternalFilePNG(Constants.FILE_ICON_SHORTCUT_PREFIX + displayName + ".png").writeToFile(bmp);

            String line = displayName + Constants.SHORTCUT_SEPARATOR + uri;
            InternalFileTXT scFile = new InternalFileTXT(Constants.FILE_SHORTCUTS_LEGACY);
            boolean exists = false;
            if (scFile.exists()) {
                for (String l : scFile.readAllLines()) {
                    if (l.startsWith(displayName + Constants.SHORTCUT_SEPARATOR)) { exists = true; break; }
                }
            }
            if (!exists) scFile.writeLine(line);

            String compInfo = Constants.APK_SHORTCUT_LEGACY + "/" + uri;
            InternalFileTXT favFile = new InternalFileTXT(Constants.FILE_FAVORITES);
            boolean inFav = false;
            if (favFile.exists()) {
                for (String f : favFile.readAllLines()) {
                    if (f.equals(compInfo)) { inFav = true; break; }
                }
            }
            if (!inFav) favFile.writeLine(compInfo);

            ActivityMain.updateList(ctx);
            ActivityMain.updateFavorites(ctx);
            Utils.displayLongToast(ctx, displayName + " añadido a Favoritos");
        } catch (Exception e) {
            Utils.displayLongToast(ctx, "Error al añadir widget");
        }
    }
}
