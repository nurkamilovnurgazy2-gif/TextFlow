package com.textflow.app;

import android.inputmethodservice.InputMethodService;
import android.view.*;
import android.view.inputmethod.InputConnection;
import android.os.*;
import android.widget.*;
import org.json.*;
import java.util.*;

public class TextFlowIme extends InputMethodService {
    Handler handler = new Handler(Looper.getMainLooper());
    ArrayList<Snippet> snippets = new ArrayList<>();
    LinearLayout keyboard;
    ArrayList<Snippet> activeSequence = new ArrayList<>();
    int textIndex=0, charIndex=0;
    boolean running=false, paused=false, cancelled=false;

    @Override public View onCreateInputView() {
        keyboard=new LinearLayout(this);
        keyboard.setOrientation(LinearLayout.VERTICAL);
        keyboard.setPadding(3,3,3,3);
        keyboard.setBackgroundColor(0xFFE9ECF5);
        addLetterRow("йцукенгшщзх");
        addLetterRow("фывапролджэ");
        addLetterRow("ячсмитьбю");
        addSymbolRow(";.,?!-_");
        LinearLayout row=new LinearLayout(this);
        row.addView(key("Пробел",v->type(" ")),new LinearLayout.LayoutParams(0,dp(46),2));
        row.addView(key("↵",v->type("\n")),new LinearLayout.LayoutParams(0,dp(46),1));
        row.addView(key("⌫",v->{InputConnection ic=getCurrentInputConnection();if(ic!=null)ic.deleteSurroundingText(1,0);}),new LinearLayout.LayoutParams(0,dp(46),1));
        keyboard.addView(row);
        LinearLayout controls=new LinearLayout(this);
        controls.addView(key("Старт",v->resumeSequence()),new LinearLayout.LayoutParams(0,dp(42),1));
        controls.addView(key("Стоп",v->stopSequence()),new LinearLayout.LayoutParams(0,dp(42),1));
        controls.addView(key("Продолжить",v->resumeSequence()),new LinearLayout.LayoutParams(0,dp(42),1));
        keyboard.addView(controls);
        TextView note=new TextView(this);
        note.setText("TextFlow • сокращение + пробел = запуск цепочки");
        note.setTextColor(0xFF475467);
        note.setTextSize(11);
        note.setPadding(5,2,5,2);
        keyboard.addView(note);
        return keyboard;
    }

    int dp(int x){return (int)(x*getResources().getDisplayMetrics().density+.5f);}
    Button key(String s,android.view.View.OnClickListener l){Button b=new Button(this);b.setText(s);b.setTextSize(12);b.setPadding(1,0,1,0);b.setOnClickListener(l);return b;}
    void addLetterRow(String letters) {
        LinearLayout row=new LinearLayout(this);
        for(int i=0;i<letters.length();i++) {
            final String ch=String.valueOf(letters.charAt(i));
            row.addView(key(ch,v->type(ch)),new LinearLayout.LayoutParams(0,dp(43),1));
        }
        keyboard.addView(row);
    }

    void addSymbolRow(String symbols) {
        LinearLayout row=new LinearLayout(this);
        for(int i=0;i<symbols.length();i++) {
            final String ch=String.valueOf(symbols.charAt(i));
            row.addView(key(ch,v->type(ch)),new LinearLayout.LayoutParams(0,dp(38),1));
        }
        keyboard.addView(row);
    }

    void type(String value) {
        InputConnection ic=getCurrentInputConnection();
        if(ic==null)return;
        if(" ".equals(value)) {
            CharSequence before=ic.getTextBeforeCursor(300,0);
            String preceding=before==null?"":before.toString();
            int tokenStart=preceding.length();
            while(tokenStart>0&&!Character.isWhitespace(preceding.charAt(tokenStart-1)))tokenStart--;
            String last=preceding.substring(tokenStart);
            load();
            int found=-1;
            for(int i=0;i<snippets.size();i++) if(snippets.get(i).shortcut.equals(last)){found=i;break;}
            if(found>=0) {
                ic.deleteSurroundingText(last.length(),0);
                handler.removeCallbacksAndMessages(null);
                activeSequence.clear();
                activeSequence.add(snippets.get(found));
                boolean chain=getSharedPreferences("TextFlowPrefs",0).getBoolean("chain",true);
                if(chain) for(int i=found+1;i<snippets.size();i++) activeSequence.add(snippets.get(i));
                textIndex=0; charIndex=0; cancelled=false; paused=false; running=true;
                runNextCharacter();
                return;
            }
        }
        ic.commitText(value,1);
    }

    void runNextCharacter() {
        if(!running||paused||cancelled)return;
        if(textIndex>=activeSequence.size()){running=false;return;}
        Snippet current=activeSequence.get(textIndex);
        if(charIndex>=current.text.length()) {
            textIndex++; charIndex=0;
            if(textIndex<activeSequence.size()) {
                InputConnection ic=getCurrentInputConnection();
                if(ic!=null)ic.commitText("\n",1);
                int pause=getSharedPreferences("TextFlowPrefs",0).getInt("pause",500);
                handler.postDelayed(()->runNextCharacter(),pause);
            } else running=false;
            return;
        }
        InputConnection ic=getCurrentInputConnection();
        if(ic==null){running=false;return;}
        int codePoint=current.text.codePointAt(charIndex);
        ic.commitText(new String(Character.toChars(codePoint)),1);
        charIndex+=Character.charCount(codePoint);
        handler.postDelayed(()->runNextCharacter(),Math.max(0,current.delayMs));
    }

    void resumeSequence() {
        if(activeSequence.isEmpty())return;
        if(cancelled){cancelled=false;}
        paused=false;running=true;handler.removeCallbacksAndMessages(null);runNextCharacter();
    }

    void stopSequence() {
        paused=true;running=false;handler.removeCallbacksAndMessages(null);
    }

    void load() {
        snippets.clear();
        try { snippets.addAll(Snippet.listFromJson(new JSONArray(getSharedPreferences("TextFlowPrefs",0).getString("snippets","[]")))); }
        catch(Exception ignored) {}
    }

    // При смене поля ввода цепочка останавливается, чтобы текст не попал в другое окно.
    @Override public void onFinishInput() {
        stopSequence();
        super.onFinishInput();
    }

    @Override public void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
