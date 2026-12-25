package org.telegram.messenger;

import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;

import java.util.HashMap;
import java.util.HashSet;

/** Badges are posts in the owner's channel: "hg:add:USER_ID:KEY" or "hg:del:USER_ID". */
public class HoneyBadges {
    public static final long OWNER_ID = 8843020703L;
    public static final String CHANNEL = "HoneyGram_Badge";

    public static final String[] KEYS = {"owner", "mod", "support", "verified", "dev"};
    public static final String[] TITLES = {"Создатель", "Модератор", "Поддержал Honey", "Проверенный", "Разработчик"};
    public static final String[] DESCRIPTIONS = {"Владелец и создатель HoneyGram", "Следит за порядком в HoneyGram", "Помог проекту HoneyGram", "Проверен командой HoneyGram", "Участвует в разработке HoneyGram"};
    private static final int[] ICONS = {R.drawable.hg_badge_owner, R.drawable.hg_badge_mod, R.drawable.hg_badge_support, R.drawable.hg_badge_verified, R.drawable.hg_badge_dev};

    private static final HashMap<Long, String> badges = new HashMap<>();
    private static TLRPC.Chat channel;
    private static long lastLoad;

    public static boolean isOwner(int account) {
        return UserConfig.getInstance(account).getClientUserId() == OWNER_ID;
    }

    public static CharSequence decorate(int account, long userId, CharSequence name) {
        refresh(account);
        final int i = indexOf(badges.get(userId));
        if (i < 0) return name;
        final android.graphics.drawable.Drawable icon = ApplicationLoader.applicationContext.getDrawable(ICONS[i]).mutate();
        icon.setBounds(0, 0, AndroidUtilities.dp(18), AndroidUtilities.dp(18));
        final android.text.SpannableStringBuilder result = new android.text.SpannableStringBuilder(name).append("  ");
        result.setSpan(new android.text.style.ImageSpan(icon), result.length() - 1, result.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return result;
    }

    public static String describe(long userId) {
        final int i = indexOf(badges.get(userId));
        return i < 0 ? "" : "\n\nЗначок: " + TITLES[i] + "\n" + DESCRIPTIONS[i];
    }

    private static int indexOf(String key) {
        for (int i = 0; i < KEYS.length; i++) {
            if (KEYS[i].equals(key)) return i;
        }
        return -1;
    }

    public static void refresh(int account) {
        final long now = System.currentTimeMillis();
        if (now - lastLoad < 5 * 60_000L || !UserConfig.getInstance(account).isClientActivated()) return;
        lastLoad = now;
        final TLRPC.TL_contacts_resolveUsername req = new TLRPC.TL_contacts_resolveUsername();
        req.username = CHANNEL;
        ConnectionsManager.getInstance(account).sendRequest(req, (response, error) -> AndroidUtilities.runOnUIThread(() -> {
            if (!(response instanceof TLRPC.TL_contacts_resolvedPeer)) return;
            final TLRPC.TL_contacts_resolvedPeer res = (TLRPC.TL_contacts_resolvedPeer) response;
            if (res.chats.isEmpty() || !ChatObject.isChannelAndNotMegaGroup(res.chats.get(0))) return;
            channel = res.chats.get(0);
            MessagesController.getInstance(account).putChats(res.chats, false);
            load(account, 0, new HashMap<>(), new HashSet<>(), 0);
        }));
    }

    // Newest posts come first, so the first record for a user wins.
    private static void load(int account, int offsetId, HashMap<Long, String> found, HashSet<Long> seen, int page) {
        final TLRPC.TL_messages_getHistory req = new TLRPC.TL_messages_getHistory();
        final TLRPC.TL_inputPeerChannel peer = new TLRPC.TL_inputPeerChannel();
        peer.channel_id = channel.id;
        peer.access_hash = channel.access_hash;
        req.peer = peer;
        req.offset_id = offsetId;
        req.limit = 100;
        ConnectionsManager.getInstance(account).sendRequest(req, (TLObject response, TLRPC.TL_error error) -> AndroidUtilities.runOnUIThread(() -> {
            if (!(response instanceof TLRPC.messages_Messages)) return;
            final TLRPC.messages_Messages res = (TLRPC.messages_Messages) response;
            for (TLRPC.Message message : res.messages) {
                if (message.message == null) continue;
                final String[] p = message.message.trim().split(":");
                if (p.length < 3 || !"hg".equals(p[0])) continue;
                try {
                    final long id = Long.parseLong(p[2]);
                    if (seen.add(id) && "add".equals(p[1]) && p.length == 4 && indexOf(p[3]) >= 0) {
                        found.put(id, p[3]);
                    }
                } catch (NumberFormatException ignore) {
                }
            }
            if (res.messages.size() > 0 && page < 20) {
                load(account, res.messages.get(res.messages.size() - 1).id, found, seen, page + 1);
            } else {
                badges.clear();
                badges.putAll(found);
            }
        }));
    }

    /** Posts a record to the channel. Telegram only accepts it from a channel admin. */
    public static boolean set(int account, long userId, String key) {
        if (channel == null) {
            lastLoad = 0;
            refresh(account);
            return false;
        }
        final String text = key == null ? "hg:del:" + userId : "hg:add:" + userId + ":" + key;
        SendMessagesHelper.getInstance(account).sendMessage(SendMessagesHelper.SendMessageParams.of(text, -channel.id));
        if (key == null) badges.remove(userId);
        else badges.put(userId, key);
        return true;
    }
}
