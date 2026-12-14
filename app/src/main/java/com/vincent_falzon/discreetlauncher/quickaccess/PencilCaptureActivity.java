package com.vincent_falzon.discreetlauncher.quickaccess;
import android.app.Activity;import android.content.*;import android.graphics.Bitmap;import android.media.projection.MediaProjectionManager;import android.os.*;import android.widget.Toast;import java.io.*;
public final class PencilCaptureActivity extends Activity{
private static volatile PencilCaptureActivity inst;
public static void launch(Context c){c.startActivity(new Intent(c,PencilCaptureActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));}
@Override protected void onCreate(Bundle b){super.onCreate(b);getWindow().setBackgroundDrawableResource(android.R.color.transparent);getWindow().setDimAmount(0f);if(b!=null)return;PencilPreferences.setEnabled(this,true);FloatingHandleService.setHandleVisible(false);
new Handler(Looper.getMainLooper()).postDelayed(()->CleanUninstallAccessibilityService.captureScreenBitmap(bmp->{if(bmp!=null){FloatingHandleService.setHandleVisible(true);openBitmap(bmp);}else startConsent();}),140L);}
private void startConsent(){try{MediaProjectionManager m=(MediaProjectionManager)getSystemService(MEDIA_PROJECTION_SERVICE);startActivityForResult(m.createScreenCaptureIntent(),7301);}catch(Throwable t){fail();}}
private void fail(){PencilPreferences.setEnabled(this,false);FloatingHandleService.setHandleVisible(true);finish();}
@Override protected void onActivityResult(int q,int r,Intent d){super.onActivityResult(q,r,d);if(q!=7301||r!=-1||d==null){fail();return;}inst=this;moveTaskToBack(true);Intent s=new Intent(this,PencilCaptureService.class).putExtra(PencilCaptureService.EXTRA_RESULT_CODE,r).putExtra(PencilCaptureService.EXTRA_RESULT_DATA,d);
if(Build.VERSION.SDK_INT>=26)startForegroundService(s);else startService(s);}
public static boolean deliver(String path){PencilCaptureActivity a=inst;inst=null;if(a==null)return false;a.runOnUiThread(()->{FloatingHandleService.setHandleVisible(true);if(path==null){Toast.makeText(a,"No se pudo capturar la pantalla.",Toast.LENGTH_SHORT).show();a.fail();}else a.openPath(path);});return true;}
private void openPath(String path){startActivity(new Intent(this,PencilDrawingActivity.class).putExtra(PencilDrawingActivity.EXTRA_IMAGE_PATH,path));finish();}
private void openBitmap(Bitmap b){try{File f=new File(getCacheDir(),"pencil_capture_"+System.currentTimeMillis()+".png");try(FileOutputStream o=new FileOutputStream(f)){b.compress(Bitmap.CompressFormat.PNG,100,o);}b.recycle();openPath(f.getAbsolutePath());}catch(Throwable t){try{b.recycle();}catch(Throwable x){}fail();}}
@Override public void onBackPressed(){fail();}@Override protected void onDestroy(){if(isFinishing())inst=null;super.onDestroy();}
}
