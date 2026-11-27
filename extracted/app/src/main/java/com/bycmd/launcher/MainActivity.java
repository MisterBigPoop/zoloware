package com.bycmd.launcher;

import android.app.Activity;
import android.os.Bundle;
import android.os.Build;
import android.provider.Settings;
import android.content.Intent;
import android.net.Uri;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.graphics.Typeface;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.BufferedReader;
import java.io.InputStreamReader;

public class MainActivity extends Activity {
    private TextView status;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(32, 48, 32, 32);
        layout.setGravity(Gravity.CENTER_HORIZONTAL);
        layout.setBackgroundColor(0xFF10151D);

        TextView title = new TextView(this);
        title.setText("BYCMD 1.0.0");
        title.setTextColor(0xFFFFFFFF);
        title.setTextSize(26);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        layout.addView(title);

        TextView desc = new TextView(this);
        desc.setText("Standoff 2 overlay launcher • ARM64 • root required");
        desc.setTextColor(0xFFB8C2D1);
        desc.setTextSize(14);
        desc.setPadding(0, 14, 0, 28);
        layout.addView(desc);

        Button start = new Button(this);
        start.setText("ЗАПУСТИТЬ OVERLAY");
        layout.addView(start);

        status = new TextView(this);
        status.setTextColor(0xFFFFFFFF);
        status.setTextSize(14);
        status.setPadding(0, 24, 0, 0);
        status.setText("Статус: ожидание");
        layout.addView(status);

        TextView note = new TextView(this);
        note.setTextColor(0xFF9AA7B8);
        note.setTextSize(12);
        note.setPadding(0, 28, 0, 0);
        note.setText("Нужны root-доступ (KernelSU/Magisk) и разрешение отображения поверх окон.");
        layout.addView(note);

        setContentView(layout);
        start.setOnClickListener(v -> startOverlay());
    }

    private void startOverlay() {
        if (Build.VERSION.SDK_INT >= 23 && !Settings.canDrawOverlays(this)) {
            status.setText("Разреши отображение поверх окон и нажми запуск ещё раз.");
            Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + getPackageName()));
            startActivity(i);
            return;
        }
        try {
            File binDir = new File(getFilesDir(), "bin");
            if (!binDir.exists()) binDir.mkdirs();
            File executable = new File(binDir, "bycmd");
            try (InputStream in = getAssets().open("bin/bycmd");
                 FileOutputStream out = new FileOutputStream(executable)) {
                byte[] buffer = new byte[8192];
                int n;
                while ((n = in.read(buffer)) > 0) out.write(buffer, 0, n);
            }
            String path = executable.getAbsolutePath();
            String command = "chmod 755 '" + path + "' && nohup '" + path +
                "' >/data/local/tmp/bycmd.log 2>&1 &";
            Process p = new ProcessBuilder("su", "-c", command).redirectErrorStream(true).start();
            BufferedReader reader = new BufferedReader(new InputStreamReader(p.getInputStream()));
            String line = reader.readLine();
            int code = p.waitFor();
            if (code == 0) status.setText("Команда запуска передана root. Проверь игру и overlay.");
            else status.setText("Root-команда завершилась с кодом " + code + (line == null ? "" : ": " + line));
        } catch (Exception e) {
            status.setText("Ошибка запуска: " + e.getMessage());
        }
    }
}
