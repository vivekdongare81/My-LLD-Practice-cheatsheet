package com.lld.design_patterns.structural;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

// PROXY - a stand-in that controls access to the real object (same interface)
public class ProxyDemo {

  interface ReportService {
    String fetch(String user, String reportId);
  }

  static class RealReportService implements ReportService {
    RealReportService() { System.out.println("  [real] opening DB connection (expensive)"); }

    public String fetch(String user, String reportId) {
      System.out.println("  [real] running query for " + reportId);
      return "report-" + reportId;
    }
  }

  // Virtual + caching proxy: creates the real object on first use, caches results
  static class CachingProxy implements ReportService {
    private RealReportService real;                       // not created yet
    private final Map<String, String> cache = new HashMap<>();

    public String fetch(String user, String reportId) {
      return cache.computeIfAbsent(reportId, id -> {
        if (real == null) {
          real = new RealReportService();
        }
        return real.fetch(user, id);
      });
    }
  }

  // Protection proxy: checks permission before passing the call on
  static class AccessProxy implements ReportService {
    private final ReportService target;
    private final Set<String> allowed;

    AccessProxy(ReportService target, Set<String> allowed) {
      this.target = target;
      this.allowed = allowed;
    }

    public String fetch(String user, String reportId) {
      if (!allowed.contains(user)) {
        throw new SecurityException(user + " may not read reports");
      }
      return target.fetch(user, reportId);
    }
  }

  // JDK dynamic proxy: one handler wraps ANY interface at runtime (how Spring AOP works)
  static <T> T logged(T target, Class<T> type) {
    return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type},
        (proxy, method, args) -> {
          System.out.println("  [log] -> " + method.getName() + Arrays.toString(args));
          try {
            Object result = method.invoke(target, args);
            System.out.println("  [log] <- " + result);
            return result;
          } catch (InvocationTargetException e) {
            throw e.getCause();   // unwrap, or callers get UndeclaredThrowableException
          }
        }));
  }

  public static void main(String[] args) {
    ReportService service = logged(new AccessProxy(new CachingProxy(), Set.of("alice")), ReportService.class);
    System.out.println("proxy class: " + service.getClass().getSimpleName());
    System.out.println("call 1");
    service.fetch("alice", "sales-q1");
    System.out.println("call 2 (cached)");
    service.fetch("alice", "sales-q1");
    System.out.println("call 3 (denied)");
    try {
      service.fetch("bob", "sales-q1");
    } catch (SecurityException e) {
      System.out.println("  denied: " + e.getMessage());
    }
  }
}
