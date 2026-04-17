import java.util.*;

public class Items {
    public static class LR0Item {
        public final Grammar.Production prod;
        public final int dot;
        public LR0Item(Grammar.Production p, int d) { prod = p; dot = d; }
        public boolean equals(Object o){ return o instanceof LR0Item i && prod==i.prod && dot==i.dot; }
        public int hashCode(){ return Objects.hash(System.identityHashCode(prod), dot); }
        public String toString(){
            List<String> rhs = new ArrayList<>(prod.rhs);
            rhs.add(dot, "•");
            return prod.lhs + " -> " + String.join(" ", rhs);
        }
    }

    public static class LR1Item {
        public final Grammar.Production prod;
        public final int dot;
        public final String lookahead;
        public LR1Item(Grammar.Production p, int d, String la){ prod=p; dot=d; lookahead=la; }
        public boolean equals(Object o){ return o instanceof LR1Item i && prod==i.prod && dot==i.dot && lookahead.equals(i.lookahead);}
        public int hashCode(){ return Objects.hash(System.identityHashCode(prod), dot, lookahead); }
        public String toString(){
            List<String> rhs = new ArrayList<>(prod.rhs);
            rhs.add(dot, "•");
            return "[" + prod.lhs + " -> " + String.join(" ", rhs) + ", " + lookahead + "]";
        }
    }
}