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
    static final int[] ICONS = {R.drawable.hg_badge_owner, R.drawable.hg_badge_mod, R.drawable.hg_badge_support, R.drawable.hg_badge_verified, R.drawable.hg_badge_dev};

    static final int[] COLORS = {0xffe8820c, 0xff2e9e5b, 0xffe0446b, 0xff2d86d9, 0xff7a52cc};
    /** user id -> badge key -> reason */
    private static final HashMap<Long, java.util.LinkedHashMap<String, String>> badges = new HashMap<>();
    private static TLRPC.Chat channel;
    private static long lastLoad;

    public static boolean isOwner(int account) {
        return UserConfig.getInstance(account).getClientUserId() == OWNER_ID;
    }

    public static CharSequence decorate(int account, long userId, CharSequence name, android.view.View host) {
        refresh(account);
        final java.util.LinkedHashMap<String, String> own = badges.get(userId);
        if (own == null || own.isEmpty()) return name;
        final android.text.SpannableStringBuilder result = new android.text.SpannableStringBuilder(name);
        for (String key : own.keySet()) {
            final int i = indexOf(key);
            result.append("  ");
            result.setSpan(new android.text.style.ImageSpan(new HoneyBadgeDrawable(i, host)), result.length() - 1, result.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return result;
    }

    public static String describe(long userId) {
        final java.util.LinkedHashMap<String, String> own = badges.get(userId);
        if (own == null) return "";
        final StringBuilder text = new StringBuilder();
        for (java.util.Map.Entry<String, String> entry : own.entrySet()) {
            final int i = indexOf(entry.getKey());
            text.append("\n\n").append(TITLES[i]).append(": ").append(DESCRIPTIONS[i]);
            if (entry.getValue().length() > 0) text.append("\nЗа что: ").append(entry.getValue());
        }
        return text.toString();
    }

    public static java.util.ArrayList<Long> holders(String key) {
        final java.util.ArrayList<Long> ids = new java.util.ArrayList<>();
        for (java.util.Map.Entry<Long, java.util.LinkedHashMap<String, String>> entry : badges.entrySet()) {
            if (entry.getValue().containsKey(key)) ids.add(entry.getKey());
        }
        return ids;
    }

    private static boolean has(long userId, String key) {
        final java.util.LinkedHashMap<String, String> own = badges.get(userId);
        return own != null && own.containsKey(key);
    }

    /** Moderators (and unlisted "owner" badge holders) may only give the verification badge. */
    public static boolean canIssue(int account) {
        final long me = UserConfig.getInstance(account).getClientUserId();
        return isOwner(account) || has(me, "mod") || has(me, "owner");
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

    // Newest posts come first, so the newest record about a badge wins.
    private static void load(int account, int offsetId, HashMap<Long, java.util.LinkedHashMap<String, String>> found, HashSet<String> seen, int page) {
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
                final String[] p = message.message.trim().split(":", 5);
                if (p.length < 3 || !"hg".equals(p[0])) continue;
                try {
                    final long id = Long.parseLong(p[2]);
                    if (seen.contains(id + ":*")) continue;
                    if ("del".equals(p[1])) {
                        seen.add(id + ":" + (p.length > 3 ? p[3] : "*"));
                    } else if ("add".equals(p[1]) && p.length > 3 && indexOf(p[3]) >= 0 && seen.add(id + ":" + p[3])) {
                        java.util.LinkedHashMap<String, String> own = found.get(id);
                        if (own == null) found.put(id, own = new java.util.LinkedHashMap<>());
                        own.put(p[3], p.length > 4 ? p[4] : "");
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
    public static boolean set(int account, long userId, String key, String reason) {
        if (channel == null) {
            lastLoad = 0;
            refresh(account);
            return false;
        }
        final String text = key == null ? "hg:del:" + userId : "hg:add:" + userId + ":" + key + (reason.isEmpty() ? "" : ":" + reason);
        SendMessagesHelper.getInstance(account).sendMessage(SendMessagesHelper.SendMessageParams.of(text, -channel.id));
        if (key == null) {
            badges.remove(userId);
        } else {
            java.util.LinkedHashMap<String, String> own = badges.get(userId);
            if (own == null) badges.put(userId, own = new java.util.LinkedHashMap<>());
            own.put(key, reason);
        }
        return true;
    }
}
