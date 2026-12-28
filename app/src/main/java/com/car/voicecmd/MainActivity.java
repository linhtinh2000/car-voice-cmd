package com.car.voicecmd;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.widget.Toast;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Locale;

public class MainActivity extends Activity {

    private static final int REQ_VOICE = 1001;
    private static final String PKG_NAVLITE = "com.google.android.apps.navlite";
    private static final String PKG_MAPSLITE = "com.google.android.apps.mapslite";
    private static final String PKG_WYN = "com.wynauto.wyn";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        startVoicePrompt();
    }

    private void startVoicePrompt() {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "vi-VN");
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT,
                "Äá»c lá»‡nh (dáº«n Ä‘Æ°á»ng tá»›i..., cáº£nh bÃ¡o, radio, nháº¡c, cÃ i Ä‘áº·t)");
        intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3);

        try {
            startActivityForResult(intent, REQ_VOICE);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "MÃ¡y thiáº¿u dá»‹ch vá»¥ nháº­n giá»ng nÃ³i", Toast.LENGTH_LONG).show();
            finish();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_VOICE && resultCode == RESULT_OK && data != null) {
            ArrayList<String> results = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (results != null && !results.isEmpty()) {
                handleSpokenText(results);
                return;
            }
        }
        finish();
    }

    private void handleSpokenText(ArrayList<String> candidates) {
        SharedPreferences prefs = getSharedPreferences(ConfigActivity.PREFS_NAME, MODE_PRIVATE);

        for (String raw : candidates) {
            String norm = normalizeVietnamese(raw);

            if (containsAny(norm, "cai dat", "chon ung dung", "thiet lap")) {
                startActivity(new Intent(this, ConfigActivity.class));
                finish();
                return;
            }

            if (tryHandleNavigationWithDestination(raw, norm, prefs)) {
                return;
            }

            if (containsAny(norm,
                    "mo canh bao toc do",
                    "canh bao toc do",
                    "canh bao",
                    "toc do",
                    "wyn",
                    "win")) {
                openSlot("slot_alert", PKG_WYN, prefs);
                return;
            }

            if (containsAny(norm, "dan duong", "chi duong", "ban do", "google map", "maps go", "maps")) {
                openMapsGo(prefs);
                return;
            }

            if (isRadioCommand(norm)) {
                openRadioSlot(prefs);
                return;
            }

            if (containsAny(norm, "youtube", "mo nhac", "nghe nhac", "xem video")) {
                openSlot("slot_media", "com.google.android.youtube", prefs);
                return;
            }

            if (containsAny(norm, "mo phu", "ung dung phu")) {
                openSlot("slot_extra", "", prefs);
                return;
            }
        }

        Toast.makeText(this, "KhÃ´ng khá»›p lá»‡nh: " + candidates.get(0), Toast.LENGTH_SHORT).show();
        finish();
    }

    private boolean tryHandleNavigationWithDestination(String rawText, String norm, SharedPreferences prefs) {
        String[] prefixes = new String[]{
                "dan duong toi ", "dan duong den ",
                "chi duong toi ", "chi duong den ",
                "di toi ", "di den "
        };

        for (String prefix : prefixes) {
            if (norm.startsWith(prefix)) {
                String[] words = rawText.trim().split("\\s+");
                int prefixCount = prefix.trim().split("\\s+").length;
                if (words.length <= prefixCount) return false;

                StringBuilder dest = new StringBuilder();
                for (int i = prefixCount; i < words.length; i++) {
                    if (dest.length() > 0) dest.append(' ');
                    dest.append(words[i]);
                }
                launchNavigation(dest.toString(), prefs);
                return true;
            }
        }
        return false;
    }

    private void launchNavigation(String destination, SharedPreferences prefs) {
        String navPkg = prefs.getString("slot_nav", PKG_NAVLITE);
        Uri navUri = Uri.parse("google.navigation:q=" + Uri.encode(destination) + "&mode=d");

        String[] candidates = navPkg.isEmpty()
                ? new String[]{PKG_NAVLITE, PKG_MAPSLITE}
                : new String[]{navPkg, PKG_NAVLITE, PKG_MAPSLITE};

        for (String pkg : candidates) {
            Intent targeted = new Intent(Intent.ACTION_VIEW, navUri);
            targeted.setPackage(pkg);
            targeted.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            try {
                startActivity(targeted);
                finish();
                return;
            } catch (ActivityNotFoundException ignored) {
            }
        }

        Uri webDirUri = new Uri.Builder()
                .scheme("https")
                .authority("www.google.com")
                .path("/maps/dir/")
                .appendQueryParameter("api", "1")
                .appendQueryParameter("travelmode", "driving")
                .appendQueryParameter("destination", destination)
                .build();
        Intent fallback = new Intent(Intent.ACTION_VIEW, webDirUri);
        fallback.setPackage(PKG_MAPSLITE);
        fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            startActivity(fallback);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "ChÆ°a cÃ i Google Maps Go / Navigation for Maps Go", Toast.LENGTH_LONG).show();
        }
        finish();
    }

    private void openMapsGo(SharedPreferences prefs) {
        String navPkg = prefs.getString("slot_nav", PKG_NAVLITE);
        if ((!navPkg.isEmpty() && launchByPackage(navPkg))
                || launchByPackage(PKG_NAVLITE)
                || launchByPackage(PKG_MAPSLITE)) {
            finish();
            return;
        }
        Toast.makeText(this, "ChÆ°a cÃ i Google Maps Go / Navigation for Maps Go", Toast.LENGTH_LONG).show();
        finish();
    }

    private static boolean isRadioCommand(String norm) {
        if (containsAny(norm, "radio", "nghe dai", "mo dai", "bat dai")) {
            return true;
        }
        return (" " + norm + " ").contains(" fm ");
    }

    private void openRadioSlot(SharedPreferences prefs) {
        String pkg = prefs.getString("slot_radio", "com.navimods.radio_free");
        if (!pkg.isEmpty() && launchByPackage(pkg)) {
            finish();
            return;
        }
        if (!"net.programmierecke.radiodroid2".equals(pkg)
                && launchByPackage("net.programmierecke.radiodroid2")) {
            finish();
            return;
        }
        Toast.makeText(this, "ChÆ°a cÃ i app Radio â€” má»Ÿ 'CÃ i Ä‘áº·t lá»‡nh' Ä‘á»ƒ chá»n", Toast.LENGTH_SHORT).show();
        finish();
    }

    private void openSlot(String key, String defaultPkg, SharedPreferences prefs) {
        String pkg = prefs.getString(key, defaultPkg);
        if (pkg.isEmpty()) {
            Toast.makeText(this, "ChÆ°a chá»n app â€” má»Ÿ 'CÃ i Ä‘áº·t lá»‡nh' Ä‘á»ƒ gÃ¡n", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        if (!launchByPackage(pkg)) {
            Toast.makeText(this, "KhÃ´ng má»Ÿ Ä‘Æ°á»£c: " + pkg, Toast.LENGTH_SHORT).show();
        }
        finish();
    }

    private boolean launchByPackage(String pkg) {
        Intent launch = getPackageManager().getLaunchIntentForPackage(pkg);
        if (launch == null) {
            return false;
        }
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        startActivity(launch);
        return true;
    }

    private static boolean containsAny(String text, String... keywords) {
        for (String kw : keywords) {
            if (text.contains(kw)) return true;
        }
        return false;
    }

    private static String normalizeVietnamese(String input) {
        String lower = input.toLowerCase(Locale.ROOT).trim();
        String noAccent = Normalizer.normalize(lower, Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
             return noAccent.replace('\u0111', 'd');
    }
}
