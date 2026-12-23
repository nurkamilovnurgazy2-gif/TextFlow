package com.textflow.app;

import org.json.*;
import java.util.*;

public class Snippet {
    public static final String NO_CATEGORY = "Без категории";
    public String shortcut;
    public String text;
    public int delayMs;
    public String category;

    public Snippet(String shortcut,String text,int delayMs,String category) {
        this.shortcut=shortcut; this.text=text; this.delayMs=delayMs;
        this.category=category==null||category.trim().isEmpty()?NO_CATEGORY:category.trim();
    }

    /** Записи 1.2.1 не имеют category и получают «Без категории». */
    static Snippet fromJson(JSONObject o) throws JSONException {
        String k=o.getString("shortcut"), t=o.getString("text");
        if(k.isEmpty()||t.isEmpty()) throw new JSONException("empty");
        return new Snippet(k,t,Math.max(0,Math.min(2000,o.optInt("delayMs",25))),
            o.isNull("category")?null:o.optString("category"));
    }

    static ArrayList<Snippet> listFromJson(JSONArray a) throws JSONException {
        ArrayList<Snippet> r=new ArrayList<>();
        for(int i=0;i<a.length();i++) r.add(fromJson(a.getJSONObject(i)));
        return r;
    }

    static JSONArray listToJson(List<Snippet> list) throws JSONException {
        JSONArray a=new JSONArray();
        for(Snippet s:list) a.put(new JSONObject().put("shortcut",s.shortcut).put("text",s.text)
            .put("delayMs",s.delayMs).put("category",s.category));
        return a;
    }
}
