package com.xoman9.aaudioswitch;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;

public final class MainActivity extends Activity {
    private static final int INK = Color.rgb(20,35,53), MUTED = Color.rgb(83,99,117);
    private SharedPreferences prefs;
    private RadioGroup group;
    private TextView status;
    private Button save;
    private final int[] ids = new int[5];
    private final String[] titles = {"Android Auto 車機", "手機藍牙 A2DP", "手機喇叭", "自動切換", "K 歌模式（藍牙＋FM）"};
    private final String[] detail = {
        "不修改媒體規則，恢復 Android Auto 原生路由。",
        "A2DP 已連線時釋放第三方媒體；未連線則維持車機。",
        "先斷開藍牙及其他外接音訊裝置，再依 Android 預設路由播放。",
        "連線時若有 A2DP 優先手機藍牙，否則維持車機。",
        "實驗功能：藍牙伴奏傳到 FM 話筒，嘗試阻止 AA 取得車機媒體焦點。"
    };
    private int dp(int n) { return (int)(n*getResources().getDisplayMetrics().density+.5f); }
    private TextView text(LinearLayout root, String s, int sp, boolean bold, int color) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(sp); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        t.setLineSpacing(dp(3),1);
        root.addView(t,new LinearLayout.LayoutParams(-1,-2));
        return t;
    }
    private void space(LinearLayout root,int n) { root.addView(new View(this),new LinearLayout.LayoutParams(1,dp(n))); }
    private GradientDrawable bg(int color,int stroke,int radius) {
        GradientDrawable b=new GradientDrawable(); b.setColor(color); b.setCornerRadius(dp(radius));
        if(stroke!=0)b.setStroke(dp(1),stroke); return b;
    }
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        ScrollView scroll=new ScrollView(this); scroll.setFillViewport(true);
        scroll.setBackgroundColor(Color.rgb(246,248,251));
        LinearLayout root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(22),dp(28),dp(22),dp(28));
        scroll.addView(root,new ViewGroup.LayoutParams(-1,-2)); setContentView(scroll);
        text(root,"AA Audio Switch",30,true,INK);
        text(root,"v1.2.0 · 媒體音訊輸出",15,false,MUTED);
        space(root,24);
        text(root,"選擇輸出模式",20,true,INK);
        space(root,10);
        group=new RadioGroup(this); group.setOrientation(LinearLayout.VERTICAL);
        group.setBackground(bg(Color.WHITE,Color.rgb(218,225,233),12));
        group.setPadding(dp(12),dp(7),dp(12),dp(7));
        for(int i=0;i<5;i++){
            RadioButton rb=new RadioButton(this); ids[i]=View.generateViewId();rb.setId(ids[i]);
            android.text.SpannableString copy=new android.text.SpannableString(titles[i]+"\n"+detail[i]);
            copy.setSpan(new android.text.style.StyleSpan(Typeface.BOLD),0,titles[i].length(),0);
            copy.setSpan(new android.text.style.RelativeSizeSpan(.81f),titles[i].length()+1,copy.length(),0);
            copy.setSpan(new android.text.style.ForegroundColorSpan(MUTED),titles[i].length()+1,copy.length(),0);
            rb.setText(copy);rb.setTextSize(17);rb.setTextColor(INK);rb.setGravity(android.view.Gravity.CENTER_VERTICAL);
            rb.setPadding(dp(4),dp(12),dp(4),dp(12));rb.setMinHeight(dp(72));
            group.addView(rb,new RadioGroup.LayoutParams(-1,-2));
        }
        root.addView(group,new LinearLayout.LayoutParams(-1,-2));
        space(root,16);
        save=new Button(this);save.setText("儲存輸出模式");save.setAllCaps(false);save.setTextSize(17);
        save.setTextColor(Color.WHITE);save.setBackground(bg(Color.rgb(24,75,111),0,10));
        root.addView(save,new LinearLayout.LayoutParams(-1,dp(54)));
        space(root,12);
        status=text(root,"",15,true,INK);
        space(root,16);
        text(root,"生效方式",18,true,INK);
        text(root,"儲存後，拔除 USB 再重新連接 Android Auto。若政策未重新建立，停車後強制停止 Android Auto 再連線。不需重新啟動手機或切換 LSPosed 模組。",14,false,MUTED);
        space(root,12);
        text(root,"此版本只在 AA 政策註冊時讀取設定，不是即時切換。K 歌模式為實驗功能，若 FM 仍被靜音請改回手機藍牙模式。手機喇叭及藍牙仍由系統選擇實際裝置。畫面不代表當前音訊出口。",14,false,MUTED);
        space(root,12);
        text(root,"LSPosed 僅勾選 Android Auto。若音訊異常，選車機模式後重新連線，或停用模組並重新開機。請停車測試。",14,false,MUTED);
        try {
            // LSPosed API 93+ intercepts this mode, sharing only the non-sensitive output setting.
            prefs=getSharedPreferences(OutputMode.PREFS, Context.MODE_WORLD_READABLE);
            String mode=prefs.getString(OutputMode.KEY,null);
            if(!OutputMode.valid(mode)){
                // Match v1.0 default on first successful initialization.
                mode=OutputMode.BLUETOOTH;
                if(!prefs.edit().putString(OutputMode.KEY,mode).commit()) throw new IllegalStateException("write failed");
            }
            for(int i=0;i<5;i++)if(OutputMode.MODES[i].equals(mode))group.check(ids[i]);
            status.setText("已儲存："+label(mode)+"。重新連接 AA 後生效。");
        } catch(Throwable e){
            prefs=null;save.setEnabled(false);group.check(ids[0]);
            for(int i=0;i<group.getChildCount();i++)group.getChildAt(i).setEnabled(false);
            status.setText("設定共享未啟用。請啟用 LSPosed 模組（API 93+），重新開機後再開啟本程式。AA 將維持原生路由。");
        }
        group.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener(){ @Override public void onCheckedChanged(RadioGroup g,int id){
            if(prefs!=null)status.setText("尚未儲存，請按下儲存輸出模式。");
        }});
        save.setOnClickListener(new View.OnClickListener(){ @Override public void onClick(View v){
            if(prefs==null)return;
            String m=null;for(int i=0;i<ids.length;i++)if(ids[i]==group.getCheckedRadioButtonId())m=OutputMode.MODES[i];
            if(!OutputMode.valid(m))return;
            try{
                if(prefs.edit().putString(OutputMode.KEY,m).commit())
                    status.setText("已儲存："+label(m)+"。重新連接 AA 後生效。");
                else status.setText("儲存失敗，請重試。");
            }catch(Throwable e){status.setText("儲存失敗，請確認 LSPosed 設定共享。");}
        }});
    }
    private String label(String mode){for(int i=0;i<5;i++)if(OutputMode.MODES[i].equals(mode))return titles[i];return "車機";}
}
