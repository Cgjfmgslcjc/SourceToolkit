package com.sourcetoolkit.app;

import android.content.Context;
import android.security.KeyPairGeneratorSpec;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import java.math.BigInteger;
import java.security.KeyStore;
import java.util.Calendar;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.security.auth.x500.X500Principal;

public final class AiConfig {
    private static final String PREF="source_toolkit_ai";
    private static final String ALIAS="SourceToolkitAiKey";
    private AiConfig(){}

    public static String provider(Context c){return c.getSharedPreferences(PREF,0).getString("provider","DeepSeek");}
    public static String model(Context c){return c.getSharedPreferences(PREF,0).getString("model",provider(c).equals("OpenAI")?"gpt-4o-mini":"deepseek-chat");}
    public static String endpoint(Context c){
        String saved=c.getSharedPreferences(PREF,0).getString("endpoint","");
        if(!saved.isEmpty())return saved;
        return provider(c).equals("OpenAI")?"https://api.openai.com/v1/chat/completions":"https://api.deepseek.com/chat/completions";
    }
    public static boolean configured(Context c){return !getKey(c).isEmpty()&&!model(c).trim().isEmpty()&&!endpoint(c).trim().isEmpty();}
    public static void save(Context c,String provider,String model,String endpoint,String key)throws Exception{
        android.content.SharedPreferences.Editor e=c.getSharedPreferences(PREF,0).edit();
        e.putString("provider",provider).putString("model",model.trim()).putString("endpoint",endpoint.trim());
        if(key!=null&&!key.trim().isEmpty())e.putString("key",encrypt(key.trim()));
        e.apply();
    }
    public static String getKey(Context c){
        String value=c.getSharedPreferences(PREF,0).getString("key","");
        if(value.isEmpty())return "";
        try{return decrypt(value);}catch(Exception e){return "";}
    }
    public static void clearKey(Context c){c.getSharedPreferences(PREF,0).edit().remove("key").apply();}

    private static SecretKey secretKey()throws Exception{
        KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
        if(ks.containsAlias(ALIAS))return (SecretKey)ks.getKey(ALIAS,null);
        KeyGenerator gen=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
        gen.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setRandomizedEncryptionRequired(true).build());
        return gen.generateKey();
    }
    private static String encrypt(String plain)throws Exception{
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,secretKey());
        byte[] encrypted=c.doFinal(plain.getBytes("UTF-8"));
        return Base64.encodeToString(c.getIV(),Base64.NO_WRAP)+":"+Base64.encodeToString(encrypted,Base64.NO_WRAP);
    }
    private static String decrypt(String value)throws Exception{
        String[] p=value.split(":",2);if(p.length!=2)throw new Exception("Invalid key data");
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE,secretKey(),new GCMParameterSpec(128,Base64.decode(p[0],Base64.NO_WRAP)));
        return new String(c.doFinal(Base64.decode(p[1],Base64.NO_WRAP)),"UTF-8");
    }
}
