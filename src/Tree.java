import java.util.*;

public class Tree {
    public static class Node {
        public final String symbol;
        public final List<Node> children = new ArrayList<>();
        public Node(String s){ symbol = s; }
        public void addChild(Node n){ children.add(n); }
        public String toString(){ return symbol; }
    }

    public static String print(Node root){
        StringBuilder sb = new StringBuilder();
        printRec(root, sb, "", true);
        return sb.toString();
    }

    private static void printRec(Node node, StringBuilder sb, String prefix, boolean last){
        sb.append(prefix).append(last ? "└── " : "├── ").append(node.symbol).append("\n");
        for (int i=0;i<node.children.size();i++){
            printRec(node.children.get(i), sb, prefix + (last?"    ":"│   "), i==node.children.size()-1);
        }
    }
}