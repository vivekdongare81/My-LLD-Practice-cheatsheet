package com.lld.design_patterns.structural;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// FLYWEIGHT - share the common (intrinsic) state of many small objects
public class FlyweightDemo {

  // Flyweight: intrinsic state only (same for many characters). Immutable, so safe to share.
  record Glyph(char symbol, String font, int size) {
    void draw(int row, int col) {           // extrinsic state is passed in, not stored
      System.out.println("  draw '" + symbol + "' " + font + " " + size + "pt at (" + row + "," + col + ")");
    }
  }

  // Factory: returns a shared Glyph instead of a new one each time
  static class GlyphFactory {
    private final Map<String, Glyph> pool = new HashMap<>();

    Glyph get(char symbol, String font, int size) {
      return pool.computeIfAbsent(symbol + "|" + font + "|" + size, k -> new Glyph(symbol, font, size));
    }

    int poolSize() { return pool.size(); }
  }

  // Context: one per character on screen. Holds position + a reference to a shared Glyph.
  record CharOnScreen(Glyph glyph, int row, int col) {}

  public static void main(String[] args) {
    GlyphFactory factory = new GlyphFactory();
    List<CharOnScreen> page = new ArrayList<>();
    String line = "hello world, hello flyweight";
    for (int row = 0; row < 1000; row++) {
      for (int col = 0; col < line.length(); col++) {
        page.add(new CharOnScreen(factory.get(line.charAt(col), "Mono", 12), row, col));
      }
    }
    for (int i = 0; i < 3; i++) {
      CharOnScreen c = page.get(i);
      c.glyph().draw(c.row(), c.col());
    }
    System.out.println("characters on page = " + page.size() + ", Glyph objects = " + factory.poolSize());

    // Flyweights inside the JDK
    Integer a = 127, b = 127, c = 128, d = 128;
    System.out.println("Integer 127 == 127 ? " + (a == b) + "   (cached: -128..127)");
    System.out.println("Integer 128 == 128 ? " + (c == d) + "  (new objects)");
    String s1 = "order", s2 = new String("order");
    System.out.println("literal == new String ? " + (s1 == s2) + ", after intern() ? " + (s1 == s2.intern()));
  }
}
