import java.util.*;

public class Stack {
    private final List<Object> data = new ArrayList<>();
    public void push(Object o){ data.add(o); }
    public Object pop(){ return data.remove(data.size()-1); }
    public Object peek(){ return data.get(data.size()-1); }
    public int size(){ return data.size(); }
    public String toString(){ return data.toString(); }
}