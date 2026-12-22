package com.lld.design_patterns.principles;

import java.util.List;

// LSP - a subtype must work anywhere its parent type is expected
public class LiskovSubstitutionDemo {

  // ---- VIOLATION: Square "is a" Rectangle in maths, but not in behaviour
  static class Rectangle {
    protected int width;
    protected int height;

    void setWidth(int w) {
      width = w;
    }

    void setHeight(int h) {
      height = h;
    }

    int area() {
      return width * height;
    }
  }

  static class Square extends Rectangle {
    @Override
    void setWidth(int w) { // keeps sides equal, breaking the parent's promise
      width = w;
      height = w;
    }

    @Override
    void setHeight(int h) {
      width = h;
      height = h;
    }
  }

  // Written against Rectangle. It expects setWidth not to touch height.
  static void resize(Rectangle r) {
    r.setWidth(5);
    r.setHeight(4);
    System.out.println("[bad]  " + r.getClass().getSimpleName() + " expected 20, got " + r.area());
  }

  // ---- FIX: no setter contract to break; each shape is immutable
  interface Shape {
    int area();
  }

  record Rect(int width, int height) implements Shape {
    public int area() {
      return width * height;
    }
  }

  record Sq(int side) implements Shape {
    public int area() {
      return side * side;
    }
  }

  public static void main(String[] args) {
    resize(new Rectangle());
    resize(new Square());

    for (Shape s : List.of(new Rect(5, 4), new Sq(4))) {
      System.out.println("[good] " + s + " area=" + s.area());
    }
  }
}
