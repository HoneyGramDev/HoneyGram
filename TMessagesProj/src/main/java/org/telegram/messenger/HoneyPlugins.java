package org.telegram.messenger;

import android.content.Context;
import android.content.SharedPreferences;
import android.widget.Toast;

import org.json.JSONObject;
import org.telegram.ui.ActionBar.AlertDialog;

import java.io.File;
import java.io.FileInputStream;
import java.util.HashMap;
import java.util.Iterator;
import java.util.regex.Pattern;

/** A .plugin file is JSON that only replaces interface texts. No code is executed. */
public class HoneyPlugins {
    // Texts that guard the account or money can never be replaced.
    private static final Pattern PROTECTED = Pattern.compile("(?i).*(login|password|passcode|code|phone|pay|star|gift|scam|fake|delete|logout|log_out|terminat|session|device|privacy|report|secret|encrypt|verif).*");
    private static volatile HashMap<String, String> strings;

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences("honeygram_plugins", 0);
    }

    public static String get(String key) {
        HashMap<String, String> map = strings;
        if (map == null) {
            map = new HashMap<>();
            for (Object json : prefs().getAll().values()) {
                try {
                    map.putAll(parse(new JSONObject((String) json)));
                } catch (Exception e) {
                    FileLog.e(e);
                }
            }
            strings = map;
        }
        return map.get(key);
    }

    private static HashMap<String, String> parse(JSONObject plugin) throws Exception {
        final HashMap<String, String> result = new HashMap<>();
        final JSONObject values = plugin.getJSONObject("strings");
        for (Iterator<String> it = values.keys(); it.hasNext(); ) {
            final String key = it.next();
            final String value = values.getString(key);
            if (!PROTECTED.matcher(key).matches() && value.length() <= 100 && value.indexOf('%') < 0) {
                result.put(key, value);
            }
        }
        return result;
    }

    public static void open(Context context, File file) {
        try {
            if (file == null || file.length() > 64 * 1024) throw new Exception("bad file");
            final byte[] data = new byte[(int) file.length()];
            try (FileInputStream in = new FileInputStream(file)) {
                int read = 0;
                while (read < data.length) {
                    final int n = in.read(data, read, data.length - read);
                    if (n < 0) break;
                    read += n;
                }
            }
            final String json = new String(data, "UTF-8");
            final JSONObject plugin = new JSONObject(json);
            final String name = plugin.getString("name");
            final HashMap<String, String> values = parse(plugin);
            final boolean installed = prefs().contains(name);

            final StringBuilder text = new StringBuilder();
            text.append("Автор: ").append(plugin.optString("author", "?")).append("\n");
            text.append(plugin.optString("description", "")).append("\n\nЗаменяет тексты (").append(values.size()).append("):\n");
            int shown = 0;
            for (String key : values.keySet()) {
                if (shown++ == 15) {
                    text.append("…\n");
                    break;
                }
                text.append(key).append(" → ").append(values.get(key)).append("\n");
            }

            final AlertDialog.Builder builder = new AlertDialog.Builder(context);
            builder.setTitle(name);
            builder.setMessage(text.toString());
            builder.setPositiveButton(installed ? "Удалить" : "Установить", (d, w) -> {
                if (installed) {
                    prefs().edit().remove(name).apply();
                } else {
                    prefs().edit().putString(name, json).apply();
                }
                strings = null;
                Toast.makeText(context, "Готово. Перезапустите приложение", Toast.LENGTH_LONG).show();
            });
            builder.setNegativeButton("Отмена", null);
            builder.show();
        } catch (Exception e) {
            FileLog.e(e);
            Toast.makeText(context, "Это не плагин HoneyGram или файл повреждён", Toast.LENGTH_LONG).show();
        }
    }
}
