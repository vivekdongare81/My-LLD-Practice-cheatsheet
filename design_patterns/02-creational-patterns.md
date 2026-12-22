# 02 · Creational Patterns

How objects get created: one instance, the right class, step by step, or by copying.

## What's in this file
1. Singleton (eager, lazy, double-checked locking, holder, enum; breaking it; Spring scope)
2. Factory Method (and the simple factory)
3. Abstract Factory
4. Builder (telescoping constructors, immutability, Lombok-style builders, records)
5. Prototype (shallow vs deep copy, `clone()` problems, copy constructors)
6. Creational patterns compared
7. All questions (self-test)

Other files: [01 principles](01-principles-solid-and-uml.md) · [03 structural](03-structural-patterns.md) · [04 behavioural](04-behavioural-patterns.md) · [05 anti-patterns, architecture, machine coding](05-anti-patterns-architecture-and-machine-coding.md)

## The big picture
- **Creational patterns** answer one question: who creates the object, and how?
- `new ConcreteClass()` spread across the code ties every caller to that class. Adding a new type then means editing many callers (breaks OCP and DIP, see [01](01-principles-solid-and-uml.md)).
- Each pattern moves creation into one place: **Singleton** (only one object), **Factory Method / Abstract Factory** (which class or family), **Builder** (assemble step by step), **Prototype** (copy an existing object).
- In Spring, the container creates most objects. Interviewers still ask about these patterns to check that you understand the trade-offs.
- In machine-coding rounds, Factory and Builder show up most. Singleton shows up for the top "system" class, with caveats.

---

## 1. Singleton

**Picture this:** An office has one shared printer queue.
Everyone sends jobs to the same queue. Two queues would print the same page twice.

**Intent:** Make sure a class has only one instance, and give one global way to reach it.

**Spot it when:**
- "There is exactly one parking lot, vending machine, logger or app config."
- A shared resource must be coordinated: an ID generator, a registry, a pool manager.
- It is costly to create and holds no per-user data.

**Structure:**
```text
+--------------------------------+
| Config                         |
+--------------------------------+
| - static instance: Config      |  <- the one object
| - Config()                     |  <- private: no `new` from outside
+--------------------------------+
| + static getInstance(): Config |  <- the global access point
+--------------------------------+

Client A --+
Client B --+--> Config.getInstance() --> same object every time
```

**Five ways to write it:**

| Way | Lazy? | Thread-safe? | Cost per call | Note |
|---|---|---|---|---|
| Eager (`static final` field) | No | Yes (class init) | None | Simplest. The class loads on first use anyway. |
| Lazy, no lock | Yes | **No** | None | Two threads can create two objects. Never use. |
| `synchronized getInstance()` | Yes | Yes | A lock on every call | Fine when calls are rare |
| Double-checked locking (DCL) + `volatile` | Yes | Yes | Lock only on the first call | `volatile` is required |
| Holder idiom (static nested class) | Yes | Yes | None | Best choice for a plain class |
| `enum` with one constant | On first use | Yes | None | Also blocks reflection and serialization attacks |

**Why DCL needs `volatile`:**
- `instance = new Config()` is three steps: (1) allocate memory, (2) run the constructor, (3) store the reference.
- Without `volatile`, the JIT compiler or CPU may **reorder** steps 2 and 3.
- Another thread then sees a non-null `instance` at the first check, skips the lock and uses a half-built object.
- `volatile` creates a **happens-before** rule: everything written before the volatile write is visible to any thread that reads it.

**Code:**
```java
static class DclConfig {
  private static volatile DclConfig instance;
  static DclConfig getInstance() {
    DclConfig local = instance;           // one volatile read on the fast path
    if (local == null) {                  // 1st check, no lock
      synchronized (DclConfig.class) {
        local = instance;
        if (local == null) {              // 2nd check, under the lock
          instance = local = new DclConfig();
        }
      }
    }
    return local;
  }
}
static class HolderConfig {               // lazy, no lock: the JVM loads Holder once
  private static class Holder { static final HolderConfig INSTANCE = new HolderConfig(); }
  static HolderConfig getInstance() { return Holder.INSTANCE; }
}
enum EnumConfig { INSTANCE; }
```
Full demo: [SingletonDemo.java](../src/main/java/com/lld/design_patterns/creational/SingletonDemo.java) (1000 tasks on 8 threads call the DCL version.)

Output:
```text
eager  same? true
sync   same? true
dcl    distinct objects = 1, constructor ran 1x
before first HolderConfig.getInstance()
  HolderConfig created
holder same? true
enum   hits = 2
```

**Breaking a singleton, and the fixes:**

| Attack | How it makes a second object | Fix |
|---|---|---|
| Reflection | `getDeclaredConstructor()`, `setAccessible(true)`, `newInstance()` | Throw from the constructor if the instance exists, or use `enum` |
| Serialization | `readObject()` builds a fresh object from bytes | Add `readResolve()` that returns the instance, or use `enum` |
| Cloning | `clone()` copies the object | Don't implement `Cloneable`, or override `clone()` to throw |
| Two class loaders | Each loader has its own copy of the static field | Rare in LLD; mention it only if asked |

```java
static class SafeConfig implements Serializable, Cloneable {
  static final SafeConfig INSTANCE = new SafeConfig();
  private SafeConfig() {
    if (INSTANCE != null) throw new IllegalStateException("use SafeConfig.INSTANCE");
  }
  private Object readResolve() { return INSTANCE; }    // serialization fix
  @Override protected Object clone() throws CloneNotSupportedException {
    throw new CloneNotSupportedException("singleton");  // cloning fix
  }
}
```
Full demo: [SingletonBreakDemo.java](../src/main/java/com/lld/design_patterns/creational/SingletonBreakDemo.java)

Output:
```text
reflection    Config     -> same object? false
reflection    SafeConfig -> blocked: use SafeConfig.INSTANCE
reflection    enum       -> blocked: Cannot reflectively create enum objects
serialization Config     -> same object? false
serialization SafeConfig -> same object? true
serialization enum       -> same object? true
clone         Config     -> same object? false
clone         SafeConfig -> blocked: singleton
```

**Why Singleton is often called an anti-pattern:**
- It is global state in disguise. Any class can grab it, so dependencies are hidden.
- It is hard to test. You can't swap in a fake, and state leaks from one test to the next.
- It does two jobs: its real work and controlling its own lifecycle (an SRP break).
- Better: create **one instance** at startup and **inject** it. "Only one object" does not require the Singleton pattern.

**Spring singleton scope vs GoF Singleton:**

| | GoF Singleton | Spring singleton scope |
|---|---|---|
| One instance per | Class loader (in practice, the JVM) | Bean definition, per Spring container |
| Who enforces it | The class itself (private constructor) | The container |
| Constructor | Private | Normal; tests can call `new` |
| How callers get it | `Config.getInstance()` | Injected into constructors |
| Can there be two? | No | Yes: two `@Bean` methods of the same class, or two contexts |

**Where Java and Spring use it:**
- `Runtime.getRuntime()` returns the one `Runtime` of the JVM.
- `Collections.emptyList()` returns one shared immutable empty list.
- Every Spring bean is singleton-scoped by default (one per container).
- Each enum constant is a singleton.

**In this repo:**
- Double-checked locking **with** `volatile` (correct): [movie_ticket_booking_system](../src/main/java/com/lld/movie_ticket_booking_system/), [ride_sharing_system](../src/main/java/com/lld/ride_sharing_system/), [online_shopping_system](../src/main/java/com/lld/online_shopping_system/).
- Double-checked locking that was first written **without** `volatile` (the classic bug) and fixed by adding it: [parking_lot](../src/main/java/com/lld/parking_lot/), [task_management_system](../src/main/java/com/lld/task_management_system/), [online_auction_system](../src/main/java/com/lld/online_auction_system/).
- Holder idiom: [food_delivery_system](../src/main/java/com/lld/food_delivery_system/). Eager: [logging_framework](../src/main/java/com/lld/logging_framework/).
- `synchronized getInstance()`: [vending_machine](../src/main/java/com/lld/vending_machine/), [hotel_management](../src/main/java/com/lld/hotel_management/), [car_rental_system](../src/main/java/com/lld/car_rental_system/), [splitwise](../src/main/java/com/lld/splitwise/), [library_management](../src/main/java/com/lld/library_management/) and more.
- [coffee_vending_machine](../src/main/java/com/lld/coffee_vending_machine/): `getInstance()` first returned `new CoffeeVendingMachine()` on every call, so it was not a singleton at all. It now uses double-checked locking with `volatile`.

**Pitfalls:**
- DCL without `volatile`: works on your laptop, fails rarely under load.
- A thread-safe `getInstance()` does not make the object's methods thread-safe. Shared maps inside still need locks or `ConcurrentHashMap`.
- Using a singleton just to avoid passing a dependency hides coupling and makes tests painful.

**Interview questions:**

**Q1. ★ How do you write a thread-safe singleton? Give three ways.**
Eager `static final` field; the holder idiom (lazy, no lock); an `enum` with one constant.
Double-checked locking with `volatile` also works but is easier to get wrong.

**Q2. ★ (Tricky) Why is `volatile` needed in double-checked locking?**
Without it, the reference can be published before the constructor finishes (instruction reordering).
A second thread then passes the unlocked first check and uses a half-built object. `volatile` forbids that reordering.

**Q3. (Tricky) Name three ways to break a singleton and the fix for each.**
Reflection: throw from the private constructor if the instance exists. Serialization: add `readResolve()` returning the instance.
Cloning: override `clone()` to throw. `enum` handles the first two for free.

**Q4. ★ Why is an enum often called the best singleton in Java?**
The JVM guarantees one instance per constant with thread-safe init. Serialization keeps it unique, and reflection can't create enum objects.
Limits: it can't extend another class, and it can't take constructor arguments at runtime.

**Q5. (Tricky) Spring beans are singletons by default. Is that the GoF Singleton?**
No. Spring gives one instance per bean definition per container, and the container enforces it, not a private constructor.
You can still `new` the class in a test, and two bean definitions give two objects.

**Q6. Why do many engineers call Singleton an anti-pattern, and what do you use instead?**
It is hidden global state, hard to fake in tests, and it mixes lifecycle control with business logic.
Instead, create one instance at startup and pass it in through constructors (dependency injection).

---

## 2. Factory Method (and the simple factory)

**Picture this:** A pizza chain where every branch follows the same steps: take order, bake, box.
Each branch decides which local base to bake. The steps stay fixed; one step's "what" changes.

**Intent:** Define a method that creates an object, and let a subclass (or an input) decide which class to create.

Three "factories" people mix up:

| | Simple factory | Factory Method | Abstract Factory (section 3) |
|---|---|---|---|
| What it is | One static method with a `switch` | Abstract method in a parent class; subclasses override it | An interface with several create methods |
| Creates | One product | One product | A family of related products |
| Choice made by | A parameter (enum, string) | Which subclass you use (inheritance) | Which factory object you pass in (composition) |
| GoF pattern? | No, an idiom | Yes | Yes |
| New type means | Edit the switch | Add a subclass | Add a factory class |

**Spot it when:**
- "Create a vehicle, spot or notifier based on its type."
- Callers should not know or import the concrete classes.
- A parent class has a fixed workflow, but the object used in one step differs per subclass.
- Creation needs logic: validation, caching, choosing by config.

**Structure:**
```text
Simple factory:
  Client --> NotifierFactory.create(type) --> EmailNotifier | SmsNotifier

Factory Method:
  +----------------------------+  uses   +---------------+
  | AlertService  <<abstract>> |-------->| <<interface>> |
  | + alert(to, msg)           |         | Notifier      |
  | # createNotifier() {abs}   |         +---------------+
  +----------------------------+           ^           ^
       ^                  ^                :           :
       |                  |          SmsNotifier  EmailNotifier
  OtpAlertService   ReceiptAlertService
  -> SmsNotifier    -> EmailNotifier
```

**Code:**
```java
static class NotifierFactory {                       // simple factory
  static Notifier create(Channel channel) {
    return switch (channel) {
      case EMAIL -> new EmailNotifier();
      case SMS -> new SmsNotifier();
      case PUSH -> new PushNotifier();
    };
  }
}
// registry factory: Map<Channel, Supplier<Notifier>>, filled with register(SMS, SmsNotifier::new)

abstract static class AlertService {                 // Factory Method
  protected abstract Notifier createNotifier();      // the factory method
  void alert(String to, String msg) {                // works with any Notifier
    Notifier n = createNotifier();
    n.send(to, msg);
  }
}
static class OtpAlertService extends AlertService {
  protected Notifier createNotifier() { return new SmsNotifier(); }
}
```
Full demo: [FactoryMethodDemo.java](../src/main/java/com/lld/design_patterns/creational/FactoryMethodDemo.java)

Output:
```text
Simple factory:
  PUSH to user-1: order shipped
Registry factory:
  SMS to user-2: OTP 4821
Factory method:
  OtpAlertService uses SmsNotifier
  SMS to user-3: OTP 9930
  ReceiptAlertService uses EmailNotifier
  EMAIL to user-4: receipt #77
```

**Where Java and Spring use it:**
- `Iterable.iterator()`: each collection subclass returns its own `Iterator`. This is a true GoF factory method.
- Static factory methods (a related idea, not GoF): `List.of()`, `Optional.of()`, `Calendar.getInstance()`. `EnumSet.noneOf()` returns a different hidden subclass depending on the enum's size.
- Spring `@Bean` methods and the `FactoryBean<T>` interface: methods whose job is to create objects for the container.

**In this repo:**
- [car_rental_system](../src/main/java/com/lld/car_rental_system/): `VehicleFactory.createVehicle(type, ...)`, a simple factory.
- [rate_limiter](../src/main/java/com/lld/rate_limiter/): `RateLimiterFactory.create(config, clock)` turns config into an algorithm.
- [notification_system](../src/main/java/com/lld/notification_system/): `ChannelFactory.create(type)`.
- [splitwise](../src/main/java/com/lld/splitwise/): `SplitStrategyFactory.getStrategy(type)` hands out split strategies.

**Pitfalls:**
- Returning `null` for an unknown type. The crash happens far away. Throw `IllegalArgumentException` instead.
- A factory that grows into a god class: 20 cases plus config parsing plus validation.
- A factory for a class that has one implementation and always will (YAGNI).

**Interview questions:**

**Q7. ★ Simple factory vs Factory Method vs Abstract Factory: what is the difference?**
Simple factory: one static method picks a class from a parameter. Factory Method: a parent's abstract create method, overridden by subclasses.
Abstract Factory: an object that creates a whole family of matching products.

**Q8. (Tricky) Is `Calendar.getInstance()` or `List.of()` the Factory Method pattern?**
No. Those are static factory methods, an idiom (a named alternative to a constructor).
The GoF Factory Method is an overridable instance method that a parent's workflow calls. `Iterable.iterator()` is a real example.

**Q9. How do you add a new channel without editing the factory's `switch`?**
Use a registry: `Map<Channel, Supplier<Notifier>>`, filled at startup. In Spring, inject `List<NotificationChannel>` and build the map from each bean's `type()`.
A new channel is then one new class and nothing else.

**Q10. The factory still has a `switch`. Why is that better than calling `new` at each call site?**
The switch lives in one place, and callers depend only on the interface.
A factory can also validate, cache or reuse objects (`Boolean.valueOf` returns shared instances) and return a subclass, which a constructor cannot do.

**Q11. How does Factory Method relate to Template Method?**
Factory Method is often one step inside a template method. In the demo, `alert()` is the fixed workflow and `createNotifier()` is the step subclasses fill in.
Template Method is covered in [04](04-behavioural-patterns.md).

---

## 3. Abstract Factory

**Picture this:** A furniture store sells room sets, "modern" and "classic".
You pick a set once, and the chair, table and sofa all match.

**Intent:** Give an interface for creating families of related objects without naming their concrete classes.

**Spot it when:**
- Several objects are used together and must match: payment + tax + invoice for one country, or light vs dark UI widgets.
- The family is chosen once (by config, region or environment) and swapped as a whole.
- "Now support another region" is a likely follow-up.

**Structure:**
```text
                  +------------------------------+
CheckoutService   | <<interface>> CheckoutKit    |
  --------------->| + payment(): PaymentMethod   |
                  | + taxPolicy(): TaxPolicy     |
                  | + invoice(): InvoiceFormat   |
                  +------------------------------+
                        ^                  ^
                        :                  :
                  +----------+        +---------+
                  | IndiaKit |        | UsKit   |
                  +----------+        +---------+
                  UPI, GST,           Card, sales tax,
                  GST invoice         sales invoice
```

**Code:**
```java
interface CheckoutKit {                      // the abstract factory
  PaymentMethod payment();
  TaxPolicy taxPolicy();
  InvoiceFormat invoice();
}
static class IndiaKit implements CheckoutKit {
  public PaymentMethod payment() { return amt -> String.format("UPI paid Rs %.2f", amt); }
  public TaxPolicy taxPolicy() { return amt -> amt * 0.18; }      // GST
  public InvoiceFormat invoice() {
    return (amt, tax) -> String.format("GST invoice: %.2f + GST %.2f", amt, tax);
  }
}
// UsKit: card payment, 7% sales tax, sales invoice
static class CheckoutService {               // knows only interfaces
  private final CheckoutKit kit;
  void checkout(double amount) {
    double tax = kit.taxPolicy().tax(amount);
    System.out.println("  " + kit.payment().pay(amount + tax));
    System.out.println("  " + kit.invoice().render(amount, tax));
  }
}
```
Full demo: [AbstractFactoryDemo.java](../src/main/java/com/lld/design_patterns/creational/AbstractFactoryDemo.java)

Output:
```text
IN:
  UPI paid Rs 1180.00
  GST invoice: 1000.00 + GST 180.00
US:
  Card charged $1070.00
  Sales invoice: 1000.00 + tax 70.00
```

**Where Java and Spring use it:**
- `DocumentBuilderFactory.newInstance()` and `TransformerFactory`: pick a whole XML parser implementation.
- JDBC: a driver's `Connection` creates matching `Statement`, `PreparedStatement` and `CallableStatement` objects.
- Spring `@Profile("test")` configuration classes that supply a whole matching set of beans (in-memory repo + fake payment gateway) instead of the production set.

**In this repo:** none yet.

**Pitfalls:**
- A new **product** (say `refundPolicy()`) means editing the interface and every factory. New families are easy; new products are hard.
- Overkill when there is only one family.
- If some code still calls `new UpiPayment()` directly, families can get mixed again.

**Interview questions:**

**Q12. ★ (Tricky) Factory Method vs Abstract Factory?**
Factory Method creates one product, and a subclass decides which (inheritance).
Abstract Factory creates a family of products through a factory object you pass in (composition). Its methods are often factory methods themselves.

**Q13. What is easy and what is hard to extend with Abstract Factory?**
Easy: a new family, which is just a new factory class. Hard: a new product type, which changes the interface and every existing factory.

**Q14. Give a backend example of Abstract Factory.**
A region checkout kit (payment + tax + invoice). Or a storage kit: SQL repository + SQL transaction manager in production, in-memory repository + no-op transactions in tests.

**Q15. How would you choose the factory at runtime in Spring?**
Register one `CheckoutKit` bean with `@Profile` or `@ConditionalOnProperty`.
Or inject `Map<String, CheckoutKit>` (Spring keys it by bean name) and pick by region per request.

---

## 4. Builder

**Picture this:** A sandwich counter. You pick the bread first, then add fillings one by one.
The sandwich is wrapped only at the end, and the wrapped sandwich doesn't change.

**Intent:** Build a complex object step by step through named calls, then produce a valid and usually immutable result.

**Spot it when:**
- A constructor would need 4+ parameters, many of them optional.
- Several parameters have the same type, so they are easy to swap by mistake.
- The object must be **immutable** (its state can't change after creation) but has many fields.
- Some rules involve several fields at once ("a small cup fits only 1 extra shot").

**Structure:**
```text
Client --> Coffee.builder(LARGE)   returns a Builder; required args here
             .milk("oat")          each step returns `this` (fluent)
             .extraShots(2)
             .build() -----------> validates, then calls private Coffee(b)
                                   Coffee: final class, final fields, no setters
```
- The GoF book also has a **Director**: a class that runs the steps in a set order to make preset products. In Java a static method such as `Coffee.standardLatte()` usually plays that role.

**Code:**
```java
static final class Coffee {
  private final Size size;                  // required
  private final String milk;                // optional
  private final int extraShots;
  private final List<String> toppings;
  private Coffee(Builder b) { /* copy fields */ this.toppings = List.copyOf(b.toppings); }
  static Builder builder(Size size) { return new Builder(size); }

  static final class Builder {
    private final Size size;
    private String milk = "none";           // defaults live here
    private int extraShots;
    private final List<String> toppings = new ArrayList<>();
    Builder milk(String milk) { this.milk = milk; return this; }
    Builder extraShots(int shots) { this.extraShots = shots; return this; }
    Builder topping(String t) { toppings.add(t); return this; }
    Coffee build() {                        // cross-field checks in one place
      if (size == Size.SMALL && extraShots > 1)
        throw new IllegalStateException("small cup fits 1 extra shot");
      return new Coffee(this);
    }
  }
}
Coffee latte = Coffee.builder(Size.LARGE).milk("oat").extraShots(2).topping("cinnamon").build();
```
Full demo: [BuilderDemo.java](../src/main/java/com/lld/design_patterns/creational/BuilderDemo.java)

Output:
```text
telescoping: LARGE, oat, 0, 2
builder:     LARGE coffee, milk=oat, sugar=0, shots=2, toppings=[cinnamon]
build() rejected: small cup fits 1 extra shot
record:      Receipt[orderId=O-9, amount=250.0]
```

**Constructor vs record vs builder:**

| | Telescoping constructors | Record | Builder |
|---|---|---|---|
| Best for | 2–3 required fields | A few fields, all required | Many fields, many optional |
| Call site reads like | `new Coffee(LARGE, "oat", 0, 2)`: what is `0`? | `new Receipt("O-9", 250.0)` | `.milk("oat").extraShots(2)` |
| Immutable | Only if you write it so | Yes, built in | Yes, by design |
| Validation | In the constructor | Compact constructor | In `build()` |
| Boilerplate | Medium | Lowest | Highest (or let Lombok generate it) |

**Lombok-style builders:**
- **Lombok** is a library that generates code at compile time from annotations.
- `@Builder` on a class generates the nested builder; `toBuilder = true` adds copy-and-change.
- `@Singular` adds `topping("x")` one-at-a-time methods for collections.
- `@Builder.Default` keeps a field's default value. Without it, the field initializer is ignored and the field ends up `null` or `0`.
- Lombok does not enforce required fields or validation. Add checks in the constructor, or write `build()` by hand when rules matter.

**Where Java and Spring use it:**
- `StringBuilder`, `Stream.builder()`, `Locale.Builder`.
- `HttpRequest.newBuilder().uri(...).header(...).build()` in `java.net.http`.
- Spring `UriComponentsBuilder`, `ResponseEntity.ok().header(...).body(...)`, `WebClient.builder()`.

**In this repo:**
- [key_value_store](../src/main/java/com/lld/key_value_store/): `KeyValueStore.Builder` (capacity, eviction policy, clock, sweep interval).
- [splitwise](../src/main/java/com/lld/splitwise/): `Expense.Builder`.
- [snakeandladder_game](../src/main/java/com/lld/snakeandladder_game/): `Game.Builder` sets up the board and players.
- The README lists Builder for [coffee_vending_machine](../src/main/java/com/lld/coffee_vending_machine/), but its `CoffeeRecipe` still uses a plain constructor.

**Pitfalls:**
- Forgetting to copy collections. The "immutable" object then changes when someone edits the builder's list.
- Optional setters for required fields. Put required fields in `builder(...)`, or check them in `build()`.
- Using a builder for a 2-field class. A constructor or record is simpler.

**Interview questions:**

**Q16. ★ What problem does Builder solve?**
Telescoping constructors (unreadable calls, easy to swap arguments) and JavaBeans setters (the object is mutable and half-built between calls).
A builder gives named steps, one place for validation and an immutable result.

**Q17. (Tricky) How do you make the built object truly immutable?**
Make the class `final` with `private final` fields and no setters. Copy mutable inputs (`List.copyOf`).
Never return internal mutable objects from getters. A `final` reference to an `ArrayList` is not immutable on its own.

**Q18. (Tricky) Where should validation go: in the builder's setters or in `build()`?**
Single-field checks can fail fast in setters. Cross-field rules must be in `build()` or the private constructor, because setters can be called in any order.

**Q19. When would you use a record instead of a builder?**
When there are only a few fields, all required, and the class is a plain data carrier.
For many optional fields, you can still add a static builder to a record.

**Q20. Is a builder thread-safe? Does it need to be?**
No, and it doesn't need to be. A builder is a short-lived local object, so create one per use.
The object it builds is immutable and therefore safe to share between threads.

---

## 5. Prototype

**Picture this:** Instead of filling a long form from scratch, you photocopy a filled one and change one field.

**Intent:** Create new objects by copying an existing, ready-made object (the **prototype**) instead of building from zero.

**Spot it when:**
- Creating the object is costly (heavy setup, data loaded from DB or files) and you need many similar ones.
- There are many preset configurations: invoice templates, document templates, game unit types.
- You need a copy of an object but only know its interface, not its class.
- A "duplicate this item" feature, or saving snapshots.

**Structure:**
```text
+-------------------------+         +----------------------+
| TemplateRegistry        |-------->| Document             |
| + register(key, proto)  |  holds  | + Document(other)    |  copy constructor
| + create(key): Document |         |   (deep copy)        |
+-------------------------+         +----------------------+
create(key) = new Document(templates.get(key))  -> always a fresh copy
```

**Shallow vs deep copy:**

| | Shallow copy | Deep copy |
|---|---|---|
| Copies | Field values; references are copied as-is | The referenced objects too, all the way down |
| Shared afterwards | Inner mutable objects (lists, maps, arrays) | Nothing mutable |
| Cost | Cheap | More time and memory |
| Safe when | All fields are primitives or immutable (`String`, records of immutables) | Fields hold mutable objects |

**Why `clone()` is a weak tool:**
- `Cloneable` has no methods. It is a **marker interface** that only changes how `Object.clone()` behaves.
- `Object.clone()` is `protected` and throws a checked `CloneNotSupportedException`.
- It skips constructors, so validation in the constructor never runs.
- It is shallow by default. A deep copy needs manual work for each field.
- It fights `final` fields: you can't reassign a `final` field to a fresh copy after `super.clone()`.
- Arrays are the exception: `int[] b = a.clone()` is fine.
- Better options: a **copy constructor** `new Document(other)` or a static `copyOf(other)` method.

**Code:**
```java
static class ShallowDoc implements Cloneable {
  String title;
  List<String> tags = new ArrayList<>();
  @Override public ShallowDoc clone() {
    try { return (ShallowDoc) super.clone(); }   // tags list is SHARED
    catch (CloneNotSupportedException e) { throw new AssertionError(e); }
  }
}
static class Document {
  final String title; final List<String> tags; final Map<String, String> meta;
  Document(String title, List<String> tags, Map<String, String> meta) {
    this.title = title;
    this.tags = new ArrayList<>(tags);           // own copies
    this.meta = new HashMap<>(meta);
  }
  Document(Document other) { this(other.title, other.tags, other.meta); }  // copy constructor
}
static class TemplateRegistry {
  private final Map<String, Document> templates = new HashMap<>();
  Document create(String key) { return new Document(templates.get(key)); } // fresh copy
}
```
Full demo: [PrototypeDemo.java](../src/main/java/com/lld/design_patterns/creational/PrototypeDemo.java)

Output:
```text
shallow: a.tags=[finance, draft] b.tags=[finance, draft] sameList=true
deep:    d1.tags=[finance, paid] d2.tags=[finance] sameList=false
template untouched: [finance]
```

**Where Java and Spring use it:**
- `Object.clone()` and array `.clone()`.
- Copy constructors such as `new ArrayList<>(other)` and `new HashMap<>(other)`. These are shallow: the elements are shared.
- `List.copyOf()` and `Map.copyOf()` make immutable copies.
- Spring's `@Scope("prototype")` borrows the name but **creates** a new bean each time. It does not copy one.

**In this repo:** none yet.

**Pitfalls:**
- A shallow copy that shares a mutable list. Changes then leak between "copies".
- Object graphs with cycles (A points to B, B points to A). A naive deep copy loops forever, so track visited objects.
- Deep copy through serialization works but is slow; avoid it on hot paths.

**Interview questions:**

**Q21. ★ Shallow copy vs deep copy?**
Shallow copies field values, so inner objects are shared. Deep copies the inner objects too, so nothing mutable is shared.
Shallow is fine when every field is immutable.

**Q22. ★ (Tricky) Why do many Java developers avoid `clone()`?**
`Cloneable` is a marker with no method, `clone()` is protected and throws a checked exception, and it skips constructors.
It is shallow by default and clashes with `final` fields. Copy constructors or copy factories are clearer.

**Q23. (Tricky) Is Spring's prototype scope the Prototype pattern?**
No. Spring builds a new instance each time the bean is requested; nothing is copied.
Trap: a prototype bean injected into a singleton is created only once. Use `ObjectProvider<T>` to get a fresh one each time.

**Q24. Does `new ArrayList<>(other)` make a deep copy?**
No. You get a new list holding the same element objects. That is fine when the elements are immutable, such as `String`s.

**Q25. When is Prototype better than a Factory?**
When setup is costly or data-driven (templates loaded from config) and you need many similar objects.
A factory would redo the setup every time; a prototype copies the finished result.

---

## 6. Creational patterns compared

| Pattern | Question it answers | Use when | Avoid when |
|---|---|---|---|
| Singleton | How do I keep exactly one? | One shared coordinator with no per-user state | You need easy testing; inject one instance instead |
| Factory Method | Which class? (a subclass decides) | A fixed workflow with one varying product | There is only one implementation |
| Abstract Factory | Which family of classes? | Sets of objects that must match | There is only one family |
| Builder | How do I assemble it? | Many optional fields; immutable result | 2–3 required fields (use a constructor or record) |
| Prototype | How do I copy a configured one? | Costly setup; templates | The object is cheap to build |

**Interview questions:**

**Q26. Which creational patterns are often used together?**
An Abstract Factory is often built from Factory Methods and kept as a single instance. A Factory may use a Builder inside.
A prototype registry is a factory that hands out copies.

---

## All questions (self-test)

| # | Question | Section |
|---|---|---|
| Q1 | ★ How do you write a thread-safe singleton? Give three ways. | 1. Singleton |
| Q2 | ★ (Tricky) Why is `volatile` needed in double-checked locking? | 1. Singleton |
| Q3 | (Tricky) Name three ways to break a singleton and the fix for each. | 1. Singleton |
| Q4 | ★ Why is an enum often called the best singleton in Java? | 1. Singleton |
| Q5 | (Tricky) Spring beans are singletons by default. Is that the GoF Singleton? | 1. Singleton |
| Q6 | Why do many engineers call Singleton an anti-pattern, and what do you use instead? | 1. Singleton |
| Q7 | ★ Simple factory vs Factory Method vs Abstract Factory: what is the difference? | 2. Factory Method (and the simple factory) |
| Q8 | (Tricky) Is `Calendar.getInstance()` or `List.of()` the Factory Method pattern? | 2. Factory Method (and the simple factory) |
| Q9 | How do you add a new channel without editing the factory's `switch`? | 2. Factory Method (and the simple factory) |
| Q10 | The factory still has a `switch`. Why is that better than calling `new` at each call site? | 2. Factory Method (and the simple factory) |
| Q11 | How does Factory Method relate to Template Method? | 2. Factory Method (and the simple factory) |
| Q12 | ★ (Tricky) Factory Method vs Abstract Factory? | 3. Abstract Factory |
| Q13 | What is easy and what is hard to extend with Abstract Factory? | 3. Abstract Factory |
| Q14 | Give a backend example of Abstract Factory. | 3. Abstract Factory |
| Q15 | How would you choose the factory at runtime in Spring? | 3. Abstract Factory |
| Q16 | ★ What problem does Builder solve? | 4. Builder |
| Q17 | (Tricky) How do you make the built object truly immutable? | 4. Builder |
| Q18 | (Tricky) Where should validation go: in the builder's setters or in `build()`? | 4. Builder |
| Q19 | When would you use a record instead of a builder? | 4. Builder |
| Q20 | Is a builder thread-safe? Does it need to be? | 4. Builder |
| Q21 | ★ Shallow copy vs deep copy? | 5. Prototype |
| Q22 | ★ (Tricky) Why do many Java developers avoid `clone()`? | 5. Prototype |
| Q23 | (Tricky) Is Spring's prototype scope the Prototype pattern? | 5. Prototype |
| Q24 | Does `new ArrayList<>(other)` make a deep copy? | 5. Prototype |
| Q25 | When is Prototype better than a Factory? | 5. Prototype |
| Q26 | Which creational patterns are often used together? | 6. Creational patterns compared |
