# 01 · Principles: SOLID, Clean Design and UML

The rules behind every design pattern, and how interviewers check them in an LLD round.

## What's in this file
1. Why principles matter in an LLD round
2. SOLID at a glance
3. S - Single Responsibility
4. O - Open/Closed
5. L - Liskov Substitution
6. I - Interface Segregation
7. D - Dependency Inversion
8. DRY, KISS, YAGNI
9. Composition over inheritance
10. Coupling and cohesion
11. Programming to interfaces
12. UML class diagram cheat sheet
13. How to pick a pattern (problem clue → pattern, all 23)
14. All questions (self-test)

Next files: [02 creational](02-creational-patterns.md) · [03 structural](03-structural-patterns.md) · [04 behavioural](04-behavioural-patterns.md) · [05 anti-patterns, architecture, machine coding](05-anti-patterns-architecture-and-machine-coding.md)

## The big picture
- **LLD (low-level design)** = the classes, interfaces and links between them for one feature or system.
- A **machine-coding round** = you write working code for that design in 60–120 minutes.
- Interviewers do not count patterns. They ask "add a new payment type" and watch how many old classes you must edit.
- **Principles** (SOLID, DRY, composition over inheritance) are the "why". **Patterns** are ready-made "how"s.
- Most patterns are one trick: find what varies, put it behind an interface, and plug in a new class for each variation.
- Every demo below shows the violation and the fix side by side, with real output.

---

## 1. Why principles matter in an LLD round

**Picture this:** Two houses look the same on day one.
One has switches on the wall; the other has wires soldered to each bulb. You find out which is which when you add a new lamp.

- The first 45 minutes test whether your code works. The follow-ups test whether it **changes easily**.
- Typical follow-ups: "add UPI payment", "add a truck spot", "make the fee hourly", "make it thread-safe".
- Good design: the change is **one new class plus one line of wiring**. Bad design: edits in 6 old classes.
- A **design pattern** is a named, proven solution to a problem that keeps coming back. It is usually a principle put into practice.

| What the interviewer sees | Principle broken |
|---|---|
| One class that does everything (a "god class") | SRP |
| A `switch` or `if/else` on a type that will keep growing | OCP |
| A subclass that throws `UnsupportedOperationException` | LSP / ISP |
| `new SqlOrderRepository()` or `new SmtpClient()` inside business logic | DIP |
| The same rule copy-pasted in 4 places | DRY |
| A factory of factories for two classes | KISS / YAGNI |

- Principles are guidelines, not laws. Overusing them gives you 40 tiny classes and no working code.
- Say the trade-off out loud: "I'll keep this concrete for now. If a second variant comes, I'll extract an interface here."

**Interview questions:**

**Q1. ★ What is the difference between a design principle and a design pattern?**
A principle is a general rule for good design, such as SRP. A pattern is a named, reusable solution to a specific recurring problem, such as Strategy.
Patterns usually apply principles: Strategy is OCP and DIP put into practice.

**Q2. (Tricky) Is using more patterns better in a machine-coding round?**
No. Each pattern adds classes and reading cost. Use one only when the problem gives its clue (see section 13).
Interviewers mark down "pattern stuffing" as much as a god class.

---

## 2. SOLID at a glance

SOLID is five object-oriented design principles named by Robert C. Martin.

| Letter | Name | One-line rule | Smell when broken | Usual fix |
|---|---|---|---|---|
| S | Single Responsibility | A class has one reason to change | `OrderManager` with 30 methods | Split into focused classes |
| O | Open/Closed | Add behaviour without editing old code | Growing `switch` on type | Interface + one class per variant |
| L | Liskov Substitution | A subtype works wherever its parent works | Override that throws or does nothing | Fix the hierarchy, use composition |
| I | Interface Segregation | No client depends on methods it doesn't use | Empty or throwing methods | Split into small role interfaces |
| D | Dependency Inversion | Depend on abstractions, not concrete classes | `new` of DB/HTTP classes in business code | Interfaces + constructor injection |

- They support each other. Small interfaces (I) make substitution safe (L). Injected interfaces (D) make extension easy (O).

**Interview questions:**

**Q3. Which SOLID principle do design patterns serve most often?**
Open/Closed. Strategy, Factory, Decorator, Observer, State and Chain of Responsibility all let you add behaviour by adding a class instead of editing one.

---

## 3. S - Single Responsibility Principle (SRP)

**Picture this:** A chef who also takes orders, prints bills and cleans tables.
A change in billing rules now disturbs the cooking.

**The idea:**
- A class should have **one reason to change**.
- "Reason" means one actor who asks for changes: the tax team, the UI team, the DB team.
- It is not "one method per class". It is one cohesive job.

**Violation:** `BadInvoiceService.checkout()` adds up prices, applies tax, formats the receipt and writes SQL. Three teams edit one class.

**Fix:** `TaxCalculator`, `ReceiptFormatter`, `InvoiceRepository`. `InvoiceService` only coordinates them.

**How an interviewer spots it:**
- Names like `OrderManager`, `Utils`, `SystemService` with 20+ methods.
- One method that validates, calculates, saves and sends an email.
- Unrelated imports in one file (SQL + HTTP + formatting).
- You cannot describe the class in one sentence without "and".

**Code:**
```java
static class TaxCalculator {
  double total(List<Item> items) {
    double sum = items.stream().mapToDouble(i -> i.price() * i.qty()).sum();
    return sum * 1.18;
  }
}
static class ReceiptFormatter {
  String format(double total) { return String.format("Total: %.2f", total); }
}
// InvoiceRepository.save(...) stores the row
static class InvoiceService {           // only coordinates
  void checkout(List<Item> items) {
    repository.save(formatter.format(calculator.total(items)));
  }
}
```
Full demo: [SingleResponsibilityDemo.java](../src/main/java/com/lld/design_patterns/principles/SingleResponsibilityDemo.java)

Output:
```text
[bad]  INSERT INTO invoices VALUES('TOTAL=141.6')
[good] saved -> Total: 141.60 (rows=1)
```

**In this repo:**
- [vending_machine](../src/main/java/com/lld/vending_machine/): each state class (`IdleState`, `DispenseState` ...) handles one state only.
- [notification_system](../src/main/java/com/lld/notification_system/): `OrderService` publishes events, `NotificationService` delivers, each channel only sends.

**Interview questions:**

**Q4. ★ What does "one reason to change" mean?**
One actor whose requests force edits to the class. If both a tax rule change and a DB schema change touch the same class, it has two reasons and should be split.

**Q5. (Tricky) Does SRP mean each class should have one method?**
No. A `Stack` has `push`, `pop` and `peek` and still has one job. SRP is about cohesion, not method count.
Splitting too far scatters one idea over many files and hurts readability.

**Q6. (Tricky) Your `ParkingLot` parks cars, computes fees and prints tickets. What do you split out?**
Fee logic goes to a `FeeStrategy` (as [parking_lot](../src/main/java/com/lld/parking_lot/) does). Ticket printing goes to a formatter.
`ParkingLot` keeps spot allocation. Each part now changes for its own reason.

---

## 4. O - Open/Closed Principle (OCP)

**Picture this:** A power strip on the wall.
You plug in a new device without rewiring the house.

**The idea:**
- Code should be **open for extension** and **closed for modification**.
- You add new behaviour by adding new code (a class), not by editing code that is already tested.
- The tool is **polymorphism**: many classes share one interface, and each gives its own behaviour for the same call.

**Violation:** `BadDiscountCalculator` has `switch (customerType)`. A new customer type means editing and retesting the switch.
The same switch is often copied into 3 other classes (pricing, invoice, report).

**Fix:** a `DiscountRule` interface. `FestivalDiscount` is added later as a new class. `DiscountCalculator` is not touched.

**How an interviewer spots it:**
- `if (type == X) ... else if (type == Y)` on a type or enum that will grow.
- Chains of `instanceof` checks.
- The follow-up "add a new payment type" makes you edit 3 existing classes.

**Code:**
```java
interface DiscountRule {
  double discount(double amount);
}
static class PremiumDiscount implements DiscountRule {
  public double discount(double amount) { return amount * 0.10; }
}
// Added later. DiscountCalculator below was NOT edited.
static class FestivalDiscount implements DiscountRule {
  public double discount(double amount) { return Math.min(amount * 0.25, 200); }
}
static class DiscountCalculator {
  double finalPrice(double amount, DiscountRule rule) {
    return amount - rule.discount(amount);
  }
}
```
Full demo: [OpenClosedDemo.java](../src/main/java/com/lld/design_patterns/principles/OpenClosedDemo.java)

Output:
```text
[bad]  PREMIUM -> 100.0
[bad]  unknown type FESTIVAL -> must edit the switch
[good] NoDiscount -> 1000.0
[good] PremiumDiscount -> 900.0
[good] FestivalDiscount -> 800.0
```

**In this repo:**
- [rate_limiter](../src/main/java/com/lld/rate_limiter/): a new algorithm is a new `RateLimiter` class plus one factory case.
- [parking_lot](../src/main/java/com/lld/parking_lot/): fee rules are `FeeStrategy` classes, so a new fee rule never edits `ParkingLot`.

**Interview questions:**

**Q7. ★ How do you make a class open for extension?**
Put the part that varies behind an interface. Pass in (inject) or look up the implementation, usually with Strategy plus a Factory.
A new behaviour is then a new class.

**Q8. (Tricky) A factory still has a `switch`. Doesn't that break OCP?**
A little, yes. But the switch lives in one place and only creates objects; the rest of the code stays closed.
To remove it fully, register implementations in a `Map<Type, Supplier<X>>`, or let Spring inject a `List<X>` of all beans.

**Q9. (Tricky) Is every `switch` statement an OCP violation?**
No. A switch over a small, fixed set (days of the week, a sealed type the compiler checks) is fine.
It is a problem only when the set keeps growing and the same switch is repeated in many places.

---

## 5. L - Liskov Substitution Principle (LSP)

**Picture this:** A substitute teacher who refuses to take attendance.
On paper they are a teacher. In practice the school's process breaks.

**The idea:**
- If `S` is a subtype of `T`, any code written for `T` must work with `S` without surprises.
- A subclass must keep the parent's **contract** (its promises):
  - It must not demand more. A **precondition** (what must be true before a call) can't get stricter.
  - It must not deliver less. A **postcondition** (what is true after the call) can't get weaker.
  - It must not throw new kinds of exceptions.

**Violation:** `Square extends Rectangle`. `setWidth` also changes the height. Code that sets width 5 and height 4 expects area 20 and gets 16.
- Real-world version: `FixedDepositAccount extends Account` but throws on `withdraw()`.
- In the JDK: `List.of(...)` returns a `List` whose `add()` throws `UnsupportedOperationException`.

**Fix:** don't inherit just because "is-a" sounds right in English.
- Model shapes as immutable types behind a `Shape` interface.
- Or split `Account` into `Account` and `WithdrawableAccount`.

**How an interviewer spots it:**
- An override that throws `UnsupportedOperationException` or silently does nothing.
- Client code with `if (x instanceof Square)` checks.
- A subclass that breaks a rule the parent always kept.

**Code:**
```java
static class Square extends Rectangle {
  @Override
  void setWidth(int w) { width = w; height = w; } // breaks the parent's promise
  @Override
  void setHeight(int h) { width = h; height = h; }
}
static void resize(Rectangle r) {        // written for Rectangle
  r.setWidth(5);
  r.setHeight(4);
  System.out.println("[bad]  " + r.getClass().getSimpleName()
      + " expected 20, got " + r.area());
}
// Fix: no setters to break
interface Shape { int area(); }
record Rect(int width, int height) implements Shape {
  public int area() { return width * height; }
}
record Sq(int side) implements Shape {
  public int area() { return side * side; }
}
```
Full demo: [LiskovSubstitutionDemo.java](../src/main/java/com/lld/design_patterns/principles/LiskovSubstitutionDemo.java)

Output:
```text
[bad]  Rectangle expected 20, got 20
[bad]  Square expected 20, got 16
[good] Rect[width=5, height=4] area=20
[good] Sq[side=4] area=16
```

**In this repo:**
- [parking_lot](../src/main/java/com/lld/parking_lot/): `Bike` and `Car` extend the abstract `Vehicle` and can be parked anywhere a `Vehicle` is expected. That is LSP done right.

**Interview questions:**

**Q10. ★ Explain LSP with an example.**
Code written for a parent must work unchanged with any child. Classic break: `Square extends Rectangle`, where setting width then height gives the wrong area.
The test: can I swap the subclass in without the caller noticing?

**Q11. ★ (Tricky) A square is a rectangle in maths. Why is `Square extends Rectangle` wrong?**
Classes model behaviour, not maths. `Rectangle` promises that width and height change independently, and `Square` cannot keep that promise.
If both are immutable, the problem goes away, because there are no setters to break.

**Q12. (Tricky) Does `List.of()` (or `Collections.unmodifiableList`) break LSP?**
Strictly, yes: a caller doing `list.add(x)` on a `List` gets an exception.
The JDK marks `add` as an "optional operation" in the `List` docs. That was a trade-off to avoid separate read-only and mutable list types.

**Q13. How do you fix an LSP violation?**
Rework the hierarchy: make the two classes siblings under a common interface, use composition instead of inheritance, or split the interface so the subtype only promises what it can do.

---

## 6. I - Interface Segregation Principle (ISP)

**Picture this:** A TV remote with 60 buttons when you use 5.
A small remote for each need is easier to use and harder to misuse.

**The idea:**
- No client should be forced to depend on methods it does not use.
- Prefer several small **role interfaces** (each describes one ability) over one fat interface.

**Violation:** a `Machine` interface with `print`, `scan` and `fax`. `BasicPrinterBad` must "implement" scan and fax by throwing.
The mistake shows up only at runtime.

**Fix:** `Printer` and `DocScanner` interfaces. `BasicPrinter` implements only `Printer`; `OfficeMachine` implements both.
Calling `scan` on a basic printer now fails at compile time.

**How an interviewer spots it:**
- Empty method bodies, or bodies that throw `UnsupportedOperationException`.
- An interface with 10+ methods that most implementers only half use.
- Test mocks that must stub many methods they don't care about.

**Code:**
```java
// Violation: one fat interface
interface Machine { void print(String d); void scan(String d); void fax(String d); }
static class BasicPrinterBad implements Machine {
  public void print(String d) { System.out.println("[bad]  printing " + d); }
  public void scan(String d) { throw new UnsupportedOperationException("scan not supported"); }
  public void fax(String d) { throw new UnsupportedOperationException("fax not supported"); }
}
// Fix: small role interfaces
interface Printer { void print(String doc); }
interface DocScanner { void scan(String doc); }
static class BasicPrinter implements Printer { ... }
static class OfficeMachine implements Printer, DocScanner { ... }
```
Full demo: [InterfaceSegregationDemo.java](../src/main/java/com/lld/design_patterns/principles/InterfaceSegregationDemo.java)

Output:
```text
[bad]  printing invoice.pdf
[bad]  runtime error: scan not supported
[good] printing invoice.pdf
[good] office printing contract.pdf
[good] office scanning contract.pdf
```

**In this repo:**
- [stack_overflow](../src/main/java/com/lld/stack_overflow/): `Votable` and `Commentable` are two small interfaces. `Question` and `Answer` implement both; a future `Comment` could implement only `Votable`.

**Interview questions:**

**Q14. ISP vs SRP: what is the difference?**
SRP is about a class: one reason to change. ISP is about an interface from the caller's side: no unused methods.
A fat interface often means its implementing class also breaks SRP.

**Q15. (Tricky) Java 8 default methods let you add methods without breaking implementers. Does that solve ISP?**
No. Compilation no longer breaks, but every client still sees methods it doesn't need.
Default methods are for evolving a published API, not for designing fat interfaces.

**Q16. How small should an interface be?**
Small enough that every implementer can implement every method meaningfully.
JDK examples with one method each: `Runnable`, `Comparable`, `AutoCloseable`, `Iterable`.

---

## 7. D - Dependency Inversion Principle (DIP)

**Picture this:** A wall socket.
Your laptop depends on the socket standard, not on which power plant made the electricity.

**The idea:**
- **High-level modules** (business rules, such as placing an order) should not depend on **low-level modules** (DB, email, HTTP). Both depend on abstractions.
- The high-level side owns the interface. The DB class implements what the business needs, not the other way round.

| Term | What it is | Example |
|---|---|---|
| DIP (Dependency Inversion Principle) | A design rule: depend on interfaces | `OrderService` needs an `OrderRepository` |
| DI (Dependency Injection) | A technique: hand an object its dependencies from outside | Pass the repository into the constructor |
| IoC (Inversion of Control) | A framework creates objects and calls your code | The Spring container builds and wires beans |

**Violation:** `BadOrderService` does `new SqlOrderRepository()` itself. You can't swap the DB or unit test without one.

**Fix:** `OrderService(OrderRepository, Notifier)` receives both through the constructor. `main` wires an in-memory repo and SMS or email notifiers.

**How an interviewer spots it:**
- `new` of infrastructure classes inside business methods.
- Static calls to DB or HTTP helpers (`DbUtil.save(...)`).
- "How would you unit test this?" has no answer without a real DB.

**Code:**
```java
interface OrderRepository { void save(String orderId); }
interface Notifier { void send(String msg); }

static class OrderService {
  private final OrderRepository repo;
  private final Notifier notifier;
  OrderService(OrderRepository repo, Notifier notifier) { // constructor injection
    this.repo = repo;
    this.notifier = notifier;
  }
  void place(String orderId) {
    repo.save(orderId);
    notifier.send("order " + orderId + " placed");
  }
}
// main
InMemoryOrderRepository repo = new InMemoryOrderRepository();
new OrderService(repo, msg -> System.out.println("[good] SMS: " + msg)).place("O-2");
```
Full demo: [DependencyInversionDemo.java](../src/main/java/com/lld/design_patterns/principles/DependencyInversionDemo.java)

Output:
```text
[bad]  SQL insert O-1
[good] SMS: order O-2 placed
[good] EMAIL: order O-3 placed
[good] saved in memory: [O-2, O-3]
```

**In this repo:**
- [notification_system](../src/main/java/com/lld/notification_system/): `NotificationService` gets a list of `NotificationChannel`s through its constructor.
- [key_value_store](../src/main/java/com/lld/key_value_store/) and [rate_limiter](../src/main/java/com/lld/rate_limiter/): both take a `TimeSource`, so tests can use a fake clock.

**Interview questions:**

**Q17. ★ DIP vs Dependency Injection vs IoC?**
DIP is the principle (depend on abstractions). DI is one way to follow it (pass dependencies in).
IoC is the wider idea that a framework, not your code, creates objects and controls the flow. Spring's container does IoC by using DI.

**Q18. Why prefer constructor injection over field injection (`@Autowired` on a field)?**
Dependencies are visible in the constructor, fields can be `final`, and the object is never half-built.
You can test it with plain `new`, without Spring. Field injection hides dependencies and needs reflection.

**Q19. (Tricky) "Inversion" of what, exactly?**
Of the source-code dependency arrow. Normally business code imports the DB class.
With DIP, the business layer defines the interface and the DB class implements it, so the arrow points from the low-level module to the abstraction.

**Q20. Should every class have an interface?**
No. Add one at a real seam: infrastructure (DB, clock, network, email) or a place with several implementations.
An `IOrderService` with one implementation forever is noise (see YAGNI below).

---

## 8. DRY, KISS, YAGNI

**Picture this:** A recipe book with the same sauce written on 4 pages, a 12-step recipe for toast, and a chapter on cooking for 500 guests you'll never host.

| Rule | Meaning | Violation | Fix | Trap |
|---|---|---|---|---|
| DRY (Don't Repeat Yourself) | Each piece of knowledge has one source of truth | Tax rate `0.18` typed in 4 classes | One `TaxPolicy` constant or class | Merging code that only *looks* alike |
| KISS (Keep It Simple) | Choose the simplest design that meets the need | Abstract factory + builder for 2 plain classes | Plain constructor, one interface | "Simple" is not "hacky": still name things well |
| YAGNI (You Aren't Gonna Need It) | Don't build for imagined futures | Plugin system "in case" nobody asked for | Build what's asked, mention the extension point | Ignoring variation that *is* in the problem |

- DRY is about **knowledge**, not text. Two identical lines that change for different reasons are not duplication.
- "Rule of three": copy once, and extract on the third copy.
- OCP and YAGNI pull in opposite ways. Resolve it like this:
  - Add the abstraction where the problem already shows variation ("multiple payment methods").
  - Everywhere else, stay concrete and say how you would extend it.

**Interview questions:**

**Q21. (Tricky) OCP says design for extension; YAGNI says don't build what you don't need. How do you reconcile them?**
Abstract only where the requirements already show variation, or where it has appeared a second time.
Elsewhere, keep code concrete and say out loud where an interface would go later.

**Q22. (Tricky) Two methods share the same 5 lines. Must you merge them because of DRY?**
Only if they represent the same knowledge and change together. If they match by chance, merging couples two unrelated features.
"Duplication is cheaper than the wrong abstraction."

**Q23. Give a KISS violation that is common in machine-coding rounds.**
Adding Abstract Factory, Builder, Visitor and an event bus to a 4-class parking lot.
Time runs out before the core flow works, and the interviewer has to read 25 files to find the logic.

---

## 9. Composition over inheritance

**Picture this:** LEGO vs a cast statue.
You can swap a LEGO piece any time; changing the statue means recasting it.

- **Inheritance** = "is-a". The child class extends the parent. Fixed at compile time. The child sees and depends on the parent's internals ("white-box reuse").
- **Composition** = "has-a". An object holds a reference to another and **delegates** (forwards calls) to it. Swappable at runtime. Only the public API is used ("black-box reuse").
- **Fragile base class problem:** a harmless-looking change in the parent, or a hidden internal call in it, silently breaks child classes.

**Code (fragile base class):** `HashSet.addAll()` calls `add()` inside. A subclass that counts in both methods counts twice.
```java
static class CountingSet extends HashSet<String> {        // inheritance
  int added = 0;
  @Override public boolean add(String s) { added++; return super.add(s); }
  @Override public boolean addAll(Collection<? extends String> c) {
    added += c.size();
    return super.addAll(c);              // HashSet.addAll calls add() again
  }
}
static class CountingSetWrapper {                          // composition
  private final Set<String> inner = new HashSet<>();
  int added = 0;
  boolean add(String s) { added++; return inner.add(s); }
  boolean addAll(Collection<? extends String> c) {
    added += c.size();
    return inner.addAll(c);              // inner's add() is not ours
  }
}
```
(Snippet only; it is not part of the demo files.)

Output:
```text
inheritance count = 6
composition count = 3
```

| | Inheritance | Composition |
|---|---|---|
| Relationship | is-a | has-a |
| Coupling | Tight: child depends on parent internals | Loose: only the public interface |
| Change behaviour at runtime | No | Yes, swap the object |
| Combine many behaviours | One parent only in Java | Hold as many objects as needed |
| Testing | Needs the whole parent | Swap in a fake |
| Best for | True is-a, parent designed for extension | Most other reuse |

- Inheritance is fine when there is a true is-a and the parent is **designed** for it: an abstract class with `protected` hooks (Template Method, see [04](04-behavioural-patterns.md)).
- Patterns built on composition: Strategy, State, Decorator, Bridge, Composite, Proxy.

**Interview questions:**

**Q24. ★ Why prefer composition over inheritance?**
Looser coupling, behaviour can change at runtime, and you can combine several behaviours. You are not tied to a parent's internals.
Example: give `Duck` a `FlyBehaviour` field instead of making `RubberDuck extends Duck` override `fly()` to do nothing.

**Q25. ★ (Tricky) What is the fragile base class problem? Give an example.**
A child relies on how the parent works inside, so a parent change breaks it.
`CountingSet extends HashSet` counts 6 for 3 elements, because `HashSet.addAll` calls the overridden `add`. A wrapper does not have this problem.

**Q26. When is inheritance the right choice?**
When the is-a is real and stable, the parent is built for extension (abstract class, template method), and both live in the same codebase under one team.
Also when a framework requires it, for example `extends HttpServlet`.

**Q27. Why doesn't Java allow a class to extend two classes? Do default methods change that?**
To avoid the diamond problem: two parents with the same method or field, and no clear winner.
Interfaces with default methods allow multiple inheritance of behaviour but not of state. If two defaults clash, the class must override and pick one with `A.super.method()`.

---

## 10. Coupling and cohesion

**Picture this:** A good kitchen drawer holds only cutlery (high cohesion).
It doesn't need the fridge open to work (low coupling).

- **Coupling** = how much one class depends on the details of another. Aim for **low** (loose) coupling.
- **Cohesion** = how strongly the things inside one class belong together. Aim for **high** cohesion.
- Together they mean each change stays inside one class and doesn't ripple outward.

Kinds of coupling, worst to best:

| Kind | What it looks like | Fix |
|---|---|---|
| Content | Reaching into another class's private data (reflection, public fields) | Encapsulate, expose methods |
| Common | Many classes share global mutable state | Pass state in; keep it in one owner |
| Control | A flag picks the behaviour: `process(order, true)` | Two methods, or a Strategy |
| Stamp | Pass a whole `Order` when only `orderId` is needed | Pass only what's used |
| Data | Pass only plain values that are needed | Usually fine |
| Message | Call a method on an interface | Best |

- **Law of Demeter** ("talk only to friends"): avoid `order.getCustomer().getAddress().getCity()`. Ask `order.shippingCity()` instead.
- Tools that lower coupling: interfaces, dependency injection, events (Observer), facades.

**Interview questions:**

**Q28. ★ What do low coupling and high cohesion mean, and why do you want both?**
Low coupling: classes know little about each other's insides. High cohesion: each class's parts serve one purpose.
Together, a change lands in one place, and classes can be tested and reused alone.

**Q29. What is wrong with a boolean parameter like `render(doc, true)`?**
It is control coupling: the caller decides the callee's internal path, and `true` means nothing at the call site.
Use two clear methods (`renderDraft`, `renderFinal`) or pass a strategy.

**Q30. What is the Law of Demeter?**
A method should call only its own object, its parameters, objects it creates and its own fields, not "strangers" reached through getter chains.
Chains like `a.getB().getC().doX()` couple you to the whole path.

---

## 11. Programming to interfaces

**Picture this:** A job post asks for "a licensed driver", not "Ravi with the red car".
Anyone who meets the contract can fill the job.

- "Program to an interface, not an implementation" (from the original Gang of Four book, 1994).
- Declare fields, parameters and return types with the **interface** type: `List<String> names = new ArrayList<>();`
- Then only one line knows the concrete class. Swapping `ArrayList` for `LinkedList` or a fake is a one-line change.
- "Interface" here means any supertype. An abstract class also counts.

| | Interface | Abstract class |
|---|---|---|
| State (instance fields) | No, only constants | Yes |
| Constructor | No | Yes |
| A class can have | Many | One |
| Method bodies | `default`, `static`, `private` (Java 8/9+) | Any |
| Use for | A capability or role (`Comparable`, `PaymentMethod`) | Shared code and state for close relatives (`Vehicle`) |

**Interview questions:**

**Q31. ★ Interface vs abstract class in modern Java: when do you use which?**
Interface for a role many unrelated classes can play, and for multiple inheritance of type.
Abstract class when close relatives share state and code, or for a template method with fixed steps.
Common combination: an interface plus an abstract base class that implements it (`List` and `AbstractList`).

**Q32. Should a method return `ArrayList<T>` or `List<T>`? Take `ArrayList<T>` or `Collection<T>` as a parameter?**
Return the interface (`List`) so you can change the implementation later. Accept the most general type you actually use (`Collection` or `Iterable`).
"Be liberal in what you accept, specific enough in what you return."

**Q33. (Tricky) What is a sealed interface (Java 17), and when does it help in LLD?**
`sealed interface PaymentResult permits Success, Failure` limits the implementers to a fixed list. A `switch` over it is checked for completeness by the compiler.
Use it when the set of types is truly closed. Use an open interface when new types should be easy to add (OCP).
See the visitor section in [04](04-behavioural-patterns.md) for pattern matching over sealed types.

---

## 12. UML class diagram cheat sheet

**Picture this:** UML is the floor plan of your code.
Boxes are rooms (classes); lines say which rooms connect and how.

- **UML (Unified Modeling Language)** = a standard way to draw software. In LLD rounds you only need the **class diagram**.
- On a whiteboard or in a text box, draw boxes and arrows as below.

**A class box:**
```text
+--------------------------------+
| <<interface>> PaymentMethod    |  stereotype: <<interface>> <<abstract>>
+--------------------------------+
| - id: String                   |  fields:  - private   + public
| # amount: double               |           # protected ~ package
| + MAX_RETRY: int {static}      |  static is underlined; write {static}
+--------------------------------+
| + pay(amount: double): boolean |  methods: name(params): returnType
+--------------------------------+
```

**The six relationships (weakest to strongest coupling):**

| Relationship | Meaning | Drawn as | Text form | In Java | Example |
|---|---|---|---|---|---|
| Dependency | Uses B briefly | Dashed line, open arrow | `A - - -> B` | Method parameter, local variable | `OrderService - - -> Receipt` |
| Association | Knows B for a long time | Solid line, open arrow | `A ------> B` | Field | `Driver ------> Car` |
| Aggregation | Whole-part; the part can live alone | Hollow diamond at the whole | `A <>----- B` | Field; part passed in from outside | `Team <>----- Player` |
| Composition | Whole owns the part; part dies with it | Filled diamond at the whole | `A <#>---- B` | Field; part created inside, never shared | `Order <#>---- OrderLine` |
| Inheritance (generalization) | is-a | Solid line, hollow triangle at parent | `B -----\|> A` | `extends` | `Car -----\|> Vehicle` |
| Realization | Implements an interface | Dashed line, hollow triangle | `B - - -\|> A` | `implements` | `CardPayment - - -\|> PaymentMethod` |

**Multiplicity** (how many objects on each end):

| Mark | Means | Example |
|---|---|---|
| `1` | Exactly one | A `Ticket` has 1 `Vehicle` |
| `0..1` | Zero or one | A `ParkingSpot` holds 0..1 `Vehicle` |
| `*` or `0..*` | Any number | A `User` has * `Order`s |
| `1..*` | At least one | An `Order` has 1..* `OrderLine`s |
| `2..4` | A range | A board game has 2..4 players |

**Aggregation vs composition in code:**
```java
class Order {                       // composition: Order creates and owns its lines
  private final List<OrderLine> lines = new ArrayList<>();
  void addItem(String sku, int qty) { lines.add(new OrderLine(sku, qty)); }
}
class Team {                        // aggregation: players come from outside
  private final List<Player> players = new ArrayList<>();
  void add(Player p) { players.add(p); }  // the player lives on without the team
}
```

**Worked example:** [parking_lot](../src/main/java/com/lld/parking_lot/) as a text diagram.
```text
+------------+ 1   1..* +--------------+ 1   1..* +-------------+
| ParkingLot |<>------->| ParkingLevel |<>------->| ParkingSpot |
+------------+          +--------------+          +-------------+
  |       | 1                                           | 0..1
  |       | *  +--------+ 1                             v
  |       +--->| Ticket |-------------------->+--------------------+
  |            +--------+                     | <<abstract>>       |
  |                                           | Vehicle            |
  v 1                                         +--------------------+
+-------------------+                           ^                ^
| <<interface>>     |                           |                |
| FeeStrategy       |                       +------+          +-----+
+-------------------+                       | Bike |          | Car |
     ^            ^                         +------+          +-----+
     :            :
+----------+ +------------+   legend:  <>---> aggregation   ---> association
| FixedFee | | VehicleFee |            ^ with |  extends    ^ with :  implements
+----------+ +------------+
```
- Levels and spots are created in `App` and passed in, so in this code they are aggregation (`<>`).
- If `ParkingLot` built its own levels in its constructor, it would be composition (`<#>`).

**Interview questions:**

**Q34. ★ Aggregation vs composition: what is the difference, and how does it show in Java?**
Both are "has-a" fields. The difference is ownership and lifetime.
Composition: the whole creates the part and the part dies with it (`Order` and `OrderLine`). Aggregation: the part is passed in and can outlive the whole (`Team` and `Player`).

**Q35. Association vs dependency?**
Association is long-lived: B is stored in a field of A. Dependency is short-lived: B is only a parameter, a local variable or a return type in a method of A.

**Q36. How much UML should you draw in a 90-minute machine-coding round?**
About 5 minutes' worth: boxes for the core entities, key fields, has-a and is-a arrows, and multiplicities on the main links.
Skip full method lists; the code will show them. Round planning is in [05](05-anti-patterns-architecture-and-machine-coding.md).

---

## 13. How to pick a pattern

**Picture this:** A doctor matches symptoms to a diagnosis.
In LLD, each phrase in the problem statement is a symptom that points to a pattern.

**Steps:**
1. Find **what varies** (payment type, fee rule, state, channel).
2. **Encapsulate** it: put it behind an interface.
3. Match the clue to a pattern with the table below.
4. Justify it in one sentence. If there is no clue, use no pattern.

The 23 classic patterns are from the "Gang of Four" (GoF) book, *Design Patterns* (1994). They fall into three groups:
- **Creational:** how objects are made.
- **Structural:** how objects are put together.
- **Behavioural:** how objects talk and split the work.

| # | Problem clue (what you hear) | Pattern | Group | Guide |
|---|---|---|---|---|
| 1 | "Only one X in the whole system" (one parking lot, one config) | Singleton | Creational | [02](02-creational-patterns.md) |
| 2 | "Create an object, but the subclass or input decides which class" | Factory Method | Creational | [02](02-creational-patterns.md) |
| 3 | "Create families of related objects that must match" (light or dark UI kit) | Abstract Factory | Creational | [02](02-creational-patterns.md) |
| 4 | "Many optional fields", "build step by step", "immutable result" | Builder | Creational | [02](02-creational-patterns.md) |
| 5 | "Copy a configured object instead of building from scratch" | Prototype | Creational | [02](02-creational-patterns.md) |
| 6 | "An existing or third-party class has the wrong interface" | Adapter | Structural | [03](03-structural-patterns.md) |
| 7 | "Add features at runtime, in any combination" (coffee add-ons) | Decorator | Structural | [03](03-structural-patterns.md) |
| 8 | "Control access: lazy load, permission check, cache, remote call" | Proxy | Structural | [03](03-structural-patterns.md) |
| 9 | "One simple entry point to a complex subsystem" | Facade | Structural | [03](03-structural-patterns.md) |
| 10 | "Tree or part-whole; treat one item and a group the same" (folders) | Composite | Structural | [03](03-structural-patterns.md) |
| 11 | "Two dimensions vary independently" (message type × channel) | Bridge | Structural | [03](03-structural-patterns.md) |
| 12 | "Millions of similar objects; memory is tight" (chars in an editor) | Flyweight | Structural | [03](03-structural-patterns.md) |
| 13 | "Several algorithms; choose one at runtime" (fee, pricing, matching) | Strategy | Behavioural | [04](04-behavioural-patterns.md) |
| 14 | "When X changes, notify many others" (subscribers, alerts) | Observer | Behavioural | [04](04-behavioural-patterns.md) |
| 15 | "Same steps in the same order; a few steps differ" | Template Method | Behavioural | [04](04-behavioural-patterns.md) |
| 16 | "Pass a request along handlers until one handles it" (approvals, filters) | Chain of Responsibility | Behavioural | [04](04-behavioural-patterns.md) |
| 17 | "Undo/redo", "queue or log requests", "schedule actions" | Command | Behavioural | [04](04-behavioural-patterns.md) |
| 18 | "Behaviour depends on current status; status changes" (vending machine) | State | Behavioural | [04](04-behavioural-patterns.md) |
| 19 | "Walk a collection without exposing its insides" | Iterator | Behavioural | [04](04-behavioural-patterns.md) |
| 20 | "Add new operations over a fixed set of types" (export, tax per node) | Visitor | Behavioural | [04](04-behavioural-patterns.md) |
| 21 | "Many objects talk to each other in a tangle" (chat room, control tower) | Mediator | Behavioural | [04](04-behavioural-patterns.md) |
| 22 | "Save and restore snapshots" (editor undo, game checkpoint) | Memento | Behavioural | [04](04-behavioural-patterns.md) |
| 23 | "Evaluate a small rule language" (`price > 100 AND city = X`) | Interpreter | Behavioural | [04](04-behavioural-patterns.md) |

**Interview questions:**

**Q37. ★ How do you decide which pattern to use in an LLD problem?**
Find what varies, put it behind an interface, then match the clue in the problem to a pattern. Name it and give a one-line reason.
If there is no clue, don't add a pattern; plain classes are fine.

**Q38. (Tricky) Strategy and State have the same class diagram. How do you tell them apart?**
Ask who picks the object. With Strategy, the client chooses an algorithm and it rarely changes.
With State, the state objects switch the context to the next state as events happen. Details in [04](04-behavioural-patterns.md).

**Q39. What are the three groups of GoF patterns?**
Creational (how objects are made), structural (how objects are combined), and behavioural (how objects talk and share work). There are 5, 7 and 11 patterns in them.

---

## All questions (self-test)

| # | Question | Section |
|---|---|---|
| Q1 | ★ What is the difference between a design principle and a design pattern? | 1. Why principles matter in an LLD round |
| Q2 | (Tricky) Is using more patterns better in a machine-coding round? | 1. Why principles matter in an LLD round |
| Q3 | Which SOLID principle do design patterns serve most often? | 2. SOLID at a glance |
| Q4 | ★ What does "one reason to change" mean? | 3. S - Single Responsibility Principle (SRP) |
| Q5 | (Tricky) Does SRP mean each class should have one method? | 3. S - Single Responsibility Principle (SRP) |
| Q6 | (Tricky) Your `ParkingLot` parks cars, computes fees and prints tickets. What do you split out? | 3. S - Single Responsibility Principle (SRP) |
| Q7 | ★ How do you make a class open for extension? | 4. O - Open/Closed Principle (OCP) |
| Q8 | (Tricky) A factory still has a `switch`. Doesn't that break OCP? | 4. O - Open/Closed Principle (OCP) |
| Q9 | (Tricky) Is every `switch` statement an OCP violation? | 4. O - Open/Closed Principle (OCP) |
| Q10 | ★ Explain LSP with an example. | 5. L - Liskov Substitution Principle (LSP) |
| Q11 | ★ (Tricky) A square is a rectangle in maths. Why is `Square extends Rectangle` wrong? | 5. L - Liskov Substitution Principle (LSP) |
| Q12 | (Tricky) Does `List.of()` (or `Collections.unmodifiableList`) break LSP? | 5. L - Liskov Substitution Principle (LSP) |
| Q13 | How do you fix an LSP violation? | 5. L - Liskov Substitution Principle (LSP) |
| Q14 | ISP vs SRP: what is the difference? | 6. I - Interface Segregation Principle (ISP) |
| Q15 | (Tricky) Java 8 default methods let you add methods without breaking implementers. Does that solve ISP? | 6. I - Interface Segregation Principle (ISP) |
| Q16 | How small should an interface be? | 6. I - Interface Segregation Principle (ISP) |
| Q17 | ★ DIP vs Dependency Injection vs IoC? | 7. D - Dependency Inversion Principle (DIP) |
| Q18 | Why prefer constructor injection over field injection (`@Autowired` on a field)? | 7. D - Dependency Inversion Principle (DIP) |
| Q19 | (Tricky) "Inversion" of what, exactly? | 7. D - Dependency Inversion Principle (DIP) |
| Q20 | Should every class have an interface? | 7. D - Dependency Inversion Principle (DIP) |
| Q21 | (Tricky) OCP says design for extension; YAGNI says don't build what you don't need. How do you reconcile them? | 8. DRY, KISS, YAGNI |
| Q22 | (Tricky) Two methods share the same 5 lines. Must you merge them because of DRY? | 8. DRY, KISS, YAGNI |
| Q23 | Give a KISS violation that is common in machine-coding rounds. | 8. DRY, KISS, YAGNI |
| Q24 | ★ Why prefer composition over inheritance? | 9. Composition over inheritance |
| Q25 | ★ (Tricky) What is the fragile base class problem? Give an example. | 9. Composition over inheritance |
| Q26 | When is inheritance the right choice? | 9. Composition over inheritance |
| Q27 | Why doesn't Java allow a class to extend two classes? Do default methods change that? | 9. Composition over inheritance |
| Q28 | ★ What do low coupling and high cohesion mean, and why do you want both? | 10. Coupling and cohesion |
| Q29 | What is wrong with a boolean parameter like `render(doc, true)`? | 10. Coupling and cohesion |
| Q30 | What is the Law of Demeter? | 10. Coupling and cohesion |
| Q31 | ★ Interface vs abstract class in modern Java: when do you use which? | 11. Programming to interfaces |
| Q32 | Should a method return `ArrayList<T>` or `List<T>`? Take `ArrayList<T>` or `Collection<T>` as a parameter? | 11. Programming to interfaces |
| Q33 | (Tricky) What is a sealed interface (Java 17), and when does it help in LLD? | 11. Programming to interfaces |
| Q34 | ★ Aggregation vs composition: what is the difference, and how does it show in Java? | 12. UML class diagram cheat sheet |
| Q35 | Association vs dependency? | 12. UML class diagram cheat sheet |
| Q36 | How much UML should you draw in a 90-minute machine-coding round? | 12. UML class diagram cheat sheet |
| Q37 | ★ How do you decide which pattern to use in an LLD problem? | 13. How to pick a pattern |
| Q38 | (Tricky) Strategy and State have the same class diagram. How do you tell them apart? | 13. How to pick a pattern |
| Q39 | What are the three groups of GoF patterns? | 13. How to pick a pattern |
