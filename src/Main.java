import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public class Main {
    public static void main(String[] args) throws Exception {
        String grammarFile = (args.length > 0) ? args[0] : "input/grammar3.txt";

        List<String> inputFiles = new ArrayList<>();
        if (args.length > 1) {
            for (int i = 1; i < args.length; i++) {
                inputFiles.add(args[i]);
            }
        } else {
           
            String baseName = grammarFile.replace(".txt", "");
            inputFiles.add(baseName + "_valid.txt");
            inputFiles.add(baseName + "_invalid.txt");
        }

        Grammar grammar = Grammar.fromFile(grammarFile);
        grammar.augment();

        File outDir = new File("output");
        if (!outDir.exists()) outDir.mkdirs();


        String[] outputs = {
            "output/augmented_grammar.txt",
            "output/slr_items.txt",
            "output/slr_parsing_table.txt",
            "output/slr_trace.txt",
            "output/lr1_items.txt",
            "output/lr1_parsing_table.txt",
            "output/lr1_trace.txt",
            "output/comparison.txt",
            "output/parse_trees.txt"
        };
        for (String f : outputs) new PrintWriter(f).close();

        grammar.writeAugmented("output/augmented_grammar.txt");

        // SLR
        SLRParser slr = new SLRParser(grammar);
        slr.build();
        slr.writeItems("output/slr_items.txt");
        slr.writeTable("output/slr_parsing_table.txt");

        // LR(1)
        LR1Parser lr1 = new LR1Parser(grammar);
        lr1.build();
        lr1.writeItems("output/lr1_items.txt");
        lr1.writeTable("output/lr1_parsing_table.txt");

        // Parse all target files
        for (String inputFile : inputFiles) {
            File f = new File(inputFile);
            if (f.exists()) {
                System.out.println("Parsing file: " + inputFile + " ...");
                slr.parseFile(inputFile, "output/slr_trace.txt", "output/parse_trees.txt", "SLR");
                lr1.parseFile(inputFile, "output/lr1_trace.txt", "output/parse_trees.txt", "LR1");
            } else {
                System.out.println("Warning: Input file not found and will be skipped: " + inputFile);
            }
        }

        try (PrintWriter pw = new PrintWriter("output/comparison.txt")) {
            pw.println("SLR states: " + slr.getStateCount());
            pw.println("LR1 states: " + lr1.getStateCount());
            pw.println("SLR conflicts: " + slr.getConflicts().size());
            pw.println("LR1 conflicts: " + lr1.getConflicts().size());
        }

        System.out.println("\n--- All Outputs written to output/ directory ---\n");

        // PRINT RESULTS TO TERMINAL
        System.out.println("==================================================");
        System.out.println("               SLR(1) PARSING TRACE               ");
        System.out.println("==================================================");
        printFileToConsole("output/slr_trace.txt");

        System.out.println("==================================================");
        System.out.println("               LR(1) PARSING TRACE                ");
        System.out.println("==================================================");
        printFileToConsole("output/lr1_trace.txt");
    }

    private static void printFileToConsole(String filePath) {
        try {
            List<String> lines = Files.readAllLines(Path.of(filePath));
            if (lines.isEmpty()) {
                System.out.println("(No trace output generated)");
            } else {
                for (String line : lines) {
                    System.out.println(line);
                }
            }
        } catch (IOException e) {
            System.out.println("Error: Could not read " + filePath + " to print to terminal.");
        }
    }
}