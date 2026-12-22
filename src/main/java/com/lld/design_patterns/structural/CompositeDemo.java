package com.lld.design_patterns.structural;

import java.util.ArrayList;
import java.util.List;

// COMPOSITE - treat a single item and a group of items the same way (a tree)
public class CompositeDemo {

  // Component: what both leaves and groups can do
  interface FsNode {
    String name();

    long size();

    void print(String indent);
  }

  // Leaf: has no children
  record FileNode(String name, long size) implements FsNode {
    public void print(String indent) {
      System.out.println(indent + "- " + name + " (" + size + " KB)");
    }
  }

  // Composite: holds children, and its answers are built from theirs
  static class Folder implements FsNode {
    private final String name;
    private final List<FsNode> children = new ArrayList<>();

    Folder(String name) { this.name = name; }

    Folder add(FsNode child) {
      if (child == this) throw new IllegalArgumentException("folder cannot contain itself");
      children.add(child);
      return this;
    }

    public String name() { return name; }

    public long size() {                      // recursion: same call on every child
      long total = 0;
      for (FsNode child : children) {
        total += child.size();
      }
      return total;
    }

    public void print(String indent) {
      System.out.println(indent + "+ " + name + "/ (" + size() + " KB)");
      for (FsNode child : children) {
        child.print(indent + "  ");
      }
    }
  }

  public static void main(String[] args) {
    Folder invoices = new Folder("invoices")
        .add(new FileNode("jan.pdf", 120))
        .add(new FileNode("feb.pdf", 80));
    Folder docs = new Folder("docs")
        .add(invoices)
        .add(new FileNode("resume.docx", 40));
    Folder root = new Folder("root").add(docs).add(new FileNode("notes.txt", 5));

    root.print("");
    FsNode anyNode = invoices;                // the client doesn't care: file or folder
    System.out.println("size of " + anyNode.name() + " = " + anyNode.size() + " KB");
  }
}
