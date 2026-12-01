package com.winlator.cmod;

import android.os.Bundle;
import android.app.Activity;
import android.widget.TextView;
import android.view.Gravity;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // Создаем простой текстовый экран
        TextView textView = new TextView(this);
        textView.setText("Winlator запущен!\n(Это тестовая заглушка)");
        textView.setTextSize(24);
        textView.setGravity(Gravity.CENTER);
        
        setContentView(textView);
    }
}