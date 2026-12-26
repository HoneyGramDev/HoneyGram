package org.telegram.messenger;

import org.telegram.tgnet.TLRPC;

import java.util.ArrayList;

/** Formats the whole text of every outgoing message. */
public class HoneyStyle {
    public static final String[] NAMES = {"Обычный", "Жирный", "Курсив", "Моно"};

    public static int get() {
        return ApplicationLoader.applicationContext.getSharedPreferences("honeygram", 0).getInt("style", 0);
    }

    public static void set(int style) {
        ApplicationLoader.applicationContext.getSharedPreferences("honeygram", 0).edit().putInt("style", style).apply();
    }

    public static void apply(SendMessagesHelper.SendMessageParams params) {
        final int style = get();
        if (style == 0 || params.retryMessageObject != null) return;
        final String text = params.message != null && params.message.length() > 0 ? params.message : params.caption;
        // commands and badge records stay plain
        if (text == null || text.length() == 0 || text.startsWith("/") || text.startsWith("hg:")) return;
        final TLRPC.MessageEntity entity = style == 1 ? new TLRPC.TL_messageEntityBold()
                : style == 2 ? new TLRPC.TL_messageEntityItalic() : new TLRPC.TL_messageEntityCode();
        entity.offset = 0;
        entity.length = text.length();
        final ArrayList<TLRPC.MessageEntity> entities = params.entities == null ? new ArrayList<>() : new ArrayList<>(params.entities);
        entities.add(entity);
        params.entities = entities;
    }
}
