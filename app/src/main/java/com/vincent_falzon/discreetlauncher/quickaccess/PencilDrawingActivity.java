package com.vincent_falzon.discreetlauncher.quickaccess;
import android.app.*;import android.content.*;import android.graphics.*;import android.net.Uri;import android.os.*;import android.provider.MediaStore;import android.view.*;import android.widget.*;import java.io.*;import java.util.*;
public final class PencilDrawingActivity extends Activity {
private static volatile boolean active;public static boolean isActive(){return active;}
public static final String EXTRA_IMAGE_PATH="pencil_screenshot_path";
static final class Stroke{int c;float w;List<PointF> pts=new ArrayList<>();Stroke(int c,float w){this.c=c;this.w=w;}}
private Bitmap baseImg;private final List<Stroke> strokes=new ArrayList<>();private Stroke cur;
private int color;private float width;private String imgPath;private View canvasView;
private final int[] PAL={0xFFFF3B30,0xFFFFCC00,0xFF34C759,0xFF007AFF,0xFFFFFFFF,0xFF111111};
@Override protected void onCreate(Bundle b){
super.onCreate(b);color=PencilPreferences.getColor(this);width=PencilPreferences.getWidth(this);
imgPath=getIntent().getStringExtra(EXTRA_IMAGE_PATH);
if(imgPath==null||(baseImg=BitmapFactory.decodeFile(imgPath))==null){finish();return;}
getWindow().getDecorView().setSystemUiVisibility(5894);active=true;buildUi();}
private float dp(float v){return v*getResources().getDisplayMetrics().density;}
private void buildUi(){FrameLayout root=new FrameLayout(this);
canvasView=new View(this){@Override protected void onDraw(Canvas c){
if(baseImg!=null&&!baseImg.isRecycled())c.drawBitmap(baseImg,null,new Rect(0,0,getWidth(),getHeight()),null);
Paint pt=new Paint(Paint.ANTI_ALIAS_FLAG);pt.setStrokeCap(Paint.Cap.ROUND);pt.setStrokeJoin(Paint.Join.ROUND);
List<Stroke> all=new ArrayList<>(strokes);if(cur!=null)all.add(cur);
for(Stroke s:all){if(s.pts.isEmpty())continue;pt.setColor(s.c);pt.setStrokeWidth(dp(s.w));
if(s.pts.size()==1){pt.setStyle(Paint.Style.FILL);PointF p0=s.pts.get(0);c.drawCircle(p0.x*getWidth(),p0.y*getHeight(),dp(s.w)/2f,pt);}
else{pt.setStyle(Paint.Style.STROKE);Path ph=new Path();for(int i=0;i<s.pts.size();i++){PointF q=s.pts.get(i);if(i==0)ph.moveTo(q.x*getWidth(),q.y*getHeight());else ph.lineTo(q.x*getWidth(),q.y*getHeight());}c.drawPath(ph,pt);}}}};
canvasView.setOnTouchListener((v,e)->{float nx=Math.max(0f,Math.min(1f,e.getX()/Math.max(1,v.getWidth()))),ny=Math.max(0f,Math.min(1f,e.getY()/Math.max(1,v.getHeight())));
if(e.getAction()==MotionEvent.ACTION_DOWN){cur=new Stroke(color,width);cur.pts.add(new PointF(nx,ny));}
else if(e.getAction()==MotionEvent.ACTION_MOVE&&cur!=null)cur.pts.add(new PointF(nx,ny));
else if((e.getAction()==MotionEvent.ACTION_UP||e.getAction()==MotionEvent.ACTION_CANCEL)&&cur!=null){strokes.add(cur);cur=null;}
v.invalidate();return true;});
root.addView(canvasView,new FrameLayout.LayoutParams(-1,-1));addToolbar(root);setContentView(root);}
private Button mkBtn(String t,Runnable r){Button b=new Button(this);b.setText(t);b.setTextColor(0xFFFFFFFF);b.setBackgroundColor(0x00000000);b.setPadding((int)dp(8),0,(int)dp(8),0);b.setMinimumWidth(0);b.setMinWidth(0);b.setOnClickListener(v->r.run());return b;}
private void addToolbar(FrameLayout root){LinearLayout bar=new LinearLayout(this);bar.setOrientation(LinearLayout.HORIZONTAL);bar.setGravity(Gravity.CENTER_VERTICAL);bar.setBackgroundColor(0xE6181C24);bar.setPadding((int)dp(8),(int)dp(4),(int)dp(8),(int)dp(4));
TextView grip=new TextView(this);grip.setText("::");grip.setTextColor(0xFF9AA4B2);grip.setPadding((int)dp(6),(int)dp(8),(int)dp(8),(int)dp(8));bar.addView(grip);
final float[] dxy=new float[2];grip.setOnTouchListener((v,e)->{if(e.getAction()==MotionEvent.ACTION_DOWN){dxy[0]=bar.getX()-e.getRawX();dxy[1]=bar.getY()-e.getRawY();}else if(e.getAction()==MotionEvent.ACTION_MOVE){bar.setX(Math.max(0,Math.min(root.getWidth()-bar.getWidth(),e.getRawX()+dxy[0])));bar.setY(Math.max(0,Math.min(root.getHeight()-bar.getHeight(),e.getRawY()+dxy[1])));}return true;});
for(int c:PAL){View dot=new View(this);dot.setBackgroundColor(c);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams((int)dp(22),(int)dp(22));lp.setMargins((int)dp(3),0,(int)dp(3),0);dot.setOnClickListener(v->{color=c;PencilPreferences.setColor(this,c);});bar.addView(dot,lp);}
bar.addView(mkBtn("Grosor",this::askWidth));bar.addView(mkBtn("Deshacer",()->{if(!strokes.isEmpty()){strokes.remove(strokes.size()-1);canvasView.invalidate();}}));
bar.addView(mkBtn("Carpeta",()->startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE),9422)));
bar.addView(mkBtn("Guardar",this::saveImg));bar.addView(mkBtn("X",this::askClose));
FrameLayout.LayoutParams flp=new FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);flp.bottomMargin=(int)dp(24);root.addView(bar,flp);}
private void askWidth(){SeekBar sb=new SeekBar(this);sb.setMax(23);sb.setProgress(Math.max(0,(int)width-1));new AlertDialog.Builder(this).setTitle("Grosor del trazo").setView(sb).setPositiveButton("OK",(d,w)->{width=sb.getProgress()+1f;PencilPreferences.setWidth(this,width);}).show();}
private void askClose(){if(strokes.isEmpty()){closeEd();return;}new AlertDialog.Builder(this).setTitle("Descartar dibujo?").setPositiveButton("Salir",(d,w)->closeEd()).setNegativeButton("Seguir",null).show();}
@Override protected void onActivityResult(int req,int res,Intent d){super.onActivityResult(req,res,d);if(req==9422&&res==RESULT_OK&&d!=null&&d.getData()!=null){try{getContentResolver().takePersistableUriPermission(d.getData(),3);PencilPreferences.setFolder(this,d.getData());Toast.makeText(this,"Carpeta guardada",Toast.LENGTH_SHORT).show();}catch(Exception e){}}}
private void saveImg(){try{Bitmap out=Bitmap.createBitmap(baseImg.getWidth(),baseImg.getHeight(),Bitmap.Config.ARGB_8888);Canvas c=new Canvas(out);c.drawBitmap(baseImg,0,0,null);Paint pt=new Paint(Paint.ANTI_ALIAS_FLAG);pt.setStrokeCap(Paint.Cap.ROUND);pt.setStrokeJoin(Paint.Join.ROUND);
float sc=(float)out.getWidth()/Math.max(1,canvasView.getWidth());for(Stroke s:strokes){if(s.pts.isEmpty())continue;pt.setColor(s.c);pt.setStrokeWidth(dp(s.w)*sc);if(s.pts.size()==1){pt.setStyle(Paint.Style.FILL);PointF p0=s.pts.get(0);c.drawCircle(p0.x*out.getWidth(),p0.y*out.getHeight(),pt.getStrokeWidth()/2f,pt);}else{pt.setStyle(Paint.Style.STROKE);Path ph=new Path();for(int i=0;i<s.pts.size();i++){PointF q=s.pts.get(i);if(i==0)ph.moveTo(q.x*out.getWidth(),q.y*out.getHeight());else ph.lineTo(q.x*out.getWidth(),q.y*out.getHeight());}c.drawPath(ph,pt);}}
String nm="CapturaLapiz_"+System.currentTimeMillis()+".png";ContentValues cv=new ContentValues();cv.put(MediaStore.MediaColumns.DISPLAY_NAME,nm);cv.put(MediaStore.MediaColumns.MIME_TYPE,"image/png");if(Build.VERSION.SDK_INT>=29)cv.put(MediaStore.MediaColumns.RELATIVE_PATH,"Pictures/CapturasLapiz");
Uri u=getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,cv);if(u!=null)try(OutputStream os=getContentResolver().openOutputStream(u)){out.compress(Bitmap.CompressFormat.PNG,100,os);}
out.recycle();Toast.makeText(this,"Guardada: "+nm,Toast.LENGTH_SHORT).show();closeEd();}catch(Exception e){Toast.makeText(this,"Error al guardar",Toast.LENGTH_SHORT).show();}}
private void closeEd(){try{if(baseImg!=null&&!baseImg.isRecycled())baseImg.recycle();}catch(Throwable t){}if(imgPath!=null)try{new File(imgPath).delete();}catch(Throwable t){}active=false;finish();}
@Override public void onBackPressed(){askClose();}}
