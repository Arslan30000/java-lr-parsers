import java.io.*;
import java.util.*;

public class Grammar {
    public static class Production {
        public final String lhs;
        public final List<String> rhs;
        public Production(String lhs, List<String> rhs) {
            this.lhs = lhs;
            this.rhs = rhs;
        }
        public String toString() {
            return lhs + " -> " + (rhs.isEmpty() ? "epsilon" : String.join(" ", rhs));
        }
    }

    public List<Production> productions = new ArrayList<>();
    public String startSymbol;
    public String augmentedStart;
    public Set<String> nonTerminals = new HashSet<>();
    public Set<String> terminals = new HashSet<>();
    public Map<String, List<Production>> byLhs = new HashMap<>();

    public Map<String, Set<String>> first = new HashMap<>();
    public Map<String, Set<String>> follow = new HashMap<>();

    public static Grammar fromFile(String path) throws IOException {
        Grammar g = new Grammar();
        try (BufferedReader br = new BufferedReader(new FileReader(path))) {
            String line;
            boolean first = true;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;
                String[] parts = line.split("->");
                if (parts.length != 2) continue;
                String lhs = parts[0].trim();
                if (first) { g.startSymbol = lhs; first = false; }
                g.nonTerminals.add(lhs);

                String[] alts = parts[1].trim().split("\\|");
                for (String alt : alts) {
                    alt = alt.trim();
                    List<String> rhs = new ArrayList<>();
                    if (!alt.equals("epsilon") && !alt.equals("@")) {
                        for (String tok : alt.split("\\s+")) rhs.add(tok.trim());
                    }
                    g.addProduction(lhs, rhs);
                }
            }
        }
        g.computeTerminals();
        g.buildMaps();
        g.computeFirst();
        g.computeFollow();
        return g;
    }

    public void addProduction(String lhs, List<String> rhs) {
        productions.add(new Production(lhs, rhs));
    }

    public void buildMaps() {
        byLhs.clear();
        for (Production p : productions) {
            byLhs.computeIfAbsent(p.lhs, k -> new ArrayList<>()).add(p);
        }
    }

    public void computeTerminals() {
        Set<String> symbols = new HashSet<>();
        for (Production p : productions) symbols.addAll(p.rhs);
        terminals = new HashSet<>(symbols);
        terminals.removeAll(nonTerminals);
        terminals.remove("epsilon");
        terminals.remove("@");
    }

    public void augment() {
        augmentedStart = startSymbol + "Prime";
        while (nonTerminals.contains(augmentedStart)) augmentedStart += "Prime";
        Production p = new Production(augmentedStart, List.of(startSymbol));
        productions.add(0, p);
        nonTerminals.add(augmentedStart);
        startSymbol = augmentedStart;
        buildMaps();
        computeFirst();
        computeFollow();
    }

    public void computeFirst() {
        for (String t : terminals) first.put(t, new HashSet<>(Set.of(t)));
        for (String nt : nonTerminals) first.putIfAbsent(nt, new HashSet<>());

        boolean changed;
        do {
            changed = false;
            for (Production p : productions) {
                Set<String> f = first.get(p.lhs);
                int before = f.size();
                if (p.rhs.isEmpty()) {
                    f.add("epsilon");
                } else {
                    boolean allEps = true;
                    for (String sym : p.rhs) {
                        Set<String> fs = first.getOrDefault(sym, Set.of(sym));
                        f.addAll(withoutEpsilon(fs));
                        if (!fs.contains("epsilon")) { allEps = false; break; }
                    }
                    if (allEps) f.add("epsilon");
                }
                if (f.size() > before) changed = true;
            }
        } while (changed);
    }

    public void computeFollow() {
        for (String nt : nonTerminals) follow.put(nt, new HashSet<>());
        follow.get(startSymbol).add("$");

        boolean changed;
        do {
            changed = false;
            for (Production p : productions) {
                List<String> rhs = p.rhs;
                for (int i = 0; i < rhs.size(); i++) {
                    String B = rhs.get(i);
                    if (!nonTerminals.contains(B)) continue;

                    Set<String> followB = follow.get(B);
                    int before = followB.size();

                    List<String> beta = rhs.subList(i + 1, rhs.size());
                    Set<String> firstBeta = firstOfSequence(beta);
                    followB.addAll(withoutEpsilon(firstBeta));
                    if (beta.isEmpty() || firstBeta.contains("epsilon")) {
                        followB.addAll(follow.get(p.lhs));
                    }
                    if (followB.size() > before) changed = true;
                }
            }
        } while (changed);
    }

    public Set<String> firstOfSequence(List<String> seq) {
        Set<String> result = new HashSet<>();
        if (seq.isEmpty()) { result.add("epsilon"); return result; }
        boolean allEps = true;
        for (String s : seq) {
            Set<String> fs = first.getOrDefault(s, Set.of(s));
            result.addAll(withoutEpsilon(fs));
            if (!fs.contains("epsilon")) { allEps = false; break; }
        }
        if (allEps) result.add("epsilon");
        return result;
    }

    public static Set<String> withoutEpsilon(Set<String> s) {
        Set<String> r = new HashSet<>(s);
        r.remove("epsilon");
        r.remove("@");
        return r;
    }

    public void writeAugmented(String path) throws IOException {
        try (PrintWriter pw = new PrintWriter(path)) {
            for (Production p : productions) pw.println(p);
        }
    }
}