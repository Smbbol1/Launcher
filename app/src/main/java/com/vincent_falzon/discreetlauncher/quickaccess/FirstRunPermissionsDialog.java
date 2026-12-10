package com.vincent_falzon.discreetlauncher.quickaccess ;

import android.Manifest ;
import android.app.Activity ;
import android.content.Intent ;
import android.content.SharedPreferences ;
import android.content.pm.PackageManager ;
import android.graphics.Color ;
import android.graphics.Typeface ;
import android.graphics.drawable.GradientDrawable ;
import android.net.Uri ;
import android.os.Build ;
import android.provider.Settings ;
import android.util.TypedValue ;
import android.view.Gravity ;
import android.view.View ;
import android.view.ViewGroup ;
import android.widget.LinearLayout ;
import android.widget.ScrollView ;
import android.widget.TextView ;
import androidx.appcompat.app.AlertDialog ;
import androidx.core.app.ActivityCompat ;
import androidx.core.content.ContextCompat ;
import androidx.preference.PreferenceManager ;
import com.vincent_falzon.discreetlauncher.Constants ;

public class FirstRunPermissionsDialog
{
	public static final int REQ_RUNTIME_PERMS = 5021 ;
	private static AlertDialog activeDialog ;
	private static LinearLayout cardsHolder ;

	public static void showIfNeeded(Activity activity)
	{
		SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(activity) ;
		if(prefs.getBoolean("first_run_permissions_done", false)) return ;
		prefs.edit().putBoolean("first_run_permissions_done", true).apply() ;
		show(activity) ;
	}

	public static void show(Activity activity)
	{
		if(activeDialog != null && activeDialog.isShowing())
			{
				refreshCards(activity) ;
				return ;
			}

		ScrollView scroll = new ScrollView(activity) ;
		LinearLayout root = new LinearLayout(activity) ;
		root.setOrientation(LinearLayout.VERTICAL) ;
		root.setPadding(dp(activity, 18), dp(activity, 14), dp(activity, 18), dp(activity, 8)) ;
		scroll.addView(root) ;

		TextView intro = new TextView(activity) ;
		intro.setText("Concede estos permisos para que el botón flotante, la desinstalación limpia y los gestos funcionen al 100%:") ;
		intro.setTextSize(13.5f) ;
		intro.setPadding(0, 0, 0, dp(activity, 12)) ;
		root.addView(intro) ;

		cardsHolder = new LinearLayout(activity) ;
		cardsHolder.setOrientation(LinearLayout.VERTICAL) ;
		root.addView(cardsHolder) ;

		refreshCards(activity) ;

		activeDialog = new AlertDialog.Builder(activity)
			.setTitle("Configuración inicial de permisos")
			.setView(scroll)
			.setCancelable(false)
			.setPositiveButton("Continuar", (d, w) -> {
				activeDialog = null ;
				cardsHolder = null ;
			})
			.show() ;
	}

	public static void refreshIfShowing(Activity activity)
	{
		if(activeDialog != null && activeDialog.isShowing() && cardsHolder != null)
			{
				SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(activity) ;
				if(Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(activity))
					{
						if(!prefs.getBoolean(Constants.FLOATING_ENABLED, false))
							{
								prefs.edit().putBoolean(Constants.FLOATING_ENABLED, true).apply() ;
								FloatingHandleService.syncServiceState(activity) ;
							}
					}
				refreshCards(activity) ;
			}
	}

	private static void refreshCards(final Activity activity)
	{
		if(cardsHolder == null) return ;
		cardsHolder.removeAllViews() ;

		boolean hasOverlay = Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(activity) ;
		addPermissionCard(
			activity,
			"1. Botón flotante (Superposición)",
			"Permite mostrar la barra lateral flotante encima de cualquier aplicación.",
			hasOverlay,
			"Permitir",
			v -> {
				Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + activity.getPackageName())) ;
				activity.startActivity(i) ;
			},
			null, null
		) ;

		boolean hasAcc = CleanUninstallAccessibilityService.isServiceEnabled(activity) ;
		addPermissionCard(
			activity,
			"2. Servicio de Accesibilidad",
			"Necesario para desinstalación limpia, bajar notificaciones y gestos del sistema.",
			hasAcc,
			"Activar",
			v -> activity.startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)),
			"Info app (⋮)",
			v -> {
				Intent info = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + activity.getPackageName())) ;
				activity.startActivity(info) ;
			}
		) ;

		boolean hasNotif = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
			|| ContextCompat.checkSelfPermission(activity, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED ;
		addPermissionCard(
			activity,
			"3. Notificaciones",
			"Permite mostrar avisos del lanzador y alertas de acceso rápido.",
			hasNotif,
			"Permitir",
			v -> {
				if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
					ActivityCompat.requestPermissions(activity, new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_RUNTIME_PERMS) ;
			},
			null, null
		) ;

		boolean hasCamera = ContextCompat.checkSelfPermission(activity, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED ;
		addPermissionCard(
			activity,
			"4. Linterna / Cámara",
			"Permite encender y apagar el flash LED mediante gestos.",
			hasCamera,
			"Permitir",
			v -> ActivityCompat.requestPermissions(activity, new String[]{Manifest.permission.CAMERA}, REQ_RUNTIME_PERMS),
			null, null
		) ;
	}

	private static void addPermissionCard(
		Activity activity,
		String title,
		String desc,
		boolean granted,
		String btnLabel,
		View.OnClickListener onPrimary,
		String secondaryLabel,
		View.OnClickListener onSecondary)
	{
		LinearLayout card = new LinearLayout(activity) ;
		card.setOrientation(LinearLayout.VERTICAL) ;
		card.setPadding(dp(activity, 12), dp(activity, 10), dp(activity, 12), dp(activity, 10)) ;
		GradientDrawable bg = new GradientDrawable() ;
		bg.setCornerRadius(dp(activity, 10)) ;
		bg.setColor(granted ? Color.argb(30, 76, 175, 80) : Color.argb(28, 128, 128, 128)) ;
		bg.setStroke(dp(activity, 1), granted ? Color.rgb(76, 175, 80) : Color.argb(90, 128, 128, 128)) ;
		card.setBackground(bg) ;
		LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT) ;
		clp.bottomMargin = dp(activity, 10) ;
		card.setLayoutParams(clp) ;

		TextView tvTitle = new TextView(activity) ;
		tvTitle.setText(title) ;
		tvTitle.setTextSize(14.5f) ;
		tvTitle.setTypeface(null, Typeface.BOLD) ;
		card.addView(tvTitle) ;

		TextView tvDesc = new TextView(activity) ;
		tvDesc.setText(desc) ;
		tvDesc.setTextSize(12.5f) ;
		tvDesc.setAlpha(0.8f) ;
		tvDesc.setPadding(0, dp(activity, 3), 0, dp(activity, 8)) ;
		card.addView(tvDesc) ;

		LinearLayout btnRow = new LinearLayout(activity) ;
		btnRow.setOrientation(LinearLayout.HORIZONTAL) ;
		btnRow.setGravity(Gravity.CENTER_VERTICAL) ;

		if(granted)
			{
				TextView badge = new TextView(activity) ;
				badge.setText("✓ Permiso concedido") ;
				badge.setTextColor(Color.rgb(76, 175, 80)) ;
				badge.setTextSize(13f) ;
				badge.setTypeface(null, Typeface.BOLD) ;
				btnRow.addView(badge) ;
			}
		else
			{
				TextView btn = buildActionBtn(activity, btnLabel, Color.rgb(45, 125, 210)) ;
				btn.setOnClickListener(onPrimary) ;
				btnRow.addView(btn) ;

				if(secondaryLabel != null && onSecondary != null)
					{
						TextView btn2 = buildActionBtn(activity, secondaryLabel, Color.rgb(100, 115, 135)) ;
						LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT) ;
						lp2.setMarginStart(dp(activity, 8)) ;
						btn2.setLayoutParams(lp2) ;
						btn2.setOnClickListener(onSecondary) ;
						btnRow.addView(btn2) ;
					}
			}

		card.addView(btnRow) ;
		cardsHolder.addView(card) ;
	}

	private static TextView buildActionBtn(Activity activity, String text, int color)
	{
		TextView btn = new TextView(activity) ;
		btn.setText(text) ;
		btn.setTextColor(Color.WHITE) ;
		btn.setTextSize(13f) ;
		btn.setTypeface(null, Typeface.BOLD) ;
		btn.setPadding(dp(activity, 14), dp(activity, 7), dp(activity, 14), dp(activity, 7)) ;
		GradientDrawable pill = new GradientDrawable() ;
		pill.setCornerRadius(dp(activity, 16)) ;
		pill.setColor(color) ;
		btn.setBackground(pill) ;
		return btn ;
	}

	private static int dp(Activity activity, int value)
	{
		return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, activity.getResources().getDisplayMetrics())) ;
	}
}
