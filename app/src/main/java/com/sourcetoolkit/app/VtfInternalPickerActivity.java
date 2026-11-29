package com.sourcetoolkit.app;
import android.app.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;

public class VtfInternalPickerActivity extends Activity {
 final int BG=0xFF0B0E10,SURFACE=0xFF12171B,TEXT=0xFFE6EAED,MUTED=0xFF9AA5AD,BLUE=0xFF2D9CFF;
 File root,current;LinearLayout list;TextView pathLabel;Set<String> selected=new LinkedHashSet<>();
 int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
 TextView text(String s,int z,int c){TextView t=new TextView(this);t.setText(s);t.setTextSize(z);t.setTextColor(c);return t;}
 Button button(String s){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextColor(TEXT);b.setTextSize(12);b.setBackgroundColor(0xFF1B2227);return b;}
 @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);
  if(Build.VERSION.SDK_INT>=23&&checkSelfPermission(android.Manifest.permission.READ_EXTERNAL_STORAGE)!=android.content.pm.PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{android.Manifest.permission.READ_EXTERNAL_STORAGE},10);return;}
  init();
 }
 @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==10&&g.length>0&&g[0]==android.content.pm.PackageManager.PERMISSION_GRANTED)init();else{Toast.makeText(this,"需要存储读取权限才能浏览 /sdcard",Toast.LENGTH_LONG).show();setResult(RESULT_CANCELED);finish();}}
 void init(){
  root=android.os.Environment.getExternalStorageDirectory();current=root;
  LinearLayout base=new LinearLayout(this);base.setOrientation(1);base.setPadding(dp(16),dp(14),dp(16),dp(12));base.setBackgroundColor(BG);setContentView(base);
  base.addView(text("选择图片 · 内部存储",19,TEXT));pathLabel=text("/sdcard",11,MUTED);LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(-1,-2);pp.topMargin=dp(7);base.addView(pathLabel,pp);
  LinearLayout nav=new LinearLayout(this);Button up=button("上一级"),done=button("完成选择");nav.addView(up,new LinearLayout.LayoutParams(0,dp(44),1));LinearLayout.LayoutParams dp1=new LinearLayout.LayoutParams(0,dp(44),1);dp1.leftMargin=dp(8);nav.addView(done,dp1);LinearLayout.LayoutParams np=new LinearLayout.LayoutParams(-1,-2);np.topMargin=dp(10);base.addView(nav,np);
  up.setOnClickListener(v->{File p=current.getParentFile();if(p!=null&&p.getAbsolutePath().startsWith(root.getAbsolutePath())){current=p;render();}});
  done.setOnClickListener(v->{if(selected.isEmpty()){Toast.makeText(this,"请至少选择一张图片",Toast.LENGTH_SHORT).show();return;}Intent out=new Intent();out.putStringArrayListExtra("selected_uris",new ArrayList<>(selected));setResult(RESULT_OK,out);finish();});
  ScrollView sc=new ScrollView(this);list=new LinearLayout(this);list.setOrientation(1);sc.addView(list);base.addView(sc,new LinearLayout.LayoutParams(-1,0,1));render();
 }
 boolean image(File f){String n=f.getName().toLowerCase(Locale.ROOT);return n.endsWith(".png")||n.endsWith(".jpg")||n.endsWith(".jpeg")||n.endsWith(".bmp")||n.endsWith(".tga");}
 void render(){
  pathLabel.setText("/sdcard"+current.getAbsolutePath().substring(root.getAbsolutePath().length()));list.removeAllViews();
  File[] files=current.listFiles();if(files==null){list.addView(text("无法读取此目录",12,MUTED));return;}
  Arrays.sort(files,(a,b)->{if(a.isDirectory()!=b.isDirectory())return a.isDirectory()?-1:1;return a.getName().compareToIgnoreCase(b.getName());});
  for(File f:files){if(!f.isDirectory()&&!image(f))continue;LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(9),dp(9),dp(8),dp(9));row.setBackgroundColor(SURFACE);
   TextView name=text((f.isDirectory()?"📁  ":"🖼  ")+f.getName(),13,TEXT);row.addView(name,new LinearLayout.LayoutParams(0,-2,1));
   if(!f.isDirectory()){CheckBox cb=new CheckBox(this);cb.setButtonTintList(android.content.res.ColorStateList.valueOf(BLUE));String uri=android.net.Uri.fromFile(f).toString();cb.setChecked(selected.contains(uri));cb.setOnCheckedChangeListener((v,on)->{if(on)selected.add(uri);else selected.remove(uri);});row.addView(cb);}
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(1);list.addView(row,lp);
   row.setOnClickListener(v->{if(f.isDirectory()){current=f;render();}else{String uri=android.net.Uri.fromFile(f).toString();if(selected.contains(uri))selected.remove(uri);else selected.add(uri);render();}});
  }
  if(list.getChildCount()==0)list.addView(text("此目录没有图片文件",12,MUTED));
 }
}
