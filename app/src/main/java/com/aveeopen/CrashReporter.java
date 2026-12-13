package com.aveeopen;

import android.app.Activity;
import android.app.Application;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.os.Process;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.PrintWriter;
import java.io.StringWriter;

/**
 * Test-build helper: when the app crashes, show the error on screen
 * (with a Copy button) instead of Android's "keeps stopping" dialog.
 */
public class CrashReporter extends Application {

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(base); // runs before content providers and onCreate
        final Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
            @Override
            public void uncaughtException(Thread thread, Throwable error) {
                try {
                    StringWriter sw = new StringWriter();
                    error.printStackTrace(new PrintWriter(sw));
                    String report = "Avee Open Player crashed\n"
                            + "Android " + Build.VERSION.RELEASE + " (SDK " + Build.VERSION.SDK_INT + "), "
                            + Build.MANUFACTURER + " " + Build.MODEL + "\n"
                            + "Thread: " + thread.getName() + "\n\n" + sw;
                    Intent intent = new Intent(CrashReporter.this, CrashActivity.class);
                    intent.putExtra("report", report);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    Process.killProcess(Process.myPid());
                    System.exit(10);
                } catch (Throwable ignored) {
                    if (previous != null) previous.uncaughtException(thread, error);
                }
            }
        });
    }

    /** Runs in its own process (see manifest) so it survives the crash. */
    public static class CrashActivity extends Activity {
        @Override
        protected void onCreate(Bundle savedInstanceState) {
            super.onCreate(savedInstanceState);
            final String report = getIntent().getStringExtra("report") == null
                    ? "No crash report." : getIntent().getStringExtra("report");

            LinearLayout root = new LinearLayout(this);
            root.setOrientation(LinearLayout.VERTICAL);
            root.setBackgroundColor(Color.rgb(20, 10, 12));
            int pad = (int) (16 * getResources().getDisplayMetrics().density);
            root.setPadding(pad, pad * 2, pad, pad);

            Button copy = new Button(this);
            copy.setText("Copy error");
            copy.setOnClickListener(v -> {
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                cm.setPrimaryClip(ClipData.newPlainText("crash", report));
                Toast.makeText(this, "Copied - paste it to Claude", Toast.LENGTH_SHORT).show();
            });
            root.addView(copy);

            ScrollView scroll = new ScrollView(this);
            TextView text = new TextView(this);
            text.setText(report);
            text.setTextColor(Color.rgb(255, 170, 120));
            text.setTypeface(Typeface.MONOSPACE);
            text.setTextSize(11);
            text.setTextIsSelectable(true);
            scroll.addView(text);
            root.addView(scroll, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
            setContentView(root);
        }
    }
}
