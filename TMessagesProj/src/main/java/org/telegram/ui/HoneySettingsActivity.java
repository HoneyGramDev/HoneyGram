package org.telegram.ui;

import android.content.Context;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Toast;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.HoneyBadges;
import org.telegram.messenger.HoneyDeleted;
import org.telegram.messenger.HoneyPlugins;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.HeaderCell;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Cells.TextSettingsCell;

public class HoneySettingsActivity extends BaseFragment {
    private LinearLayout list;

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setTitle("Настройки Honey");
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) finishFragment();
            }
        });
        final ScrollView scroll = new ScrollView(context);
        scroll.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        list = new LinearLayout(context);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list);
        fragmentView = scroll;
        HoneyBadges.refresh(currentAccount);
        fill(context);
        return fragmentView;
    }

    private void header(Context context, String text) {
        final HeaderCell cell = new HeaderCell(context);
        cell.setText(text);
        cell.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        list.addView(cell);
    }

    private void row(Context context, String text, String value, View.OnClickListener listener) {
        final TextSettingsCell cell = new TextSettingsCell(context);
        if (value == null) {
            cell.setText(text, true);
        } else {
            cell.setTextAndValue(text, value, true);
        }
        cell.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        cell.setOnClickListener(listener);
        list.addView(cell);
    }

    private void fill(Context context) {
        list.removeAllViews();

        header(context, "Чаты");
        final TextCheckCell keep = new TextCheckCell(context);
        keep.setTextAndCheck("Сохранять удалённые сообщения", HoneyDeleted.isEnabled(), true);
        keep.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        keep.setOnClickListener(v -> {
            HoneyDeleted.setEnabled(!HoneyDeleted.isEnabled());
            keep.setChecked(HoneyDeleted.isEnabled());
        });
        list.addView(keep);
        row(context, "Медовый язык", LocaleController.isHoneyLanguage() ? "Вкл" : "Выкл", v -> {
            LocaleController.toggleHoneyLanguage();
            Toast.makeText(context, "Перезапустите приложение", Toast.LENGTH_LONG).show();
            fill(context);
        });

        row(context, "Стиль моих сообщений", org.telegram.messenger.HoneyStyle.NAMES[org.telegram.messenger.HoneyStyle.get()], v -> {
            final AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
            builder.setTitle("Стиль сообщений");
            builder.setItems(org.telegram.messenger.HoneyStyle.NAMES, (d, which) -> {
                org.telegram.messenger.HoneyStyle.set(which);
                fill(context);
            });
            showDialog(builder.create());
        });

        header(context, "Галочки");
        for (int i = 0; i < HoneyBadges.KEYS.length; i++) {
            final int index = i;
            row(context, HoneyBadges.TITLES[i], String.valueOf(HoneyBadges.holders(HoneyBadges.KEYS[i]).size()), v -> showHolders(index));
        }

        header(context, "Плагины");
        for (String name : HoneyPlugins.names()) {
            row(context, name, "Удалить", v -> {
                HoneyPlugins.remove(name);
                fill(context);
            });
        }
        row(context, "Создать плагин", null, v -> createPlugin(context));
        row(context, "Скопировать все плагины", null, v -> {
            AndroidUtilities.addToClipboard(HoneyPlugins.exportAll());
            Toast.makeText(context, "Скопировано", Toast.LENGTH_SHORT).show();
        });
        row(context, "Вставить плагины из буфера", null, v -> {
            final android.content.ClipboardManager clipboard = (android.content.ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
            final android.content.ClipData clip = clipboard.getPrimaryClip();
            final int count = clip == null || clip.getItemCount() == 0 ? 0 : HoneyPlugins.importAll(String.valueOf(clip.getItemAt(0).getText()));
            Toast.makeText(context, "Добавлено: " + count, Toast.LENGTH_SHORT).show();
            fill(context);
        });
    }

    private void showHolders(int index) {
        final java.util.ArrayList<Long> ids = HoneyBadges.holders(HoneyBadges.KEYS[index]);
        final CharSequence[] names = new CharSequence[ids.size()];
        for (int i = 0; i < names.length; i++) {
            final TLRPC.User user = getMessagesController().getUser(ids.get(i));
            names[i] = user == null ? "ID " + ids.get(i) : UserObject.getUserName(user) + " (" + ids.get(i) + ")";
        }
        final AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(HoneyBadges.TITLES[index]);
        if (names.length == 0) {
            builder.setMessage("Пока никого. Список загружается из канала, откройте ещё раз через пару секунд.");
        } else {
            builder.setItems(names, (d, which) -> {
                final Bundle args = new Bundle();
                args.putLong("user_id", ids.get(which));
                if (getMessagesController().getUser(ids.get(which)) != null) {
                    presentFragment(new ProfileActivity(args));
                }
            });
        }
        showDialog(builder.create());
    }

    private void createPlugin(Context context) {
        final LinearLayout box = new LinearLayout(context);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(AndroidUtilities.dp(24), 0, AndroidUtilities.dp(24), 0);
        final EditText name = new EditText(context);
        name.setHint("Название");
        final EditText words = new EditText(context);
        words.setHint("Что заменить, по строке:\nСообщение = Письмо");
        name.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        words.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        box.addView(name);
        box.addView(words);
        final AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle("Новый плагин");
        builder.setView(box);
        builder.setPositiveButton("Создать", (d, w) -> {
            final boolean ok = HoneyPlugins.create(name.getText().toString().trim(), words.getText().toString());
            Toast.makeText(context, ok ? "Готово. Перезапустите приложение" : "Заполните название и замены", Toast.LENGTH_LONG).show();
            fill(context);
        });
        builder.setNegativeButton("Отмена", null);
        showDialog(builder.create());
    }
}
