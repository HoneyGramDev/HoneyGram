package org.telegram.messenger;

import java.util.HashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Swaps common Russian words for honey ones, keeping case and capitalisation. */
public class HoneyWords {
    private static final HashMap<String, String> W = new HashMap<>();
    private static final Pattern WORD = Pattern.compile("[а-яёА-ЯЁ]+(?:-[а-яёА-ЯЁ]+)*");
    static {
        W.put("сообщение", "послание");
        W.put("сообщения", "послания");
        W.put("сообщению", "посланию");
        W.put("сообщением", "посланием");
        W.put("сообщении", "послании");
        W.put("сообщений", "посланий");
        W.put("сообщениям", "посланиям");
        W.put("сообщениями", "посланиями");
        W.put("сообщениях", "посланиях");
        W.put("канал", "нектарник");
        W.put("канала", "нектарника");
        W.put("каналу", "нектарнику");
        W.put("каналом", "нектарником");
        W.put("канале", "нектарнике");
        W.put("каналы", "нектарники");
        W.put("каналов", "нектарников");
        W.put("каналам", "нектарникам");
        W.put("каналами", "нектарниками");
        W.put("каналах", "нектарниках");
        W.put("чат", "сот");
        W.put("чата", "сота");
        W.put("чату", "соту");
        W.put("чатом", "сотом");
        W.put("чате", "соте");
        W.put("чаты", "соты");
        W.put("чатов", "сотов");
        W.put("чатам", "сотам");
        W.put("чатами", "сотами");
        W.put("чатах", "сотах");
        W.put("группа", "семья");
        W.put("группы", "семьи");
        W.put("группе", "семье");
        W.put("группу", "семью");
        W.put("группой", "семьёй");
        W.put("групп", "семей");
        W.put("группам", "семьям");
        W.put("группами", "семьями");
        W.put("группах", "семьях");
        W.put("контакт", "цветок");
        W.put("контакта", "цветка");
        W.put("контакту", "цветку");
        W.put("контактом", "цветком");
        W.put("контакте", "цветке");
        W.put("контакты", "цветки");
        W.put("контактов", "цветков");
        W.put("контактам", "цветкам");
        W.put("контактами", "цветками");
        W.put("контактах", "цветках");
        W.put("подписчик", "пчеловод");
        W.put("подписчика", "пчеловода");
        W.put("подписчику", "пчеловоду");
        W.put("подписчиком", "пчеловодом");
        W.put("подписчике", "пчеловоде");
        W.put("подписчики", "пчеловоды");
        W.put("подписчиков", "пчеловодов");
        W.put("подписчикам", "пчеловодам");
        W.put("подписчиками", "пчеловодами");
        W.put("подписчиках", "пчеловодах");
    }

    public static String apply(String text) {
        final Matcher m = WORD.matcher(text);
        final StringBuffer out = new StringBuffer();
        while (m.find()) {
            final String word = m.group();
            String swap = W.get(word.toLowerCase(java.util.Locale.ROOT));
            if (swap == null) {
                swap = word;
            } else if (word.length() > 1 && word.equals(word.toUpperCase(java.util.Locale.ROOT))) {
                swap = swap.toUpperCase(java.util.Locale.ROOT);
            } else if (Character.isUpperCase(word.charAt(0))) {
                swap = Character.toUpperCase(swap.charAt(0)) + swap.substring(1);
            }
            m.appendReplacement(out, swap);
        }
        m.appendTail(out);
        return out.toString();
    }
}
