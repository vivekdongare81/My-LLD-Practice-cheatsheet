package com.lld.design_patterns.behavioural;

import java.util.ArrayList;
import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.concurrent.CopyOnWriteArrayList;

// Iterator: walk a collection without knowing how it is stored inside.
public class IteratorDemo {

  // stored as an array, but callers only see Iterable, so for-each works
  static class Playlist implements Iterable<String> {
    private final String[] songs;

    Playlist(String... songs) {
      this.songs = songs;
    }

    @Override
    public Iterator<String> iterator() {
      return new Iterator<>() {
        private int index = 0; // each iterator has its own cursor

        @Override public boolean hasNext() { return index < songs.length; }

        @Override public String next() {
          if (!hasNext()) throw new NoSuchElementException();
          return songs[index++];
        }
      };
    }
  }

  public static void main(String[] args) {
    for (String song : new Playlist("intro", "chorus", "outro")) {
      System.out.println("play " + song);
    }

    // 1) fail-fast: ArrayList sees the change and throws
    List<String> orders = new ArrayList<>(List.of("ORD-1", "ORD-2", "ORD-3"));
    try {
      for (String o : orders) {
        if (o.equals("ORD-1")) orders.remove(o);
      }
    } catch (ConcurrentModificationException e) {
      System.out.println("remove in for-each -> ConcurrentModificationException");
    }

    // 2) the trap: removing the second-last element does NOT throw, and skips the last
    List<String> trap = new ArrayList<>(List.of("ORD-1", "ORD-2", "ORD-3"));
    for (String o : trap) {
      System.out.println("  saw " + o);
      if (o.equals("ORD-2")) trap.remove(o);
    }
    System.out.println("no exception, ORD-3 never seen, list = " + trap);

    // 3) the right way: remove through the iterator (or use removeIf)
    Iterator<String> it = trap.iterator();
    while (it.hasNext()) {
      if (it.next().equals("ORD-1")) it.remove();
    }
    System.out.println("iterator.remove() -> " + trap);

    // 4) fail-safe: CopyOnWriteArrayList loops over a snapshot
    List<String> cow = new CopyOnWriteArrayList<>(List.of("A", "B"));
    for (String s : cow) {
      cow.add(s + "2"); // the loop does not see these
    }
    System.out.println("CopyOnWriteArrayList add in loop -> no exception, list = " + cow);
  }
}
