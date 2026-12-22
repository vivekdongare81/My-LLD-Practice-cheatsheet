package com.lld.design_patterns.behavioural;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Queue;

// Command: each action is an object with execute() and undo(), so it can be undone, redone or queued.
public class CommandDemo {

  interface Command {
    void execute();
    void undo();
  }

  // Receiver: does the real work and knows nothing about undo
  static class Document {
    private final StringBuilder text = new StringBuilder();

    void insert(int pos, String s) { text.insert(pos, s); }
    void delete(int pos, int len) { text.delete(pos, pos + len); }
    int length() { return text.length(); }
    @Override public String toString() { return "\"" + text + "\""; }
  }

  static class AppendCommand implements Command {
    private final Document doc;
    private final String s;
    private int at; // remembered at execute() so undo() knows what to remove

    AppendCommand(Document doc, String s) {
      this.doc = doc;
      this.s = s;
    }

    @Override public void execute() { at = doc.length(); doc.insert(at, s); }
    @Override public void undo() { doc.delete(at, s.length()); }
  }

  // Invoker: runs commands and keeps the history
  static class Editor {
    private final Deque<Command> undoStack = new ArrayDeque<>();
    private final Deque<Command> redoStack = new ArrayDeque<>();

    void run(Command c) {
      c.execute();
      undoStack.push(c);
      redoStack.clear(); // a new action makes the old redo history invalid
    }

    void undo() {
      Command c = undoStack.poll(); // null when there is nothing to undo
      if (c != null) { c.undo(); redoStack.push(c); }
    }

    void redo() {
      Command c = redoStack.poll();
      if (c != null) { c.execute(); undoStack.push(c); }
    }
  }

  public static void main(String[] args) {
    Document doc = new Document();
    Editor editor = new Editor();
    editor.run(new AppendCommand(doc, "Hello"));
    editor.run(new AppendCommand(doc, " world"));
    System.out.println("typed:      " + doc);
    editor.undo();
    System.out.println("undo:       " + doc);
    editor.redo();
    System.out.println("redo:       " + doc);
    editor.undo();
    editor.run(new AppendCommand(doc, " there"));
    editor.redo(); // nothing to redo: the new command cleared it
    System.out.println("undo + new: " + doc);

    // commands as data: queue them now, run them later (a job queue)
    Queue<Runnable> jobs = new ArrayDeque<>();
    jobs.add(() -> System.out.println("job: send invoice for ORD-1"));
    jobs.add(() -> System.out.println("job: refund ORD-2"));
    System.out.println("queued " + jobs.size() + " jobs");
    while (!jobs.isEmpty()) jobs.poll().run();
  }
}
