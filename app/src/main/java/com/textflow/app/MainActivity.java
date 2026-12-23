package com.textflow.app;

import android.app.*;
import android.os.Bundle;
import android.net.Uri;
import java.io.*;
import java.nio.charset.StandardCharsets;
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
    Button filterButton;
    String filter;
    static final int EXPORT=1, IMPORT=2;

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

        filterButton=button("Все категории");
        page.addView(filterButton);
        filterButton.setOnClickListener(v->chooseFilter());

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

        page.addView(heading("Резервная копия"));
        Button exp=button("Экспорт в JSON");
        page.addView(exp);
        exp.setOnClickListener(v->pickFile(Intent.ACTION_CREATE_DOCUMENT,EXPORT));
        Button imp=button("Импорт из JSON");
        page.addView(imp);
        imp.setOnClickListener(v->pickFile(Intent.ACTION_OPEN_DOCUMENT,IMPORT));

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
        boolean exists=false;
        for(Snippet s:snippets) if(s.category.equals(filter)) exists=true;
        if(!exists) filter=null;
        filterButton.setText(filter==null?"Все категории":"Категория: "+filter);
        if(snippets.isEmpty()) {
            TextView empty=new TextView(this);
            empty.setText("Пока нет сообщений. Добавьте первое.");
            empty.setTextColor(0xFF667085);
            list.addView(empty);
        }
        for(int i=0;i<snippets.size();i++) {
            final int ix=i;
            Snippet sn=snippets.get(i);
            if(filter!=null&&!filter.equals(sn.category)) continue;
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
            delay.setText("Скорость этого сообщения: "+sn.delayMs+" мс/символ\n"+sn.category);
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
            up.setEnabled(filter==null&&ix>0); down.setEnabled(filter==null&&ix<snippets.size()-1);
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
        EditText category=new EditText(this);
        category.setSingleLine(true);
        category.setHint("Категория (необязательно)");
        box.addView(key); box.addView(value); box.addView(delay); box.addView(category);
        if(index>=0) {
            Snippet old=snippets.get(index);
            key.setText(old.shortcut); value.setText(old.text); delay.setText(String.valueOf(old.delayMs)); category.setText(old.category);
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
                if(k.matches("(?s).*\\s.*")) { toast("Сокращение не должно содержать пробелы"); return; }
                for(int j=0;j<snippets.size();j++)
                    if(j!=index&&snippets.get(j).shortcut.equals(k)) { toast("Такое сокращение уже есть"); return; }
                Snippet updated=new Snippet(k,val,ms,category.getText().toString());
                if(index>=0) snippets.set(index,updated); else snippets.add(updated);
                save(); renderRows();
            }).show();
    }

    void load() {
        snippets.clear();
        try { snippets.addAll(Snippet.listFromJson(new JSONArray(prefs().getString("snippets","[]")))); }
        catch(Exception ignored) {}
    }

    void save() {
        try { prefs().edit().putString("snippets",Snippet.listToJson(snippets).toString()).apply(); }
        catch(JSONException e) { toast("Не удалось сохранить"); }
    }

    void toast(String s) { Toast.makeText(this,s,Toast.LENGTH_LONG).show(); }

    void pickFile(String action,int code) {
        Intent i=new Intent(action);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType(code==EXPORT?"application/json":"*/*");
        if(code==EXPORT) i.putExtra(Intent.EXTRA_TITLE,"textflow-backup.json");
        try { startActivityForResult(i,code); }
        catch(ActivityNotFoundException e) { toast("Нет приложения для работы с файлами"); }
    }

    @Override protected void onActivityResult(int code,int result,Intent data) {
        super.onActivityResult(code,result,data);
        if(result!=RESULT_OK||data==null||data.getData()==null) return;
        if(code==EXPORT) exportTo(data.getData());
        else if(code==IMPORT) importFrom(data.getData());
    }

    void exportTo(Uri uri) {
        try(OutputStream out=getContentResolver().openOutputStream(uri,"wt")) {
            JSONObject root=new JSONObject().put("app","TextFlow").put("formatVersion",1)
                .put("snippets",Snippet.listToJson(snippets))
                .put("settings",new JSONObject().put("chain",prefs().getBoolean("chain",true))
                    .put("pause",prefs().getInt("pause",500)));
            out.write(root.toString(2).getBytes(StandardCharsets.UTF_8));
            toast("Экспорт выполнен");
        } catch(Exception e) { toast("Ошибка экспорта"); }
    }

    /** Файл проверяется целиком до замены данных. */
    void importFrom(Uri uri) {
        try(InputStream in=getContentResolver().openInputStream(uri)) {
            ByteArrayOutputStream buf=new ByteArrayOutputStream();
            byte[] chunk=new byte[8192];
            for(int n;(n=in.read(chunk))!=-1;) {
                buf.write(chunk,0,n);
                if(buf.size()>2_000_000) throw new IOException("too big");
            }
            JSONObject root=new JSONObject(new String(buf.toByteArray(),StandardCharsets.UTF_8));
            if(!"TextFlow".equals(root.getString("app"))||root.getInt("formatVersion")!=1) throw new JSONException("format");
            ArrayList<Snippet> incoming=Snippet.listFromJson(root.getJSONArray("snippets"));
            if(incoming.size()>50) throw new JSONException("limit");
            JSONObject set=root.getJSONObject("settings");
            boolean chain=set.getBoolean("chain");
            int pause=Math.max(0,Math.min(60000,set.getInt("pause")));
            new AlertDialog.Builder(this)
                .setTitle("Восстановить из файла?")
                .setMessage("Текущие сообщения и настройки будут заменены. Сообщений в файле: "+incoming.size())
                .setNegativeButton("Отмена",null)
                .setPositiveButton("Заменить",(x,w)->{
                    snippets.clear(); snippets.addAll(incoming); save();
                    prefs().edit().putInt("pause",pause).apply();
                    chainBox.setChecked(chain);
                    prefs().edit().putBoolean("chain",chain).apply();
                    pauseInput.setText(String.valueOf(pause));
                    filter=null; renderRows();
                    toast("Данные восстановлены");
                }).show();
        } catch(Exception e) { toast("Файл не подходит. Данные не изменены."); }
    }

    void chooseFilter() {
        TreeSet<String> names=new TreeSet<>();
        for(Snippet s:snippets) names.add(s.category);
        ArrayList<String> items=new ArrayList<>(names);
        items.add(0,"Все категории");
        new AlertDialog.Builder(this).setTitle("Категория")
            .setItems(items.toArray(new String[0]),(d,w)->{filter=w==0?null:items.get(w);renderRows();})
            .show();
    }
}
