package com.sourcetoolkit.app;
import android.app.*;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import org.json.JSONObject;

public final class AiModAssistantDialog {
 public interface ApplyListener { void onApply(JSONObject files) throws Exception; }
 private AiModAssistantDialog(){}
 public static void show(Activity a,String name,String context,ApplyListener listener){
  if(!AiConfig.configured(a)){new AlertDialog.Builder(a).setTitle("尚未配置 AI").setMessage("请先在设置中填写 AI API Key。").setPositiveButton("去设置",(d,w)->a.startActivity(new android.content.Intent(a,AiSettingsActivity.class))).setNegativeButton("取消",null).show();return;}
  Dialog dialog=new Dialog(a);LinearLayout page=new LinearLayout(a);page.setOrientation(1);page.setPadding(16,14,16,12);page.setBackgroundColor(0xFF0B0E10);
  TextView title=new TextView(a);title.setText("AI 整个模组助手");title.setTextColor(0xFFE6EAED);title.setTextSize(18);title.setTypeface(null,1);page.addView(title);
  TextView sub=new TextView(a);sub.setText("模组："+name+"。描述你想创建或修改的功能，AI 将生成多文件变更。");sub.setTextColor(0xFF9AA5AD);sub.setTextSize(11);sub.setPadding(0,6,0,8);page.addView(sub);
  ScrollView scroll=new ScrollView(a);TextView output=new TextView(a);output.setText("输入一句话需求，AI 会生成完整文件清单。");output.setTextColor(0xFFE6EAED);output.setTextSize(12);output.setPadding(10,10,10,10);output.setBackgroundColor(0xFF12171B);scroll.addView(output);page.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
  EditText prompt=new EditText(a);prompt.setHint("例如：制作一个可以切换三种射击模式的武器模组…");prompt.setHintTextColor(0xFF9AA5AD);prompt.setTextColor(0xFFE6EAED);prompt.setGravity(Gravity.TOP);prompt.setMinLines(3);prompt.setMaxLines(5);prompt.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);prompt.setPadding(10,8,10,8);prompt.setBackgroundColor(0xFF12171B);LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(-1,-2);pp.topMargin=8;page.addView(prompt,pp);
  LinearLayout actions=new LinearLayout(a);Button send=new Button(a);send.setText("生成 / 修改模组");send.setAllCaps(false);Button apply=new Button(a);apply.setText("应用全部变更");apply.setAllCaps(false);apply.setEnabled(false);actions.addView(send,new LinearLayout.LayoutParams(0,48,1));LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(0,48,1);ap.leftMargin=8;actions.addView(apply,ap);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=8;page.addView(actions,lp);
  final JSONObject[] pending={null};
  send.setOnClickListener(v->{String request=prompt.getText().toString().trim();if(request.isEmpty()){Toast.makeText(a,"请先描述模组需求",Toast.LENGTH_SHORT).show();return;}send.setEnabled(false);apply.setEnabled(false);output.setText("AI 正在规划模组结构并生成文件…");
   String system="你是专业的 Garry's Mod / Source Engine 模组开发工程师。用户要求一次性创建完整模组或修改现有模组。结合现有文件按需创建、修改文件，保持未涉及文件不变；检查客户端/服务端逻辑、AddCSLuaFile/include 路径、GMod API、资源目录和依赖。只输出一个严格合法的 JSON 对象，不要 Markdown 围栏或额外文字，结构为 {\"summary\":\"中文说明\",\"files\":{\"相对模组根目录的文件路径\":\"该文件完整内容\"}}。每个文件值必须是完整内容，不是 diff，不得省略。路径不能包含 ..。创建新模组时必须生成合理 addon.json 及所需文件。";
   String user="模组名称："+name+"\n现有文件（JSON）：\n"+context+"\n\n用户的一句话需求：\n"+request;
   new Thread(()->{String raw=null,error=null;try{raw=AiClient.complete(a,system,user);}catch(Exception e){error=e.getMessage();}final String result=raw,problem=error;a.runOnUiThread(()->{send.setEnabled(true);if(problem!=null){output.setText("请求失败：\n"+problem);return;}try{JSONObject root=new JSONObject(result.trim());JSONObject files=root.optJSONObject("files");if(files==null||files.length()==0)throw new Exception("AI 返回结果中没有 files 文件清单");pending[0]=root;StringBuilder b=new StringBuilder("修改方案：\n").append(root.optString("summary","已生成文件变更")).append("\n\n将新增或覆盖 ").append(files.length()).append(" 个文件：\n");java.util.Iterator<String> it=files.keys();while(it.hasNext())b.append("• ").append(it.next()).append('\n');output.setText(b.toString());apply.setEnabled(true);}catch(Exception e){pending[0]=null;output.setText("无法解析 AI 返回的 JSON 文件清单：\n"+e.getMessage()+"\n\n原始结果：\n"+result);}});});
  });
  apply.setOnClickListener(v->{if(pending[0]!=null)try{listener.onApply(pending[0].getJSONObject("files"));Toast.makeText(a,"模组文件变更已应用",Toast.LENGTH_LONG).show();dialog.dismiss();}catch(Exception e){Toast.makeText(a,"应用失败："+e.getMessage(),Toast.LENGTH_LONG).show();}});
  dialog.setContentView(page);dialog.show();if(dialog.getWindow()!=null){dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);dialog.getWindow().setLayout(-1,-1);dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);}
 }
}
