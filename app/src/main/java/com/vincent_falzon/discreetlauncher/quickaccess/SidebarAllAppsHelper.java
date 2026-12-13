package com.vincent_falzon.discreetlauncher.quickaccess ;
import android.app.* ;
import android.app.usage.* ;
import android.content.* ;
import android.content.pm.* ;
import android.graphics.* ;
import android.graphics.drawable.* ;
import android.os.Process ;
import android.provider.Settings ;
import android.text.* ;
import android.util.TypedValue ;
import android.view.* ;
import android.widget.* ;
import androidx.preference.PreferenceManager ;
import com.vincent_falzon.discreetlauncher.* ;
import com.vincent_falzon.discreetlauncher.core.* ;
import com.vincent_falzon.discreetlauncher.storage.InternalFileTXT ;
import java.util.* ;
public class SidebarAllAppsHelper {
private static int cols = 4 ;
private static int sortMode = 0 ;
private static final HashSet<String> selected = new HashSet<>() ;
private static int dp(Context c,int v){return Math.round(TypedValue.applyDimension(1,v,c.getResources().getDisplayMetrics()));}
public static void render(final Context ctx,final LinearLayout host,final Runnable onClose,final Runnable onBack){
selected.clear();host.removeAllViews();
final SharedPreferences prefs=PreferenceManager.getDefaultSharedPreferences(ctx);
LinearLayout top=new LinearLayout(ctx);top.setGravity(16);
TextView bk=new TextView(ctx);bk.setText("<");bk.setTextColor(-1);bk.setTextSize(17);bk.setPadding(dp(ctx,6),2,dp(ctx,8),2);
bk.setOnClickListener(v->onBack.run());top.addView(bk);
final SharedPreferences prefs=PreferenceManager.getDefaultSharedPreferences(ctx);
LinearLayout top=new LinearLayout(ctx);top.setGravity(16);
TextView bk=new TextView(ctx);bk.setText("<");bk.setTextColor(-1);bk.setTextSize(17);bk.setPadding(dp(ctx,6),2,dp(ctx,8),2);
bk.setOnClickListener(v->onBack.run());top.addView(bk);
TextView ct=new TextView(ctx);ct.setText("Columnas:");ct.setTextColor(-3355444);ct.setTextSize(11.5f);top.addView(ct);
final Spinner sp=new Spinner(ctx);ArrayAdapter<String> ad=new ArrayAdapter<>(ctx,android.R.layout.simple_spinner_item,new String[]{"1","2","3","4","5"});
ad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
sp.setAdapter(ad);sp.setSelection(cols-1);top.addView(sp);
top.addView(new View(ctx),new LinearLayout.LayoutParams(0,1,1f));
TextView cl=new TextView(ctx);cl.setText("X");cl.setTextColor(-1);cl.setTextSize(15);cl.setPadding(dp(ctx,6),2,dp(ctx,6),2);
cl.setOnClickListener(v->onClose.run());top.addView(cl);host.addView(top);
LinearLayout sr=new LinearLayout(ctx);sr.setPadding(2,4,2,6);
final TextView bAz=mkPill(ctx,"A-Z"),bRc=mkPill(ctx,"Recientes"),bRr=mkPill(ctx,"Poco usadas");
sr.addView(bAz);sr.addView(bRc);sr.addView(bRr);host.addView(sr);
final ScrollView sc=new ScrollView(ctx);sc.setLayoutParams(new LinearLayout.LayoutParams(-1,0,1f));
final GridLayout grid=new GridLayout(ctx);sc.addView(grid);host.addView(sc);
final LinearLayout bot=new LinearLayout(ctx);bot.setOrientation(1);bot.setPadding(dp(ctx,4),dp(ctx,6),dp(ctx,4),dp(ctx,4));
GradientDrawable bg=new GradientDrawable();bg.setColor(Color.rgb(34,38,46));bg.setCornerRadius(dp(ctx,10));
bot.setBackground(bg);bot.setVisibility(8);host.addView(bot);
final Runnable rb=new Runnable(){@Override public void run(){
stylePill(bAz,sortMode==0);stylePill(bRc,sortMode==1);stylePill(bRr,sortMode==2);
List<Application> apps=getSorted(ctx,sortMode);grid.removeAllViews();grid.setColumnCount(cols);
int pw=dp(ctx,Math.max(200,prefs.getInt(Constants.FLOATING_PANEL_WIDTH_DP,250)));
int cw=Math.max(dp(ctx,40),(pw-dp(ctx,14))/cols),ic=Math.max(dp(ctx,24),Math.min(dp(ctx,46),cw-dp(ctx,10)));
for(final Application app:apps){
final String cmp=app.getComponentInfo();final boolean sel=selected.contains(cmp);
LinearLayout cell=new LinearLayout(ctx);cell.setOrientation(1);cell.setGravity(1);
cell.setPadding(2,dp(ctx,5),2,dp(ctx,5));GridLayout.LayoutParams gl=new GridLayout.LayoutParams();gl.width=cw;cell.setLayoutParams(gl);
FrameLayout bx=new FrameLayout(ctx);bx.setLayoutParams(new LinearLayout.LayoutParams(ic+dp(ctx,8),ic+dp(ctx,4)));
ImageView iv=new ImageView(ctx);FrameLayout.LayoutParams il=new FrameLayout.LayoutParams(ic,ic);il.gravity=17;
cell.setPadding(2,dp(ctx,5),2,dp(ctx,5));GridLayout.LayoutParams gl=new GridLayout.LayoutParams();gl.width=cw;cell.setLayoutParams(gl);
FrameLayout bx=new FrameLayout(ctx);bx.setLayoutParams(new LinearLayout.LayoutParams(ic+dp(ctx,8),ic+dp(ctx,4)));
ImageView iv=new ImageView(ctx);FrameLayout.LayoutParams il=new FrameLayout.LayoutParams(ic,ic);il.gravity=17;
iv.setLayoutParams(il);Drawable d=app.getIcon();if(d!=null)iv.setImageDrawable(d);bx.addView(iv);
if(sel){TextView ck=new TextView(ctx);ck.setText("V");ck.setTextColor(-1);ck.setTextSize(9f);ck.setGravity(17);
GradientDrawable cb=new GradientDrawable();cb.setColor(Color.rgb(45,125,210));cb.setCornerRadius(dp(ctx,9));
cb.setStroke(2,-1);ck.setBackground(cb);FrameLayout.LayoutParams cl2=new FrameLayout.LayoutParams(dp(ctx,16),dp(ctx,16));cl2.gravity=53;ck.setLayoutParams(cl2);bx.addView(ck);}
cell.addView(bx);TextView tv=new TextView(ctx);tv.setText(app.getDisplayName());tv.setTextColor(-1);tv.setTextSize(10.5f);tv.setMaxLines(1);tv.setGravity(1);cell.addView(tv);
cell.setOnLongClickListener(v->{v.performHapticFeedback(0);if(selected.contains(cmp))selected.remove(cmp);else selected.add(cmp);run();return true;});
cell.setOnClickListener(v->{if(!selected.isEmpty()){if(selected.contains(cmp))selected.remove(cmp);else selected.add(cmp);run();return;}onClose.run();app.start(v);});
grid.addView(cell);}updBar(ctx,prefs,bot,apps,onClose,this);}};
sp.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){@Override public void onItemSelected(AdapterView<?> a,View v,int pos,long id){cols=pos+1;rb.run();}@Override public void onNothingSelected(AdapterView<?> a){}});
bAz.setOnClickListener(v->{sortMode=0;rb.run();});bRc.setOnClickListener(v->{sortMode=1;rb.run();});
bRr.setOnClickListener(v->{sortMode=2;chkUsage(ctx);rb.run();});rb.run();}
private static void updBar(final Context ctx,final SharedPreferences prefs,LinearLayout bar,final List<Application> apps,final Runnable onClose,final Runnable ref){
bar.removeAllViews();if(selected.isEmpty()){bar.setVisibility(8);return;}bar.setVisibility(0);
LinearLayout r1=new LinearLayout(ctx);
TextView bf=mkAct(ctx,"Favoritos ("+selected.size()+")",Color.rgb(45,125,210));
bf.setOnClickListener(v->{InternalFileTXT f=new InternalFileTXT(Constants.FILE_FAVORITES);for(Application a:apps)if(selected.contains(a.getComponentInfo())&&!f.isLineExisting(a.getComponentInfo()))f.writeLine(a.getComponentInfo());ActivityMain.updateFavorites(ctx);selected.clear();ref.run();});
TextView bh=mkAct(ctx,"Inicio ("+selected.size()+")",Color.rgb(46,160,67));
bh.setOnClickListener(v->{List<String> q=QuickLaunchHelper.getSavedComponents(prefs);for(Application a:apps)if(selected.contains(a.getComponentInfo())&&!q.contains(a.getComponentInfo()))q.add(a.getComponentInfo());QuickLaunchHelper.saveComponents(prefs,q);Utils.displayLongToast(ctx,"Enviado a inicio");selected.clear();ref.run();});
r1.addView(bf);r1.addView(bh);bar.addView(r1);LinearLayout r2=new LinearLayout(ctx);r2.setPadding(0,dp(ctx,4),0,0);
if(selected.size()==1){TextView bi=mkAct(ctx,"Info",Color.rgb(90,100,115));bi.setOnClickListener(v->{for(Application a:apps)if(selected.contains(a.getComponentInfo())){onClose.run();a.showSettings(ctx);break;}});r2.addView(bi);}
TextView bd=mkAct(ctx,"Desinstalar ("+selected.size()+")",Color.rgb(198,40,40));
bd.setOnClickListener(v->{ArrayList<String> pk=new ArrayList<>();for(Application a:apps)if(selected.contains(a.getComponentInfo())&&a.getApk()!=null&&!a.getApk().startsWith("discreetlauncher."))pk.add(a.getApk());selected.clear();onClose.run();
if(!pk.isEmpty()){if(!CleanUninstallAccessibilityService.isServiceEnabled(ctx)){Utils.displayLongToast(ctx,"Activa Accesibilidad");ctx.startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));}else CleanUninstallAccessibilityService.enqueuePackages(ctx,pk);}});r2.addView(bd);bar.addView(r2);}
private static List<Application> getSorted(Context ctx,int md){
ApplicationsList al=ActivityMain.getApplicationsList();if(al==null){al=new ApplicationsList();al.update(ctx);}
List<Application> out=new ArrayList<>();for(Application a:al.getApplications(true))if(!(a instanceof Folder)&&!(a instanceof Search)&&!(a instanceof Shortcut))out.add(a);
if(md==1){PackageManager pm=ctx.getPackageManager();Map<String,Long> m=new HashMap<>();for(Application a:out){try{m.put(a.getApk(),pm.getPackageInfo(a.getApk(),0).firstInstallTime);}catch(Exception e){m.put(a.getApk(),0L);}}Collections.sort(out,(a,b)->Long.compare(m.get(b.getApk()),m.get(a.getApk())));}
else if(md==2){Map<String,Long> u=getUsageMap(ctx);Collections.sort(out,(a,b)->Long.compare(u.containsKey(a.getApk())?u.get(a.getApk()):0L,u.containsKey(b.getApk())?u.get(b.getApk()):0L));}else Collections.sort(out,(a,b)->a.getDisplayName().compareToIgnoreCase(b.getDisplayName()));return out;}
else if(md==2){Map<String,Long> u=getUsageMap(ctx);Collections.sort(out,(a,b)->Long.compare(u.containsKey(a.getApk())?u.get(a.getApk()):0L,u.containsKey(b.getApk())?u.get(b.getApk()):0L));}else Collections.sort(out,(a,b)->a.getDisplayName().compareToIgnoreCase(b.getDisplayName()));return out;}
private static Map<String,Long> getUsageMap(Context ctx){Map<String,Long> m=new HashMap<>();try{UsageStatsManager u=(UsageStatsManager)ctx.getSystemService(Context.USAGE_STATS_SERVICE);long n=System.currentTimeMillis();List<UsageStats> l=u.queryUsageStats(2,n-2592000000L,n);if(l!=null)for(UsageStats s:l)m.put(s.getPackageName(),s.getTotalTimeInForeground());}catch(Exception e){}return m;}
private static void chkUsage(Context ctx){try{AppOpsManager a=(AppOpsManager)ctx.getSystemService(Context.APP_OPS_SERVICE);if(a.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,Process.myUid(),ctx.getPackageName())!=0)ctx.startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));}catch(Exception e){}}
private static TextView mkPill(Context c,String t){TextView v=new TextView(c);v.setText(t);v.setTextSize(10.5f);v.setGravity(17);v.setPadding(4,dp(c,5),4,dp(c,5));LinearLayout.LayoutParams l=new LinearLayout.LayoutParams(0,-2,1f);l.setMarginEnd(3);v.setLayoutParams(l);return v;}
private static void stylePill(TextView v,boolean o){GradientDrawable g=new GradientDrawable();g.setCornerRadius(16);g.setColor(o?Color.rgb(45,125,210):Color.rgb(50,55,65));v.setTextColor(o?-1:-3355444);v.setBackground(g);}
private static TextView mkAct(Context c,String t,int col){TextView v=new TextView(c);v.setText(t);v.setTextColor(-1);v.setTextSize(11f);v.setGravity(17);v.setPadding(4,dp(c,7),4,dp(c,7));GradientDrawable g=new GradientDrawable();g.setCornerRadius(16);g.setColor(col);v.setBackground(g);LinearLayout.LayoutParams l=new LinearLayout.LayoutParams(0,-2,1f);l.setMarginEnd(3);v.setLayoutParams(l);return v;}}
