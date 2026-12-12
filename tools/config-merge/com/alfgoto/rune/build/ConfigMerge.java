package com.alfgoto.rune.build;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Merges the config fragments (src/main/resources/config/&lt;module&gt;.yml) into one config.yml (ADR 0004).
 * Text based on purpose: comments are kept and the tool runs alone with {@code java ConfigMerge.java}.
 * Two fragments may share a section (a key with children). A key defined twice, in one file or in two, fails.
 * Usage: {@code ConfigMerge <out file> <fragments dir>}.
 */
public final class ConfigMerge {

    private static final Pattern KEY = Pattern.compile("^( *)(\"[^\"]*\"|'[^']*'|[^\\s#\\-\"'][^:]*?):(?:\\s+(.*))?$");

    private static final class Node {
        final String key;
        final int indent;
        final String header;
        final String inline;
        final List<String> comments = new ArrayList<>();
        final List<String> raw = new ArrayList<>();
        final Map<String, Node> children = new LinkedHashMap<>();

        Node(String key, int indent, String header, String inline) {
            this.key = key;
            this.indent = indent;
            this.header = header;
            this.inline = inline == null ? "" : inline.strip();
        }

        boolean isLeaf() {
            return (!inline.isEmpty() && !inline.startsWith("#")) || !raw.isEmpty();
        }
    }

    private ConfigMerge() {}

    public static void main(String[] args) throws IOException {
        if (args.length != 2) {
            throw new IllegalArgumentException("usage: ConfigMerge <out file> <fragments dir>");
        }
        Map<String, String> files = new TreeMap<>();
        try (Stream<Path> list = Files.list(Path.of(args[1]))) {
            for (Path p : (Iterable<Path>) list.filter(f -> f.getFileName().toString().endsWith(".yml"))::iterator) {
                files.put(p.getFileName().toString(), Files.readString(p, StandardCharsets.UTF_8));
            }
        }
        String merged = merge(files);
        Path out = Path.of(args[0]).toAbsolutePath();
        Files.createDirectories(out.getParent());
        Files.writeString(out, merged, StandardCharsets.UTF_8);
    }

    /** @param files file name to content, merged in the iteration order given. */
    public static String merge(Map<String, String> files) {
        Node root = new Node("", -1, "", "");
        List<String> trailing = new ArrayList<>();
        for (Map.Entry<String, String> file : files.entrySet()) {
            Node tree = parse(file.getKey(), file.getValue(), trailing);
            combine(root, tree, "", file.getKey());
        }
        StringBuilder out = new StringBuilder("# Generated from src/main/resources/config/*.yml by ConfigMerge. Do not edit.\n");
        for (Node top : root.children.values()) {
            out.append('\n');
            write(top, out);
        }
        for (String line : trailing) {
            out.append(line).append('\n');
        }
        return out.toString();
    }

    private static Node parse(String name, String content, List<String> trailing) {
        Node root = new Node("", -1, "", "");
        List<Node> stack = new ArrayList<>();
        stack.add(root);
        List<String> pending = new ArrayList<>();
        for (String line : content.split("\r?\n", -1)) {
            if (line.isBlank()) {
                continue;
            }
            if (line.stripLeading().startsWith("#")) {
                pending.add(line);
                continue;
            }
            Matcher m = line.stripLeading().startsWith("- ") ? null : KEY.matcher(line);
            if (m != null && m.matches()) {
                int indent = m.group(1).length();
                while (stack.getLast().indent >= indent) {
                    stack.removeLast();
                }
                Node parent = stack.getLast();
                String key = m.group(2).strip();
                if (parent.children.containsKey(key)) {
                    throw new IllegalArgumentException("Duplicate key '" + path(stack, key) + "' in " + name);
                }
                Node node = new Node(key, indent, line, m.group(3));
                node.comments.addAll(pending);
                pending.clear();
                parent.children.put(key, node);
                stack.add(node);
            } else {
                Node owner = stack.getLast();
                if (owner == root) {
                    throw new IllegalArgumentException("Line outside any section in " + name + ": " + line);
                }
                owner.comments.addAll(pending);
                pending.clear();
                owner.raw.add(line);
            }
        }
        trailing.addAll(pending);
        return root;
    }

    /** Dotted path of a new key under the last node of the stack. */
    private static String path(List<Node> stack, String key) {
        StringBuilder sb = new StringBuilder();
        for (Node n : stack) {
            if (n.indent >= 0) {
                sb.append(n.key).append('.');
            }
        }
        return sb.append(key).toString();
    }

    private static void combine(Node into, Node from, String path, String file) {
        for (Node node : from.children.values()) {
            String full = path + node.key;
            Node existing = into.children.get(node.key);
            if (existing == null) {
                into.children.put(node.key, node);
            } else if (existing.isLeaf() || node.isLeaf()) {
                throw new IllegalArgumentException("Duplicate key '" + full + "' (again in " + file + ")");
            } else {
                existing.comments.addAll(node.comments);
                combine(existing, node, full + ".", file);
            }
        }
    }

    private static void write(Node node, StringBuilder out) {
        for (String c : node.comments) {
            out.append(c).append('\n');
        }
        out.append(node.header).append('\n');
        for (Node child : node.children.values()) {
            write(child, out);
        }
        for (String r : node.raw) {
            out.append(r).append('\n');
        }
    }
}
