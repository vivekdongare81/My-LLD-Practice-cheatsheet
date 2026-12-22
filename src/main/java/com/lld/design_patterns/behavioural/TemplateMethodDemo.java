package com.lld.design_patterns.behavioural;

import java.util.List;

// Template method: the base class fixes the order of steps; subclasses fill in some steps.
public class TemplateMethodDemo {

  abstract static class ReportExporter {
    // the template: final, so no subclass can change the order of steps
    public final String export(List<String[]> rows) {
      StringBuilder out = new StringBuilder();
      if (includeHeader()) { // hook: an optional step with a default answer
        out.append(header()).append('\n');
      }
      for (String[] row : rows) {
        out.append(formatRow(row)).append('\n');
      }
      return out.append(footer(rows.size())).toString();
    }

    protected abstract String formatRow(String[] row); // every subclass must do this

    protected String header() {
      return "orderId,amount";
    }

    protected String footer(int count) { // default step a subclass may override
      return "";
    }

    protected boolean includeHeader() {
      return true;
    }
  }

  static class CsvExporter extends ReportExporter {
    @Override
    protected String formatRow(String[] row) {
      return String.join(",", row);
    }
  }

  static class TextExporter extends ReportExporter {
    @Override
    protected String formatRow(String[] row) {
      return "Order " + row[0] + " paid Rs " + row[1];
    }

    @Override
    protected boolean includeHeader() {
      return false;
    }

    @Override
    protected String footer(int count) {
      return "-- " + count + " orders --\n";
    }
  }

  public static void main(String[] args) {
    List<String[]> rows = List.of(new String[] {"ORD-1", "250"}, new String[] {"ORD-2", "990"});
    System.out.print("== CSV ==\n" + new CsvExporter().export(rows));
    System.out.print("== Text ==\n" + new TextExporter().export(rows));
  }
}
