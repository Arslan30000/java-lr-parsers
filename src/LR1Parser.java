import java.io.*;
import java.util.*;

public class LR1Parser {
    private final Grammar grammar;
    private final List<Set<Items.LR1Item>> states = new ArrayList<>();
    private final Map<String, Integer> stateId = new HashMap<>();
    private final Map<Integer, Map<String, Integer>> transitions = new HashMap<>();
    private final ParsingTable table = new ParsingTable();

    public LR1Parser(Grammar g){ grammar = g; }

    public void build() {
        buildLR1Items();
        buildLR1Table();
    }

    public int getStateCount(){ return states.size(); }
    public List<String> getConflicts(){ return table.conflicts; }

    private void buildLR1Items(){
        Set<Items.LR1Item> start = closure(Set.of(new Items.LR1Item(grammar.productions.get(0),0,"$")));
        addState(start);
        Queue<Set<Items.LR1Item>> q = new LinkedList<>();
        q.add(start);

        List<String> symbols = new ArrayList<>();
        symbols.addAll(grammar.terminals);
        symbols.addAll(grammar.nonTerminals);

        while (!q.isEmpty()){
            Set<Items.LR1Item> I = q.poll();
            int iId = stateId.get(key(I));
            for (String X : symbols){
                Set<Items.LR1Item> gotoSet = goTo(I, X);
                if (!gotoSet.isEmpty()){
                    int j = addState(gotoSet);
                    transitions.computeIfAbsent(iId,k->new HashMap<>()).put(X,j);
                    if (j == states.size()-1) q.add(gotoSet);
                }
            }
        }
    }

    private void buildLR1Table(){
        for (int i=0;i<states.size();i++){
            Set<Items.LR1Item> I = states.get(i);
            for (Items.LR1Item it : I){
                if (it.dot < it.prod.rhs.size()){
                    String a = it.prod.rhs.get(it.dot);
                    if (grammar.terminals.contains(a)){
                        int j = transitions.getOrDefault(i, Map.of()).get(a);
                        table.setAction(i,a,new ParsingTable.Action(ParsingTable.Action.Type.SHIFT,j,null));
                    }
                } else {
                    if (it.prod.lhs.equals(grammar.startSymbol) && it.lookahead.equals("$")){
                        table.setAction(i,"$",new ParsingTable.Action(ParsingTable.Action.Type.ACCEPT,-1,null));
                    } else {
                        table.setAction(i,it.lookahead,new ParsingTable.Action(ParsingTable.Action.Type.REDUCE,-1,it.prod));
                    }
                }
            }
            for (String A : grammar.nonTerminals){
                Integer j = transitions.getOrDefault(i, Map.of()).get(A);
                if (j != null) table.setGoto(i,A,j);
            }
        }
    }

    private Set<Items.LR1Item> closure(Set<Items.LR1Item> items){
        Set<Items.LR1Item> c = new HashSet<>(items);
        boolean changed;
        do{
            changed = false;
            List<Items.LR1Item> current = new ArrayList<>(c);
            for (Items.LR1Item it : current){
                if (it.dot < it.prod.rhs.size()){
                    String B = it.prod.rhs.get(it.dot);
                    if (grammar.nonTerminals.contains(B)){
                        List<String> beta = it.prod.rhs.subList(it.dot+1, it.prod.rhs.size());
                        List<String> seq = new ArrayList<>(beta);
                        seq.add(it.lookahead);
                        Set<String> first = grammar.firstOfSequence(seq);
                        for (Grammar.Production p : grammar.byLhs.get(B)){
                            for (String b : Grammar.withoutEpsilon(first)){
                                Items.LR1Item n = new Items.LR1Item(p,0,b);
                                if (!c.contains(n)){ c.add(n); changed = true; }
                            }
                        }
                    }
                }
            }
        } while (changed);
        return c;
    }

    private Set<Items.LR1Item> goTo(Set<Items.LR1Item> I, String X){
        Set<Items.LR1Item> moved = new HashSet<>();
        for (Items.LR1Item it : I){
            if (it.dot < it.prod.rhs.size() && it.prod.rhs.get(it.dot).equals(X)){
                moved.add(new Items.LR1Item(it.prod, it.dot+1, it.lookahead));
            }
        }
        return closure(moved);
    }

    private int addState(Set<Items.LR1Item> s){
        String k = key(s);
        if (stateId.containsKey(k)) return stateId.get(k);
        int id = states.size();
        states.add(s);
        stateId.put(k,id);
        return id;
    }

    private String key(Set<Items.LR1Item> s){
        List<String> l = new ArrayList<>();
        for (Items.LR1Item it : s) l.add(it.toString());
        Collections.sort(l);
        return String.join("|", l);
    }

    public void writeItems(String path) throws IOException {
        try (PrintWriter pw = new PrintWriter(path)) {
            for (int i=0;i<states.size();i++){
                pw.println("I" + i + ":");
                for (Items.LR1Item it : states.get(i)) pw.println("  " + it);
                pw.println();
            }
        }
    }

    public void writeTable(String path) throws IOException {
        try (PrintWriter pw = new PrintWriter(path)) {
            pw.println("Conflicts: " + table.conflicts.size());
            for (String c : table.conflicts) pw.println(c);
            pw.println();
            for (int i=0;i<states.size();i++){
                pw.println("State I"+i);
                pw.println(" ACTION: " + table.action.getOrDefault(i, Map.of()));
                pw.println(" GOTO: " + table.goTo.getOrDefault(i, Map.of()));
            }
        }
    }

   public void parseFile(String inputFile, String traceFile, String treeFile, String tag) throws IOException {
        List<String> lines = java.nio.file.Files.readAllLines(new File(inputFile).toPath());
        for (String line : lines){
            if (line.trim().isEmpty()) continue;
            parse(line.trim(), traceFile, treeFile, tag);
        }
    }

    public void parse(String input, String traceFile, String treeFile, String tag) throws IOException {
        List<String> tokens = new ArrayList<>(List.of(input.split("\\s+")));
        tokens.add("$");

        Stack stack = new Stack();
        stack.push(0);

        List<String> trace = new ArrayList<>();
        List<Tree.Node> nodeStack = new ArrayList<>();

        int step = 1;
        int ip = 0;
        boolean accepted = false;

        while (true){
            int state = (int) stack.peek();
            String a = tokens.get(ip);
            ParsingTable.Action action = table.getAction(state, a);

            trace.add(step + " | " + stack + " | " + String.join(" ", tokens.subList(ip, tokens.size())) + " | " + (action==null?"error":action));

            if (action == null) break;

            if (action.type == ParsingTable.Action.Type.SHIFT){
                stack.push(a);
                stack.push(action.nextState);
                nodeStack.add(new Tree.Node(a));
                ip++;
            } else if (action.type == ParsingTable.Action.Type.REDUCE){
                Grammar.Production p = action.prod;
                List<Tree.Node> children = new ArrayList<>();

                for (int i=0;i<p.rhs.size();i++){
                    stack.pop(); // state
                    stack.pop(); // symbol
                    children.add(0, nodeStack.remove(nodeStack.size()-1));
                }

                int t = (int) stack.peek();
                Integer gotoState = table.getGoto(t, p.lhs);
                stack.push(p.lhs);
                stack.push(gotoState);

                Tree.Node parent = new Tree.Node(p.lhs);
                for (Tree.Node c : children) parent.addChild(c);
                nodeStack.add(parent);
            } else {
                // ACCEPT
                accepted = true;
                break;
            }
            step++;
        }

        try (PrintWriter pw = new PrintWriter(new FileWriter(traceFile, true))) {
            pw.println("=== " + tag + " parse for: " + input + " ===");
            for (String t : trace) pw.println(t);
            pw.println();
        }

        if (accepted && !nodeStack.isEmpty()){
            try (PrintWriter pw = new PrintWriter(new FileWriter(treeFile, true))) {
                pw.println("=== " + tag + " parse tree for: " + input + " ===");
                pw.println(Tree.print(nodeStack.get(nodeStack.size()-1)));
            }
        }
    }
}