import java.util.*;

public class ParsingTable {
    public static class Action {
        public enum Type { SHIFT, REDUCE, ACCEPT }
        public final Type type;
        public final int nextState;
        public final Grammar.Production prod;
        public Action(Type t, int s, Grammar.Production p){ type=t; nextState=s; prod=p; }
        public String toString(){
            return switch(type){
                case SHIFT -> "s" + nextState;
                case REDUCE -> "r(" + prod + ")";
                case ACCEPT -> "acc";
            };
        }
    }

    public Map<Integer, Map<String, Action>> action = new HashMap<>();
    public Map<Integer, Map<String, Integer>> goTo = new HashMap<>();
    public List<String> conflicts = new ArrayList<>();

    public void setAction(int state, String terminal, Action a){
        action.putIfAbsent(state, new HashMap<>());
        Action old = action.get(state).get(terminal);
        if (old != null && !old.toString().equals(a.toString())) {
            conflicts.add("Conflict at state " + state + ", terminal " + terminal + ": " + old + " vs " + a);
        }
        action.get(state).put(terminal, a);
    }

    public void setGoto(int state, String nonTerminal, int target){
        goTo.putIfAbsent(state, new HashMap<>());
        goTo.get(state).put(nonTerminal, target);
    }

    public Action getAction(int state, String terminal){
        return action.getOrDefault(state, Map.of()).get(terminal);
    }

    public Integer getGoto(int state, String nonTerminal){
        return goTo.getOrDefault(state, Map.of()).get(nonTerminal);
    }
}