package rwcommander;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Minimal BERT WordPiece tokenizer matching the MobileBERT-MNLI vocabulary. */
public final class WordPieceTokenizer {
    public static final int PAD = 0;
    public static final int UNK = 100;
    public static final int CLS = 101;
    public static final int SEP = 102;

    private final Map<String, Integer> vocab;

    private WordPieceTokenizer(Map<String, Integer> vocab) {
        this.vocab = vocab;
    }

    public static WordPieceTokenizer fromStream(InputStream in) throws IOException {
        Map<String, Integer> vocab = new HashMap<>(32768);
        int index = 0;
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                vocab.put(line, index++);
            }
        }
        return new WordPieceTokenizer(vocab);
    }

    public int vocabSize() {
        return vocab.size();
    }

    public List<Integer> tokenize(String text) {
        List<Integer> out = new ArrayList<>();
        if (text == null || text.isEmpty()) return out;
        String lower = text.toLowerCase(Locale.ROOT);
        List<String> basic = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        for (int i = 0; i < lower.length(); i++) {
            char c = lower.charAt(i);
            if (Character.isWhitespace(c)) {
                if (cur.length() > 0) { basic.add(cur.toString()); cur.setLength(0); }
            } else if (isPunctuation(c)) {
                if (cur.length() > 0) { basic.add(cur.toString()); cur.setLength(0); }
                basic.add(String.valueOf(c));
            } else {
                cur.append(c);
            }
        }
        if (cur.length() > 0) basic.add(cur.toString());

        for (String word : basic) {
            int start = 0;
            List<String> pieces = new ArrayList<>();
            boolean unknown = false;
            while (start < word.length()) {
                int end = word.length();
                String found = null;
                while (start < end) {
                    String sub = (start > 0 ? "##" : "") + word.substring(start, end);
                    Integer id = vocab.get(sub);
                    if (id != null) { found = sub; break; }
                    end--;
                }
                if (found == null) { unknown = true; break; }
                pieces.add(found);
                start = end;
            }
            if (unknown) {
                out.add(UNK);
            } else {
                for (String piece : pieces) {
                    Integer id = vocab.get(piece);
                    out.add(id == null ? UNK : id);
                }
            }
        }
        return out;
    }

    private static boolean isPunctuation(char c) {
        if (c >= 33 && c <= 47) return true;
        if (c >= 58 && c <= 64) return true;
        if (c >= 91 && c <= 96) return true;
        if (c >= 123 && c <= 126) return true;
        int type = Character.getType(c);
        return type == Character.CONNECTOR_PUNCTUATION
                || type == Character.DASH_PUNCTUATION
                || type == Character.START_PUNCTUATION
                || type == Character.END_PUNCTUATION
                || type == Character.INITIAL_QUOTE_PUNCTUATION
                || type == Character.FINAL_QUOTE_PUNCTUATION
                || type == Character.OTHER_PUNCTUATION;
    }
}
