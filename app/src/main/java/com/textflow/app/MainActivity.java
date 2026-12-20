package com.textflow.app;

import android.app.*;
import android.os.Bundle;
import android.content.*;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import org.json.*;
import java.util.*;

public class MainActivity extends Activity {
    LinearLayout list;
    ArrayList<Snippet> snippets = new ArrayList<>();
    EditText pauseInput;
    CheckBox chainBox;

    int dp(float n) { return (int)(n * getResources().getDisplayMetrics().density + .5f); }
    android.content.SharedPreferences prefs() { return getSharedPreferences("TextFlowPrefs", MODE_PRIVATE); }

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        load();
        ScrollView scroll = new ScrollView(this);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(1);
        page.setPadding(dp(18),dp(22),dp(18),dp(24));
        page.setBackgroundColor(0xFFF5F7FB);
        scroll.addView(page);

        TextView title = new TextView(this);
        title.setText("TextFlow");
        title.setTextSize(30);
        title.setTextColor(0xFF172033);
        title.setTypeface(null,1);
        page.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Умные сокращения и цепочки сообщений");
        sub.setTextSize(14);
        sub.setTextColor(0xFF667085);
        page.addView(sub);

        page.addView(heading("Мои сообщения"));
        TextView info = new TextView(this);
        info.setText("Введите сокращение и текст. Сообщения вставляются по порядку списка. Можно добавить до 50 сообщений.");
        info.setTextColor(0xFF667085);
        info.setTextSize(13);
        page.addView(info);

        list = new LinearLayout(this);
        list.setOrientation(1);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1,-2);
        lp.topMargin=dp(10);
        page.addView(list,lp);
        renderRows();

        Button add = button("+ Добавить сообщение");
        page.addView(add);
        add.setOnClickListener(v -> editSnippet(-1));

        page.addView(heading("Настройки цепочки"));
        chainBox = new CheckBox(this);
        chainBox.setText("Автоматически продолжать цепочку");
        chainBox.setTextColor(0xFF344054);
        chainBox.setChecked(prefs().getBoolean("chain",true));
        page.addView(chainBox);
        chainBox.setOnCheckedChangeListener((v,c)->prefs().edit().putBoolean("chain",c).apply());

        TextView pauseLabel = new TextView(this);
        pauseLabel.setText("Пауза между сообщениями (мс)");
        pauseLabel.setTextColor(0xFF344054);
        LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(-1,-2);
        pl.topMargin=dp(12);
        page.addView(pauseLabel,pl);
        pauseInput = new EditText(this);
        pauseInput.setSingleLine(true);
        pauseInput.setInputType(2);
        pauseInput.setHint("Например, 500");
        pauseInput.setText(String.valueOf(prefs().getInt("pause",500)));
        page.addView(pauseInput);

        Button save = button("Сохранить настройки");
        page.addView(save);
        save.setOnClickListener(v -> {
            int pause=parse(pauseInput.getText().toString(),500,0,60000);
            prefs().edit().putInt("pause",pause).apply();
            pauseInput.setText(String.valueOf(pause));
            Toast.makeText(this,"Настройки сохранены",Toast.LENGTH_SHORT).show();
        });

        page.addView(heading("Клавиатура TextFlow"));
        TextView help = new TextView(this);
        help.setText("1. Откройте настройки клавиатур Android и включите TextFlow.\n2. Выберите TextFlow как текущую клавиатуру.\n3. В любом обычном текстовом поле напечатайте сокращение и нажмите пробел.\n\nКнопки Старт, Стоп и Продолжить появятся на клавиатуре во время цепочки. Не используйте стороннюю клавиатуру для ввода паролей или конфиденциальных данных.");
        help.setTextColor(0xFF475467);
        help.setTextSize(14);
        page.addView(help);

        Button settings = button("Открыть настройки клавиатур");
        page.addView(settings);
        settings.setOnClickListener(v->startActivity(new Intent("android.settings.INPUT_METHOD_SETTINGS")));
        Button choose = button("Выбрать TextFlow");
        page.addView(choose);
        choose.setOnClickListener(v->((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showInputMethodPicker());

        setContentView(scroll);
    }

    int parse(String s,int def,int min,int max) {
        try { return Math.max(min,Math.min(max,Integer.parseInt(s.trim()))); }
        catch(Exception e) { return def; }
    }

    TextView heading(String s) {
        TextView t=new TextView(this);
        t.setText(s); t.setTextSize(19); t.setTypeface(null,1); t.setTextColor(0xFF172033);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);
        p.topMargin=dp(24); p.bottomMargin=dp(8); t.setLayoutParams(p);
        return t;
    }

    Button button(String s) {
        Button b=new Button(this);
        b.setText(s);
        return b;
    }

    void renderRows() {
        list.removeAllViews();
        if(snippets.isEmpty()) {
            TextView empty=new TextView(this);
            empty.setText("Пока нет сообщений. Добавьте первое.");
            empty.setTextColor(0xFF667085);
            list.addView(empty);
        }
        for(int i=0;i<snippets.size();i++) {
            final int ix=i;
            Snippet sn=snippets.get(i);
            LinearLayout card=new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(10),dp(8),dp(10),dp(8));
            card.setBackgroundColor(0xFFFFFFFF);
            LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);
            cp.bottomMargin=dp(7);
            list.addView(card,cp);

            TextView label=new TextView(this);
            label.setText((i+1)+". "+sn.shortcut+"  →  "+sn.text);
            label.setTextColor(0xFF344054);
            label.setTextSize(14);
            label.setMaxLines(3);
            card.addView(label);

            TextView delay=new TextView(this);
            delay.setText("Скорость этого сообщения: "+sn.delayMs+" мс/символ");
            delay.setTextSize(12);
            delay.setTextColor(0xFF667085);
            card.addView(delay);

            LinearLayout actions=new LinearLayout(this);
            actions.setOrientation(0);
            card.addView(actions);
            Button up=smallButton("↑");
            Button down=smallButton("↓");
            Button edit=smallButton("Изменить");
            Button del=smallButton("Удалить");
            actions.addView(up); actions.addView(down); actions.addView(edit); actions.addView(del);
            up.setEnabled(ix>0); down.setEnabled(ix<snippets.size()-1);
            up.setOnClickListener(v->{Collections.swap(snippets,ix,ix-1);save();renderRows();});
            down.setOnClickListener(v->{Collections.swap(snippets,ix,ix+1);save();renderRows();});
            edit.setOnClickListener(v->editSnippet(ix));
            del.setOnClickListener(v->{snippets.remove(ix);save();renderRows();});
            label.setOnClickListener(v->editSnippet(ix));
        }
    }

    Button smallButton(String s) {
        Button b=new Button(this);
        b.setText(s);
        b.setTextSize(11);
        b.setPadding(dp(2),0,dp(2),0);
        return b;
    }

    void editSnippet(int index) {
        if(index<0 && snippets.size()>=50) {
            Toast.makeText(this,"Максимум 50 сообщений",Toast.LENGTH_SHORT).show();
            return;
        }
        LinearLayout box=new LinearLayout(this);
        box.setOrientation(1);
        box.setPadding(dp(8),0,dp(8),0);
        EditText key=new EditText(this);
        key.setSingleLine(true);
        key.setHint("Сокращение, например ;привет");
        EditText value=new EditText(this);
        value.setHint("Текст сообщения");
        value.setMinLines(3);
        EditText delay=new EditText(this);
        delay.setSingleLine(true);
        delay.setInputType(2);
        delay.setHint("Скорость печати, мс/символ (например 25)");
        box.addView(key); box.addView(value); box.addView(delay);
        if(index>=0) {
            Snippet old=snippets.get(index);
            key.setText(old.shortcut); value.setText(old.text); delay.setText(String.valueOf(old.delayMs));
        } else delay.setText("25");
        new AlertDialog.Builder(this)
            .setTitle(index<0?"Новое сообщение":"Изменить сообщение")
            .setView(box)
            .setNegativeButton("Отмена",null)
            .setPositiveButton("Сохранить",(d,w)->{
                String k=key.getText().toString().trim();
                String val=value.getText().toString();
                int ms=parse(delay.getText().toString(),25,0,2000);
                if(k.isEmpty()||val.isEmpty()) {
                    Toast.makeText(this,"Заполните сокращение и текст",Toast.LENGTH_SHORT).show();
                    return;
                }
                Snippet updated=new Snippet(k,val,ms);
                if(index>=0) snippets.set(index,updated); else snippets.add(updated);
                save(); renderRows();
            }).show();
    }

    void load() {
        try {
            JSONArray a=new JSONArray(prefs().getString("snippets","[]"));
            for(int i=0;i<a.length();i++) {
                JSONObject o=a.getJSONObject(i);
                snippets.add(new Snippet(o.getString("shortcut"),o.getString("text"),o.optInt("delayMs",25)));
            }
        } catch(Exception ignored) {}
    }

    void save() {
        JSONArray a=new JSONArray();
        for(Snippet s:snippets) {
            JSONObject o=new JSONObject();
            try { o.put("shortcut",s.shortcut); o.put("text",s.text); o.put("delayMs",s.delayMs); a.put(o); }
            catch(Exception ignored) {}
        }
        prefs().edit().putString("snippets",a.toString()).apply();
    }
}
