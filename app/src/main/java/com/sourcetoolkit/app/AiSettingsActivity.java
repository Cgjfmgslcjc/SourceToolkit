package com.sourcetoolkit.app;

import android.app.*;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.widget.*;

public class AiSettingsActivity extends Activity {
    private final int BG=0xFF0B0E10,SURFACE=0xFF12171B,TEXT=0xFFE6EAED,MUTED=0xFF9AA5AD,BLUE=0xFF2D9CFF;
    private int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
    private TextView label(String s){TextView t=new TextView(this);t.setText(s);t.setTextColor(MUTED);t.setTextSize(12);return t;}
    private EditText field(String hint,String value,boolean secret){
        EditText e=new EditText(this);e.setSingleLine(true);e.setTextSize(14);e.setTextColor(TEXT);e.setHintTextColor(MUTED);e.setHint(hint);e.setText(value);
        e.setPadding(dp(10),dp(7),dp(10),dp(7));e.setBackgroundColor(SURFACE);
        if(secret)e.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);
        return e;
    }
    private void add(LinearLayout root,String title,EditText e){root.addView(label(title));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(46));p.topMargin=dp(4);p.bottomMargin=dp(12);root.addView(e,p);}
    @Override public void onCreate(Bundle b){
        super.onCreate(b);getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);
        LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(18),dp(18),dp(18),dp(14));root.setBackgroundColor(BG);setContentView(root);
        TextView title=new TextView(this);title.setText("AI API 设置");title.setTextColor(TEXT);title.setTextSize(21);title.setTypeface(null,1);root.addView(title);
        TextView note=label("支持 OpenAI 兼容的 Chat Completions 接口。API Key 会使用 Android Keystore 加密后保存在本机。");note.setPadding(0,dp(7),0,dp(15));root.addView(note);
        Spinner provider=new Spinner(this);String[] providers={"DeepSeek","OpenAI","自定义兼容接口"};provider.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,providers));
        String saved=AiConfig.provider(this);provider.setSelection(saved.equals("OpenAI")?1:saved.equals("自定义兼容接口")?2:0);
        root.addView(label("服务商"));root.addView(provider,new LinearLayout.LayoutParams(-1,dp(46)));
        EditText model=field("例如 deepseek-chat / gpt-4o-mini",AiConfig.model(this),false);add(root,"模型名称",model);
        EditText endpoint=field("https://api.deepseek.com/chat/completions",AiConfig.endpoint(this),false);add(root,"API Endpoint",endpoint);
        EditText key=field("输入 API Key（留空则保留已保存的 Key）","",true);add(root,"API Key",key);
        TextView state=label(AiConfig.configured(this)?"当前已配置 API Key":"尚未配置 API Key");state.setTextColor(AiConfig.configured(this)?0xFF73D5AA:0xFFFFB36B);root.addView(state);
        TextView spacer=new TextView(this);root.addView(spacer,new LinearLayout.LayoutParams(1,0,1));
        Button save=new Button(this);save.setText("保存设置");save.setAllCaps(false);save.setTextColor(BG);save.setBackgroundColor(BLUE);root.addView(save,new LinearLayout.LayoutParams(-1,dp(48)));
        save.setOnClickListener(v->{
            String p=(String)provider.getSelectedItem();String m=model.getText().toString().trim();String ep=endpoint.getText().toString().trim();String k=key.getText().toString();
            if(m.isEmpty()||ep.isEmpty()){Toast.makeText(this,"模型名称和 Endpoint 不能为空",Toast.LENGTH_LONG).show();return;}
            if(!ep.startsWith("https://")&&!ep.startsWith("http://")){Toast.makeText(this,"Endpoint 必须是 HTTP 或 HTTPS 地址",Toast.LENGTH_LONG).show();return;}
            try{AiConfig.save(this,p,m,ep,k);Toast.makeText(this,"AI 设置已保存",Toast.LENGTH_LONG).show();finish();}
            catch(Exception e){Toast.makeText(this,"保存失败："+e.getMessage(),Toast.LENGTH_LONG).show();}
        });
        Button clear=new Button(this);clear.setText("清除已保存的 API Key");clear.setAllCaps(false);root.addView(clear,new LinearLayout.LayoutParams(-1,dp(44)));
        clear.setOnClickListener(v->{new AlertDialog.Builder(this).setMessage("确定清除本机保存的 API Key？").setPositiveButton("清除",(d,w)->{AiConfig.clearKey(this);Toast.makeText(this,"已清除",Toast.LENGTH_SHORT).show();}).setNegativeButton("取消",null).show();});
    }
}
