package com.vincent_falzon.discreetlauncher.quickaccess ;

import android.app.Notification ;
import android.content.ComponentName ;
import android.content.Context ;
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

public static void setOnUpdateCallback(Runnable cb) { onUpdateCallback = cb ; }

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
refreshAllCounts() ;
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
Map<String, Integer> next = new ConcurrentHashMap<>() ;
if(active != null)
{
for(StatusBarNotification sbn : active)
{
if(sbn == null || sbn.getNotification() == null) continue ;
if((sbn.getNotification().flags & Notification.FLAG_GROUP_SUMMARY) != 0) continue ;
String pkg = sbn.getPackageName() ;
if(pkg == null || pkg.equals(getPackageName())) continue ;
Integer prev = next.get(pkg) ;
next.put(pkg, (prev == null ? 0 : prev) + 1) ;
}
}
COUNTS.clear() ;
COUNTS.putAll(next) ;
if(onUpdateCallback != null) MAIN_HANDLER.post(onUpdateCallback) ;
}
catch(Throwable ignored) { }
}
}
