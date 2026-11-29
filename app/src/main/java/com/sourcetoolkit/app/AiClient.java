package com.sourcetoolkit.app;

import android.content.Context;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;

public final class AiClient {
    private AiClient(){}
    public static String complete(Context context,String system,String user)throws Exception{
        if(!AiConfig.configured(context))throw new IOException("请先在设置中配置 AI API Key、模型和接口地址");
        HttpURLConnection connection=null;
        try{
            URL url=new URL(AiConfig.endpoint(context));
            connection=(HttpURLConnection)url.openConnection();
            connection.setRequestMethod("POST");
            connection.setConnectTimeout(20000);
            connection.setReadTimeout(90000);
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type","application/json; charset=utf-8");
            connection.setRequestProperty("Authorization","Bearer "+AiConfig.getKey(context));
            JSONObject body=new JSONObject();
            body.put("model",AiConfig.model(context));
            body.put("temperature",0.2);
            JSONArray messages=new JSONArray();
            messages.put(new JSONObject().put("role","system").put("content",system));
            messages.put(new JSONObject().put("role","user").put("content",user));
            body.put("messages",messages);
            byte[] bytes=body.toString().getBytes("UTF-8");
            connection.setFixedLengthStreamingMode(bytes.length);
            try(OutputStream out=connection.getOutputStream()){out.write(bytes);}
            int status=connection.getResponseCode();
            InputStream stream=status>=200&&status<300?connection.getInputStream():connection.getErrorStream();
            String response;
            try(BufferedReader reader=new BufferedReader(new InputStreamReader(stream,"UTF-8"))){
                StringBuilder b=new StringBuilder();String line;while((line=reader.readLine())!=null)b.append(line);response=b.toString();
            }
            if(status<200||status>=300){
                String message=response;
                try{JSONObject error=new JSONObject(response);if(error.optJSONObject("error")!=null)message=error.getJSONObject("error").optString("message",response);}catch(Exception ignored){}
                throw new IOException("API 请求失败（HTTP "+status+"）："+message);
            }
            JSONObject result=new JSONObject(response);
            JSONArray choices=result.optJSONArray("choices");
            if(choices==null||choices.length()==0)throw new IOException("API 返回中没有 choices");
            JSONObject message=choices.getJSONObject(0).optJSONObject("message");
            if(message==null)throw new IOException("API 返回中没有 message");
            String content=message.optString("content","").trim();
            if(content.isEmpty())throw new IOException("AI 返回了空内容");
            return content;
        }finally{if(connection!=null)connection.disconnect();}
    }
}
