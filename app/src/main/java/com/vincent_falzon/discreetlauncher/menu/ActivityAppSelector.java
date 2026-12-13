package com.vincent_falzon.discreetlauncher.menu ;

import android.content.Intent ;
import android.graphics.Color ;
import android.graphics.Typeface ;
import android.graphics.drawable.Drawable ;
import android.graphics.drawable.GradientDrawable ;
import android.os.Bundle ;
import android.provider.Settings ;
import android.text.Editable ;
import android.text.TextWatcher ;
import android.util.TypedValue ;
import android.view.Gravity ;
import android.view.View ;
import android.view.ViewGroup ;
import android.widget.BaseAdapter ;
import android.widget.CheckBox ;
import android.widget.EditText ;
import android.widget.ImageView ;
import android.widget.LinearLayout ;
import android.widget.GridView ;
import android.widget.TextView ;
import android.widget.Toast ;
import androidx.appcompat.app.AlertDialog ;
import androidx.appcompat.app.AppCompatActivity ;
import com.vincent_falzon.discreetlauncher.ActivityMain ;
import com.vincent_falzon.discreetlauncher.Constants ;
import com.vincent_falzon.discreetlauncher.R ;
import com.vincent_falzon.discreetlauncher.Utils ;
import com.vincent_falzon.discreetlauncher.core.Application ;
import com.vincent_falzon.discreetlauncher.core.ApplicationsList ;
import com.vincent_falzon.discreetlauncher.core.Folder ;
import com.vincent_falzon.discreetlauncher.core.Search ;
import com.vincent_falzon.discreetlauncher.core.Shortcut ;
import com.vincent_falzon.discreetlauncher.quickaccess.CleanUninstallAccessibilityService ;
import com.vincent_falzon.discreetlauncher.quickaccess.FloatingHandleService ;
import com.vincent_falzon.discreetlauncher.storage.InternalFileTXT ;
import java.util.ArrayList ;
import java.util.HashSet ;

public class ActivityAppSelector extends AppCompatActivity
{
private final ArrayList<Application> allApps = new ArrayList<>() ;
private final ArrayList<Application> filteredApps = new ArrayList<>() ;
private final HashSet<String> selectedComponents = new HashSet<>() ;
private AppSelectorAdapter adapter ;
private int numCols = 3 ;
private TextView btnUninstall ;
private TextView btnAddFavorites ;

private int dp(int v)
{
return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics())) ;
}

@Override
protected void onCreate(Bundle savedInstanceState)
{
super.onCreate(savedInstanceState) ;
setTitle(R.string.menu_add_favorites_list) ;

LinearLayout root = new LinearLayout(this) ;
root.setOrientation(LinearLayout.VERTICAL) ;
root.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)) ;

EditText searchBox = new EditText(this) ;
searchBox.setHint(android.R.string.search_go) ;
searchBox.setSingleLine(true) ;
searchBox.setPadding(dp(14), dp(12), dp(14), dp(12)) ;
LinearLayout topBar=new LinearLayout(this);topBar.setGravity(Gravity.CENTER_VERTICAL);searchBox.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1f));topBar.addView(searchBox);TextView ct=new TextView(this);ct.setText("Cols:");topBar.addView(ct);android.widget.Spinner sp=new android.widget.Spinner(this);sp.setAdapter(new android.widget.ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"1","2","3","4","5"}));sp.setSelection(2);topBar.addView(sp);root.addView(topBar);

GridView listView = new GridView(this) ;
listView.setNumColumns(3) ;
listView.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)) ;
root.addView(listView) ;

LinearLayout bottomBar = new LinearLayout(this) ;
bottomBar.setOrientation(LinearLayout.HORIZONTAL) ;
bottomBar.setPadding(dp(10), dp(10), dp(10), dp(10)) ;
bottomBar.setBackgroundColor(Color.rgb(24, 26, 31)) ;

btnUninstall = buildActionButton(Color.rgb(198, 40, 40)) ;
btnAddFavorites = buildActionButton(Color.rgb(45, 125, 210)) ;
btnAddFavorites.setText(R.string.menu_add_favorites_list) ;

LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f) ;
lp1.setMarginEnd(dp(8)) ;
LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f) ;
bottomBar.addView(btnUninstall, lp1) ;
bottomBar.addView(btnAddFavorites, lp2) ;
root.addView(bottomBar) ;

setContentView(root) ;

loadApplications() ;
adapter = new AppSelectorAdapter() ;
listView.setAdapter(adapter) ;
sp.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onItemSelected(android.widget.AdapterView<?> a2,View v,int pos,long id){numCols=pos+1;listView.setNumColumns(numCols);adapter.notifyDataSetChanged();}public void onNothingSelected(android.widget.AdapterView<?> a2){}});
updateBottomButtons() ;

searchBox.addTextChangedListener(new TextWatcher()
{
@Override public void beforeTextChanged(CharSequence s, int st, int c, int a) { }
@Override public void afterTextChanged(Editable s) { }
@Override
public void onTextChanged(CharSequence s, int start, int before, int count)
{
filterList(s.toString()) ;
}
}) ;

btnAddFavorites.setOnClickListener(v -> applyFavoritesSelection()) ;
btnUninstall.setOnClickListener(v -> triggerCleanUninstallSelected()) ;
}

private TextView buildActionButton(int color)
{
TextView tv = new TextView(this) ;
tv.setTextColor(Color.WHITE) ;
tv.setTextSize(13.5f) ;
tv.setTypeface(null, Typeface.BOLD) ;
tv.setGravity(Gravity.CENTER) ;
tv.setPadding(dp(8), dp(12), dp(8), dp(12)) ;
GradientDrawable bg = new GradientDrawable() ;
bg.setCornerRadius(dp(10)) ;
bg.setColor(color) ;
tv.setBackground(bg) ;
return tv ;
}

private void loadApplications()
{
allApps.clear() ;
selectedComponents.clear() ;
ApplicationsList list = ActivityMain.getApplicationsList() ;
if(list == null)
{
list = new ApplicationsList() ;
list.update(this) ;
}
InternalFileTXT favFile = new InternalFileTXT(Constants.FILE_FAVORITES) ;
for(Application app : list.getApplications(true))
{
if(app instanceof Folder || app instanceof Search || app instanceof Shortcut) continue ;
allApps.add(app) ;
if(favFile.isLineExisting(app.getComponentInfo())) selectedComponents.add(app.getComponentInfo()) ;
}
filteredApps.clear() ;
filteredApps.addAll(allApps) ;
}

private void filterList(String query)
{
String q = query.toLowerCase().trim() ;
filteredApps.clear() ;
for(Application app : allApps)
{
if(q.isEmpty() || app.getDisplayName().toLowerCase().contains(q)) filteredApps.add(app) ;
}
adapter.notifyDataSetChanged() ;
}

private void updateBottomButtons()
{
btnUninstall.setText(getString(R.string.uninstall_selected_count, selectedComponents.size())) ;
}

private void applyFavoritesSelection()
{
InternalFileTXT favFile = new InternalFileTXT(Constants.FILE_FAVORITES) ;
favFile.remove() ;
for(Application app : allApps)
{
if(selectedComponents.contains(app.getComponentInfo())) favFile.writeLine(app.getComponentInfo()) ;
}
ActivityMain.updateFavorites(this) ;
FloatingHandleService.syncServiceState(this) ;
Toast.makeText(this, R.string.menu_add_favorites_list, Toast.LENGTH_SHORT).show() ;
finish() ;
}

private void triggerCleanUninstallSelected()
{
ArrayList<String> packages = new ArrayList<>() ;
for(Application app : allApps)
{
if(selectedComponents.contains(app.getComponentInfo()))
{
String pkg = app.getApk() ;
if(pkg != null && !pkg.isEmpty() && !packages.contains(pkg)) packages.add(pkg) ;
}
}
if(packages.isEmpty()) return ;

if(!CleanUninstallAccessibilityService.isServiceEnabled(this))
{
Toast.makeText(this, R.string.accessibility_required_msg, Toast.LENGTH_LONG).show() ;
startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) ;
return ;
}
CleanUninstallAccessibilityService.enqueuePackages(this, packages) ;
}

private void showAppLongClickMenu(View anchor, Application app)
{
selectedComponents.add(app.getComponentInfo()) ;
adapter.notifyDataSetChanged() ;
updateBottomButtons() ;

CharSequence[] options = {
getString(R.string.action_open_app),
getString(R.string.action_app_info),
getString(R.string.action_clean_uninstall)
} ;

new AlertDialog.Builder(this)
.setTitle(app.getDisplayName())
.setItems(options, (dialog, which) -> {
if(which == 0)
{
if(!app.start(anchor)) Utils.displayLongToast(this, getString(R.string.error_app_not_found, app.getDisplayName())) ;
}
else if(which == 1)
{
app.showSettings(this) ;
}
else if(which == 2)
{
triggerCleanUninstallSelected() ;
}
})
.show() ;
}

private class AppSelectorAdapter extends BaseAdapter
{
@Override public int getCount() { return filteredApps.size() ; }
@Override public Object getItem(int position) { return filteredApps.get(position) ; }
@Override public long getItemId(int position) { return position ; }

@Override
public View getView(int position, View convertView, ViewGroup parent)
{
Application app = filteredApps.get(position) ;
LinearLayout row=new LinearLayout(ActivityAppSelector.this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(4),dp(6),dp(2),dp(6));LinearLayout left=new LinearLayout(ActivityAppSelector.this);left.setOrientation(1);left.setGravity(1);left.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1f));int ic=dp(numCols>=4?32:40);ImageView icon=new ImageView(ActivityAppSelector.this);if(app.getIcon()!=null)icon.setImageDrawable(app.getIcon());left.addView(icon,new LinearLayout.LayoutParams(ic,ic));TextView label=new TextView(ActivityAppSelector.this);label.setText(app.getDisplayName());label.setTextSize(numCols>=4?10.5f:12f);label.setGravity(1);label.setMaxLines(1);label.setEllipsize(android.text.TextUtils.TruncateAt.END);left.addView(label);row.addView(left);CheckBox checkBox=new CheckBox(ActivityAppSelector.this);checkBox.setChecked(selectedComponents.contains(app.getComponentInfo()));checkBox.setFocusable(false);checkBox.setClickable(false);row.addView(checkBox);
row.setOnClickListener(v -> {
String info = app.getComponentInfo() ;
if(selectedComponents.contains(info)) selectedComponents.remove(info) ;
else selectedComponents.add(info) ;
notifyDataSetChanged() ;
updateBottomButtons() ;
}) ;

row.setOnLongClickListener(v -> {
showAppLongClickMenu(v, app) ;
return true ;
}) ;

return row ;
}
}
}
