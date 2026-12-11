package com.vincent_falzon.discreetlauncher.quickaccess;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.util.*;
import android.view.*;
import android.widget.*;
public class TouchLockOverlay {
static TouchLockOverlay inst;
Context ctx;WindowManager wm;FrameLayout sh;TextView bub;
Handler h=new Handler(Looper.getMainLooper());Runnable dim;long tap=0;
public static boolean isActive(){return inst!=null;}
public static void setEnabled(Context c,boolean e){if(e&&inst==null)new TouchLockOverlay(c.getApplicationContext()).show();else if(!e&&inst!=null)inst.dismiss();}
TouchLockOverlay(Context c){ctx=c;wm=(WindowManager)c.getSystemService(Context.WINDOW_SERVICE);}
public void show(){
if(wm==null||inst!=null)return;inst=this;
sh=new FrameLayout(ctx);int sz=dp(52);
bub=new TextView(ctx);bub.setText(new String(Character.toChars(0x1F512)));
bub.setTextSize(20f);bub.setTextColor(Color.WHITE);bub.setGravity(Gravity.CENTER);
GradientDrawable bg=new GradientDrawable();bg.setShape(GradientDrawable.OVAL);
bg.setColor(Color.argb(215,25,28,34));bg.setStroke(dp(2),Color.rgb(45,125,210));
bub.setBackground(bg);FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(sz,sz);
lp.setMargins(dp(20),dp(140),0,0);sh.addView(bub,lp);
dim=()->{if(bub!=null)bub.animate().alpha(0.22f).setDuration(300).start();};
sh.setOnTouchListener((v,e)->{if(e.getAction()==0)wake(false);return true;});
float[] d=new float[4];boolean[] mv=new boolean[1];
bub.setOnTouchListener((v,e)->{wake(false);int a=e.getAction();
if(a==0){d[0]=e.getRawX();d[1]=e.getRawY();d[2]=v.getX();d[3]=v.getY();mv[0]=false;return true;}
if(a==2){float dx=e.getRawX()-d[0],dy=e.getRawY()-d[1];if(Math.abs(dx)>10||Math.abs(dy)>10)mv[0]=true;if(mv[0]&&sh!=null){v.setX(Math.max(0,Math.min(sh.getWidth()-v.getWidth(),d[2]+dx)));v.setY(Math.max(0,Math.min(sh.getHeight()-v.getHeight(),d[3]+dy)));}return true;}
if(a==1&&!mv[0]){long n=System.currentTimeMillis();if(n-tap<=380L){dismiss();Toast.makeText(ctx,new String("Pantalla desbloqueada"),Toast.LENGTH_SHORT).show();}else{tap=n;Toast.makeText(ctx,new String("Doble toque en candado para desbloquear"),Toast.LENGTH_SHORT).show();}}
return true;});
int tp=Build.VERSION.SDK_INT>=26?2038:2002;
int fl=WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN|WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON;
wm.addView(sh,new WindowManager.LayoutParams(-1,-1,tp,fl,PixelFormat.TRANSLUCENT));wake(true);}
void wake(boolean t){if(bub==null)return;h.removeCallbacks(dim);bub.animate().cancel();bub.setAlpha(1f);h.postDelayed(dim,2800L);if(t)Toast.makeText(ctx,new String("Pantalla bloqueada. Doble toque en candado para salir"),Toast.LENGTH_SHORT).show();}
public void dismiss(){h.removeCallbacks(dim);if(wm!=null&&sh!=null)try{wm.removeView(sh);}catch(Throwable ignored){}sh=null;bub=null;inst=null;}
int dp(float v){return Math.round(TypedValue.applyDimension(1,v,ctx.getResources().getDisplayMetrics()));}
}
