package com.vincent_falzon.discreetlauncher.quickaccess;
import android.app.Activity;import android.content.Intent;import android.graphics.Bitmap;import android.media.projection.MediaProjectionManager;import android.os.*;import android.widget.Toast;import java.io.*;import java.util.function.Consumer;
public final class PencilCaptureActivity extends Activity {
private static volatile Consumer<String> cb;
public static void deliver(String path){new Handler(Looper.getMainLooper()).post(()->{Consumer<String> c=cb;cb=null;if(c!=null)c.accept(path);});}
@Override protected void onCreate(Bundle b){super.onCreate(b);getWindow().setBackgroundDrawableResource(android.R.color.transparent);getWindow().setDimAmount(0f);
if(getIntent().getBooleanExtra("webp_only",false)){if(b==null)askProj();return;}if(b==null)CleanUninstallAccessibilityService.captureScreenBitmap(bmp->runOnUiThread(()->{if(bmp!=null)openEd(bmp);else askProj();}));}
private void askProj(){try{MediaProjectionManager m=(MediaProjectionManager)getSystemService(MEDIA_PROJECTION_SERVICE);if(m==null){finish();return;}startActivityForResult(m.createScreenCaptureIntent(),9411);}catch(Exception e){finish();}}
@Override protected void onActivityResult(int req,int res,Intent d){super.onActivityResult(req,res,d);if(req!=9411)return;if(res!=RESULT_OK||d==null){finish();return;}
cb=path->runOnUiThread(()->{if(getIntent().getBooleanExtra("webp_only",false)){WebpScreenshotHelper.saveFromTempFile(this,path);finish();return;}if(path==null)Toast.makeText(this,"Error al capturar pantalla",Toast.LENGTH_SHORT).show();else startActivity(new Intent(this,PencilDrawingActivity.class).putExtra(PencilDrawingActivity.EXTRA_IMAGE_PATH,path));finish();});
Intent s=new Intent(this,PencilCaptureService.class).putExtra(PencilCaptureService.EXTRA_RESULT_CODE,res).putExtra(PencilCaptureService.EXTRA_RESULT_DATA,d);try{if(Build.VERSION.SDK_INT>=26)startForegroundService(s);else startService(s);}catch(Exception e){deliver(null);}}
private void openEd(Bitmap bmp){try{File f=new File(getCacheDir(),"pencil_capture_"+System.currentTimeMillis()+".png");try(FileOutputStream fos=new FileOutputStream(f)){bmp.compress(Bitmap.CompressFormat.PNG,100,fos);}bmp.recycle();startActivity(new Intent(this,PencilDrawingActivity.class).putExtra(PencilDrawingActivity.EXTRA_IMAGE_PATH,f.getAbsolutePath()));finish();}catch(Exception e){try{bmp.recycle();}catch(Throwable t){}finish();}}
@Override protected void onDestroy(){if(isFinishing())cb=null;super.onDestroy();}}
