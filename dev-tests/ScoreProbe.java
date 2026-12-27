import rwcommander.OnnxNliClassifier;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public class ScoreProbe {
    public static void main(String[] args) throws Exception {
        Path root = Paths.get(args[0]);
        Path journal = Paths.get(args[1]);
        java.util.List<String> lines = Files.readAllLines(journal);
        Path mb = root.resolve("models/nli/mobilebert-mnli");
        Path db = root.resolve("models/nli/distilbert-mnli");
        OnnxNliClassifier m = OnnxNliClassifier.load(Files.readAllBytes(mb.resolve("model_quantized.onnx")),
                Files.newInputStream(mb.resolve("vocab.txt")), 2);
        OnnxNliClassifier d = OnnxNliClassifier.load(Files.readAllBytes(db.resolve("model_quantized.onnx")),
                Files.newInputStream(db.resolve("vocab.txt")), 2);
        for (String line : lines) {
            if (!line.contains("\"options\"")) continue;
            String summary = extractString(line, "\"summary\":\"");
            summary = summary.replace("\\n", "\n").replace("\\\"", "\"");
            int seq = line.indexOf("\"seq\":") ;
            System.out.println("=== " + line.substring(seq, Math.min(line.length(), seq + 10)));
            int pos = line.indexOf("\"options\":");
            int end = line.indexOf("],\"classifier\"");
            String opts = line.substring(pos, end);
            for (String part : opts.split("\\},\\{")) {
                String hyp = extractString(part, "\"hypothesis\":\"");
                String id = extractString(part, "\"id\":\"");
                String feas = part.contains("\"feasible\":true") ? "feasible" : "infeasible";
                if (hyp.isEmpty()) continue;
                hyp = hyp.replace("\\\"", "\"");
                float[] pm = m.score(summary, hyp);
                float[] pd = d.score(summary, hyp);
                System.out.printf("  %-8s %-10s MB ent=%.3f neu=%.3f con=%.3f | DB ent=%.3f neu=%.3f con=%.3f%n",
                        id, feas, pm[0], pm[1], pm[2], pd[0], pd[1], pd[2]);
            }
        }
        m.close();
        d.close();
    }

    static String extractString(String s, String prefix) {
        int i = s.indexOf(prefix);
        if (i < 0) return "";
        int start = i + prefix.length();
        int j = start;
        StringBuilder sb = new StringBuilder();
        while (j < s.length()) {
            char c = s.charAt(j);
            if (c == '\\' && j + 1 < s.length()) { sb.append(c).append(s.charAt(j + 1)); j += 2; continue; }
            if (c == '"') break;
            sb.append(c);
            j++;
        }
        return sb.toString();
    }
}
