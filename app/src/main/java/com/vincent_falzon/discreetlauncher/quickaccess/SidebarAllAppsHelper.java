package com.vincent_falzon.discreetlauncher.quickaccess;
import android.app.*;import android.app.usage.*;import android.content.*;import android.content.pm.*;import android.graphics.*;import android.graphics.drawable.*;import android.os.Process;import android.provider.Settings;import android.util.TypedValue;import android.view.*;import android.widget.*;import androidx.preference.PreferenceManager;import com.vincent_falzon.discreetlauncher.*;import com.vincent_falzon.discreetlauncher.core.*;import com.vincent_falzon.discreetlauncher.core.Application;import com.vincent_falzon.discreetlauncher.storage.InternalFileTXT;import java.util.*;
public class SidebarAllAppsHelper{
static int cols=4,mode=0;static final HashSet<String> sel=new HashSet<>();
static int dp(Context c,int v){return Math.round(TypedValue.applyDimension(1,v,c.getResources().getDisplayMetrics()));}
public static void render(Context ctx,LinearLayout host,Runnable onClose,Runnable onBack){
sel.clear();host.removeAllViews();SharedPreferences pr=PreferenceManager.getDefaultSharedPreferences(ctx);
LinearLayout top=new LinearLayout(ctx);top.setGravity(16);top.setPadding(0,dp(ctx,26),0,dp(ctx,4));
TextView bk=btn(ctx,"<",0,v->onBack.run()),ct=new TextView(ctx),cl=btn(ctx,"X",0,v->onClose.run());
ct.setText("Columnas:");ct.setTextColor(-3355444);ct.setTextSize(11.5f);
Spinner sp=new Spinner(ctx);ArrayAdapter<String> ad=new ArrayAdapter<>(ctx,android.R.layout.simple_spinner_item,new String[]{"1","2","3","4","5"});ad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);sp.setAdapter(ad);sp.setSelection(cols-1);
top.addView(bk);top.addView(ct);top.addView(sp);top.addView(new View(ctx),new LinearLayout.LayoutParams(0,1,1f));top.addView(cl);host.addView(top);
LinearLayout sr=new LinearLayout(ctx),bot=new LinearLayout(ctx);bot.setOrientation(1);bot.setVisibility(8);
ScrollView sc=new ScrollView(ctx);sc.setLayoutParams(new LinearLayout.LayoutParams(-1,0,1f));GridLayout gr=new GridLayout(ctx);sc.addView(gr);
host.addView(sr);host.addView(sc);host.addView(bot);
Runnable rb=new Runnable(){public void run(){
sr.removeAllViews();sr.addView(pill(ctx,"A-Z",mode==0,v->{mode=0;run();}));sr.addView(pill(ctx,"Recientes",mode==1,v->{mode=1;run();}));sr.addView(pill(ctx,"Poco usadas",mode==2,v->{mode=2;chkU(ctx);run();}));
List<Application> apps=sort(ctx,mode);gr.removeAllViews();gr.setColumnCount(cols);
int ic=dp(ctx,Math.max(28,Math.min(52,pr.getInt(Constants.FLOATING_ICON_SIZE_DP,40)))),cw=ic+dp(ctx,16),pw=Math.min(ctx.getResources().getDisplayMetrics().widthPixels-dp(ctx,12),Math.max(dp(ctx,150),(cw*cols)+dp(ctx,16)));if(host.getLayoutParams() instanceof WindowManager.LayoutParams){WindowManager.LayoutParams wp=(WindowManager.LayoutParams)host.getLayoutParams();if(wp.width!=pw){wp.width=pw;((WindowManager)ctx.getSystemService(Context.WINDOW_SERVICE)).updateViewLayout(host,wp);}}
for(Application a:apps){
String c=a.getComponentInfo();boolean s=sel.contains(c);
LinearLayout cell=new LinearLayout(ctx);cell.setOrientation(1);cell.setGravity(1);cell.setPadding(2,dp(ctx,5),2,dp(ctx,5));GridLayout.LayoutParams gl=new GridLayout.LayoutParams();gl.width=cw;cell.setLayoutParams(gl);
FrameLayout bx=new FrameLayout(ctx);bx.setLayoutParams(new LinearLayout.LayoutParams(ic+dp(ctx,8),ic+dp(ctx,4)));
ImageView iv=new ImageView(ctx);FrameLayout.LayoutParams il=new FrameLayout.LayoutParams(ic,ic);il.gravity=17;iv.setLayoutParams(il);if(a.getIcon()!=null)iv.setImageDrawable(a.getIcon());bx.addView(iv);
if(s){TextView ck=new TextView(ctx);ck.setText("V");ck.setTextColor(-1);ck.setTextSize(9f);ck.setGravity(17);GradientDrawable g=new GradientDrawable();g.setColor(Color.rgb(45,125,210));g.setCornerRadius(16);g.setStroke(2,-1);ck.setBackground(g);FrameLayout.LayoutParams cl2=new FrameLayout.LayoutParams(dp(ctx,16),dp(ctx,16));cl2.gravity=53;ck.setLayoutParams(cl2);bx.addView(ck);}
cell.addView(bx);TextView tv=new TextView(ctx);tv.setText(a.getDisplayName());tv.setTextColor(-1);tv.setTextSize(10.5f);tv.setMaxLines(1);tv.setGravity(1);cell.addView(tv);
cell.setOnLongClickListener(v->{v.performHapticFeedback(0);if(sel.contains(c))sel.remove(c);else sel.add(c);run();return true;});
cell.setOnClickListener(v->{if(!sel.isEmpty()){if(sel.contains(c))sel.remove(c);else sel.add(c);run();return;}onClose.run();a.start(v);});
gr.addView(cell);}
bot.removeAllViews();bot.setVisibility(sel.isEmpty()?8:0);
if(!sel.isEmpty()){
LinearLayout r1=new LinearLayout(ctx),r2=new LinearLayout(ctx);
r1.addView(btn(ctx,"Favoritos ("+sel.size()+")",Color.rgb(45,125,210),v->{InternalFileTXT f=new InternalFileTXT(Constants.FILE_FAVORITES);for(Application x:apps)if(sel.contains(x.getComponentInfo())&&!f.isLineExisting(x.getComponentInfo()))f.writeLine(x.getComponentInfo());ActivityMain.updateFavorites(ctx);sel.clear();run();}));
r1.addView(btn(ctx,"Inicio ("+sel.size()+")",Color.rgb(46,160,67),v->{List<String> q=QuickLaunchHelper.getSavedComponents(pr);for(Application x:apps)if(sel.contains(x.getComponentInfo())&&!q.contains(x.getComponentInfo()))q.add(x.getComponentInfo());QuickLaunchHelper.saveComponents(pr,q);Utils.displayLongToast(ctx,"Enviado a inicio");sel.clear();run();}));
if(sel.size()==1)r2.addView(btn(ctx,"Info",Color.rgb(90,100,115),v->{for(Application x:apps)if(sel.contains(x.getComponentInfo())){onClose.run();x.showSettings(ctx);break;}}));
r2.addView(btn(ctx,"Desinstalar ("+sel.size()+")",Color.rgb(198,40,40),v->{ArrayList<String> pk=new ArrayList<>();for(Application x:apps)if(sel.contains(x.getComponentInfo())&&x.getApk()!=null&&!x.getApk().startsWith("discreetlauncher."))pk.add(x.getApk());sel.clear();onClose.run();if(!pk.isEmpty()){if(!CleanUninstallAccessibilityService.isServiceEnabled(ctx))ctx.startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));else CleanUninstallAccessibilityService.enqueuePackages(ctx,pk);}}));
bot.addView(r1);bot.addView(r2);}}};
sp.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> a,View v,int p2,long id){cols=p2+1;rb.run();}public void onNothingSelected(AdapterView<?> a){}});rb.run();}
static List<Application> sort(Context ctx,int md){ApplicationsList al=ActivityMain.getApplicationsList();if(al==null){al=new ApplicationsList();al.update(ctx);}List<Application> o=new ArrayList<>();for(Application a:al.getApplications(true))if(!(a instanceof Folder)&&!(a instanceof Search)&&!(a instanceof Shortcut))o.add(a);if(md==1){PackageManager pm=ctx.getPackageManager();Map<String,Long> m=new HashMap<>();for(Application a:o){try{m.put(a.getApk(),pm.getPackageInfo(a.getApk(),0).firstInstallTime);}catch(Exception e){m.put(a.getApk(),0L);}}Collections.sort(o,(a,b)->Long.compare(m.get(b.getApk()),m.get(a.getApk())));}else if(md==2){Map<String,Long> u=new HashMap<>();try{UsageStatsManager s=(UsageStatsManager)ctx.getSystemService(Context.USAGE_STATS_SERVICE);long n=System.currentTimeMillis();List<UsageStats> l=s.queryUsageStats(2,n-2592000000L,n);if(l!=null)for(UsageStats x:l)u.put(x.getPackageName(),x.getTotalTimeInForeground());}catch(Exception e){}Collections.sort(o,(a,b)->Long.compare(u.containsKey(a.getApk())?u.get(a.getApk()):0L,u.containsKey(b.getApk())?u.get(b.getApk()):0L));}else Collections.sort(o,(a,b)->a.getDisplayName().compareToIgnoreCase(b.getDisplayName()));return o;}
static void chkU(Context c){try{AppOpsManager a=(AppOpsManager)c.getSystemService(Context.APP_OPS_SERVICE);if(a.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,Process.myUid(),c.getPackageName())!=0)c.startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));}catch(Exception e){}}
static TextView pill(Context c,String t,boolean on,View.OnClickListener l){TextView v=btn(c,t,on?Color.rgb(45,125,210):Color.rgb(50,55,65),l);v.setTextSize(10.5f);return v;}
static TextView btn(Context c,String t,int col,View.OnClickListener l){TextView v=new TextView(c);v.setText(t);v.setTextColor(-1);v.setTextSize(11f);v.setGravity(17);v.setPadding(dp(c,5),dp(c,6),dp(c,5),dp(c,6));if(col!=0){GradientDrawable g=new GradientDrawable();g.setCornerRadius(14);g.setColor(col);v.setBackground(g);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1f);lp.setMarginEnd(3);v.setLayoutParams(lp);}v.setOnClickListener(l);return v;}
}
