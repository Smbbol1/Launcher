package com.vincent_falzon.discreetlauncher.quickaccess ;

import android.app.Activity ;
import android.content.Context ;
import android.content.Intent ;
import android.content.SharedPreferences ;
import android.graphics.Color ;
import android.graphics.Typeface ;
import android.graphics.drawable.Drawable ;
import android.graphics.drawable.GradientDrawable ;
import android.net.Uri ;
import android.text.Editable ;
import android.text.TextUtils ;
import android.text.TextWatcher ;
import android.util.DisplayMetrics ;
import android.util.TypedValue ;
import android.view.Gravity ;
import android.view.HapticFeedbackConstants ;
import android.view.View ;
import android.view.ViewGroup ;
import android.widget.CheckBox ;
import android.widget.EditText ;
import android.widget.GridLayout ;
import android.widget.ImageView ;
import android.widget.LinearLayout ;
import android.widget.ScrollView ;
import android.widget.TextView ;
import androidx.appcompat.app.AlertDialog ;
import androidx.preference.PreferenceManager ;
import com.vincent_falzon.discreetlauncher.ActivityMain ;
import com.vincent_falzon.discreetlauncher.Constants ;
import com.vincent_falzon.discreetlauncher.core.Application ;
import com.vincent_falzon.discreetlauncher.core.ApplicationsList ;
import com.vincent_falzon.discreetlauncher.core.Folder ;
import com.vincent_falzon.discreetlauncher.core.Search ;
import com.vincent_falzon.discreetlauncher.core.Shortcut ;
import java.util.ArrayList ;
import java.util.Collections ;
import java.util.HashMap ;
import java.util.HashSet ;
import java.util.List ;
import java.util.Locale ;
import java.util.Map ;
import java.util.Set ;

public class QuickLaunchHelper
{
	private static int selectedSwapIndex = -1 ;private static String lastRenderSig = "" ;

	public static List<String> getSavedComponents(SharedPreferences prefs)
	{
		String raw = prefs.getString(Constants.QUICK_LAUNCH_APPS, "") ;
		List<String> list = new ArrayList<>() ;
		if(raw == null || raw.trim().isEmpty()) return list ;
		for(String part : raw.split("\\|"))
			{
				String clean = part.trim() ;
				if(!clean.isEmpty() && !list.contains(clean)) list.add(clean) ;
			}
		return list ;
	}

	public static void saveComponents(SharedPreferences prefs, List<String> list)
	{
		StringBuilder sb = new StringBuilder() ;
		for(int i = 0 ; i < list.size() ; i++)
			{
				if(i > 0) sb.append("|") ;
				sb.append(list.get(i)) ;
			}
		lastRenderSig = "" ; lastRenderSig = "" ; prefs.edit().putString(Constants.QUICK_LAUNCH_APPS, sb.toString()).apply() ;
	}

	public static void showMultiAppPicker(final Activity activity, final Runnable onSaved)
	{
		final SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(activity) ;
		ApplicationsList appList = ActivityMain.getApplicationsList() ;
		if(appList == null)
			{
				appList = new ApplicationsList() ;
				appList.update(activity) ;
			}

		final List<Application> installable = new ArrayList<>() ;
		for(Application app : appList.getApplications(true))
			{
				if(!(app instanceof Folder) && !(app instanceof Search) && !(app instanceof Shortcut))
					installable.add(app) ;
			}

		final List<String> currentSaved = getSavedComponents(prefs) ;
		final Set<String> checkedSet = new HashSet<>(currentSaved) ;

		LinearLayout container = new LinearLayout(activity) ;
		container.setOrientation(LinearLayout.VERTICAL) ;
		container.setPadding(dp(activity, 14), dp(activity, 10), dp(activity, 14), dp(activity, 4)) ;

		LinearLayout topTools = new LinearLayout(activity) ;
		topTools.setOrientation(LinearLayout.HORIZONTAL) ;
		topTools.setGravity(Gravity.CENTER_VERTICAL) ;
		LinearLayout.LayoutParams ttlp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT) ;
		ttlp.bottomMargin = dp(activity, 8) ;
		topTools.setLayoutParams(ttlp) ;

		final EditText searchBox = new EditText(activity) ;
		searchBox.setHint("Buscar aplicación...") ;
		searchBox.setSingleLine(true) ;
		searchBox.setTextSize(14f) ;
		LinearLayout.LayoutParams sblp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f) ;
		searchBox.setLayoutParams(sblp) ;
		topTools.addView(searchBox) ;

		final TextView btnClearAll = new TextView(activity) ;
		btnClearAll.setText("Limpiar (" + checkedSet.size() + ")") ;
		btnClearAll.setTextColor(Color.rgb(255, 130, 130)) ;
		btnClearAll.setTextSize(12.5f) ;
		btnClearAll.setTypeface(null, Typeface.BOLD) ;
		btnClearAll.setPadding(dp(activity, 10), dp(activity, 6), dp(activity, 6), dp(activity, 6)) ;
		topTools.addView(btnClearAll) ;
final int[] qlCols={3};TextView ct=new TextView(activity);ct.setText("Cols:");topTools.addView(ct);android.widget.Spinner sp=new android.widget.Spinner(activity);sp.setAdapter(new android.widget.ArrayAdapter<>(activity,android.R.layout.simple_spinner_dropdown_item,new String[]{"1","2","3","4","5"}));sp.setSelection(2);topTools.addView(sp);
		container.addView(topTools) ;

		ScrollView scroll = new ScrollView(activity) ;
		final GridLayout listLayout = new GridLayout(activity) ;
		listLayout.setColumnCount(qlCols[0]) ;
		scroll.addView(listLayout) ;
		container.addView(scroll) ;

		final Runnable rebuildRows = () -> {
			String query = searchBox.getText().toString().trim().toLowerCase(Locale.getDefault()) ;
			listLayout.removeAllViews() ;
			for(final Application app : installable)
				{
					String name = app.getDisplayName() ;
					if(!query.isEmpty() && !name.toLowerCase(Locale.getDefault()).contains(query)) continue ;

					final String comp=app.getComponentInfo();listLayout.setColumnCount(qlCols[0]);LinearLayout row=new LinearLayout(activity);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(activity,3),dp(activity,5),dp(activity,1),dp(activity,5));GridLayout.LayoutParams rlp=new GridLayout.LayoutParams();rlp.width=0;rlp.columnSpec=GridLayout.spec(GridLayout.UNDEFINED,1f);row.setLayoutParams(rlp);LinearLayout left=new LinearLayout(activity);left.setOrientation(1);left.setGravity(1);left.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1f));int iconPx=dp(activity,qlCols[0]>=4?30:38);ImageView iv=new ImageView(activity);iv.setLayoutParams(new LinearLayout.LayoutParams(iconPx,iconPx));if(app.getIcon()!=null)iv.setImageDrawable(app.getIcon());left.addView(iv);TextView tv=new TextView(activity);tv.setText(name);tv.setTextSize(qlCols[0]>=4?10f:11.5f);tv.setGravity(1);tv.setMaxLines(1);tv.setEllipsize(TextUtils.TruncateAt.END);left.addView(tv);row.addView(left);final CheckBox cb=new CheckBox(activity);cb.setChecked(checkedSet.contains(comp));cb.setOnCheckedChangeListener((bw,chk)->{if(chk)checkedSet.add(comp);else checkedSet.remove(comp);btnClearAll.setText("Limpiar ("+checkedSet.size()+")");});row.setOnClickListener(v->cb.setChecked(!cb.isChecked()));row.addView(cb);
listLayout.addView(row) ;
				}
		} ;

		searchBox.addTextChangedListener(new TextWatcher()
		{
			@Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
			@Override public void onTextChanged(CharSequence s, int start, int before, int count) { sp.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onItemSelected(android.widget.AdapterView<?> a2,View v,int pos,long id){qlCols[0]=pos+1;rebuildRows.run();}public void onNothingSelected(android.widget.AdapterView<?> a2){}});rebuildRows.run() ; }
			@Override public void afterTextChanged(Editable s) { }
		}) ;

		btnClearAll.setOnClickListener(v -> {
			checkedSet.clear() ;
			btnClearAll.setText("Limpiar (0)") ;
			rebuildRows.run() ;
		}) ;

		rebuildRows.run() ;

		new AlertDialog.Builder(activity)
			.setTitle("Inicio rápido (Selección múltiple)")
			.setView(container)
			.setPositiveButton("Adicionar / Guardar", (dialog, which) -> {
				List<String> updated = new ArrayList<>() ;
				for(String oldComp : currentSaved)
					if(checkedSet.contains(oldComp)) updated.add(oldComp) ;
				for(Application app : installable)
					{
						String c = app.getComponentInfo() ;
						if(checkedSet.contains(c) && !updated.contains(c)) updated.add(c) ;
					}
				saveComponents(prefs, updated) ;
				selectedSwapIndex = -1 ;
				if(onSaved != null) onSaved.run() ;
			})
			.setNegativeButton("Cancelar", null)
			.show() ;
	}

	public static void renderOnHome(final Context context, final LinearLayout container)
	{
		if(container == null) return ;
		final SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context) ;
		final List<String> saved = getSavedComponents(prefs) ;

		if(saved.isEmpty() || ActivityMain.getApplicationsList() == null)
			{
				container.removeAllViews() ;
				container.setVisibility(View.GONE) ;
				selectedSwapIndex = -1 ;
				return ;
			}

		Map<String, Application> appMap = new HashMap<>() ;
		for(Application a : ActivityMain.getApplicationsList().getApplications(true))
			appMap.put(a.getComponentInfo(), a) ;

		final List<Application> visibleApps = new ArrayList<>() ;
		List<String> validComps = new ArrayList<>() ;
		for(String comp : saved)
			{
				Application found = appMap.get(comp) ;
				if(found != null)
					{
						visibleApps.add(found) ;
						validComps.add(comp) ;
					}
			}

		if(validComps.size() != saved.size()) saveComponents(prefs, validComps) ;

		if(visibleApps.isEmpty())
			{
				container.removeAllViews() ;
				container.setVisibility(View.GONE) ;
				selectedSwapIndex = -1 ;
				return ;
			}

		int rows = Math.max(1, Math.min(10, prefs.getInt(Constants.QUICK_LAUNCH_ROWS, 2))) ;
		int cols = Math.max(1, Math.min(10, prefs.getInt(Constants.QUICK_LAUNCH_COLS, 4))) ;
		int maxItems = Math.min(visibleApps.size(), rows * cols) ;
		int actualCols = Math.min(cols, maxItems) ;

		int iconSizeDp = Math.max(28, Math.min(96, prefs.getInt(Constants.QUICK_LAUNCH_ICON_SIZE, 48))) ;
		int spacingDp = Math.max(0, Math.min(24, prefs.getInt(Constants.QUICK_LAUNCH_SPACING, 4))) ;

		int iconSizePx = dp(context, iconSizeDp) ;
		int cellPadPx = dp(context, spacingDp) / 2 ;
		int cellWidthPx = iconSizePx + (cellPadPx * 2) ;

		// Autoajuste inteligente para evitar que los iconos se salgan de la pantalla
		DisplayMetrics dm = context.getResources().getDisplayMetrics() ;
		int maxAvailableWidth = dm.widthPixels - dp(context, 20) ;
		if(actualCols > 0 && (cellWidthPx * actualCols) > maxAvailableWidth)
			{
				cellWidthPx = Math.max(dp(context, 24), maxAvailableWidth / actualCols) ;
				cellPadPx = Math.min(cellPadPx, Math.max(dp(context, 1), cellWidthPx / 10)) ;
				iconSizePx = Math.max(dp(context, 20), cellWidthPx - (cellPadPx * 2)) ;
			}

		if(selectedSwapIndex >= maxItems) selectedSwapIndex = -1 ;

		StringBuilder sig=new StringBuilder();sig.append(selectedSwapIndex).append(rows).append(cols).append(iconSizeDp).append(spacingDp).append(AppNotificationBadgeService.isListenerEnabled(context));for(Application x:visibleApps)sig.append(x.getComponentInfo()).append(AppNotificationBadgeService.getBadgeCount(x.getApk()));String curSig=sig.toString();if(curSig.equals(lastRenderSig)&&container.getChildCount()>0){container.setVisibility(View.VISIBLE);return;}lastRenderSig=curSig;
		container.removeAllViews() ;
		container.setVisibility(View.VISIBLE) ;
		if(!AppNotificationBadgeService.isListenerEnabled(context))
		{
			TextView permBtn = buildBarButton(context, "Activar globos de notificación", Color.rgb(255, 210, 120)) ;
			GradientDrawable pBg = new GradientDrawable() ;
			pBg.setColor(Color.argb(210, 40, 28, 20)) ;
			pBg.setCornerRadius(dp(context, 14)) ;
			pBg.setStroke(dp(context, 1), Color.argb(140, 255, 180, 90)) ;
			permBtn.setBackground(pBg) ;
			LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT) ;
			plp.bottomMargin = dp(context, 6) ;
			permBtn.setLayoutParams(plp) ;
			permBtn.setOnClickListener(v -> {
				android.widget.Toast.makeText(context, "Activa Discreet Launcher. Si está bloqueado: Ajustes > Apps > Discreet Launcher > ⋮ > Permitir ajustes restringidos", android.widget.Toast.LENGTH_LONG).show() ;
				AppNotificationBadgeService.openListenerSettings(context) ;
			}) ;
			container.addView(permBtn) ;
		}
		else
		{
			AppNotificationBadgeService.ensureConnected(context) ;
		}

		if(selectedSwapIndex >= 0 && selectedSwapIndex < maxItems)
			{
				final Application selApp = visibleApps.get(selectedSwapIndex) ;
				LinearLayout actionBar = new LinearLayout(context) ;
				actionBar.setOrientation(LinearLayout.HORIZONTAL) ;
				actionBar.setGravity(Gravity.CENTER) ;
				actionBar.setPadding(dp(context, 8), dp(context, 5), dp(context, 8), dp(context, 5)) ;
				GradientDrawable barBg = new GradientDrawable() ;
				barBg.setColor(Color.argb(220, 28, 32, 40)) ;
				barBg.setCornerRadius(dp(context, 14)) ;
				barBg.setStroke(dp(context, 1), Color.argb(90, 255, 255, 255)) ;
				actionBar.setBackground(barBg) ;
				LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
					ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT) ;
				blp.bottomMargin = dp(context, 6) ;
				actionBar.setLayoutParams(blp) ;

				TextView btnRemove = buildBarButton(context, "Retirar de inicio", Color.rgb(255, 200, 110)) ;
				btnRemove.setOnClickListener(v -> {
					List<String> current = getSavedComponents(prefs) ;
					current.remove(selApp.getComponentInfo()) ;
					saveComponents(prefs, current) ;
					selectedSwapIndex = -1 ;
					renderOnHome(context, container) ;
				}) ;

				TextView btnUninstall = buildBarButton(context, "Desinstalar (limpio)", Color.rgb(255, 115, 115)) ;
				btnUninstall.setOnClickListener(v -> {
					String pkg = selApp.getApk() ;
					List<String> current = getSavedComponents(prefs) ;
					current.remove(selApp.getComponentInfo()) ;
					saveComponents(prefs, current) ;
					selectedSwapIndex = -1 ;
					renderOnHome(context, container) ;
					performCleanUninstall(context, pkg) ;
				}) ;

				TextView btnCancel = buildBarButton(context, "✕", Color.LTGRAY) ;
				btnCancel.setOnClickListener(v -> {
					selectedSwapIndex = -1 ;
					renderOnHome(context, container) ;
				}) ;

				actionBar.addView(btnRemove) ;
				actionBar.addView(btnUninstall) ;
				actionBar.addView(btnCancel) ;
				container.addView(actionBar) ;
			}

		GridLayout grid = new GridLayout(context) ;
		grid.setColumnCount(actualCols) ;
		LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(
			ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT) ;
		grid.setLayoutParams(glp) ;

		for(int i = 0 ; i < maxItems ; i++)
			{
				final int itemIndex = i ;
				final Application app = visibleApps.get(i) ;

				LinearLayout cell = new LinearLayout(context) ;
				cell.setOrientation(LinearLayout.VERTICAL) ;
				cell.setGravity(Gravity.CENTER) ;
				cell.setPadding(cellPadPx, cellPadPx, cellPadPx, cellPadPx) ;
				GridLayout.LayoutParams clp = new GridLayout.LayoutParams() ;
				clp.width = cellWidthPx ;
				clp.height = ViewGroup.LayoutParams.WRAP_CONTENT ;
				cell.setLayoutParams(clp) ;

				if(selectedSwapIndex == itemIndex)
					{
						GradientDrawable selBg = new GradientDrawable() ;
						selBg.setColor(Color.argb(95, 45, 125, 210)) ;
						selBg.setCornerRadius(dp(context, 12)) ;
						selBg.setStroke(dp(context, 1), Color.rgb(100, 180, 255)) ;
						cell.setBackground(selBg) ;
					}

				cell.setClipChildren(false) ;
				cell.setClipToPadding(false) ;
				android.widget.FrameLayout iconBox = new android.widget.FrameLayout(context) ;
				iconBox.setClipChildren(false) ;
				iconBox.setLayoutParams(new LinearLayout.LayoutParams(iconSizePx, iconSizePx)) ;
ImageView iv = new ImageView(context) ;
iv.setLayoutParams(new android.widget.FrameLayout.LayoutParams(iconSizePx, iconSizePx)) ;
iv.setScaleType(ImageView.ScaleType.FIT_CENTER) ;
Drawable icon = app.getIcon() ;
if(icon != null) iv.setImageDrawable(icon) ;
iconBox.addView(iv) ;
int bc = AppNotificationBadgeService.getBadgeCount(app.getApk()) ;
if(bc > 0) {
TextView bg = new TextView(context) ; bg.setText(bc > 99 ? "99+" : String.valueOf(bc)) ;
bg.setTextColor(Color.WHITE) ; bg.setTextSize(10f) ; bg.setTypeface(null, Typeface.BOLD) ; bg.setGravity(Gravity.CENTER) ;
int bSz = dp(context, 18) ; bg.setMinWidth(bSz) ; bg.setMinHeight(bSz) ; bg.setPadding(dp(context, 4), 0, dp(context, 4), 0) ;
GradientDrawable gd = new GradientDrawable() ; gd.setColor(Color.rgb(229, 57, 53)) ; gd.setCornerRadius(dp(context, 10)) ; gd.setStroke(dp(context, 1), Color.WHITE) ;
bg.setBackground(gd) ;
android.widget.FrameLayout.LayoutParams lp2 = new android.widget.FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT) ;
lp2.gravity = Gravity.TOP | Gravity.END ; bg.setLayoutParams(lp2) ; iconBox.addView(bg) ;
}
cell.addView(iconBox) ;

				cell.setOnClickListener(v -> {
					if(selectedSwapIndex >= 0)
						{
							if(selectedSwapIndex != itemIndex)
								{
									List<String> current = getSavedComponents(prefs) ;
									if(selectedSwapIndex < current.size() && itemIndex < current.size())
										{
											Collections.swap(current, selectedSwapIndex, itemIndex) ;
											saveComponents(prefs, current) ;
										}
								}
							selectedSwapIndex = -1 ;
							renderOnHome(context, container) ;
						}
					else
						{
							app.start(v) ;
						}
				}) ;

				cell.setOnLongClickListener(v -> {
					v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS) ;
					selectedSwapIndex = (selectedSwapIndex == itemIndex) ? -1 : itemIndex ;
					renderOnHome(context, container) ;
					return true ;
				}) ;

				grid.addView(cell) ;
			}

		container.addView(grid) ;
	}

	private static TextView buildBarButton(Context context, String label, int color)
	{
		TextView btn = new TextView(context) ;
		btn.setText(label) ;
		btn.setTextColor(color) ;
		btn.setTextSize(12f) ;
		btn.setTypeface(null, Typeface.BOLD) ;
		btn.setMaxLines(1) ;
		btn.setEllipsize(TextUtils.TruncateAt.END) ;
		btn.setPadding(dp(context, 10), dp(context, 5), dp(context, 10), dp(context, 5)) ;
		return btn ;
	}

	private static void performCleanUninstall(Context context, String pkg)
	{
		if(pkg == null || pkg.isEmpty() || pkg.startsWith("discreetlauncher.")) return ;
		if(CleanUninstallAccessibilityService.isServiceEnabled(context))
			{
				CleanUninstallAccessibilityService.enqueuePackages(context, Collections.singletonList(pkg)) ;
			}
		else
			{
				Intent delIntent = new Intent(Intent.ACTION_DELETE, Uri.parse("package:" + pkg)) ;
				delIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) ;
				context.startActivity(delIntent) ;
			}
	}

	private static int dp(Context context, int value)
	{
		return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, context.getResources().getDisplayMetrics())) ;
	}
}
