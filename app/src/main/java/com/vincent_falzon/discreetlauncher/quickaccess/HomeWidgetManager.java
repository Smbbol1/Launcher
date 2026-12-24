package com.vincent_falzon.discreetlauncher.quickaccess;

import android.app.Activity;
import android.app.AlertDialog;
import android.appwidget.AppWidgetHost;
import android.appwidget.AppWidgetHostView;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProviderInfo;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class HomeWidgetManager {
    private static final int HOST_ID = 1024;
    private static final String PREFS_KEY = "home_widgets_json";

    private final Activity activity;
    private final AppWidgetManager appWidgetManager;
    private final AppWidgetHost appWidgetHost;
    private final SharedPreferences prefs;
    private final FrameLayout container;
    private final ActivityResultLauncher<Intent> launcher;
    private int pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID;
    private int pendingStep = 0;

    public HomeWidgetManager(Activity activity, SharedPreferences prefs, FrameLayout container, ActivityResultLauncher<Intent> launcher) {
        this.activity = activity;
        this.prefs = prefs;
        this.container = container;
        this.launcher = launcher;
        this.appWidgetManager = AppWidgetManager.getInstance(activity);
        this.appWidgetHost = new AppWidgetHost(activity, HOST_ID);
    }

    public void startListening() {
        try { appWidgetHost.startListening(); } catch (Exception ignored) {}
    }

    public void stopListening() {
        try { appWidgetHost.stopListening(); } catch (Exception ignored) {}
    }

    public void showHomeLongPressMenu() {
        List<JSONObject> saved = loadItems();
        List<String> options = new ArrayList<>();
        options.add("Adicionar widget");
        if (!saved.isEmpty()) {
            options.add("Gestionar widgets (" + saved.size() + ")");
        }
        new AlertDialog.Builder(activity)
                .setTitle("Pantalla de inicio")
                .setItems(options.toArray(new String[0]), (d, which) -> {
                    if (which == 0) launchWidgetPicker();
                    else showManageWidgetsDialog();
                })
                .show();
    }

    private void saveAndRenderNewWidget(int id) {
        AppWidgetProviderInfo info = appWidgetManager.getAppWidgetInfo(id);
        if (info == null) return;
        float density = activity.getResources().getDisplayMetrics().density;
        int defaultH = Math.max(Math.round(110 * density), info.minHeight);
        int topOffset = Math.round(48 * density) + (loadItems().size() * Math.round(40 * density));
        try {
            List<JSONObject> list = loadItems();
            JSONObject obj = new JSONObject();
            obj.put("id", id);
            obj.put("top", topOffset);
            obj.put("height", defaultH);
            obj.put("marginH", Math.round(12 * density));
            list.add(obj);
            saveItems(list);
            restoreWidgets();
        } catch (Exception e) {
            Toast.makeText(activity, "Error al guardar widget", Toast.LENGTH_SHORT).show();
        }
    }

    public void restoreWidgets() {
        if (container == null) return;
        container.removeAllViews();
        List<JSONObject> list = loadItems();
        List<JSONObject> valid = new ArrayList<>();
        float density = activity.getResources().getDisplayMetrics().density;
        int screenW = activity.getResources().getDisplayMetrics().widthPixels;

        for (JSONObject obj : list) {
            int id = obj.optInt("id", AppWidgetManager.INVALID_APPWIDGET_ID);
            AppWidgetProviderInfo info = appWidgetManager.getAppWidgetInfo(id);
            if (info == null) {
                if (id != AppWidgetManager.INVALID_APPWIDGET_ID) appWidgetHost.deleteAppWidgetId(id);
                continue;
            }
            valid.add(obj);
            int top = obj.optInt("top", Math.round(48 * density));
            int height = obj.optInt("height", Math.round(120 * density));
            int marginH = obj.optInt("marginH", Math.round(12 * density));

            AppWidgetHostView hostView = appWidgetHost.createView(activity, id, info);
            hostView.setAppWidget(id, info);
            int wDp = Math.round((screenW - marginH * 2) / density);
            int hDp = Math.round(height / density);
            Bundle opts = new Bundle();
            opts.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, wDp);
            opts.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, wDp);
            opts.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, hDp);
            opts.putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, hDp);
            hostView.updateAppWidgetOptions(opts);

            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, height);
            lp.gravity = Gravity.TOP;
            lp.topMargin = Math.max(0, top);
            lp.leftMargin = marginH;
            lp.rightMargin = marginH;
            container.addView(hostView, lp);
        }
        if (valid.size() != list.size()) saveItems(valid);
    }

    private void showManageWidgetsDialog() {
        List<JSONObject> list = loadItems();
        if (list.isEmpty()) return;
        String[] labels = new String[list.size()];
        for (int i = 0; i < list.size(); i++) {
            int id = list.get(i).optInt("id");
            AppWidgetProviderInfo info = appWidgetManager.getAppWidgetInfo(id);
            String name = (info != null) ? info.loadLabel(activity.getPackageManager()) : ("Widget #" + id);
            labels[i] = (i + 1) + ". " + name;
        }
        new AlertDialog.Builder(activity)
                .setTitle("Seleccionar widget")
                .setItems(labels, (d, idx) -> showSingleWidgetActions(idx))
                .show();
    }

    private void showSingleWidgetActions(int idx) {
        String[] actions = {"Subir posicion", "Bajar posicion", "Aumentar altura", "Reducir altura", "Eliminar widget"};
        float density = activity.getResources().getDisplayMetrics().density;
        int step = Math.round(28 * density);
        new AlertDialog.Builder(activity)
                .setTitle("Ajustar widget")
                .setItems(actions, (d, which) -> {
                    List<JSONObject> list = loadItems();
                    if (idx < 0 || idx >= list.size()) return;
                    try {
                        JSONObject item = list.get(idx);
                        if (which == 0) item.put("top", Math.max(0, item.optInt("top") - step));
                        else if (which == 1) item.put("top", item.optInt("top") + step);
                        else if (which == 2) item.put("height", item.optInt("height") + step);
                        else if (which == 3) item.put("height", Math.max(Math.round(56 * density), item.optInt("height") - step));
                        else if (which == 4) {
                            appWidgetHost.deleteAppWidgetId(item.optInt("id"));
                            list.remove(idx);
                        }
                        saveItems(list);
                        restoreWidgets();
                    } catch (Exception ignored) {}
                })
                .show();
    }

    private List<JSONObject> loadItems() {
        List<JSONObject> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(prefs.getString(PREFS_KEY, ""));
            for (int i = 0; i < arr.length(); i++) out.add(arr.getJSONObject(i));
        } catch (Exception ignored) {}
        return out;
    }

    private void saveItems(List<JSONObject> list) {
        JSONArray arr = new JSONArray();
        for (JSONObject o : list) arr.put(o);
        prefs.edit().putString(PREFS_KEY, arr.toString()).apply();
    }

    public void launchWidgetPicker(){pendingWidgetId=appWidgetHost.allocateAppWidgetId();pendingStep=1;Intent x=new Intent(AppWidgetManager.ACTION_APPWIDGET_PICK);x.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,pendingWidgetId);launcher.launch(x);}
    public void onActivityResult(int r,Intent d){if(pendingStep==0)return;int s=pendingStep,id=d!=null?d.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,pendingWidgetId):pendingWidgetId;pendingStep=0;pendingWidgetId=AppWidgetManager.INVALID_APPWIDGET_ID;if(r!=Activity.RESULT_OK){if(id!=AppWidgetManager.INVALID_APPWIDGET_ID)appWidgetHost.deleteAppWidgetId(id);return;}AppWidgetProviderInfo info=appWidgetManager.getAppWidgetInfo(id);if(info==null){appWidgetHost.deleteAppWidgetId(id);return;}if(s==1&&!appWidgetManager.bindAppWidgetIdIfAllowed(id,info.provider)){pendingWidgetId=id;pendingStep=2;Intent b=new Intent(AppWidgetManager.ACTION_APPWIDGET_BIND);b.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id);b.putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER,info.provider);launcher.launch(b);return;}if(s<=2&&info.configure!=null){pendingWidgetId=id;pendingStep=3;Intent c=new Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE);c.setComponent(info.configure);c.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id);try{launcher.launch(c);return;}catch(Exception e){pendingStep=0;}}saveAndRenderNewWidget(id);}
}
