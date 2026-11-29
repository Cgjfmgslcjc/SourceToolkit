package com.sourcetoolkit.app;

import android.app.*;
import android.content.*;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import androidx.documentfile.provider.DocumentFile;
import org.json.JSONObject;
import java.io.*;
import java.util.*;

public class NewModActivity extends Activity {
    private final int BG=0xFF0B0E10,SURFACE=0xFF12171B,LINE=0xFF26313A,TEXT=0xFFE6EAED,MUTED=0xFF9AA5AD,BLUE=0xFF2D9CFF;
    private EditText modName,description,author,version;
    private LinearLayout fileList,templateList;
    private TextView pathLabel,templateCount;
    private File workspace;
    private String currentPath="";
    private int templateTotal=0;

    private int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+0.5f);}
    private TextView label(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);return t;}
    private Button button(String s,boolean primary){Button b=new Button(this);b.setText(s);b.setTextSize(12);b.setAllCaps(false);b.setTextColor(primary?BG:TEXT);b.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));b.setBackgroundColor(primary?BLUE:SURFACE);return b;}
    private void line(LinearLayout p){View v=new View(this);v.setBackgroundColor(LINE);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(1));lp.topMargin=dp(10);lp.bottomMargin=dp(10);p.addView(v,lp);}
    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}

    @Override public void onCreate(Bundle b){
        super.onCreate(b);getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);
        workspace=new File(getCacheDir(),"new_mod_"+System.currentTimeMillis());
        if(!workspace.mkdirs()){toast("无法创建临时工作目录");finish();return;}
        new File(workspace,"lua/autorun").mkdirs();
        new File(workspace,"lua/autorun_client").mkdirs();
        new File(workspace,"lua/autorun_server").mkdirs();
        new File(workspace,"lua/autorun_shared").mkdirs();
        render();
    }

    private void render(){
        LinearLayout page=new LinearLayout(this);page.setOrientation(1);page.setBackgroundColor(BG);page.setPadding(dp(16),dp(12),dp(16),dp(10));setContentView(page);
        LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);
        Button back=button("‹ 返回",false);top.addView(back,new LinearLayout.LayoutParams(dp(84),dp(42)));back.setOnClickListener(v->confirmExit());
        LinearLayout heading=new LinearLayout(this);heading.setOrientation(1);heading.setPadding(dp(10),0,0,0);
        TextView title=label("创建新模组",20,TEXT);title.setTypeface(Typeface.DEFAULT_BOLD);heading.addView(title);heading.addView(label("NEW ADDON WORKSPACE",9,BLUE));
        top.addView(heading,new LinearLayout.LayoutParams(0,-2,1));
        Button ai=button("AI 助手",false);top.addView(ai,new LinearLayout.LayoutParams(dp(82),dp(42)));
        ai.setText("AI 整个模组");
        ai.setOnClickListener(v->{
            String context="{\"modName\":\""+modName.getText().toString().trim()+"\",\"description\":\""+description.getText().toString().trim()+"\",\"author\":\""+author.getText().toString().trim()+"\",\"version\":\""+version.getText().toString().trim()+"\"}";
            AiModAssistantDialog.show(this,modName.getText().toString().trim().isEmpty()?"新模组":modName.getText().toString().trim(),context,files->{
                java.util.Iterator<String> it=files.keys();
                while(it.hasNext()){
                    String rel=it.next();String body=files.getString(rel);
                    saveAiGeneratedFile(rel,body);
                }
                File metaFile=new File(workspace,"addon.json");
                if(metaFile.isFile())try(FileInputStream in=new FileInputStream(metaFile);ByteArrayOutputStream out=new ByteArrayOutputStream()){
                    byte[] buf=new byte[4096];int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);
                    JSONObject meta=new JSONObject(out.toString("UTF-8"));
                    if(modName.getText().toString().trim().isEmpty())modName.setText(meta.optString("title",meta.optString("name","AI Generated Addon")));
                    if(description.getText().toString().trim().isEmpty())description.setText(meta.optString("description",""));
                    if(author.getText().toString().trim().isEmpty())author.setText(meta.optString("author",""));
                    version.setText(String.valueOf(meta.optInt("version",1)));
                }catch(Exception ignored){}
                loadFiles();toast("AI 已生成/修改整个模组；检查信息后点击创建保存");
            });
        });
        page.addView(top);

        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(false);LinearLayout content=new LinearLayout(this);content.setOrientation(1);content.setPadding(0,dp(12),0,dp(12));scroll.addView(content);page.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));

        sectionTitle(content,"01  模组信息","先填写基本资料，之后仍可修改 addon.json");
        modName=field(content,"模组名称（必填）","例如：My First Addon",InputType.TYPE_CLASS_TEXT);
        description=field(content,"模组描述","简单介绍这个模组",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        description.setMinLines(2);
        author=field(content,"作者","作者名称",InputType.TYPE_CLASS_TEXT);
        version=field(content,"版本号","1",InputType.TYPE_CLASS_NUMBER);version.setText("1");

        line(content);
        sectionTitle(content,"02  模板","选择模板并填写少量信息，自动生成可继续编辑的 Lua 文件");
        LinearLayout templateButtons=new LinearLayout(this);templateButtons.setOrientation(LinearLayout.HORIZONTAL);
        Button npc=button("＋ NPC 模板",false),weapon=button("＋ 武器模板",false),entity=button("＋ 实体模板",false);
        templateButtons.addView(npc,new LinearLayout.LayoutParams(0,dp(46),1));
        LinearLayout.LayoutParams wp=new LinearLayout.LayoutParams(0,dp(46),1);wp.leftMargin=dp(5);templateButtons.addView(weapon,wp);
        LinearLayout.LayoutParams ep=new LinearLayout.LayoutParams(0,dp(46),1);ep.leftMargin=dp(5);templateButtons.addView(entity,ep);
        content.addView(templateButtons);
        npc.setOnClickListener(v->templateDialog("npc"));weapon.setOnClickListener(v->templateDialog("weapon"));entity.setOnClickListener(v->templateDialog("entity"));
        templateCount=label("尚未添加模板",10,MUTED);templateCount.setPadding(dp(3),dp(8),0,dp(2));content.addView(templateCount);
        templateList=new LinearLayout(this);templateList.setOrientation(1);content.addView(templateList);

        line(content);
        sectionTitle(content,"03  文件管理","浏览当前工作区；可创建目录和文件，也可直接编辑文本");
        LinearLayout fileActions=new LinearLayout(this);
        Button newFolder=button("新建文件夹",false),newFile=button("新建文件",false),up=button("上级目录",false);
        fileActions.addView(newFolder,new LinearLayout.LayoutParams(0,dp(42),1));
        LinearLayout.LayoutParams fLP=new LinearLayout.LayoutParams(0,dp(42),1);fLP.leftMargin=dp(5);fileActions.addView(newFile,fLP);
        LinearLayout.LayoutParams uLP=new LinearLayout.LayoutParams(0,dp(42),1);uLP.leftMargin=dp(5);fileActions.addView(up,uLP);
        content.addView(fileActions);
        newFolder.setOnClickListener(v->createFile(true));newFile.setOnClickListener(v->createFile(false));up.setOnClickListener(v->goUp());
        pathLabel=label("/",10,MUTED);pathLabel.setPadding(dp(3),dp(8),0,dp(5));content.addView(pathLabel);
        fileList=new LinearLayout(this);fileList.setOrientation(1);content.addView(fileList);
        loadFiles();

        Button finish=button("创建模组并保存到 addons",true);page.addView(finish,new LinearLayout.LayoutParams(-1,dp(50)));
        finish.setOnClickListener(v->saveMod());
    }

    private void sectionTitle(LinearLayout parent,String title,String sub){
        TextView h=label(title,15,TEXT);h.setTypeface(Typeface.DEFAULT_BOLD);parent.addView(h);
        TextView s=label(sub,10,MUTED);s.setPadding(0,dp(3),0,dp(9));parent.addView(s);
    }
    private EditText field(LinearLayout parent,String title,String hint,int type){
        TextView l=label(title,11,MUTED);l.setPadding(dp(2),dp(5),0,dp(2));parent.addView(l);
        EditText e=new EditText(this);e.setSingleLine((type&InputType.TYPE_TEXT_FLAG_MULTI_LINE)==0);e.setTextSize(14);e.setTextColor(TEXT);e.setHintTextColor(0xFF66727B);e.setHint(hint);e.setInputType(type);e.setPadding(dp(10),dp(7),dp(10),dp(7));e.setBackgroundColor(SURFACE);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp((type&InputType.TYPE_TEXT_FLAG_MULTI_LINE)!=0?76:46));lp.bottomMargin=dp(4);parent.addView(e,lp);return e;
    }

    private void templateDialog(String type){
        String title=type.equals("npc")?"NPC":type.equals("weapon")?"武器":"实体";
        LinearLayout form=new LinearLayout(this);form.setOrientation(1);form.setPadding(dp(8),dp(4),dp(8),0);
        EditText className=new EditText(this);className.setSingleLine(true);className.setHint("内部类名（英文，如 my_custom_"+type+"）");form.addView(className);
        EditText display=new EditText(this);display.setSingleLine(true);display.setHint("游戏内显示名称");form.addView(display);
        EditText model=new EditText(this);model.setSingleLine(true);model.setHint(type.equals("weapon")?"世界模型路径（models/...）":"模型路径（models/...）");form.addView(model);
        new AlertDialog.Builder(this).setTitle("添加"+title+"模板").setMessage("只需填写类名；显示名称和模型路径可留空后续再补。").setView(form)
            .setPositiveButton("生成模板",(d,w)->{
                String id=className.getText().toString().trim().toLowerCase(Locale.ROOT);
                id=id.replaceAll("[^a-z0-9_]","_");
                if(id.isEmpty()){toast("请填写有效的英文类名");return;}
                String shown=display.getText().toString().trim();if(shown.isEmpty())shown=id;
                String modelPath=model.getText().toString().trim();
                try{generateTemplate(type,id,shown,modelPath);templateTotal++;templateCount.setText("已添加 "+templateTotal+" 个模板");addTemplateRow(title,shown,id);loadFiles();toast(title+"模板已生成");}
                catch(Exception ex){toast("模板生成失败："+ex.getMessage());}
            }).setNegativeButton("取消",null).show();
    }

    private void generateTemplate(String type,String id,String shown,String model)throws Exception{
        String folder=type.equals("npc")?"lua/entities/"+id:type.equals("weapon")?"lua/weapons/"+id:"lua/entities/"+id;
        File dir=new File(workspace,folder);if(dir.exists())throw new IOException("类名已存在");
        if(!dir.mkdirs())throw new IOException("无法创建模板目录");
        String safeShown=shown.replace("\\","\\\\").replace("\"","\\\"");
        String safeModel=model.replace("\\","\\\\").replace("\"","\\\"");
        String shared;
        if(type.equals("npc")){
            shared="ENT.Type = \"ai\"\nENT.Base = \"base_ai\"\nENT.PrintName = \""+safeShown+"\"\nENT.Category = \"自定义 NPC\"\nENT.Spawnable = true\nENT.AdminOnly = false\nENT.Model = \""+safeModel+"\"\n";
            write(new File(dir,"shared.lua"),shared);
            write(new File(dir,"init.lua"),"AddCSLuaFile(\"cl_init.lua\")\nAddCSLuaFile(\"shared.lua\")\ninclude(\"shared.lua\")\n");
            write(new File(dir,"cl_init.lua"),"include(\"shared.lua\")\n\nfunction ENT:Draw()\n    self:DrawModel()\nend\n");
        }else if(type.equals("weapon")){
            shared="SWEP.Base = \"weapon_base\"\nSWEP.Primary = {}\nSWEP.Secondary = {}\nSWEP.PrintName = \""+safeShown+"\"\nSWEP.Category = \"自定义武器\"\nSWEP.Spawnable = true\nSWEP.AdminOnly = false\nSWEP.UseHands = true\nSWEP.ViewModel = \"\"\nSWEP.WorldModel = \""+safeModel+"\"\nSWEP.Primary.ClipSize = -1\nSWEP.Primary.DefaultClip = -1\nSWEP.Primary.Automatic = false\nSWEP.Primary.Ammo = \"none\"\nSWEP.Secondary.ClipSize = -1\nSWEP.Secondary.DefaultClip = -1\nSWEP.Secondary.Automatic = false\nSWEP.Secondary.Ammo = \"none\"\n";
            write(new File(dir,"shared.lua"),shared);
            write(new File(dir,"init.lua"),"AddCSLuaFile(\"cl_init.lua\")\nAddCSLuaFile(\"shared.lua\")\ninclude(\"shared.lua\")\n");
            write(new File(dir,"cl_init.lua"),"include(\"shared.lua\")\n");
        }else{
            shared="ENT.Type = \"anim\"\nENT.Base = \"base_anim\"\nENT.PrintName = \""+safeShown+"\"\nENT.Category = \"自定义实体\"\nENT.Spawnable = true\nENT.AdminOnly = false\nENT.Model = \""+safeModel+"\"\n";
            write(new File(dir,"shared.lua"),shared);
            write(new File(dir,"init.lua"),"AddCSLuaFile(\"cl_init.lua\")\nAddCSLuaFile(\"shared.lua\")\ninclude(\"shared.lua\")\n\nfunction ENT:Initialize()\n    self:SetModel(self.Model or \"models/props_c17/oildrum001.mdl\")\n    self:PhysicsInit(SOLID_VPHYSICS)\n    self:SetMoveType(MOVETYPE_VPHYSICS)\n    self:SetSolid(SOLID_VPHYSICS)\nend\n");
            write(new File(dir,"cl_init.lua"),"include(\"shared.lua\")\nfunction ENT:Draw() self:DrawModel() end\n");
        }
    }
    private void addTemplateRow(String type,String shown,String id){
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(8),dp(7),dp(8),dp(7));row.setBackgroundColor(SURFACE);
        LinearLayout info=new LinearLayout(this);info.setOrientation(1);info.addView(label(type+" · "+shown,12,TEXT));info.addView(label(id,10,MUTED));row.addView(info,new LinearLayout.LayoutParams(0,-2,1));
        Button remove=button("删除模板",false);row.addView(remove,new LinearLayout.LayoutParams(dp(88),dp(38)));remove.setOnClickListener(v->new AlertDialog.Builder(this).setMessage("删除模板文件夹 "+id+"？").setPositiveButton("删除",(d,w)->{File dir=new File(workspace,(type.equals("武器")?"lua/weapons/":"lua/entities/")+id);deleteTree(dir);templateTotal=Math.max(0,templateTotal-1);templateCount.setText(templateTotal==0?"尚未添加模板":"已添加 "+templateTotal+" 个模板");templateList.removeView(row);loadFiles();}).setNegativeButton("取消",null).show());
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(4);templateList.addView(row,lp);
    }

    private void saveAiGeneratedFile(String relativePath,String content)throws IOException{
        String clean=relativePath.replace((char)92,'/').trim();
        if(clean.isEmpty()||clean.startsWith("/")||clean.equals("..")||clean.contains("../")||clean.contains("/.."))throw new IOException("文件路径无效");
        File target=new File(workspace,clean);
        String base=workspace.getCanonicalPath()+File.separator;
        if(!target.getCanonicalPath().startsWith(base))throw new IOException("文件路径越界");
        File parent=target.getParentFile();if(parent!=null&&!parent.exists()&&!parent.mkdirs())throw new IOException("无法创建目录");
        if(target.exists()&&!target.isFile())throw new IOException("目标路径是文件夹");
        write(target,content);
    }

    private void write(File f,String content)throws IOException{
        File p=f.getParentFile();if(p!=null&&!p.exists())p.mkdirs();
        try(FileOutputStream out=new FileOutputStream(f)){out.write(content.getBytes("UTF-8"));}
    }
    private File currentDir(){File d=workspace;if(!currentPath.isEmpty())for(String p:currentPath.split("/"))d=new File(d,p);return d;}
    private void loadFiles(){
        if(fileList==null)return;fileList.removeAllViews();pathLabel.setText("/"+currentPath);
        File dir=currentDir();File[] files=dir.listFiles();if(files==null)return;
        Arrays.sort(files,(a,b)->{if(a.isDirectory()!=b.isDirectory())return a.isDirectory()?-1:1;return a.getName().compareToIgnoreCase(b.getName());});
        for(File f:files){
            LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(8),dp(4),dp(5),dp(4));row.setBackgroundColor(SURFACE);
            TextView name=label((f.isDirectory()?"📁 ":"📄 ")+f.getName(),12,TEXT);row.addView(name,new LinearLayout.LayoutParams(0,dp(42),1));
            Button more=button("⋮",false);row.addView(more,new LinearLayout.LayoutParams(dp(44),dp(38)));more.setOnClickListener(v->fileMenu(f));
            row.setOnClickListener(v->{if(f.isDirectory()){currentPath=currentPath.isEmpty()?f.getName():currentPath+"/"+f.getName();loadFiles();}else if(isText(f.getName()))editText(f);else toast("该文件类型暂不支持预览");});
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(2);fileList.addView(row,lp);
        }
        if(files.length==0)fileList.addView(label("此目录为空",11,MUTED));
    }
    private boolean isText(String n){String x=n.toLowerCase(Locale.ROOT);return x.endsWith(".lua")||x.endsWith(".txt")||x.endsWith(".json")||x.endsWith(".cfg")||x.endsWith(".vmt")||x.endsWith(".vdf")||x.endsWith(".xml")||x.endsWith(".md")||x.endsWith(".nut")||x.endsWith(".ini");}
    private void goUp(){if(currentPath.isEmpty())return;int i=currentPath.lastIndexOf('/');currentPath=i<0?"":currentPath.substring(0,i);loadFiles();}
    private void createFile(boolean folder){
        EditText input=new EditText(this);input.setSingleLine(true);input.setHint(folder?"文件夹名称":"文件名称（如 autorun.lua）");
        new AlertDialog.Builder(this).setTitle(folder?"新建文件夹":"新建文件").setView(input).setPositiveButton("创建",(d,w)->{
            String n=input.getText().toString().trim();if(n.isEmpty()||n.contains("/")||n.contains("\\")){toast("名称无效");return;}
            File f=new File(currentDir(),n);try{boolean ok=folder?f.mkdir():f.createNewFile();if(!ok)toast("创建失败，文件可能已存在");loadFiles();}catch(Exception e){toast("创建失败："+e.getMessage());}
        }).setNegativeButton("取消",null).show();
    }
    private void fileMenu(File f){
        new AlertDialog.Builder(this).setTitle(f.getName()).setItems(new String[]{"重命名","删除"},(d,w)->{
            if(w==0){EditText e=new EditText(this);e.setSingleLine(true);e.setText(f.getName());new AlertDialog.Builder(this).setTitle("重命名").setView(e).setPositiveButton("保存",(x,y)->{String n=e.getText().toString().trim();if(!n.isEmpty())f.renameTo(new File(f.getParentFile(),n));loadFiles();}).setNegativeButton("取消",null).show();}
            else new AlertDialog.Builder(this).setMessage("确定删除 "+f.getName()+"？").setPositiveButton("删除",(x,y)->{deleteTree(f);loadFiles();}).setNegativeButton("取消",null).show();
        }).show();
    }
    private void deleteTree(File f){if(f.isDirectory()){File[] a=f.listFiles();if(a!=null)for(File x:a)deleteTree(x);}f.delete();}
    private void editText(File f){
        try{
            String content;try(FileInputStream in=new FileInputStream(f);ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1)out.write(b,0,n);content=out.toString("UTF-8");}
            EditText editor=new EditText(this);editor.setText(content);editor.setTextSize(13);editor.setTextColor(TEXT);editor.setBackgroundColor(SURFACE);editor.setTypeface(Typeface.MONOSPACE);editor.setGravity(Gravity.TOP|Gravity.LEFT);editor.setMinLines(12);editor.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS|InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
            ScrollView sc=new ScrollView(this);sc.addView(editor);
            new AlertDialog.Builder(this).setTitle(f.getName()).setView(sc).setPositiveButton("保存",(d,w)->{try{write(f,editor.getText().toString().replace("\r\n","\n").replace('\r','\n'));toast("已保存");}catch(Exception e){toast("保存失败："+e.getMessage());}}).setNegativeButton("关闭",null).show();
        }catch(Exception e){toast("打开失败："+e.getMessage());}
    }

    private void saveMod(){
        String name=modName.getText().toString().trim();if(name.isEmpty()){modName.setError("必填");modName.requestFocus();return;}
        String safe=name.replaceAll("[\\\\/:*?\"<>|]","_");if(safe.trim().isEmpty()){toast("模组名称无效");return;}
        try{
            JSONObject meta=new JSONObject();meta.put("title",name);meta.put("name",name);meta.put("description",description.getText().toString().trim());meta.put("author",author.getText().toString().trim());
            String ver=version.getText().toString().trim();meta.put("version",ver.isEmpty()?1:Math.max(1,Integer.parseInt(ver)));
            write(new File(workspace,"addon.json"),meta.toString(2));
            DocumentFile root=MainActivity.gameRoot(this);DocumentFile addons=root.findFile("addons");if(addons==null||!addons.isDirectory())addons=root.createDirectory("addons");
            if(addons==null)throw new IOException("无法访问 addons 目录");
            DocumentFile existing=addons.findFile(safe);if(existing!=null)throw new IOException("addons 中已存在同名文件或模组");
            DocumentFile target=addons.createDirectory(safe);if(target==null)throw new IOException("无法创建模组目录");
            copyTree(workspace,target);setResult(RESULT_OK);toast("模组已创建："+name);finish();
        }catch(Exception e){toast("创建失败："+e.getMessage());}
    }
    private void copyTree(File src,DocumentFile dst)throws Exception{
        File[] files=src.listFiles();if(files==null)return;
        for(File f:files){
            if(f.isDirectory()){DocumentFile child=dst.createDirectory(f.getName());if(child==null)throw new IOException("无法创建目录："+f.getName());copyTree(f,child);}
            else{String mime=f.getName().endsWith(".json")?"application/json":"text/plain";DocumentFile child=dst.createFile(mime,f.getName());if(child==null)throw new IOException("无法创建文件："+f.getName());try(InputStream in=new FileInputStream(f);OutputStream out=getContentResolver().openOutputStream(child.getUri())){byte[] b=new byte[16384];int n;while((n=in.read(b))!=-1)out.write(b,0,n);}}
        }
    }
    private void confirmExit(){new AlertDialog.Builder(this).setMessage("退出后，当前工作区中的未保存内容会被丢弃。确定退出？").setPositiveButton("退出",(d,w)->finish()).setNegativeButton("继续编辑",null).show();}
    @Override public void onBackPressed(){confirmExit();}
}
