# 03 · Structural Patterns

How objects are put together: wrap them, simplify them, build trees from them, or share them.

## What's in this file
1. Adapter (object vs class adapter)
2. Decorator
3. Proxy (virtual, protection, remote, caching; JDK dynamic proxy vs CGLIB; Spring AOP and `@Transactional`)
4. Facade
5. Composite
6. Bridge
7. Flyweight (the `Integer` cache, string interning)
8. Decorator vs Proxy vs Adapter vs Facade
9. All questions (self-test)

Other files: [01 principles](01-principles-solid-and-uml.md) · [02 creational](02-creational-patterns.md) · [04 behavioural](04-behavioural-patterns.md) · [05 anti-patterns, architecture, machine coding](05-anti-patterns-architecture-and-machine-coding.md)

## The big picture
- **Structural patterns** describe how classes and objects combine into bigger structures.
- Almost all of them use composition: one object holds another and **delegates** (forwards) calls to it.
- Four of them wrap something, each for a different reason:
  - **Adapter** changes the interface. **Decorator** adds behaviour.
  - **Proxy** controls access. **Facade** hides many objects behind one simple entry point.
- **Composite** builds trees. **Bridge** splits two things that vary independently. **Flyweight** shares state to save memory.
- Spring uses proxies everywhere (`@Transactional`, `@Cacheable`, `@Async`). The Proxy pattern explains several common production bugs.

---

## 1. Adapter

**Picture this:** A travel plug adapter.
Your charger doesn't change and the wall socket doesn't change; the adapter in between makes them fit.

**Intent:** Convert the interface of an existing class into the interface your code expects.

**Spot it when:**
- "Integrate a third-party or legacy payment gateway, SMS provider or maps service" whose method names, units or types differ from yours.
- You can't change the existing class, or shouldn't.
- Several vendors must look the same to your code (one adapter per vendor).

**Structure:**
```text
+-----------------+ uses +--------------------+
| CheckoutService |----->| <<interface>>      |  Target
+-----------------+      | PaymentProcessor   |
                         | + pay(id, rupees)  |
                         +--------------------+
                                   ^
                                   : implements
                         +--------------------+ has-a +--------------------+
                         | BankObjectAdapter  |------>| LegacyBankClient   |
                         | rupees -> paise    |       | makeTransfer(ref,  |
                         | code -> boolean    |       |  paise, currency)  |
                         +--------------------+       +--------------------+
                                                       Adaptee (can't change)
```

**Object adapter vs class adapter:**

| | Object adapter | Class adapter |
|---|---|---|
| How | Holds the adaptee (composition) | Extends the adaptee (inheritance) |
| Works with | The adaptee and all its subclasses, or any implementation of an adaptee interface | Only that one class (Java allows one superclass) |
| Exposes the adaptee's methods | No | Yes, `makeTransfer` leaks to callers |
| Can override adaptee behaviour | No, it only wraps | Yes |
| Use | Almost always | Rarely |

**Code:**
```java
interface PaymentProcessor { boolean pay(String orderId, double amountInRupees); }

static class LegacyBankClient {                       // third-party, can't change
  int makeTransfer(String reference, long amountInPaise, String currency) { ... }
}
static class BankObjectAdapter implements PaymentProcessor {   // object adapter
  private final LegacyBankClient bank;
  BankObjectAdapter(LegacyBankClient bank) { this.bank = bank; }
  public boolean pay(String orderId, double amountInRupees) {
    long paise = Math.round(amountInRupees * 100);    // convert units
    int code = bank.makeTransfer("ORD-" + orderId, paise, "INR");
    return code == 0;                                 // convert result
  }
}
static class BankClassAdapter extends LegacyBankClient implements PaymentProcessor {
  public boolean pay(String orderId, double amountInRupees) {        // class adapter
    return makeTransfer("ORD-" + orderId, Math.round(amountInRupees * 100), "INR") == 0;
  }
}
```
Full demo: [AdapterDemo.java](../src/main/java/com/lld/design_patterns/structural/AdapterDemo.java)

Output:
```text
  bank: transfer 49999 paise INR ref=ORD-A1
order A1 paid? true
  bank: transfer 750000 paise INR ref=ORD-A2
order A2 paid? false
  bank: transfer 12000 paise INR ref=ORD-A3
order A3 paid? true
```

**Where Java and Spring use it:**
- `Arrays.asList(array)` lets an array be used as a `List`.
- `InputStreamReader` adapts a byte stream (`InputStream`) to a character stream (`Reader`).
- `Collections.list(enumeration)` adapts the old `Enumeration` to a `List`.
- Spring MVC `HandlerAdapter` lets the `DispatcherServlet` call any handler type (annotated controller methods, `HttpRequestHandler`) the same way.

**In this repo:**
- [key_value_store](../src/main/java/com/lld/key_value_store/) and [rate_limiter](../src/main/java/com/lld/rate_limiter/): `SystemTimeSource` adapts `System.currentTimeMillis()` to the `TimeSource` interface. A tiny adapter that also makes tests easy.

**Pitfalls:**
- Business logic creeping into the adapter. It should only translate names, units, results and errors.
- Leaking vendor types (their exceptions, their DTOs) through the adapter. Convert those too.
- A class adapter exposes every adaptee method to callers.

**Interview questions:**

**Q1. ★ What is the Adapter pattern? Give a real example.**
A wrapper that converts one interface into another that the client expects, without changing either side.
Example: wrapping a vendor's SMS client so it implements your `SmsSender` interface, or `InputStreamReader` turning bytes into characters.

**Q2. (Tricky) Object adapter vs class adapter: which do you prefer, and why?**
Object adapter. It uses composition, works with any subclass of the adaptee, and hides the adaptee's API.
A class adapter is tied to one concrete class, uses up the single superclass slot, and leaks the adaptee's methods.

**Q3. (Tricky) Adapter vs Facade?**
Adapter makes one existing interface match an interface that already exists in your code; the features stay the same.
Facade defines a new, simpler interface over many classes. Adapter is about fit; Facade is about simplicity.

**Q4. How would you integrate three SMS providers with different APIs?**
Define one `SmsSender` interface and write one adapter per provider. A factory or config picks the active one, and a list of adapters can give failover.
A fourth provider is one more adapter, with no change to callers.

---

## 2. Decorator

**Picture this:** A plain coffee. Add milk, then caramel.
Each add-on wraps the cup, adds its own price and passes the rest of the question inward.

**Intent:** Add behaviour to an object at runtime by wrapping it in another object with the same interface.

**Spot it when:**
- "Add-ons, toppings or extras in any combination": coffee, pizza, insurance riders.
- Extra work around a call: logging, metrics, retries, caching, compression, encryption.
- Subclasses would explode: `Espresso`, `EspressoWithMilk`, `EspressoWithMilkAndCaramel` ... With n add-ons, subclassing needs up to 2^n classes; decorators need n.

**Structure:**
```text
          +------------------------+
          | <<interface>> Beverage |<-------------------+
          | + description()        |                    |
          | + cost()               |                    | wraps (has-a)
          +------------------------+                    |
             ^              ^                           |
             :              :                           |
       +----------+   +----------------------+          |
       | Espresso |   | AddOn  <<abstract>>  |----------+
       +----------+   | # inner: Beverage    |
                      +----------------------+
                         ^        ^        ^
                         |        |        |
                       Milk    Caramel  FestivalOffer

new Milk(new Espresso()).cost()  ->  Milk adds 20  ->  Espresso returns 100
```

**Code:**
```java
interface Beverage { String description(); double cost(); }

static class Espresso implements Beverage {
  public String description() { return "Espresso"; }
  public double cost() { return 100; }
}
abstract static class AddOn implements Beverage {    // IS-A Beverage and HAS-A Beverage
  protected final Beverage inner;
  AddOn(Beverage inner) { this.inner = inner; }
}
static class Milk extends AddOn {
  Milk(Beverage inner) { super(inner); }
  public String description() { return inner.description() + " + milk"; }
  public double cost() { return inner.cost() + 20; }
}
static class FestivalOffer extends AddOn {           // can change the result, not just add
  FestivalOffer(Beverage inner) { super(inner); }
  public String description() { return inner.description() + " (10% off)"; }
  public double cost() { return inner.cost() * 0.9; }
}
print(new Caramel(new Milk(new Milk(new Espresso()))));  // double milk: wrap twice
```
Full demo: [DecoratorDemo.java](../src/main/java/com/lld/design_patterns/structural/DecoratorDemo.java)

Output:
```text
Espresso = 100.0
Espresso + milk = 120.0
Espresso + milk + milk + caramel = 170.0
Green tea + caramel (10% off) = 99.0
Green tea (10% off) + caramel = 102.0
```

**Where Java and Spring use it:**
- `java.io`: `new BufferedReader(new InputStreamReader(new FileInputStream(file)))`. Each layer adds one feature: buffering, decoding.
- `Collections.unmodifiableList(list)` and `Collections.synchronizedList(list)`: the same `List` interface with an extra rule.
- Servlet `HttpServletRequestWrapper`, and Spring's `ContentCachingRequestWrapper`, which lets a filter read the request body twice.

**In this repo:** none in code yet. The README lists Decorator for [stack_overflow](../src/main/java/com/lld/stack_overflow/) badges, but the code updates reputation directly in `User`.

**Pitfalls:**
- Order matters: the last two output lines differ (99.0 vs 102.0) only because of wrapping order.
- A wrapped object is not `==` the original, and `instanceof Espresso` is false on the wrapper. Don't rely on concrete type checks.
- A decorator must forward **every** interface method. Forgetting one silently drops behaviour. An abstract base decorator that forwards everything helps.

**Interview questions:**

**Q5. Why use a decorator instead of inheritance to add features?**
Decorators combine at runtime in any order and number, and each class stays small.
Inheritance fixes the combination at compile time and needs a subclass for every combination (class explosion).

**Q6. ★ (Tricky) Decorator and Proxy both wrap an object and share its interface. What is the difference?**
The intent. A decorator **adds** behaviour, and the client stacks decorators on purpose, often several deep.
A proxy **controls access** to one real object (lazy creation, security, caching, remote call), and is usually created by a framework without the client knowing.

**Q7. Does the order of decorators matter?**
Yes. A discount applied before or after a topping gives different prices (99.0 vs 102.0 in the demo).
With streams, compressing then encrypting works; encrypting then compressing saves almost nothing, because encrypted data looks random.

**Q8. How would you add logging, retries and metrics to a `PaymentClient` without changing it?**
Write three decorators that implement `PaymentClient` and wire `new MetricsClient(new RetryClient(new LoggingClient(real)))`.
In Spring, an AOP aspect (a proxy) can do the same without hand-wiring.

---

## 3. Proxy

**Picture this:** An office receptionist.
They check your badge, answer simple questions themselves, and only then call the person you came to see.

**Intent:** Provide a stand-in object with the same interface that controls access to the real object.

**Kinds of proxy:**

| Kind | What it controls | Example |
|---|---|---|
| Virtual | Creates an expensive object only on first use | Hibernate lazy-loaded entities |
| Protection | Checks permission before the call | Spring Security `@PreAuthorize` |
| Remote | Hides a network call behind a local interface | An HTTP client interface generated by OpenFeign or Spring `@HttpExchange` |
| Caching | Returns stored results for repeated calls | Spring `@Cacheable` |
| Smart / logging | Adds logging, timing, locking or transactions around calls | Spring AOP, `@Transactional` |

**Spot it when:**
- "Load it lazily", "check access", "cache the results", "call a remote service as if it were local", "log or time every call".
- And the real class must not change, or you don't own it.

**Structure:**
```text
+--------+ uses +--------------------+
| Client |----->| <<interface>>      |
+--------+      | ReportService      |
                +--------------------+
                  ^         ^       ^
                  :         :       :
     +-------------+ +--------------+ +-------------------+
     | AccessProxy | | CachingProxy | | RealReportService |
     +-------------+ +--------------+ +-------------------+
     checks user --> lazy + cache --> (created on first use)

The client holds a ReportService and never knows it is talking to a proxy.
```

**Code:**
```java
static class CachingProxy implements ReportService {      // virtual + caching proxy
  private RealReportService real;                          // not created yet
  private final Map<String, String> cache = new HashMap<>();
  public String fetch(String user, String reportId) {
    return cache.computeIfAbsent(reportId, id -> {
      if (real == null) real = new RealReportService();
      return real.fetch(user, id);
    });
  }
}
// JDK dynamic proxy: one handler can wrap ANY interface at runtime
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
ReportService service = logged(new AccessProxy(new CachingProxy(), Set.of("alice")), ReportService.class);
```
Full demo: [ProxyDemo.java](../src/main/java/com/lld/design_patterns/structural/ProxyDemo.java)

Output:
```text
proxy class: $Proxy0
call 1
  [log] -> fetch[alice, sales-q1]
  [real] opening DB connection (expensive)
  [real] running query for sales-q1
  [log] <- report-sales-q1
call 2 (cached)
  [log] -> fetch[alice, sales-q1]
  [log] <- report-sales-q1
call 3 (denied)
  [log] -> fetch[bob, sales-q1]
  denied: bob may not read reports
```

**JDK dynamic proxy vs CGLIB:**

| | JDK dynamic proxy | CGLIB (subclass proxy) |
|---|---|---|
| How | `java.lang.reflect.Proxy` generates a class that **implements** the interfaces at runtime | Generates a **subclass** of the target class at runtime |
| Needs | An interface | A non-`final` class with non-`final` methods |
| Can't proxy | Classes without an interface; methods not on the interface | `final` classes, `final` / `private` / `static` methods |
| In Spring | Used when `proxyTargetClass=false` and the bean has an interface | Spring Boot's default since 2.0 (`proxyTargetClass=true`) |

**Spring AOP and `@Transactional` are proxies:**
- **AOP (aspect-oriented programming)** = adding cross-cutting work (transactions, logging, security) around methods without editing them.
- At startup, Spring wraps the bean in a proxy. Other beans get the **proxy** injected, not the real object.
- Call flow: `controller -> proxy.placeOrder() -> begin transaction -> real.placeOrder() -> commit or rollback`.
- **Self-invocation trap:** `this.placeOrder()` inside the same class calls the real object directly, skipping the proxy. No transaction, no cache, no `@Async`.
- Fixes: move the method to another bean, inject the bean into itself (via `@Lazy` or `ObjectProvider`), or use `TransactionTemplate` in code.
- `private` methods are never proxied. Before Spring 6, only `public` methods were.

**Where Java and Spring use it:**
- `@Transactional`, `@Cacheable`, `@Async` and `@PreAuthorize` all work through proxies.
- Spring Data JPA: you write only a repository interface; Spring creates a dynamic proxy that implements it.
- Hibernate lazy loading: a lazy `@ManyToOne` field holds a proxy subclass that loads on first access. Outside a session this throws `LazyInitializationException`.

**In this repo:** none yet.

**Pitfalls:**
- Self-invocation bypasses Spring proxies (see above).
- In a dynamic proxy, not unwrapping `InvocationTargetException` turns every exception into `UndeclaredThrowableException`. This demo hit that bug on its first run.
- A caching proxy with a plain `HashMap` has no size limit (memory leak) and is not thread-safe.

**Interview questions:**

**Q9. ★ What kinds of proxy are there? Give an example of each.**
Virtual (lazy Hibernate entity), protection (`@PreAuthorize`), remote (a generated HTTP client interface), caching (`@Cacheable`), and smart or logging proxies (`@Transactional`, Spring AOP).

**Q10. ★ (Tricky) Why doesn't `@Transactional` work when a method calls another method of the same class?**
Spring's transaction logic lives in the proxy. `this.method()` goes straight to the real object and skips the proxy.
Move the method to another bean, call through an injected self-reference, or use `TransactionTemplate`.

**Q11. ★ JDK dynamic proxy vs CGLIB?**
A JDK proxy implements interfaces at runtime, so the bean needs an interface. CGLIB generates a subclass, so it works without one but can't handle `final` classes or methods.
Spring Boot uses CGLIB by default.

**Q12. Why can't Spring proxy a `final` class or a `private` method?**
A CGLIB proxy is a subclass. A `final` class can't be subclassed, and a `private` method can't be overridden.
The annotation is then silently ignored: no error, just no transaction.

**Q13. How does a Spring Data repository work when you only wrote an interface?**
At startup Spring creates a dynamic proxy for the interface. Its handler reads the method name (`findByEmail`) or the `@Query` annotation and runs the query.

**Q14. (Tricky) Is the demo's `CachingProxy` thread-safe? How would you fix it?**
No. `HashMap` is not thread-safe, and two threads can both create the real service.
Use `ConcurrentHashMap.computeIfAbsent`, create the real object safely (holder idiom or a `volatile` field with a lock), and add a size limit or TTL.

---

## 4. Facade

**Picture this:** A hotel concierge.
You say "dinner for two and a cab at 8"; they call the restaurant, the taxi desk and the front desk for you.

**Intent:** Give one simple interface in front of a set of classes in a subsystem.

**Spot it when:**
- One use case ("place order", "book ticket", "checkout") needs 4–5 services called in the right order.
- You want to hide a messy library or legacy subsystem behind one class.
- Controllers or the UI should not know about the internal services.

**Structure:**
```text
+--------+ placeOrder() +-------------+
| Client |------------->| OrderFacade |
+--------+              +-------------+
                          |    |    |    \
           +--------------+    |    |     +---------------+
           v                   v    v                     v
  InventoryService  PaymentService  ShippingService  NotificationService
  (the subsystem classes don't know the facade exists)
```

**Code:**
```java
static class OrderFacade {
  private final InventoryService inventory = new InventoryService();
  private final PaymentService payment = new PaymentService();
  private final ShippingService shipping = new ShippingService();
  private final NotificationService notifier = new NotificationService();

  String placeOrder(String orderId, String sku, int qty, double amount, String address) {
    if (!inventory.reserve(sku, qty)) {
      return "FAILED: out of stock";
    }
    if (!payment.charge(orderId, amount)) {
      inventory.release(sku, qty);                  // compensate the earlier step
      notifier.send("order " + orderId + " failed: payment declined");
      return "FAILED: payment";
    }
    String tracking = shipping.schedule(orderId, address);
    notifier.send("order " + orderId + " confirmed, tracking " + tracking);
    return "OK " + tracking;
  }
}
```
Full demo: [FacadeDemo.java](../src/main/java/com/lld/design_patterns/structural/FacadeDemo.java)

Output:
```text
  inventory: reserved 2 x MUG
  payment: charge 499.0 for O-1 OK
  shipping: pickup booked to Pune
  notify: order O-1 confirmed, tracking TRK-O-1
result: OK TRK-O-1
  inventory: reserved 1 x TV
  payment: charge 45000.0 for O-2 DECLINED
  inventory: released 1 x TV
  notify: order O-2 failed: payment declined
result: FAILED: payment
```

**Where Java and Spring use it:**
- Spring `JdbcTemplate`: one `query(...)` call hides getting a connection, the statement, the result set, exception translation and closing.
- Spring `RestClient` / `RestTemplate`: one call hides the HTTP connection, serialization and error handling.
- SLF4J (Simple Logging **Facade** for Java): one logging API in front of whichever logging library is on the classpath.
- An application-level `@Service` method that coordinates several repositories and clients for one use case.

**In this repo:**
- The top "system" class in most systems is a facade. [parking_lot](../src/main/java/com/lld/parking_lot/): `ParkingLot.park()` and `unPark()` hide levels, spots, tickets and fee strategies.
- [movie_ticket_booking_system](../src/main/java/com/lld/movie_ticket_booking_system/) (`MovieBookingService`: hold, confirm, cancel) and [food_delivery_system](../src/main/java/com/lld/food_delivery_system/) (`FoodDeliveryService.placeOrder`).

**Pitfalls:**
- The facade turns into a god class as business rules pile up. Keep it to coordination and put rules in the services.
- Hiding too much. Advanced callers should still be able to use the subsystem directly when they need to.
- A failure in a later step must undo the earlier steps (compensation). Across microservices this grows into the **Saga** pattern: a chain of local steps, each with an undo step.

**Interview questions:**

**Q15. What is a Facade, and how is it different from an ordinary service class?**
A facade is a simple front over a subsystem. Many application service classes are facades.
The test: a facade only coordinates calls and adds no new business rules of its own.

**Q16. (Tricky) Facade vs Mediator?**
Facade is one-way: clients call the facade, and the subsystem classes don't know it exists.
Mediator is two-way: peer objects talk to each other **through** the mediator and hold a reference to it. Mediator is in [04](04-behavioural-patterns.md).

**Q17. Step 3 of 4 fails inside your facade. What do you do?**
Undo the earlier steps in reverse order (release stock, refund payment). Inside one database, wrap the steps in one transaction.
Across services, use a saga with compensating actions and make each step idempotent (safe to retry).

---

## 5. Composite

**Picture this:** A box of boxes.
"How heavy is this box?" works the same whether it holds one item or ten more boxes.

**Intent:** Arrange objects in a tree and let clients treat a single item and a group of items the same way.

**Spot it when:**
- The problem says "folders and files", "menus and submenus", "org chart", "task with subtasks", "product bundles".
- An operation adds up over the tree (total size, total price, count) or applies to every node.
- The client should not write `if (isFolder) ... else ...`.

**Structure:**
```text
             +----------------------+
Client ----->| <<interface>> FsNode |<------------+
             | + name()   + size()  |             |
             | + print(indent)      |             | children 0..*
             +----------------------+             |
                ^                 ^               |
                :                 :               |
         +------------+    +-------------------+  |
         | FileNode   |    | Folder            |--+
         | (leaf)     |    | - children: List  |
         +------------+    | + add(node)       |
                           +-------------------+
Folder.size() = sum of child.size()  (recursion)
```

**Code:**
```java
interface FsNode { String name(); long size(); void print(String indent); }

record FileNode(String name, long size) implements FsNode {          // leaf
  public void print(String indent) {
    System.out.println(indent + "- " + name + " (" + size + " KB)");
  }
}
static class Folder implements FsNode {                              // composite
  private final List<FsNode> children = new ArrayList<>();
  Folder add(FsNode child) {
    if (child == this) throw new IllegalArgumentException("folder cannot contain itself");
    children.add(child);
    return this;
  }
  public long size() {                       // same call on every child
    long total = 0;
    for (FsNode child : children) total += child.size();
    return total;
  }
  public void print(String indent) {
    System.out.println(indent + "+ " + name + "/ (" + size() + " KB)");
    for (FsNode child : children) child.print(indent + "  ");
  }
}
```
Full demo: [CompositeDemo.java](../src/main/java/com/lld/design_patterns/structural/CompositeDemo.java)

Output:
```text
+ root/ (245 KB)
  + docs/ (240 KB)
    + invoices/ (200 KB)
      - jan.pdf (120 KB)
      - feb.pdf (80 KB)
    - resume.docx (40 KB)
  - notes.txt (5 KB)
size of invoices = 200 KB
```

**Transparency vs safety** (where do `add` and `remove` go?):

| | In the component interface ("transparent") | Only in the composite ("safe") |
|---|---|---|
| Client code | Treats every node alike | Must know it has a `Folder` to add children |
| Leaves | Must throw on `add()` (an LSP smell, see [01](01-principles-solid-and-uml.md)) | Have no `add()` at all |
| Errors caught | At runtime | At compile time |
| Used in this demo | No | Yes |

**Where Java and Spring use it:**
- AWT/Swing: a `Container` holds `Component`s and is itself a `Component`.
- Jackson `JsonNode`: `ObjectNode` and `ArrayNode` hold other nodes; text and number nodes are leaves. The XML DOM `Node` works the same way.
- Spring `CompositeCacheManager` and `CompositePropertySource`: many treated as one.

**In this repo:**
- [task_management_system](../src/main/java/com/lld/task_management_system/): `Task` holds `List<Task> subtasks`.
- Note: `TaskManager.assignSubTask(task, subTask)` first added `task` to its own subtask list instead of `subTask` (now fixed). That created a cycle, so any recursive walk over it would never end. This is exactly the cycle pitfall below.

**Pitfalls:**
- Cycles (a folder inside itself, directly or deeper down) cause infinite recursion. The demo only blocks the direct case; a full check walks up the parents.
- Very deep trees plus recursion can throw `StackOverflowError`. Use an explicit stack for those.
- `size()` walks the whole subtree on every call. Cache totals and update them on change if it's called often.

**Interview questions:**

**Q18. ★ Explain the Composite pattern with an example.**
Files and folders share one `FsNode` interface. A file returns its own size; a folder returns the sum of its children's sizes.
The client calls `size()` without knowing which one it holds.

**Q19. Should `add()` and `remove()` be in the component interface or only in the composite?**
In the interface (transparent), clients treat all nodes alike, but leaves must throw at runtime.
Only in the composite (safe), mistakes are caught at compile time, but clients must know the type. Most Java code picks "safe".

**Q20. How would you compute the price of a product bundle that contains other bundles?**
`Product` is a leaf that returns its price. `Bundle` is a composite that sums its children and applies its own discount.
Nested bundles work through recursion with no extra code.

**Q21. (Tricky) Composite vs Decorator: both hold an object of their own interface type. What is the difference?**
A decorator wraps exactly **one** object to add behaviour. A composite holds **many** children and combines their results into a tree-wide answer.

---

## 6. Bridge

**Picture this:** Remote controls and TVs.
Any remote model works with any TV model because they meet at a standard signal, so new remotes and new TVs are designed separately.

**Intent:** Split an abstraction from its implementation so the two can change independently.
- Here "abstraction" means the high-level side the client uses (what is sent). "Implementation" means the low-level side that does the work (how it is delivered).

**Spot it when:**
- Two dimensions multiply: message type × channel, report × export format, shape × renderer, payment type × gateway.
- Class names glue together words from two lists: `AlertSms`, `PromoEmail`, `PdfInvoiceReport`.
- You want to choose the implementation at runtime (a channel per user preference).

**Structure:**
```text
     Abstraction (WHAT)                   Implementor (HOW)
+------------------------+  has-a  +---------------------------+
| Message  <<abstract>>  |-------->| <<interface>> Channel     |
| # channel: Channel     | bridge  | + deliver(to, text)       |
| + send(to)             |         +---------------------------+
+------------------------+            ^                  ^
    ^               ^                 :                  :
    |               |           EmailChannel         SmsChannel
AlertMessage   PromoMessage

Classes: 2 types + 2 channels = 4. Subclassing: 2 x 2 = 4, then 3 x 3 = 9 ...
```

**Code:**
```java
interface Channel { void deliver(String to, String text); }       // HOW

static class SmsChannel implements Channel {
  public void deliver(String to, String text) {    // channel rules stay in the channel
    String shortText = text.length() > 30 ? text.substring(0, 30) + "..." : text;
    System.out.println("  [sms -> " + to + "] " + shortText);
  }
}
abstract static class Message {                                    // WHAT
  protected final Channel channel;                                 // the bridge
  Message(Channel channel) { this.channel = channel; }
  abstract void send(String to);
}
static class AlertMessage extends Message {
  private final String event;
  AlertMessage(Channel channel, String event) { super(channel); this.event = event; }
  void send(String to) { channel.deliver(to, "ALERT: " + event.toUpperCase() + " - act now"); }
}
new AlertMessage(new SmsChannel(), "login from new device").send("user-77");
```
Full demo: [BridgeDemo.java](../src/main/java/com/lld/design_patterns/structural/BridgeDemo.java)

Output:
```text
  [email -> asha@example.com] ALERT: LOGIN FROM NEW DEVICE - act now
  [sms -> user-77] ALERT: LOGIN FROM NEW DEVICE -...
  [email -> asha@example.com] Hi! 20% off on mugs. Reply STOP to opt out.
  [sms -> user-77] Hi! 20% off on mugs. Reply STO...
```

**Where Java and Spring use it:**
- JDBC: your code uses `Connection` and `Statement`; each database driver supplies the implementation. Apps and drivers change separately.
- `java.util.logging`: a `Handler` (where logs go) holds a `Formatter` (how they look). Any handler works with any formatter.
- SLF4J's API and its logging back ends follow the same split (it is also a facade).

**In this repo:**
- [logging_framework](../src/main/java/com/lld/logging_framework/): each `LogAppenderDest` (console, file, database) holds a `LogFormatter`. Destinations and formats vary independently, which is the Bridge idea.

**Pitfalls:**
- Using Bridge when only one dimension varies. It adds a layer for nothing.
- Leaking implementation rules into the abstraction, such as `Message` knowing the SMS length limit. Keep them in the channel, as the demo does.

**Interview questions:**

**Q22. ★ (Tricky) Bridge vs Strategy: the class diagrams look the same. What is the difference?**
Strategy swaps one algorithm inside one context class. Bridge is a structural split where **both** sides are hierarchies that grow independently (more message types and more channels).
Bridge is usually decided up front; a strategy can be added to any class.

**Q23. What problem does Bridge solve?**
Class explosion from combining two dimensions by inheritance: m types × n channels means m×n subclasses.
With Bridge it is m + n classes, combined at runtime.

**Q24. Bridge vs Adapter?**
Bridge is designed up front so two sides can vary independently. Adapter is added afterwards to make two existing, incompatible interfaces work together.

---

## 7. Flyweight

**Picture this:** A forest in a video game: a million trees but only three tree models.
Each tree stores only its position and points to a shared model.

**Intent:** Share the common state of many small objects so they use far less memory.
- **Intrinsic state:** the same for many objects. Stored once in the shared flyweight, and immutable (symbol, font, size).
- **Extrinsic state:** different for each use. Kept outside and passed in when needed (row, column).

**Spot it when:**
- There is a huge number of similar objects: characters in an editor, bullets or trees in a game, map markers, seats in a stadium.
- Most of each object's state can be shared, and memory is a stated concern.

**Structure:**
```text
+----------------+ 1    * +------------------------+
| GlyphFactory   |------->| Glyph  (flyweight)     |  shared, immutable
| - pool: Map    |        | symbol, font, size     |  intrinsic state
| + get(c, f, s) |        | + draw(row, col)       |
+----------------+        +------------------------+
                                     ^  shared by many
                          +------------------------+
                          | CharOnScreen (context) |  one per character
                          | glyph, row, col        |  extrinsic state
                          +------------------------+
```

**Code:**
```java
record Glyph(char symbol, String font, int size) {        // shared, immutable
  void draw(int row, int col) { ... }                     // extrinsic state passed in
}
static class GlyphFactory {
  private final Map<String, Glyph> pool = new HashMap<>();
  Glyph get(char symbol, String font, int size) {
    return pool.computeIfAbsent(symbol + "|" + font + "|" + size,
        k -> new Glyph(symbol, font, size));
  }
}
record CharOnScreen(Glyph glyph, int row, int col) {}     // one per character
// 1000 lines of "hello world, hello flyweight"
page.add(new CharOnScreen(factory.get(line.charAt(col), "Mono", 12), row, col));

Integer a = 127, b = 127, c = 128, d = 128;               // flyweights in the JDK
String s1 = "order", s2 = new String("order");
```
Full demo: [FlyweightDemo.java](../src/main/java/com/lld/design_patterns/structural/FlyweightDemo.java)

Output:
```text
  draw 'h' Mono 12pt at (0,0)
  draw 'e' Mono 12pt at (0,1)
  draw 'l' Mono 12pt at (0,2)
characters on page = 28000, Glyph objects = 14
Integer 127 == 127 ? true   (cached: -128..127)
Integer 128 == 128 ? false  (new objects)
literal == new String ? false, after intern() ? true
```

**The `Integer` cache and string interning:**
- `Integer.valueOf(n)`, which autoboxing calls, returns a cached object for -128 to 127. Outside that range you get a new object each time.
- `Byte`, `Short`, `Long` and `Character` (0 to 127) have similar caches; `Boolean.valueOf` returns `TRUE` or `FALSE`.
- The `Integer` upper bound can be raised with the JVM flag `-XX:AutoBoxCacheMax=<n>`.
- String literals are **interned**: the JVM keeps one copy of each distinct literal in the string pool. `new String("x")` makes a new object; `.intern()` returns the pooled copy.
- So compare wrappers and strings with `.equals()`, never with `==`.

**Where Java and Spring use it:**
- `Integer.valueOf`, `Long.valueOf`, `Boolean.valueOf` and the string pool.
- Enum constants: one shared object per value.
- A close cousin in Spring: one stateless singleton bean serves every request, while the per-request data is passed in as arguments (like extrinsic state).

**In this repo:** none yet.

**Pitfalls:**
- A mutable flyweight: one change shows up in every place that shares it. Make flyweights immutable (records are ideal).
- The factory's pool needs to be thread-safe (`ConcurrentHashMap`) and can grow without limit.
- It adds complexity, because callers must pass extrinsic state around. Use it only when the object count is truly large.

**Interview questions:**

**Q25. What is intrinsic vs extrinsic state in Flyweight?**
Intrinsic: shared, the same across many uses, and stored inside the immutable flyweight (a character's font and size).
Extrinsic: unique to each use, so the caller keeps it and passes it in (the character's position).

**Q26. ★ (Tricky) Why does `Integer a = 128, b = 128; a == b` give `false`, while 127 gives `true`?**
Autoboxing calls `Integer.valueOf`, which returns cached objects only for -128 to 127. 128 creates two different objects, and `==` compares references.
Always use `.equals()` for wrapper types.

**Q27. (Tricky) Flyweight vs Singleton vs object pool?**
Singleton: one instance of a class. Flyweight: one shared immutable instance **per distinct value**, used by many at the same time.
Object pool: reusable mutable objects lent out to one user at a time and then returned, such as DB connections.

**Q28. Where would Flyweight help in an LLD problem?**
A cinema with 10,000 seats that share a few `SeatType` objects (category, price), a chess engine sharing piece-type objects, or map markers sharing icon data.

---

## 8. Decorator vs Proxy vs Adapter vs Facade

All four put an object in front of other objects. The intent is what differs.

| | Adapter | Decorator | Proxy | Facade |
|---|---|---|---|---|
| Intent | Make an interface fit | Add behaviour | Control access | Simplify a subsystem |
| Interface it offers | The target interface (different from the wrapped one) | Same as the wrapped object | Same as the wrapped object | A new, simpler one |
| Wraps | One object | One object (can be stacked) | One object | Many objects |
| Who sets it up | Your integration code | The client, on purpose | Usually a framework or factory, hidden from the client | App code; clients call it directly |
| Changes behaviour? | No, it translates | Yes, adds to it | Same meaning; may delay, deny or cache | No, it coordinates |
| Java example | `InputStreamReader` | `BufferedReader` | Spring's `@Transactional` proxy | `JdbcTemplate` |
| One word | Fits | More | Guards | Simpler |

**Interview questions:**

**Q29. ★ (Tricky) Explain Decorator vs Proxy vs Adapter vs Facade in one line each.**
Adapter changes the interface so it fits. Decorator keeps the interface and adds behaviour.
Proxy keeps the interface and controls access. Facade gives a new, simpler interface over many classes.

**Q30. Is `Collections.unmodifiableList()` a decorator or a proxy?**
It can be argued either way: same interface, and it restricts writes. It is usually called a decorator (a "wrapper" in the JDK docs), but you could call it a protection proxy.
In an interview, name both and justify by intent: the client adds it on purpose to restrict callers.

---

## All questions (self-test)

| # | Question | Section |
|---|---|---|
| Q1 | ★ What is the Adapter pattern? Give a real example. | 1. Adapter |
| Q2 | (Tricky) Object adapter vs class adapter: which do you prefer, and why? | 1. Adapter |
| Q3 | (Tricky) Adapter vs Facade? | 1. Adapter |
| Q4 | How would you integrate three SMS providers with different APIs? | 1. Adapter |
| Q5 | Why use a decorator instead of inheritance to add features? | 2. Decorator |
| Q6 | ★ (Tricky) Decorator and Proxy both wrap an object and share its interface. What is the difference? | 2. Decorator |
| Q7 | Does the order of decorators matter? | 2. Decorator |
| Q8 | How would you add logging, retries and metrics to a `PaymentClient` without changing it? | 2. Decorator |
| Q9 | ★ What kinds of proxy are there? Give an example of each. | 3. Proxy |
| Q10 | ★ (Tricky) Why doesn't `@Transactional` work when a method calls another method of the same class? | 3. Proxy |
| Q11 | ★ JDK dynamic proxy vs CGLIB? | 3. Proxy |
| Q12 | Why can't Spring proxy a `final` class or a `private` method? | 3. Proxy |
| Q13 | How does a Spring Data repository work when you only wrote an interface? | 3. Proxy |
| Q14 | (Tricky) Is the demo's `CachingProxy` thread-safe? How would you fix it? | 3. Proxy |
| Q15 | What is a Facade, and how is it different from an ordinary service class? | 4. Facade |
| Q16 | (Tricky) Facade vs Mediator? | 4. Facade |
| Q17 | Step 3 of 4 fails inside your facade. What do you do? | 4. Facade |
| Q18 | ★ Explain the Composite pattern with an example. | 5. Composite |
| Q19 | Should `add()` and `remove()` be in the component interface or only in the composite? | 5. Composite |
| Q20 | How would you compute the price of a product bundle that contains other bundles? | 5. Composite |
| Q21 | (Tricky) Composite vs Decorator: both hold an object of their own interface type. What is the difference? | 5. Composite |
| Q22 | ★ (Tricky) Bridge vs Strategy: the class diagrams look the same. What is the difference? | 6. Bridge |
| Q23 | What problem does Bridge solve? | 6. Bridge |
| Q24 | Bridge vs Adapter? | 6. Bridge |
| Q25 | What is intrinsic vs extrinsic state in Flyweight? | 7. Flyweight |
| Q26 | ★ (Tricky) Why does `Integer a = 128, b = 128; a == b` give `false`, while 127 gives `true`? | 7. Flyweight |
| Q27 | (Tricky) Flyweight vs Singleton vs object pool? | 7. Flyweight |
| Q28 | Where would Flyweight help in an LLD problem? | 7. Flyweight |
| Q29 | ★ (Tricky) Explain Decorator vs Proxy vs Adapter vs Facade in one line each. | 8. Decorator vs Proxy vs Adapter vs Facade |
| Q30 | Is `Collections.unmodifiableList()` a decorator or a proxy? | 8. Decorator vs Proxy vs Adapter vs Facade |
