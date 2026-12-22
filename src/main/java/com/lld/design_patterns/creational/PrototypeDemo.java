package com.lld.design_patterns.creational;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// PROTOTYPE - make new objects by copying a ready, configured one
public class PrototypeDemo {

  // ---- clone(): a SHALLOW copy by default
  static class ShallowDoc implements Cloneable {
    String title;
    List<String> tags = new ArrayList<>();

    @Override
    public ShallowDoc clone() {
      try {
        return (ShallowDoc) super.clone();  // copies field values: tags list is SHARED
      } catch (CloneNotSupportedException e) {
        throw new AssertionError(e);
      }
    }
  }

  // ---- copy constructor: an explicit DEEP copy, no Cloneable needed
  static class Document {
    final String title;
    final List<String> tags;
    final Map<String, String> meta;

    Document(String title, List<String> tags, Map<String, String> meta) {
      this.title = title;
      this.tags = new ArrayList<>(tags);
      this.meta = new HashMap<>(meta);
    }

    Document(Document other) {              // the copy constructor
      this(other.title, other.tags, other.meta);
    }
  }

  // ---- prototype registry: named templates; callers always get a fresh copy
  static class TemplateRegistry {
    private final Map<String, Document> templates = new HashMap<>();

    void register(String key, Document prototype) { templates.put(key, prototype); }

    Document create(String key) { return new Document(templates.get(key)); }
  }

  public static void main(String[] args) {
    ShallowDoc a = new ShallowDoc();
    a.title = "Invoice";
    a.tags.add("finance");
    ShallowDoc b = a.clone();
    b.title = "Invoice copy";               // String is immutable: safe
    b.tags.add("draft");                    // also changes a.tags!
    System.out.println("shallow: a.tags=" + a.tags + " b.tags=" + b.tags + " sameList=" + (a.tags == b.tags));

    TemplateRegistry registry = new TemplateRegistry();
    registry.register("invoice", new Document("Invoice", List.of("finance"), Map.of("currency", "INR")));
    Document d1 = registry.create("invoice");
    Document d2 = registry.create("invoice");
    d1.tags.add("paid");
    System.out.println("deep:    d1.tags=" + d1.tags + " d2.tags=" + d2.tags + " sameList=" + (d1.tags == d2.tags));
    System.out.println("template untouched: " + registry.create("invoice").tags);
  }
}
