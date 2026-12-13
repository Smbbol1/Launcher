package com.vincent_falzon.discreetlauncher.quickaccess;
import android.app.Activity;import android.content.*;import android.media.projection.MediaProjectionManager;import android.os.*;import android.widget.Toast;
public final class WebpCaptureActivity extends Activity {
private static WebpCaptureActivity cur;
public static boolean deliver(String path){WebpCaptureActivity a=cur;cur=null;if(a==null)return false;a.runOnUiThread(()->{FloatingHandleService.setHandleVisible(true);if(path!=null)WebpScreenshotHelper.saveFromTempFile(a,path);else Toast.makeText(a,"Captura WebP cancelada",Toast.LENGTH_SHORT).show();a.finish();});return true;}
public static void launch(Context c){c.startActivity(new Intent(c,WebpCaptureActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));}
@Override protected void onCreate(Bundle b){super.onCreate(b);getWindow().setBackgroundDrawableResource(android.R.color.transparent);getWindow().setDimAmount(0f);if(b!=null)return;FloatingHandleService.setHandleVisible(false);new Handler(Looper.getMainLooper()).postDelayed(()->{try{MediaProjectionManager m=(MediaProjectionManager)getSystemService(MEDIA_PROJECTION_SERVICE);startActivityForResult(m.createScreenCaptureIntent(),7302);}catch(Throwable t){FloatingHandleService.setHandleVisible(true);finish();}},140L);}
@Override protected void onActivityResult(int req,int res,Intent data){super.onActivityResult(req,res,data);if(req!=7302||res!=-1||data==null){FloatingHandleService.setHandleVisible(true);finish();return;}cur=this;moveTaskToBack(true);Intent s=new Intent(this,PencilCaptureService.class).putExtra(PencilCaptureService.EXTRA_RESULT_CODE,res).putExtra(PencilCaptureService.EXTRA_RESULT_DATA,data);if(Build.VERSION.SDK_INT>=26)startForegroundService(s);else startService(s);}
}
