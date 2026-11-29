package com.sourcetoolkit.app;

import android.app.*;
import android.content.Context;
import android.graphics.Typeface;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import java.util.regex.*;

public final class AiAssistantDialog {
    public interface ApplyListener { void onApply(String content); }
    private AiAssistantDialog(){}

    public static void show(Activity activity,String fileName,String currentContent,ApplyListener listener){
        if(!AiConfig.configured(activity)){
            new AlertDialog.Builder(activity).setTitle("尚未配置 AI").setMessage("请先到首页「设置 → AI API 设置」填写 API Key。").setPositiveButton("去设置",(d,w)->activity.startActivity(new android.content.Intent(activity,AiSettingsActivity.class))).setNegativeButton("取消",null).show();return;
        }
        final Dialog dialog=new Dialog(activity);
        int bg=0xFF0B0E10,text=0xFFE6EAED,muted=0xFF9AA5AD,blue=0xFF2D9CFF;
        LinearLayout page=new LinearLayout(activity);page.setOrientation(1);page.setPadding(16,14,16,12);page.setBackgroundColor(bg);
        LinearLayout top=new LinearLayout(activity);top.setGravity(Gravity.CENTER_VERTICAL);
        TextView title=new TextView(activity);title.setText("AI 代码助手");title.setTextColor(text);title.setTextSize(18);title.setTypeface(Typeface.DEFAULT_BOLD);top.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        TextView model=new TextView(activity);model.setText(AiConfig.provider(activity)+" · "+AiConfig.model(activity));model.setTextColor(blue);model.setTextSize(10);top.addView(model);page.addView(top);
        TextView file=new TextView(activity);file.setText("当前文件："+fileName);file.setTextColor(muted);file.setTextSize(11);file.setPadding(0,6,0,8);page.addView(file);
        ScrollView scroll=new ScrollView(activity);TextView answer=new TextView(activity);answer.setText("描述你希望 AI 完成的修改。AI 会参考当前文件内容，并返回修改后的完整文件。");answer.setTextColor(text);answer.setTextSize(13);answer.setPadding(10,10,10,10);answer.setBackgroundColor(0xFF12171B);scroll.addView(answer);page.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        EditText prompt=new EditText(activity);prompt.setHint("例如：添加一个玩家出生时给予武器的逻辑…");prompt.setHintTextColor(muted);prompt.setTextColor(text);prompt.setTextSize(13);prompt.setGravity(Gravity.TOP);prompt.setMinLines(3);prompt.setMaxLines(5);prompt.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);prompt.setPadding(10,8,10,8);prompt.setBackgroundColor(0xFF12171B);
        LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(-1,-2);pp.topMargin=8;page.addView(prompt,pp);
        LinearLayout actions=new LinearLayout(activity);Button send=new Button(activity);send.setText("发送");send.setAllCaps(false);Button apply=new Button(activity);apply.setText("应用 AI 修改");apply.setAllCaps(false);apply.setEnabled(false);actions.addView(send,new LinearLayout.LayoutParams(0,48,1));LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(0,48,1);ap.leftMargin=8;actions.addView(apply,ap);LinearLayout.LayoutParams actp=new LinearLayout.LayoutParams(-1,-2);actp.topMargin=8;page.addView(actions,actp);
        final String[] pending={null};
        send.setOnClickListener(v->{
            String request=prompt.getText().toString().trim();if(request.isEmpty()){Toast.makeText(activity,"请先输入要求",Toast.LENGTH_SHORT).show();return;}
            send.setEnabled(false);apply.setEnabled(false);answer.setText("AI 正在分析并生成修改内容…");
            String system="你是 Source Toolkit 内置的 Garry's Mod / Source Engine 模组开发助手。根据用户要求修改当前文件。务必考虑 GMod Lua API、服务端/客户端运行环境及文件原有风格。输出必须严格采用以下格式：先用简短中文说明修改点，然后单独输出一个完整文件代码块，代码块必须带正确语言标识。代码块中必须是可直接替换当前文件的完整内容，不要省略，不要用 diff，不要用省略号。若用户只要求建议而不要求改文件，也仍给出完整文件。";
            String user="文件名："+fileName+"\n当前文件完整内容：\n"+currentContent+"\n\n用户要求：\n"+request;
            new Thread(()->{
                String result=null,error=null;try{result=AiClient.complete(activity,system,user);}catch(Exception e){error=e.getMessage();}
                final String output=result,problem=error;
                activity.runOnUiThread(()->{
                    send.setEnabled(true);
                    if(problem!=null){answer.setText("请求失败：\n"+problem);return;}
                    answer.setText(output);
                    String code=extractCode(output);
                    if(code!=null){pending[0]=code;apply.setEnabled(true);}
                    else{pending[0]=null;apply.setEnabled(false);answer.append("\n\n未检测到代码块，因此不能直接应用。请让 AI 返回完整代码块。");}
                });
            }).start();
        });
        apply.setOnClickListener(v->{if(pending[0]!=null){listener.onApply(pending[0]);dialog.dismiss();}});
        dialog.setContentView(page);Window w=dialog.getWindow();if(w!=null){w.setBackgroundDrawableResource(android.R.color.transparent);w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);w.setLayout(-1,-1);}dialog.show();if(dialog.getWindow()!=null)dialog.getWindow().setLayout(-1,-1);
    }
    private static String extractCode(String response){
        Matcher m=Pattern.compile("```[^\\n]*\\n([\\s\\S]*?)```").matcher(response);
        String found=null;while(m.find())found=m.group(1);
        return found==null?null:found.replaceAll("\\s+$","");
    }
}
