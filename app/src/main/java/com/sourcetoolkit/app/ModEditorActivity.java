package com.sourcetoolkit.app;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import android.graphics.Typeface;
import android.text.Editable;
import android.text.TextWatcher;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import androidx.documentfile.provider.DocumentFile;
import org.json.JSONObject;
import java.io.*;
import java.util.*;

public class ModEditorActivity extends Activity {
    private DocumentFile original;
    private DocumentFile workspace;
    private File workDir;
    private boolean gmaMode;
    private String currentPath="";
    private LinearLayout list, header;
    private TextView pathLabel;
    private static final int OPEN_NESTED_GMA=71;
    private final int BG=0xFF0B0E10, SURFACE=0xFF12171B, TEXT=0xFFE6EAED, BLUE=0xFF2D9CFF, MUTED=0xFF9AA5AD;

    int dp(float x){return (int)(x*getResources().getDisplayMetrics().density+.5f);}
    TextView label(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);return t;}
    Button button(String s){Button b=new Button(this);b.setText(s);b.setTextSize(12);b.setTextColor(TEXT);b.setAllCaps(false);b.setBackgroundColor(SURFACE);return b;}

    @Override public void onCreate(Bundle b){
        super.onCreate(b);getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);
        String raw=getIntent().getStringExtra("uri");
        if(raw==null){fail("没有收到模组路径");return;}
        Uri uri=Uri.parse(raw);
        original=fromUri(uri);
        if(original==null||!original.exists()){fail("无法访问所选模组");return;}
        gmaMode=original.isFile() || (original.getName()!=null&&original.getName().toLowerCase(Locale.ROOT).endsWith(".gma"));
        if(gmaMode){if(!prepareGma()){return;}}
        else workspace=original;
        render();
    }

    private DocumentFile fromUri(Uri u){
        if("file".equalsIgnoreCase(u.getScheme()))return DocumentFile.fromFile(new File(u.getPath()));
        DocumentFile d=DocumentFile.fromTreeUri(this,u);
        if(d==null)d=DocumentFile.fromSingleUri(this,u);
        return d;
    }
    private void fail(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();finish();}

    private boolean prepareGma(){
        try{
            File source=new File(getCacheDir(),"source_edit_"+System.currentTimeMillis()+".gma");
            try(InputStream in=openInput(original.getUri());OutputStream out=new FileOutputStream(source)){copy(in,out);}
            List<SourceFormats.Entry> entries=SourceFormats.readGma(source);
            workDir=new File(getCacheDir(),"gma_workspace_"+System.currentTimeMillis());
            if(!workDir.mkdirs())throw new IOException("无法创建临时编辑目录");
            for(SourceFormats.Entry e:entries){
                File target=safeChild(workDir,e.name);
                File parent=target.getParentFile();if(parent!=null&&!parent.exists()&&!parent.mkdirs())throw new IOException("无法创建目录："+e.name);
                byte[] bytes=SourceFormats.readGmaEntry(source,e);
                try(FileOutputStream out=new FileOutputStream(target)){out.write(bytes);}
            }
            workspace=DocumentFile.fromFile(workDir);
            return true;
        }catch(Exception e){fail("GMA 解包失败："+e.getMessage());return false;}
    }
    private File safeChild(File root,String name)throws IOException{
        String clean=name.replace('\\','/');
        if(clean.startsWith("/")||clean.contains("../")||clean.equals(".."))throw new IOException("GMA 包含非法路径："+name);
        File f=new File(root,clean);
        String base=root.getCanonicalPath()+File.separator;
        if(!f.getCanonicalPath().startsWith(base))throw new IOException("非法文件路径");
        return f;
    }

    private void render(){
        LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(16),dp(14),dp(16),dp(10));root.setBackgroundColor(BG);setContentView(root);
        TextView title=label(gmaMode?"GMA ARCHIVE EDITOR":"MOD FOLDER EDITOR",19,TEXT);title.setTypeface(Typeface.DEFAULT_BOLD);root.addView(title);
        root.addView(label(original.getName()==null?"模组":original.getName(),12,BLUE));
        LinearLayout actions=new LinearLayout(this);actions.setOrientation(0);
        Button file=button("新建文件"),folder=button("新建文件夹"),save=button(gmaMode?"重新打包并保存":"刷新");
        actions.addView(file,new LinearLayout.LayoutParams(0,dp(42),1));actions.addView(folder,new LinearLayout.LayoutParams(0,dp(42),1));actions.addView(save,new LinearLayout.LayoutParams(0,dp(42),1));root.addView(actions);
        file.setOnClickListener(v->create(false));folder.setOnClickListener(v->create(true));
        save.setOnClickListener(v->{if(gmaMode)saveGma();else{load();toast("文件夹模组已直接保存");}});
        Button up=button("返回上级目录");root.addView(up,new LinearLayout.LayoutParams(-1,dp(38)));up.setOnClickListener(v->goUp());
        pathLabel=label("/",11,MUTED);pathLabel.setPadding(0,dp(8),0,dp(8));root.addView(pathLabel);
        ScrollView sc=new ScrollView(this);list=new LinearLayout(this);list.setOrientation(1);sc.addView(list);root.addView(sc,new LinearLayout.LayoutParams(-1,0,1));
        load();
    }

    private DocumentFile current(){
        DocumentFile d=workspace;
        if(!currentPath.isEmpty())for(String p:currentPath.split("/")){if(d==null)return null;d=d.findFile(p);}
        return d;
    }
    private void load(){
        if(list==null)return;list.removeAllViews();pathLabel.setText("/"+currentPath);
        DocumentFile dir=current();if(dir==null){toast("目录不存在");goUp();return;}
        DocumentFile[] files=dir.listFiles();
        Arrays.sort(files,(a,b)->{if(a.isDirectory()!=b.isDirectory())return a.isDirectory()?-1:1;return String.valueOf(a.getName()).compareToIgnoreCase(String.valueOf(b.getName()));});
        for(DocumentFile f:files){
            LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(10),dp(4),dp(6),dp(4));row.setBackgroundColor(SURFACE);
            TextView name=label((f.isDirectory()?"📁 ":"📄 ")+f.getName(),13,TEXT);row.addView(name,new LinearLayout.LayoutParams(0,dp(44),1));
            Button more=button("⋮");row.addView(more,new LinearLayout.LayoutParams(dp(48),dp(40)));more.setOnClickListener(v->fileMenu(f));
            row.setOnClickListener(v->{if(f.isDirectory()){currentPath=currentPath.isEmpty()?f.getName():currentPath+"/"+f.getName();load();}else if(isGma(f.getName()))openNestedGma(f);else if(isText(f.getName()))editText(f);else showInfo(f);});
            list.addView(row);View line=new View(this);line.setBackgroundColor(0xFF232B31);list.addView(line);
        }
        if(files.length==0)list.addView(label("此目录为空",12,MUTED));
    }
    private boolean isGma(String n){return n!=null&&n.toLowerCase(Locale.ROOT).endsWith(".gma");}
    private void openNestedGma(DocumentFile f){
        Intent i=new Intent(this,ModEditorActivity.class);
        i.putExtra("uri",f.getUri().toString());
        startActivityForResult(i,OPEN_NESTED_GMA);
    }
    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data){
        super.onActivityResult(requestCode,resultCode,data);
        if(requestCode==OPEN_NESTED_GMA)load();
    }
    private InputStream openInput(Uri uri)throws IOException{
        if("file".equalsIgnoreCase(uri.getScheme()))return new FileInputStream(new File(uri.getPath()));
        InputStream in=getContentResolver().openInputStream(uri);
        if(in==null)throw new IOException("无法打开文件");
        return in;
    }
    private OutputStream openOutput(Uri uri,String mode)throws IOException{
        if("file".equalsIgnoreCase(uri.getScheme()))return new FileOutputStream(new File(uri.getPath()),false);
        OutputStream out=getContentResolver().openOutputStream(uri,mode);
        if(out==null)throw new IOException("无法写入文件");
        return out;
    }
    private boolean isText(String n){String x=n==null?"":n.toLowerCase(Locale.ROOT);return x.endsWith(".lua")||x.endsWith(".txt")||x.endsWith(".json")||x.endsWith(".vmt")||x.endsWith(".cfg")||x.endsWith(".ini")||x.endsWith(".xml")||x.endsWith(".md")||x.endsWith(".nut")||x.endsWith(".vdf");}
    private void goUp(){if(currentPath.isEmpty())return;int i=currentPath.lastIndexOf('/');currentPath=i<0?"":currentPath.substring(0,i);load();}
    private void showInfo(DocumentFile f){new AlertDialog.Builder(this).setTitle(f.getName()).setMessage("类型："+(f.isDirectory()?"文件夹":"文件")+"\n大小："+(f.isFile()?f.length()+" bytes":"—")+"\n\n该文件类型暂不支持内置文本编辑，可通过更多菜单删除或重命名。").setPositiveButton("确定",null).show();}
    private void fileMenu(DocumentFile f){new AlertDialog.Builder(this).setTitle(f.getName()).setItems(new String[]{"重命名","删除"},(d,w)->{if(w==0)rename(f);else new AlertDialog.Builder(this).setMessage("确定删除 "+f.getName()+"？").setPositiveButton("删除",(x,y)->{deleteTree(f);load();}).setNegativeButton("取消",null).show();}).show();}
    private void rename(DocumentFile f){EditText e=new EditText(this);e.setSingleLine(true);e.setText(f.getName());new AlertDialog.Builder(this).setTitle("重命名").setView(e).setPositiveButton("保存",(d,w)->{String n=e.getText().toString().trim();if(!n.isEmpty()&&!f.renameTo(n))toast("重命名失败");load();}).setNegativeButton("取消",null).show();}
    private void deleteTree(DocumentFile f){if(f.isDirectory())for(DocumentFile c:f.listFiles())deleteTree(c);f.delete();}
    private void create(boolean dir){EditText e=new EditText(this);e.setSingleLine(true);e.setHint(dir?"文件夹名称（如 lua/autorun）":"文件名称（如 autorun.lua）");new AlertDialog.Builder(this).setTitle(dir?"新建文件夹":"新建文件").setView(e).setPositiveButton("创建",(d,w)->{String n=e.getText().toString().trim();if(n.isEmpty()||n.contains("/")||n.contains("\\\\")){toast("名称无效");return;}DocumentFile p=current();DocumentFile made=dir?p.createDirectory(n):p.createFile(mime(n),n);if(made==null)toast("创建失败");load();}).setNegativeButton("取消",null).show();}
    private String mime(String n){return n.toLowerCase(Locale.ROOT).endsWith(".json")?"application/json":n.toLowerCase(Locale.ROOT).endsWith(".lua")?"text/plain":"application/octet-stream";}
    private void editText(DocumentFile f){
        try{
            String content;
            try(InputStream in=openInput(f.getUri());ByteArrayOutputStream out=new ByteArrayOutputStream()){
                copy(in,out);
                content=out.toString("UTF-8");
            }
            // Normalize Windows/Mac line endings. A stray CR can render as a visible control glyph
            // with some custom system fonts (including Unifont).
            if(content.startsWith("\\uFEFF"))content=content.substring(1);
            content=content.replace("\r\n","\n").replace('\r','\n');
            showTextEditor(f,content);
        }catch(Exception ex){toast("读取失败："+ex.getMessage());}
    }

    private void showTextEditor(DocumentFile file,String content){
        Dialog dialog=new Dialog(this);
        LinearLayout page=new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(12),dp(10),dp(12),dp(8));
        page.setBackgroundColor(BG);

        LinearLayout toolbar=new LinearLayout(this);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        TextView filename=label(file.getName(),14,TEXT);
        filename.setSingleLine(true);
        filename.setEllipsize(android.text.TextUtils.TruncateAt.MIDDLE);
        toolbar.addView(filename,new LinearLayout.LayoutParams(0,dp(42),1));
        Button smaller=button("A−"),larger=button("A+");
        toolbar.addView(smaller,new LinearLayout.LayoutParams(dp(48),dp(42)));
        LinearLayout.LayoutParams largerLp=new LinearLayout.LayoutParams(dp(48),dp(42));
        largerLp.leftMargin=dp(4);
        toolbar.addView(larger,largerLp);
        page.addView(toolbar);

        View separator=new View(this);
        separator.setBackgroundColor(0xFF303A42);
        page.addView(separator,new LinearLayout.LayoutParams(-1,dp(1)));

        EditText editor=new EditText(this);
        editor.setText(content);
        editor.setTextColor(TEXT);
        editor.setHintTextColor(MUTED);
        editor.setBackgroundColor(0xFF0E1317);
        editor.setGravity(Gravity.TOP|Gravity.LEFT);
        editor.setTextSize(13);
        editor.setTypeface(Typeface.MONOSPACE);
        editor.setPadding(dp(10),dp(10),dp(10),dp(10));
        editor.setIncludeFontPadding(false);
        editor.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                |android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
                |android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
                |android.text.InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
        editor.setSingleLine(false);
        editor.setHorizontallyScrolling(false);
        editor.setVerticalScrollBarEnabled(true);
        editor.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        LinearLayout.LayoutParams editorLp=new LinearLayout.LayoutParams(-1,0,1);
        editorLp.topMargin=dp(8);
        editorLp.bottomMargin=dp(8);
        page.addView(editor,editorLp);

        TextView status=label("",10,MUTED);
        status.setPadding(dp(4),dp(3),dp(4),dp(5));
        page.addView(status);
        Runnable updateStatus=()->{
            int cursor=Math.max(0,editor.getSelectionStart());
            android.text.Layout layout=editor.getLayout();
            int line=layout==null?0:layout.getLineForOffset(cursor);
            int lineStart=layout==null?0:layout.getLineStart(line);
            status.setText("行 "+(line+1)+"    列 "+(cursor-lineStart+1)+"    "+editor.length()+" 字符");
        };
        final String syntaxExtension=file.getName()==null?"":file.getName().toLowerCase(Locale.ROOT);
        final boolean[] highlighting={false};
        editor.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int st,int count,int after){}
            public void onTextChanged(CharSequence s,int st,int before,int count){
                updateStatus.run();
                if(!highlighting[0]){highlighting[0]=true;highlightSyntax(editor.getText(),syntaxExtension);highlighting[0]=false;}
            }
            public void afterTextChanged(Editable e){}
        });
        highlightSyntax(editor.getText(),syntaxExtension);
        editor.setOnClickListener(v->updateStatus.run());
        editor.setOnKeyListener((v,key,event)->{if(event.getAction()==KeyEvent.ACTION_UP)updateStatus.run();return false;});
        smaller.setOnClickListener(v->editor.setTextSize(Math.max(9,editor.getTextSize()/getResources().getDisplayMetrics().scaledDensity-1)));
        larger.setOnClickListener(v->editor.setTextSize(Math.min(28,editor.getTextSize()/getResources().getDisplayMetrics().scaledDensity+1)));

        LinearLayout bottom=new LinearLayout(this);
        Button cancel=button("取消"),save=button("保存");
        bottom.addView(cancel,new LinearLayout.LayoutParams(0,dp(46),1));
        LinearLayout.LayoutParams saveLp=new LinearLayout.LayoutParams(0,dp(46),1);
        saveLp.leftMargin=dp(8);
        bottom.addView(save,saveLp);
        page.addView(bottom);
        cancel.setOnClickListener(v->dialog.dismiss());
        save.setOnClickListener(v->{
            String edited=editor.getText().toString().replace("\r\n","\n").replace('\r','\n');
            try(OutputStream out=openOutput(file.getUri(),"wt")){
                out.write(edited.getBytes("UTF-8"));
                toast("已保存");
                dialog.dismiss();
            }catch(Exception ex){toast("保存失败："+ex.getMessage());}
        });

        dialog.setContentView(page);
        Window window=dialog.getWindow();
        if(window!=null){
            window.setBackgroundDrawableResource(android.R.color.transparent);
            window.setLayout(-1,-1);
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
        dialog.show();
        if(dialog.getWindow()!=null)dialog.getWindow().setLayout(-1,-1);
        updateStatus.run();
    }

    private int syntaxColor(String kind){
        if("keyword".equals(kind))return 0xFFC792EA;
        if("string".equals(kind))return 0xFFC3E88D;
        if("comment".equals(kind))return 0xFF78909C;
        if("number".equals(kind))return 0xFFF78C6C;
        if("literal".equals(kind))return 0xFFFFCB6B;
        if("tag".equals(kind))return 0xFF89DDFF;
        if("attribute".equals(kind))return 0xFFFFCB6B;
        return TEXT;
    }
    private void colorToken(Editable text,int start,int end,String kind){
        if(start<0||end<=start||end>text.length())return;
        text.setSpan(new ForegroundColorSpan(syntaxColor(kind)),start,end,Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    }
    private boolean wordStart(char c){return Character.isLetter(c)||c=='_'||c=='
        ProgressDialog progress=ProgressDialog.show(this,"正在打包","请稍候…",true,false);
        new Thread(()->{String error=null;try{
            JSONObject meta=new JSONObject();File addon=new File(workDir,"addon.json");if(addon.isFile())try(FileInputStream in=new FileInputStream(addon)){byte[] b=new byte[(int)Math.min(addon.length(),1024*1024)];int n=in.read(b);if(n>0)meta=new JSONObject(new String(b,0,n,"UTF-8"));}
            String title=meta.optString("title",stripGma(original.getName()));String desc=meta.optString("description","");String author=meta.optString("author","");
            File built=new File(getCacheDir(),"rebuilt_"+System.currentTimeMillis()+".gma");
            SourceFormats.writeGma(workDir,built,title,desc,author,meta.optLong("version",1));
            try(InputStream in=new FileInputStream(built);OutputStream out=openOutput(original.getUri(),"wt")){copy(in,out);}
            built.delete();
        }catch(Exception e){error=e.getMessage();}
        final String err=error;runOnUiThread(()->{progress.dismiss();if(err==null){toast("GMA 已重新打包并保存");finish();}else toast("打包失败："+err);});
        }).start();
    }
    private String stripGma(String n){return n==null?"Addon":n.replaceAll("(?i)\\.gma$","");}
    private void copy(InputStream in,OutputStream out)throws IOException{byte[] b=new byte[32768];int n;while((n=in.read(b))!=-1)out.write(b,0,n);out.flush();}
    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
    @Override public void onBackPressed(){if(!currentPath.isEmpty()){goUp();return;}super.onBackPressed();}
    @Override protected void onDestroy(){super.onDestroy();if(gmaMode&&workDir!=null)deleteTemp(workDir);}
    private void deleteTemp(File f){if(f.isDirectory()){File[] a=f.listFiles();if(a!=null)for(File x:a)deleteTemp(x);}f.delete();}
}
;}
    private boolean wordPart(char c){return Character.isLetterOrDigit(c)||c=='_'||c=='
        ProgressDialog progress=ProgressDialog.show(this,"正在打包","请稍候…",true,false);
        new Thread(()->{String error=null;try{
            JSONObject meta=new JSONObject();File addon=new File(workDir,"addon.json");if(addon.isFile())try(FileInputStream in=new FileInputStream(addon)){byte[] b=new byte[(int)Math.min(addon.length(),1024*1024)];int n=in.read(b);if(n>0)meta=new JSONObject(new String(b,0,n,"UTF-8"));}
            String title=meta.optString("title",stripGma(original.getName()));String desc=meta.optString("description","");String author=meta.optString("author","");
            File built=new File(getCacheDir(),"rebuilt_"+System.currentTimeMillis()+".gma");
            SourceFormats.writeGma(workDir,built,title,desc,author,meta.optLong("version",1));
            try(InputStream in=new FileInputStream(built);OutputStream out=openOutput(original.getUri(),"wt")){copy(in,out);}
            built.delete();
        }catch(Exception e){error=e.getMessage();}
        final String err=error;runOnUiThread(()->{progress.dismiss();if(err==null){toast("GMA 已重新打包并保存");finish();}else toast("打包失败："+err);});
        }).start();
    }
    private String stripGma(String n){return n==null?"Addon":n.replaceAll("(?i)\\.gma$","");}
    private void copy(InputStream in,OutputStream out)throws IOException{byte[] b=new byte[32768];int n;while((n=in.read(b))!=-1)out.write(b,0,n);out.flush();}
    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
    @Override public void onBackPressed(){if(!currentPath.isEmpty()){goUp();return;}super.onBackPressed();}
    @Override protected void onDestroy(){super.onDestroy();if(gmaMode&&workDir!=null)deleteTemp(workDir);}
    private void deleteTemp(File f){if(f.isDirectory()){File[] a=f.listFiles();if(a!=null)for(File x:a)deleteTemp(x);}f.delete();}
}
;}
    private void highlightSyntax(Editable text,String filename){
        if(text==null)return;
        int length=text.length();
        ForegroundColorSpan[] old=text.getSpans(0,length,ForegroundColorSpan.class);
        for(ForegroundColorSpan span:old)text.removeSpan(span);
        if(length==0||length>300000)return;
        String ext=filename;
        int dot=ext.lastIndexOf('.');
        ext=dot>=0?ext.substring(dot+1):"";
        boolean lua=ext.equals("lua")||ext.equals("nut");
        boolean json=ext.equals("json");
        boolean xml=ext.equals("xml");
        boolean markdown=ext.equals("md");
        boolean config=ext.equals("cfg")||ext.equals("ini");
        boolean vmt=ext.equals("vmt")||ext.equals("vdf");
        if(!(lua||json||xml||config||vmt))return;

        HashSet<String> keywords=new HashSet<>();
        if(lua){
            Collections.addAll(keywords,"and","break","do","else","elseif","end","false","for","function","goto","if","in","local","nil","not","or","repeat","return","then","true","until","while","continue");
        }else if(json){
            Collections.addAll(keywords,"true","false","null");
        }else if(xml){
            Collections.addAll(keywords,"true","false","null");
        }else if(config||vmt){
            Collections.addAll(keywords,"true","false","yes","no","on","off","include","base","surfaceprop","vertexlitgeneric","unlitgeneric","lightmappedgeneric","worldvertextransition","patch");
        }

        int i=0;
        while(i<length){
            char ch=text.charAt(i);
            // XML comments.
            if(xml&&i+3<length&&text.subSequence(i,i+4).toString().equals("<!--")){
                int end=text.toString().indexOf("-->",i+4);end=end<0?length:end+3;colorToken(text,i,end,"comment");i=end;continue;
            }
            // Lua/Nut line and block comments; Source material/config comments.
            if((lua||vmt||config)&&ch=='/'&&i+1<length&&text.charAt(i+1)=='*'){
                int end=text.toString().indexOf("*/",i+2);end=end<0?length:end+2;colorToken(text,i,end,"comment");i=end;continue;
            }
            if(lua&&ch=='-'&&i+1<length&&text.charAt(i+1)=='-'){
                int end=i+2;
                if(end+1<length&&text.charAt(end)=='['&&text.charAt(end+1)=='['){
                    int close=text.toString().indexOf("]]",end+2);end=close<0?length:close+2;
                }else{while(end<length&&text.charAt(end)!='\n')end++;}
                colorToken(text,i,end,"comment");i=end;continue;
            }
            if((vmt||config)&&((ch=='/'&&i+1<length&&text.charAt(i+1)=='/')||(config&&(ch=='#'||ch==';')))){
                int end=i;while(end<length&&text.charAt(end)!='\n')end++;colorToken(text,i,end,"comment");i=end;continue;
            }
            // Quoted strings (including escaped quotes).
            if(ch=='"'||(lua&&ch=='\\'')){
                char quote=ch;int end=i+1;boolean escaped=false;
                while(end<length){char q=text.charAt(end++);if(escaped){escaped=false;continue;}if(q=='\\\\'){escaped=true;continue;}if(q==quote)break;}
                colorToken(text,i,end,"string");i=end;continue;
            }
            if(xml&&ch=='<'){
                int end=i+1;while(end<length&&text.charAt(end)!='>'&&text.charAt(end)!='\n')end++;if(end<length&&text.charAt(end)=='>')end++;
                colorToken(text,i,end,"tag");i=end;continue;
            }
            if(wordStart(ch)){
                int end=i+1;while(end<length&&wordPart(text.charAt(end)))end++;
                String word=text.subSequence(i,end).toString();
                if(keywords.contains(word))colorToken(text,i,end,(word.equals("true")||word.equals("false")||word.equals("nil")||word.equals("null"))?"literal":"keyword");
                else if(xml&&i>0&&text.charAt(i-1)==' ')colorToken(text,i,end,"attribute");
                i=end;continue;
            }
            if(Character.isDigit(ch)){
                int end=i+1;while(end<length&&(Character.isDigit(text.charAt(end))||text.charAt(end)=='.'||text.charAt(end)=='x'||(text.charAt(end)>='a'&&text.charAt(end)<='f')||(text.charAt(end)>='A'&&text.charAt(end)<='F')))end++;
                colorToken(text,i,end,"number");i=end;continue;
            }
            i++;
        }
    }

    private void saveGma(){
        ProgressDialog progress=ProgressDialog.show(this,"正在打包","请稍候…",true,false);
        new Thread(()->{String error=null;try{
            JSONObject meta=new JSONObject();File addon=new File(workDir,"addon.json");if(addon.isFile())try(FileInputStream in=new FileInputStream(addon)){byte[] b=new byte[(int)Math.min(addon.length(),1024*1024)];int n=in.read(b);if(n>0)meta=new JSONObject(new String(b,0,n,"UTF-8"));}
            String title=meta.optString("title",stripGma(original.getName()));String desc=meta.optString("description","");String author=meta.optString("author","");
            File built=new File(getCacheDir(),"rebuilt_"+System.currentTimeMillis()+".gma");
            SourceFormats.writeGma(workDir,built,title,desc,author,meta.optLong("version",1));
            try(InputStream in=new FileInputStream(built);OutputStream out=openOutput(original.getUri(),"wt")){copy(in,out);}
            built.delete();
        }catch(Exception e){error=e.getMessage();}
        final String err=error;runOnUiThread(()->{progress.dismiss();if(err==null){toast("GMA 已重新打包并保存");finish();}else toast("打包失败："+err);});
        }).start();
    }
    private String stripGma(String n){return n==null?"Addon":n.replaceAll("(?i)\\.gma$","");}
    private void copy(InputStream in,OutputStream out)throws IOException{byte[] b=new byte[32768];int n;while((n=in.read(b))!=-1)out.write(b,0,n);out.flush();}
    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
    @Override public void onBackPressed(){if(!currentPath.isEmpty()){goUp();return;}super.onBackPressed();}
    @Override protected void onDestroy(){super.onDestroy();if(gmaMode&&workDir!=null)deleteTemp(workDir);}
    private void deleteTemp(File f){if(f.isDirectory()){File[] a=f.listFiles();if(a!=null)for(File x:a)deleteTemp(x);}f.delete();}
}
