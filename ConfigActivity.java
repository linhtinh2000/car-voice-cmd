# 4/6: app/src/main/java/com/car/voicecmd/ConfigActivity.java
@'
package com.car.voicecmd;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class ConfigActivity extends Activity {

    public static final String PREFS_NAME = "voice_cmd_prefs";

    public static final String[] SLOT_KEYS = new String[]{
            "slot_nav",
            "slot_alert",
            "slot_radio",
            "slot_media",
            "slot_extra"
    };

    public static final String[] SLOT_TITLES = new String[]{
            "Dẫn đường — Maps Go (lệnh: dẫn đường / dẫn đường tới ...)",
            "Cảnh báo — WYN (lệnh: cảnh báo / mở cảnh báo tốc độ / wyn)",
            "Radio (lệnh: radio / nghe đài / mở đài / fm)",
            "Nhạc & Video (lệnh: mở nhạc / youtube)",
            "Ứng dụng phụ (lệnh: mở phụ / ứng dụng phụ)"
    };

    public static final String[] SLOT_DEFAULTS = new String[]{
            "com.google.android.apps.navlite",
            "com.wynauto.wyn",
            "com.navimods.radio_free",
            "com.google.android.youtube",
            ""
    };

    private static class AppItem {
        final String label;
        final String packageName;

        AppItem(String label, String packageName) {
            this.label = label;
            this.packageName = packageName;
        }
    }

    private SharedPreferences prefs;
    private List<AppItem> installedApps;
    private ArrayAdapter<String> slotAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        installedApps = loadLaunchableApps();

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        Button testVoiceBtn = new Button(this);
        testVoiceBtn.setText("Nói lệnh ngay");
        testVoiceBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(ConfigActivity.this, MainActivity.class));
            }
        });
        root.addView(testVoiceBtn, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        ListView listView = new ListView(this);
        slotAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_list_item_1, buildSlotRows());
        listView.setAdapter(slotAdapter);
        listView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                showAppPicker(position);
            }
        });
        root.addView(listView, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);
    }

    private List<String> buildSlotRows() {
        List<String> rows = new ArrayList<>();
        for (int i = 0; i < SLOT_KEYS.length; i++) {
            String pkg = prefs.getString(SLOT_KEYS[i], SLOT_DEFAULTS[i]);
            String display = pkg.isEmpty() ? "(Chưa chọn)" : findLabel(pkg);
            rows.add(SLOT_TITLES[i] + "\n→ " + display);
        }
        return rows;
    }

    private void showAppPicker(final int slotIndex) {
        final String[] labels = new String[installedApps.size() + 1];
        labels[0] = "(Bỏ chọn)";
        for (int i = 0; i < installedApps.size(); i++) {
            AppItem item = installedApps.get(i);
            labels[i + 1] = item.label + " (" + item.packageName + ")";
        }

        new AlertDialog.Builder(this)
                .setTitle(SLOT_TITLES[slotIndex])
                .setItems(labels, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        String chosenPkg = (which == 0) ? "" : installedApps.get(which - 1).packageName;
                        prefs.edit().putString(SLOT_KEYS[slotIndex], chosenPkg).apply();
                        slotAdapter.clear();
                        slotAdapter.addAll(buildSlotRows());
                        slotAdapter.notifyDataSetChanged();
                        Toast.makeText(ConfigActivity.this, "Đã lưu lựa chọn", Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
    }

    private List<AppItem> loadLaunchableApps() {
        final PackageManager pm = getPackageManager();
        Intent mainIntent = new Intent(Intent.ACTION_MAIN, null);
        mainIntent.addCategory(Intent.CATEGORY_LAUNCHER);

        List<ResolveInfo> resolved = pm.queryIntentActivities(mainIntent, 0);
        List<AppItem> items = new ArrayList<>();
        String selfPkg = getPackageName();

        for (ResolveInfo info : resolved) {
            String pkg = info.activityInfo.packageName;
            if (selfPkg.equals(pkg)) continue;
            CharSequence rawLabel = info.loadLabel(pm);
            String label = (rawLabel != null) ? rawLabel.toString() : pkg;
            items.add(new AppItem(label, pkg));
        }

        Collections.sort(items, new Comparator<AppItem>() {
            @Override
            public int compare(AppItem a, AppItem b) {
                return a.label.compareToIgnoreCase(b.label);
            }
        });
        return items;
    }

    private String findLabel(String pkg) {
        for (AppItem item : installedApps) {
            if (item.packageName.equals(pkg)) {
                return item.label + " (" + pkg + ")";
            }
        }
        return pkg + " (chưa cài)";
    }
}
'@ | Set-Content -Encoding UTF8 "$root/app/src/main/java/com/car/voicecmd/ConfigActivity.java"
