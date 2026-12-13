package com.vincent_falzon.discreetlauncher.quickaccess;
import android.app.Activity;import android.content.*;import android.graphics.Bitmap;import android.media.projection.MediaProjectionManager;import android.os.*;import android.provider.Settings;import android.widget.Toast;import java.io.*;
public final class PencilCaptureActivity extends Activity {
private static PencilCaptureActivity cur;
public static void deliver(String path){PencilCaptureActivity a=cur;cur=null;if(a==null)return;a.runOnUiThread(()->{FloatingHandleService.setHandleVisible(true);if(path!=null)a.startActivity(new Intent(a,PencilDrawingActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).putExtra(PencilDrawingActivity.EXTRA_IMAGE_PATH,path));else Toast.makeText(a,"Captura cancelada",Toast.LENGTH_SHORT).show();a.finish();});}
public static void launch(Context c){c.startActivity(new Intent(c,PencilCaptureActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));}
@Override protected void onCreate(Bundle b){super.onCreate(b);getWindow().setBackgroundDrawableResource(android.R.color.transparent);getWindow().setDimAmount(0f);if(b!=null)return;
FloatingHandleService.setHandleVisible(false);
new Handler(Looper.getMainLooper()).postDelayed(()->CleanUninstallAccessibilityService.captureScreenBitmap(bmp->{if(bmp!=null){FloatingHandleService.setHandleVisible(true);openEd(bmp);}else reqProj();}),160L);}
private void reqProj(){try{MediaProjectionManager m=(MediaProjectionManager)getSystemService(MEDIA_PROJECTION_SERVICE);startActivityForResult(m.createScreenCaptureIntent(),7301);}catch(Throwable t){FloatingHandleService.setHandleVisible(true);finish();}}
@Override protected void onActivityResult(int req,int res,Intent data){super.onActivityResult(req,res,data);if(req!=7301||res!=-1||data==null){FloatingHandleService.setHandleVisible(true);finish();return;}cur=this;moveTaskToBack(true);Intent s=new Intent(this,PencilCaptureService.class).putExtra(PencilCaptureService.EXTRA_RESULT_CODE,res).putExtra(PencilCaptureService.EXTRA_RESULT_DATA,data);if(Build.VERSION.SDK_INT>=26)startForegroundService(s);else startService(s);}
private void openEd(Bitmap bmp){try{File f=new File(getCacheDir(),"pencil_capture_"+System.currentTimeMillis()+".png");try(FileOutputStream fos=new FileOutputStream(f)){bmp.compress(Bitmap.CompressFormat.PNG,100,fos);}bmp.recycle();startActivity(new Intent(this,PencilDrawingActivity.class).putExtra(PencilDrawingActivity.EXTRA_IMAGE_PATH,f.getAbsolutePath()));finish();}catch(Exception e){try{bmp.recycle();}catch(Throwable t){}finish();}}
}
