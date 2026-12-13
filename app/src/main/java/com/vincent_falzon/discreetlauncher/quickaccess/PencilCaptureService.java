package com.vincent_falzon.discreetlauncher.quickaccess;
import android.app.*;import android.content.*;import android.content.pm.ServiceInfo;import android.graphics.*;import android.hardware.display.*;import android.media.*;import android.media.projection.*;import android.os.*;import android.util.DisplayMetrics;import android.view.Display;import com.vincent_falzon.discreetlauncher.R;import java.io.*;import java.util.concurrent.atomic.AtomicBoolean;
public final class PencilCaptureService extends Service {
public static final String EXTRA_RESULT_CODE="projection_result_code",EXTRA_RESULT_DATA="projection_result_data";
private MediaProjection proj;private VirtualDisplay vd;private ImageReader ir;private final Handler h=new Handler(Looper.getMainLooper());private final AtomicBoolean done=new AtomicBoolean(false);
@Override public IBinder onBind(Intent i){return null;}
@Override public int onStartCommand(Intent i,int f,int id){
int c=i!=null?i.getIntExtra(EXTRA_RESULT_CODE,0):0;Intent d=i!=null?i.getParcelableExtra(EXTRA_RESULT_DATA):null;
if(c!=-1||d==null){stopCap(null);return START_NOT_STICKY;}
if(Build.VERSION.SDK_INT>=26){NotificationManager m=getSystemService(NotificationManager.class);if(m!=null)m.createNotificationChannel(new NotificationChannel("lapiz_cap","Captura Lapiz",2));}
Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(this,"lapiz_cap"):new Notification.Builder(this);
Notification n=b.setSmallIcon(R.mipmap.ic_launcher).setContentTitle("Lapiz").setContentText("Capturando...").setOngoing(true).build();
try{if(Build.VERSION.SDK_INT>=29)startForeground(7301,n,ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION);else startForeground(7301,n);
MediaProjectionManager mgr=(MediaProjectionManager)getSystemService(MEDIA_PROJECTION_SERVICE);proj=mgr.getMediaProjection(c,d);
if(proj!=null)proj.registerCallback(new MediaProjection.Callback(){@Override public void onStop(){stopCap(null);}},h);
h.postDelayed(this::beginCap,650L);}catch(Exception e){stopCap(null);}return START_NOT_STICKY;}
private void beginCap(){try{DisplayManager dm=(DisplayManager)getSystemService(DISPLAY_SERVICE);Display d=dm.getDisplay(0);DisplayMetrics m=new DisplayMetrics();d.getRealMetrics(m);int w=Math.max(1,m.widthPixels),ht=Math.max(1,m.heightPixels),dpi=Math.max(1,m.densityDpi);ir=ImageReader.newInstance(w,ht,PixelFormat.RGBA_8888,2);
ir.setOnImageAvailableListener(r->{if(done.get())return;Image im=null;try{im=r.acquireLatestImage();if(im==null)return;Image.Plane pl=im.getPlanes()[0];Bitmap pad=Bitmap.createBitmap(pl.getRowStride()/pl.getPixelStride(),im.getHeight(),Bitmap.Config.ARGB_8888);pad.copyPixelsFromBuffer(pl.getBuffer());Bitmap cl=Bitmap.createBitmap(pad,0,0,Math.min(im.getWidth(),pad.getWidth()),im.getHeight());pad.recycle();File out=new File(getCacheDir(),"pencil_capture_"+System.currentTimeMillis()+".png");try(FileOutputStream fos=new FileOutputStream(out)){cl.compress(Bitmap.CompressFormat.PNG,100,fos);}cl.recycle();stopCap(out.getAbsolutePath());}catch(Exception e){stopCap(null);}finally{if(im!=null)im.close();}},h);
vd=proj.createVirtualDisplay("DiscreetPencil",w,ht,dpi,DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,ir.getSurface(),null,h);}catch(Exception e){stopCap(null);}}
private void stopCap(String path){if(done.compareAndSet(false,true)){h.removeCallbacksAndMessages(null);try{if(vd!=null)vd.release();}catch(Throwable t){}try{if(ir!=null){ir.setOnImageAvailableListener(null,null);ir.close();}}catch(Throwable t){}try{if(proj!=null)proj.stop();}catch(Throwable t){}if(!WebpCaptureActivity.deliver(path))PencilCaptureActivity.deliver(path);if(Build.VERSION.SDK_INT>=24)stopForeground(STOP_FOREGROUND_REMOVE);else stopForeground(true);stopSelf();}}
@Override public void onDestroy(){if(!done.get())stopCap(null);super.onDestroy();}
}
