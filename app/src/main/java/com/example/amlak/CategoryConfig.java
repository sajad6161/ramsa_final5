package com.example.amlak;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import java.util.ArrayList;

/** User-customizable category names, icons and order. */
public final class CategoryConfig {
    private static final String PREF="amlak_ui";
    private static final String KEY_CATEGORIES="category_names";
    private static final String KEY_ICONS="category_icons";
    private static final String[] DEFAULT_NAMES={"همه املاک","اجاره مسکونی","فروش مسکونی","فروش تجاری","اجاره تجاری","زمین و کلنگی","مشارکت"};
    private static final String[] DEFAULT_ICONS={"⌂","⌂","▦","▤","▣","◇","✧"};
    private CategoryConfig(){}
    public static String[] names(Context c){ return read(c,KEY_CATEGORIES,DEFAULT_NAMES); }
    public static String[] icons(Context c){ String[] a=read(c,KEY_ICONS,DEFAULT_ICONS); String[] n=names(c); if(a.length!=n.length){String[] fixed=new String[n.length];for(int i=0;i<n.length;i++)fixed[i]=i<a.length?a[i]:"◆";return fixed;}return a; }
    private static String[] read(Context c,String key,String[] fallback){try{JSONArray a=new JSONArray(c.getSharedPreferences(PREF,0).getString(key,""));if(a.length()<2)return fallback.clone();String[] out=new String[a.length()];for(int i=0;i<a.length();i++)out[i]=a.optString(i);return out;}catch(Exception e){return fallback.clone();}}
    public static boolean save(Context c,String names,String icons){try{String[] n=lines(names),i=lines(icons);if(n.length<2||n.length>20||i.length!=n.length||!"همه املاک".equals(n[0]))return false;JSONArray na=new JSONArray(),ia=new JSONArray();for(int x=0;x<n.length;x++){if(n[x].trim().isEmpty()||n[x].length()>32||i[x].trim().isEmpty())return false;na.put(n[x].trim());ia.put(i[x].trim());}c.getSharedPreferences(PREF,0).edit().putString(KEY_CATEGORIES,na.toString()).putString(KEY_ICONS,ia.toString()).commit();return true;}catch(Exception e){return false;}}
    private static String[] lines(String s){String[] raw=s.split("\\r?\\n");ArrayList<String> out=new ArrayList<>();for(String x:raw)if(!x.trim().isEmpty())out.add(x.trim());return out.toArray(new String[0]);}
    public static void reset(Context c){c.getSharedPreferences(PREF,0).edit().remove(KEY_CATEGORIES).remove(KEY_ICONS).commit();}
}
