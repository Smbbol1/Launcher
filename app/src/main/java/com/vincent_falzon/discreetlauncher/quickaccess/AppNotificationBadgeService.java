package com.vincent_falzon.discreetlauncher.quickaccess ;

import android.app.Notification ;
import android.content.ComponentName ;
import android.content.Context ;
import android.content.Intent ;
import android.os.Build ;
import android.os.Handler ;
import android.os.Looper ;
import android.provider.Settings ;
import android.service.notification.NotificationListenerService ;
import android.service.notification.StatusBarNotification ;
import java.util.Map ;
import java.util.concurrent.ConcurrentHashMap ;

public class AppNotificationBadgeService extends NotificationListenerService
{
private static final Map<String, Integer> COUNTS = new ConcurrentHashMap<>() ;
private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper()) ;
private static Runnable onUpdateCallback ;
private static AppNotificationBadgeService instance ;
public static void setOnUpdateCallback(Runnable cb) { onUpdateCallback = cb ; }
public static void refreshNow() { if(instance != null) instance.refreshAllCounts() ; }
	public static void ensureConnected(Context context)
	{
		if(context == null || !isListenerEnabled(context)) return ;
		if(instance != null) { instance.refreshAllCounts() ; return ; }
		if(Build.VERSION.SDK_INT >= Build.VERSION_CODES.N)
		{
			try { requestRebind(new ComponentName(context, AppNotificationBadgeService.class)) ; }
			catch(Throwable ignored) { }
		}
	}
	public static void openListenerSettings(Context context)
	{
		if(context == null) return ;
		try
		{
			Intent i = new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS) ;
			i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) ;
			context.startActivity(i) ;
		}
		catch(Throwable ignored) { }
	}
public static int getBadgeCount(String pkg)
{
if(pkg == null || pkg.isEmpty()) return 0 ;
Integer c = COUNTS.get(pkg) ;
return (c != null) ? c : 0 ;
}
public static boolean isListenerEnabled(Context context)
{
String flat = Settings.Secure.getString(context.getContentResolver(), "enabled_notification_listeners") ;
if(flat == null) return false ;
ComponentName cn = new ComponentName(context, AppNotificationBadgeService.class) ;
return flat.contains(cn.flattenToString()) || flat.contains(cn.flattenToShortString()) ;
}

@Override
public void onListenerConnected()
{
super.onListenerConnected() ;
instance = this ;
refreshAllCounts() ;
}
@Override
public void onDestroy()
{
instance = null ;
super.onDestroy() ;
}
@Override
public void onNotificationPosted(StatusBarNotification sbn) { refreshAllCounts() ; }
@Override
public void onNotificationRemoved(StatusBarNotification sbn) { refreshAllCounts() ; }
private void refreshAllCounts()
{
try
{
StatusBarNotification[] active = getActiveNotifications() ;
Map<String, Integer> nonSum = new ConcurrentHashMap<>() ;
Map<String, Integer> sumOnly = new ConcurrentHashMap<>() ;
if(active != null)
{
for(StatusBarNotification sbn : active)
{
if(sbn == null || sbn.getNotification() == null) continue ;
String pkg = sbn.getPackageName() ;
if(pkg == null || pkg.equals(getPackageName())) continue ;
int flags = sbn.getNotification().flags ;
if((flags & Notification.FLAG_ONGOING_EVENT) != 0) continue ;
boolean isSum = (flags & Notification.FLAG_GROUP_SUMMARY) != 0 ;
int num = Math.max(1, sbn.getNotification().number) ;
Map<String, Integer> target = isSum ? sumOnly : nonSum ;
Integer prev = target.get(pkg) ;
target.put(pkg, (prev == null ? 0 : prev) + num) ;
}
}
Map<String, Integer> next = new ConcurrentHashMap<>(sumOnly) ;
next.putAll(nonSum) ;
COUNTS.clear() ;
COUNTS.putAll(next) ;
if(onUpdateCallback != null) MAIN_HANDLER.post(onUpdateCallback) ;
}
catch(Throwable ignored) { }
}
}
