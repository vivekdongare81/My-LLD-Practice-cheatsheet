# 05 · Anti-Patterns, Architecture and the Machine-Coding Round

What to avoid, how to lay out the code, how to keep it thread-safe, and how to run a 90-minute machine-coding round from the first question to the last follow-up.

## What's in this file
1. [Anti-patterns](#1-anti-patterns)
2. [Code smells and their refactorings](#2-code-smells-and-their-refactorings)
3. [Layered vs hexagonal vs clean architecture](#3-layered-vs-hexagonal-vs-clean-architecture)
4. [Package by layer vs package by feature](#4-package-by-layer-vs-package-by-feature)
5. [Thread safety in LLD answers](#5-thread-safety-in-lld-answers)
6. [The 90-minute machine-coding round](#6-the-90-minute-machine-coding-round)
7. [What interviewers score](#7-what-interviewers-score)
8. [The 10 most common mistakes](#8-the-10-most-common-mistakes)
9. [The follow-ups they ask](#9-the-follow-ups-they-ask)
10. [Map: the systems in this repo and their patterns](#10-map-the-systems-in-this-repo-and-their-patterns)
11. [All questions (self-test)](#all-questions-self-test)

## The big picture
- Files [01](01-principles-solid-and-uml.md) to [04](04-behavioural-patterns.md) give you the tools. This file is about using them well, under time pressure, in front of an interviewer.
- An **anti-pattern** is a common "solution" that causes more harm than good. A **code smell** is a surface sign that the code needs a refactoring (a change in structure that keeps behaviour the same).
- Architecture is the same set of ideas one level up: keep business rules away from the web layer, the database and the framework.
- In a machine-coding round, a clean core flow that runs beats a half-built "complete" system that doesn't.
- The most common SDE-2 follow-up is "make it thread-safe". Know the check-then-act race and three ways to fix it.
- Section 10 maps every system in this repo to the patterns it uses, so you can revise patterns through code you wrote.

---

## 1. Anti-patterns

| Anti-pattern | What it looks like | Why it hurts | Fix |
|---|---|---|---|
| **God class** | One `BookingSystem` with 2,000 lines: users, seats, payments, emails | Every change touches it; hard to test and to read | Split by responsibility (single responsibility principle, SRP); keep a thin facade on top |
| **Anemic domain model** | Entities are only fields + getters/setters; every rule lives in services | Anyone can put an object in an invalid state (`setStatus(SHIPPED)` on a cancelled order) | Move rules about an object's own data into the object (`order.cancel()`) |
| **Service locator** | `ServiceLocator.get(PaymentGateway.class)` inside methods | Dependencies are hidden; tests must set up a global registry | Constructor injection (dependency injection, DI) |
| **Singleton abuse** | `XService.getInstance()` called from everywhere | Global mutable state; tests share state; you can never have two | Create one instance at startup and pass it in (DI). See [02](02-creational-patterns.md) |
| **Golden hammer** | One favourite tool for every problem ("everything is a strategy", "Kafka for everything") | The tool doesn't fit; extra complexity | Start from the problem's clue, then pick (the clue table in [01](01-principles-solid-and-uml.md)) |
| **Premature abstraction** | Interfaces with one implementation "just in case"; a factory for one class | More code, more jumps, no benefit yet (breaks YAGNI, "you aren't gonna need it") | Add the abstraction when the second case arrives, except at real seams (payment, clock, I/O) |

**Anemic vs rich model:**
```java
// Anemic: the rule lives in a service, and any caller can skip it
order.setStatus(OrderStatus.CANCELLED);           // even if already SHIPPED

// Rich: the object protects its own rule
public void cancel() {
  if (status == OrderStatus.SHIPPED) {
    throw new IllegalStateException("Order " + id + " is already shipped");
  }
  status = OrderStatus.CANCELLED;
}
```

**Service locator vs dependency injection:**
```java
// Service locator: the dependency is hidden inside the method
class CheckoutService {
  void pay(Order order) {
    PaymentGateway gateway = ServiceLocator.get(PaymentGateway.class);
    gateway.charge(order.total());
  }
}

// DI: the dependency is visible in the constructor; a test passes a fake
class CheckoutService {
  private final PaymentGateway gateway;
  CheckoutService(PaymentGateway gateway) { this.gateway = gateway; }
}
```

**In this repo:**
- Most systems use a `getInstance()` singleton for the main service (for example [parking_lot](../src/main/java/com/lld/parking_lot/), [hotel_management](../src/main/java/com/lld/hotel_management/)). That is fine for a console demo. In an interview, add: "in production this is a Spring singleton bean, injected by constructor".
- The newer systems ([rate_limiter](../src/main/java/com/lld/rate_limiter/), [key_value_store](../src/main/java/com/lld/key_value_store/), [notification_system](../src/main/java/com/lld/notification_system/)) pass dependencies in through constructors and builders instead.

**Interview questions:**

**Q1. ★ What is a god class, and how do you break one up?**
- One class that knows and does too much: many fields, many unrelated methods, imported everywhere.
- List its jobs, move each job into its own class (`SeatService`, `PaymentService`, `Notifier`), and keep the old class as a thin facade that delegates.

**Q2. (Tricky) Is an anemic domain model always wrong? Most Spring apps have one.**
- For simple CRUD (create, read, update, delete) apps it is fine: there are few rules to protect.
- It becomes a problem when there are real rules (state changes, limits). Then the rules get copied across services and someone forgets one.

**Q3. (Tricky) A service locator and DI both give you the dependency. Why is DI preferred?**
- With DI, the constructor shows every dependency, and a test simply passes a fake.
- With a locator, dependencies are hidden in method bodies, and a missing one fails only at runtime.

**Q4. ★ Why is singleton called an anti-pattern? Your repo uses `getInstance()` everywhere.**
- The GoF singleton is global mutable state: hidden dependencies, shared state between tests, and no way to have two (for example, one per tenant).
- Defend it as a demo shortcut. In production, let the container keep one instance (Spring's default singleton scope) and inject it.

**Q5. (Tricky) When is an interface with only one implementation not premature abstraction?**
- At a real seam: an external system (payment gateway, email, clock) that tests must fake, or a boundary another team codes against.
- Also when the interviewer has already said "we will add more types later".

**Q6. How does the golden hammer show up in a machine-coding round?**
- Forcing patterns to look smart: a factory for one class, a singleton for every service, an observer with one listener.
- Each pattern you use should answer a clue in the problem. Say the clue out loud.

---

## 2. Code smells and their refactorings

A **code smell** is not a bug. It is a hint that the design will hurt the next change. Each smell has a standard **refactoring** (a named, safe change to structure).

| Smell | How you spot it | Refactoring | Often leads to |
|---|---|---|---|
| **Long method** | Scrolls past one screen; comments split it into "steps" | Extract method: one well-named method per step | Template method, if several flows share the steps |
| **Feature envy** | A method uses another object's getters more than its own fields | Move method: put the logic where the data is | A richer domain model |
| **Shotgun surgery** | One small change ("add a payment type") edits 6 classes | Move the scattered logic into one place | Strategy + a registry |
| **Primitive obsession** | `String email`, `double amount`, `int status` everywhere | Replace with a value object or enum (`Email`, `Money`, `OrderStatus`) | Records with validation |
| **Switch on type** | The same `switch (type)` in several methods | Replace conditional with polymorphism | Strategy or state |

Also worth knowing: **long parameter list** (fix: a parameter object or a builder), **divergent change** (one class changes for many unrelated reasons; the opposite of shotgun surgery; fix: split it), **data clumps** (the same 3 fields always travel together; fix: make them a class).

**Switch on type → polymorphism:**
```java
// Before: every new vehicle type edits this switch, and every switch like it
double fee(Vehicle v, long hours) {
  switch (v.getType()) {
    case CAR:   return hours * 20;
    case BIKE:  return hours * 10;
    case TRUCK: return hours * 50;
    default:    throw new IllegalArgumentException("Unknown type " + v.getType());
  }
}

// After (types differ only in data): the enum carries its own rate
enum VehicleType {
  CAR(20), BIKE(10), TRUCK(50);
  private final double ratePerHour;
  VehicleType(double ratePerHour) { this.ratePerHour = ratePerHour; }
  double fee(long hours) { return hours * ratePerHour; }
}
// If types differ in logic, not just data: one FeeStrategy class per rule (see 04)
```

**Primitive obsession → value object:**
```java
// Before: easy to swap arguments, mix currencies, or pass a negative amount
void transfer(String fromAccount, String toAccount, double amount, String currency)

// After: the type itself refuses bad values
record Money(BigDecimal amount, Currency currency) {
  Money {
    if (amount.signum() < 0) throw new IllegalArgumentException("Negative amount");
  }
  Money plus(Money other) {
    if (!currency.equals(other.currency)) throw new IllegalArgumentException("Currency mismatch");
    return new Money(amount.add(other.amount), currency);
  }
}
void transfer(AccountId from, AccountId to, Money amount)
```

**Feature envy → move method:**
```java
// Before: the service digs into the order's insides
double total = 0;
for (OrderItem item : order.getItems()) total += item.getPrice() * item.getQuantity();

// After: the order computes its own total
double total = order.total();
```

**In this repo:**
- [splitwise](../src/main/java/com/lld/splitwise/) replaced a switch on split type with `SplitStrategy` classes picked by `SplitStrategyFactory`. The switch now lives in one factory only.
- [online_shopping_system](../src/main/java/com/lld/online_shopping_system/) computes discounts through `Discount` objects instead of an if-else per offer type.

**Interview questions:**

**Q7. ★ Name five code smells and the fix for each.**
- Long method → extract method. Feature envy → move method. Shotgun surgery → gather the logic in one place.
- Primitive obsession → value objects. Switch on type → polymorphism (strategy or state).

**Q8. (Tricky) You replaced every switch with polymorphism. Is a switch ever fine?**
- Yes. One switch in a factory, at the edge where a string or enum becomes an object, is fine.
- The smell is the **same** switch repeated in many places, so each new type means many edits.

**Q9. (Tricky) Why not use `double` for money?**
- `double` is binary floating point: `0.1 + 0.2` gives `0.30000000000000004`, and errors pile up over many sums.
- Use `BigDecimal` with a fixed scale and `RoundingMode`, or store whole paise/cents in a `long`.

**Q10. Shotgun surgery vs divergent change?**
- Shotgun surgery: one change forces edits in many classes. Divergent change: one class changes for many unrelated reasons.
- Opposite problems, same root cause: responsibilities are split along the wrong lines.

**Q11. If you keep moving logic into entities, won't they become god classes?**
- Move only logic about the object's **own** data (`order.total()`, `order.cancel()`).
- Flows that span several objects (place an order: stock, payment, notification) stay in a service.

---

## 3. Layered vs hexagonal vs clean architecture

All three answer one question: **which code is allowed to know about which other code?**

**Layered (n-tier):** each layer calls only the layer below it.
```text
Controller   (HTTP in, JSON out)
    |
    v
Service      (business rules, transactions)
    |
    v
Repository   (SQL / JPA)
    |
    v
Database
```
- Simple and familiar. The weak spot: business code depends on the data layer, so database types (JPA entities) leak upward.

**Hexagonal (ports and adapters):** the business core sits in the middle and owns its interfaces.
```text
   [REST controller]    [CLI]    [queue consumer]     driving adapters (in)
           \              |            /
            v             v           v
   +------ inbound port: PlaceOrderUseCase ------+
   |                                             |
   |   domain + application core                 |
   |   (Order, rules; no Spring, no SQL here)    |
   |                                             |
   +-- outbound ports: OrderRepository, ---------+
          PaymentGateway, Clock
            ^                    ^
            |                    |
   [JPA repository]     [payment provider client]  driven adapters (out)
```
- **Port** = an interface the core defines, in the core's own words. **Adapter** = an outside class that plugs into a port (a REST controller calls in; a JPA class implements the repository port).
- The database becomes a plugin. Tests replace it with an in-memory adapter.

**Clean architecture:** the same idea drawn as rings, with one rule.
```text
+------------------------------------------------------+
| Frameworks and drivers: web, DB, UI, queues          |
|  +------------------------------------------------+  |
|  | Interface adapters: controllers, gateways      |  |
|  |  +------------------------------------------+  |  |
|  |  | Use cases: PlaceOrder, CancelOrder       |  |  |
|  |  |  +------------------------------------+  |  |  |
|  |  |  | Entities: Order, Money, rules      |  |  |  |
|  |  |  +------------------------------------+  |  |  |
|  |  +------------------------------------------+  |  |
|  +------------------------------------------------+  |
+------------------------------------------------------+
Dependency rule: source code points inward only.
```

| | Layered | Hexagonal | Clean |
|---|---|---|---|
| Shape | A stack | A core with ports and adapters | Rings |
| Dependency direction | Top to bottom; the service depends on data code | Adapters depend on the core | Outer rings depend on inner rings only |
| Who owns the repository interface | The data layer | The core (an outbound port) | The use-case ring |
| Test the rules without a DB | Harder | Easy: fake adapters | Easy |
| Cost | Lowest | More interfaces and mapping | Most layers and mapping |
| Good for | CRUD apps, small services | Services with real rules and several inputs/outputs | Large, long-lived systems |

**A port and two adapters:**
```java
// core: no framework imports
public interface PaymentGateway {                    // outbound port
  PaymentResult charge(String orderId, Money amount);
}

public class PlaceOrderService implements PlaceOrderUseCase {   // inbound port
  private final OrderRepository orders;
  private final PaymentGateway payments;
  public PlaceOrderService(OrderRepository orders, PaymentGateway payments) {
    this.orders = orders;
    this.payments = payments;
  }
  // placeOrder(...) uses only the ports
}

// outside the core
class ProviderPaymentAdapter implements PaymentGateway { /* calls the provider API */ }
class FakePaymentGateway implements PaymentGateway { /* for tests: always succeeds */ }
```
- This is the dependency inversion principle (the D in SOLID, see [01](01-principles-solid-and-uml.md)) applied to a whole application.

**In this repo:**
- [rate_limiter](../src/main/java/com/lld/rate_limiter/) and [key_value_store](../src/main/java/com/lld/key_value_store/): `TimeSource` is a port for the clock, with `SystemTimeSource` for real use and `ManualTimeSource` for tests. That is hexagonal thinking at small scale.
- [task_scheduler](../src/main/java/com/lld/task_scheduler/) still calls `System.currentTimeMillis()` directly. Passing a `TimeSource` in would make its timing testable the same way.
- For a machine-coding round, a light version is enough: `model/`, `service/`, strategy interfaces, and a repository interface with an in-memory implementation.

**Interview questions:**

**Q12. ★ Layered vs hexagonal: what is the key difference?**
- The direction of dependencies. In layered, business code depends on the data layer.
- In hexagonal, the core defines interfaces (ports) and the outside implements them, so the database and web are plugins.

**Q13. (Tricky) My layered service already calls a `Repository` interface. Isn't that hexagonal?**
- Not yet. Check who owns the interface and what it speaks. If it lives in the data package and returns JPA entities, the core still depends on persistence.
- In hexagonal, the port lives in the core and uses domain types only.

**Q14. What is the dependency rule in clean architecture?**
- Source code dependencies point only inward. Entities know nothing about use cases; use cases know nothing about controllers or the database.
- Data crosses a boundary as plain objects the inner ring defines.

**Q15. Would you use hexagonal architecture for a small CRUD admin service?**
- Usually not. The extra ports and mapping cost more than they save when there are few rules. Layered is fine.
- Use it when rules are rich, or when there are several ways in (REST, queue, batch) and out (DB, other services).

**Q16. How does hexagonal architecture make testing easier?**
- The core runs with in-memory adapters and a fake clock: no Spring context, no database, fast tests.
- The adapters get a few separate integration tests of their own.

---

## 4. Package by layer vs package by feature

```text
Package by layer                   Package by feature
com.shop                           com.shop
|-- controller                     |-- order
|   |-- OrderController            |   |-- OrderController
|   `-- PaymentController          |   |-- OrderService
|-- service                        |   |-- OrderRepository
|   |-- OrderService               |   `-- Order
|   `-- PaymentService             |-- payment
|-- repository                     |   |-- PaymentController
|   |-- OrderRepository            |   |-- PaymentService
|   `-- PaymentRepository          |   |-- PaymentStrategy
`-- model                          |   `-- UpiPayment
    |-- Order                      `-- shared
    `-- Payment                        `-- Money
```

| | By layer | By feature |
|---|---|---|
| Find all code for "orders" | Open 4 folders | Open 1 folder |
| One feature change touches | Many packages | Mostly one package |
| Package-private access | Almost useless: every class must be `public` so other layers can call it | Useful: only the feature's entry point is `public` |
| Team ownership | Teams share every package | One team owns one feature |
| Split into a separate service later | Hard: the feature is spread out | Easier: move one folder |
| Familiar to newcomers | Very | Quite, once they see it |

- A common middle ground: feature first, then layers inside each feature (`order/api`, `order/domain`, `order/infra`).

**In this repo:**
- The repo itself is package by feature: one package per system (`com.lld.parking_lot`, `com.lld.rate_limiter`).
- Inside a system, sub-packages follow sub-features: [parking_lot](../src/main/java/com/lld/parking_lot/) `fee/` and `vehicle/`, [rate_limiter](../src/main/java/com/lld/rate_limiter/) `algorithm/`, `clock/`, `config/`, [notification_system](../src/main/java/com/lld/notification_system/) `channel/` and `event/`.

**Interview questions:**

**Q17. ★ Package by layer or by feature: which do you prefer, and why?**
- By feature for anything beyond a tiny app: a change stays in one folder, and package-private hides the internals.
- By layer is fine for small CRUD services, and many teams know it well.

**Q18. How does package by feature let you use package-private access?**
- Inside `order/`, the repository and helpers can drop `public`. Only `OrderService` (the entry point) is visible outside.
- By layer, the controller package must call the service package, so everything ends up `public` and nothing is hidden.

**Q19. How would you lay out packages in a 90-minute machine-coding round?**
- One root package for the problem, then `model/` (entities, enums), `service/`, `strategy/` (or one folder per variation point such as `payment/`, `pricing/`), `exception/`, and a `Main`/`App` driver.
- Keep it flat and fast. The goal is that the interviewer finds each class in one look.

---

## 5. Thread safety in LLD answers

**First, find the shared mutable state.** Thread safety is only needed where two threads can change the same data: a seat, a balance, a counter, a map of bookings. Everything else can stay plain.

**The one race to know: check-then-act.** A **race condition** is a bug where the result depends on which thread runs first.
```java
// BROKEN: two threads both see AVAILABLE, then both book the same seat
if (seat.getStatus() == SeatStatus.AVAILABLE) {   // check
  seat.setStatus(SeatStatus.BOOKED);              // act
  bookings.add(new Booking(user, seat));
}
```
- The check and the act must happen as **one atomic step** (no other thread can run in between). Every fix below does that in a different way.

**The toolbox:**

| Tool | Use it when | Watch out for |
|---|---|---|
| **Immutable objects** (final fields, no setters, records, `List.copyOf`) | Data that is shared but never changes: config, `Money`, events | Nothing to lock, so prefer this first |
| **`synchronized`** | A short critical section on one object | Can't time out, can't be interrupted while waiting |
| **`ReentrantLock`** | You need `tryLock(timeout)`, fairness, or several conditions | Always `unlock()` in `finally` |
| **`ReadWriteLock`** | Many reads, few writes, and reads change nothing | Useless if a "read" changes state (an LRU `get` reorders the list) |
| **`AtomicInteger` / `AtomicReference`** | One variable: a counter, an id, a status move with `compareAndSet` | Covers one variable only |
| **`ConcurrentHashMap`** | A shared map; use `computeIfAbsent`, `merge`, `putIfAbsent` | A `get` followed by a `put` is still two steps |
| **`CopyOnWriteArrayList`** | Listener lists: read often, changed rarely | Every write copies the whole list |
| **`BlockingQueue` + `ExecutorService`** | Producer-consumer: one side adds work, workers take it | Bound the queue, or memory grows without limit |
| **`volatile`** | One flag or reference that other threads must see at once | Gives visibility only; `count++` is still not atomic |

**`synchronized` vs `ReentrantLock`:**
```java
// synchronized: simple, the lock is released automatically
public synchronized boolean tryHold(String bookingId) { ... }

// ReentrantLock: can give up instead of waiting forever
private final ReentrantLock lock = new ReentrantLock();
public boolean tryBook(String seatId) throws InterruptedException {
  if (!lock.tryLock(200, TimeUnit.MILLISECONDS)) {
    return false;                                 // busy: tell the user to retry
  }
  try {
    // check and act here
    return true;
  } finally {
    lock.unlock();                                // always, even on exceptions
  }
}
```

**`ConcurrentHashMap`: one atomic step per key:**
```java
// BROKEN: two threads can both read null and both put 1
Integer count = hits.get(user);
hits.put(user, count == null ? 1 : count + 1);

// FIXED
hits.merge(user, 1, Integer::sum);
limiters.computeIfAbsent(clientId, id -> new TokenBucketLimiter(config, clock));
```

**Seat and slot booking: five options, from simple to distributed:**

| Option | How | Trade-off | In this repo |
|---|---|---|---|
| 1. One global lock | `synchronized (lock)` around the whole booking | Correct and simple, but every show waits on every other | [concert_ticket_booking_system](../src/main/java/com/lld/concert_ticket_booking_system/) |
| 2. Lock per seat, fixed order | Lock seats in sorted id order; on failure release what you hold | More parallel; sorting avoids deadlock and two users each grabbing half | [movie_ticket_booking_system](../src/main/java/com/lld/movie_ticket_booking_system/) |
| 3. Compare-and-set per seat | `status.compareAndSet(AVAILABLE, HELD)` | No blocking; one variable per seat | [task_scheduler](../src/main/java/com/lld/task_scheduler/) does this for task status |
| 4. Hold with expiry | Seat is `HELD` for N minutes during payment, then `BOOKED` or released | Stops a slow payer from blocking a seat forever | [movie_ticket_booking_system](../src/main/java/com/lld/movie_ticket_booking_system/) `holdTimeout` |
| 5. Database | Optimistic: version column. Pessimistic: `SELECT ... FOR UPDATE`. Plus a unique key on (show, seat) | Works across many servers | Not in a console demo; say it in the follow-up |

```java
// Option 2 (simplified from movie_ticket_booking_system): all-or-nothing hold
List<Seat> seats = seatIds.stream().sorted().map(show::getSeat).toList();
List<Seat> held = new ArrayList<>();
for (Seat seat : seats) {
  if (!seat.tryHold(bookingId, expiresAt)) {      // synchronized on the seat
    held.forEach(s -> s.release(bookingId));      // roll back the partial hold
    throw new SeatNotAvailableException("Seat " + seat.getId() + " is not available");
  }
  held.add(seat);
}

// Option 5, optimistic: zero rows updated means another user won
// UPDATE seat SET status = 'HELD', version = version + 1
//  WHERE id = ? AND status = 'AVAILABLE' AND version = ?
```

**Deadlock** = two threads each hold a lock the other needs, so both wait forever. Avoid it by taking locks in one global order, using `tryLock` with a timeout, or holding one lock at a time.

**In this repo:**
- [key_value_store](../src/main/java/com/lld/key_value_store/): one `ReentrantLock` guards the map and the eviction policy together. Its comment explains why a read-write lock would not help: every `get` changes the LRU order.
- [rate_limiter](../src/main/java/com/lld/rate_limiter/): `computeIfAbsent` builds one limiter per client, and each limiter's `tryAcquire()` is `synchronized`, so the lock is per client, not global.
- [pub_hub](../src/main/java/com/lld/pub_hub/) and [task_scheduler](../src/main/java/com/lld/task_scheduler/): producer-consumer with executors and blocking queues. [elevator](../src/main/java/com/lld/elevator/) does it by hand with `wait()`/`notifyAll()`.

**Interview questions:**

**Q20. ★ Two users click "book" on the same seat at the same moment. How do you stop a double booking?**
- The check ("is it free?") and the act ("mark it held") must be one atomic step: a lock on the seat, or `compareAndSet(AVAILABLE, HELD)`.
- For several seats, take them in sorted order and roll back on failure. Across servers, use the database: a conditional `UPDATE` or a unique key on (show, seat).

**Q21. ★ (Tricky) `synchronized` vs `ReentrantLock`: when do you pick the lock class?**
- `synchronized` is simpler and is released automatically. It is the default choice.
- Pick `ReentrantLock` for `tryLock` with a timeout, a fair queue, several wait conditions, or a lock taken in one method and released in another.

**Q22. (Tricky) `ConcurrentHashMap` is thread-safe. So is `if (!map.containsKey(k)) map.put(k, v)` safe?**
- No. Each call is safe alone, but two threads can both pass the check before either puts.
- Use `putIfAbsent` or `computeIfAbsent`, which do the check and the put as one step.

**Q23. Why are immutable objects thread-safe, and how do you write one?**
- No thread can change them, so there is nothing to race on and nothing to lock.
- Make the class `final`, fields `private final`, no setters, and copy mutable inputs and outputs (`List.copyOf`). A `record` with immutable fields does most of this.

**Q24. (Tricky) Why didn't [key_value_store](../src/main/java/com/lld/key_value_store/) use a `ReadWriteLock`, when most calls are reads?**
- In an LRU cache, every `get` moves the key to the front of the list, so every read is also a write.
- A read lock would let two "reads" change the list at once. One plain lock is correct and simpler.

**Q25. (Tricky) `volatile` vs `AtomicInteger`?**
- `volatile` makes a write visible to other threads at once, but `count++` (read, add, write) can still lose updates.
- `AtomicInteger.incrementAndGet()` does the whole read-add-write atomically using compare-and-set.

**Q26. How do you avoid deadlock when one booking locks several seats?**
- Always lock in the same order (sorted seat ids), so no two threads wait on each other in a circle.
- Or use `tryLock` with a timeout and retry, or non-blocking compare-and-set with rollback.

**Q27. ★ Optimistic vs pessimistic locking in the database?**
- Optimistic: read a version number, and update only if it hasn't changed; on conflict, retry or fail. Best when conflicts are rare.
- Pessimistic: `SELECT ... FOR UPDATE` locks the row until commit. Best when conflicts are common (a hot seat at a big release), but other users wait.

---

## 6. The 90-minute machine-coding round

A **machine-coding round** asks you to build a small working system (parking lot, splitwise, rate limiter) in about 90 minutes, then extend it while the interviewer watches. The order is always: **clarify → entities → relationships → interfaces → code the core flow → extend.**

**The plan, minute by minute:**

| Minutes | Step | What you do | You should have |
|---|---|---|---|
| 0–10 | Clarify | Ask about actors, the 3–4 core use cases, what is out of scope, input/output (console? tests?), concurrency, and what will change later | A written list: must-have, nice-to-have, out of scope |
| 10–20 | Entities and relationships | Nouns become classes, verbs become methods, statuses become enums. Mark has-a / is-a and counts (one show has many seats) | A text class diagram (see [01](01-principles-solid-and-uml.md) for UML) |
| 20–25 | Interfaces and patterns | Find the **variation points** (the parts that will change): payment, pricing, matching → strategy; lifecycle → state; "notify" → observer; creating many types → factory | 2–4 interfaces named |
| 25–70 | Code the core flow | Enums and models → interfaces → one implementation each → the service → a `main` that runs the happy path. Run it early and often | A happy path that runs end to end |
| 70–80 | Harden | Validation, custom exceptions, invalid state changes, thread safety at the shared state | Failure cases printed in `main` |
| 80–90 | Demo and extend | Run it, walk through the output, show where a new type would plug in, list what you'd do with more time | A calm walkthrough |

**Step 1: Clarify (example: parking lot)**
- "How many floors and spot types? Can a bike use a car spot?"
- "How is the fee calculated: hourly, flat, by vehicle type? Will that change?" (a strategy clue)
- "Is this one gate or many gates at once?" (a concurrency clue)
- "Do you want a console `main`, or tests, or both? Any storage, or in memory?"
- Write the agreed scope at the top of your file as a comment. It protects you when time runs short.

**Step 2: Entities and relationships**
- Nouns: `ParkingLot`, `Level`, `Spot`, `Vehicle`, `Ticket`. Statuses: `SpotType`, `TicketStatus` as enums.
- Relationships: lot has levels (composition), level has spots, ticket refers to a spot and a vehicle (association).
- Keep each class to one job. If you can't name it without "and", split it.

**Step 3: Interfaces at the variation points**
- `FeeStrategy` (fee rules change), `SpotAssignmentStrategy` (nearest, by type), maybe a `VehicleFactory`.
- Don't add interfaces for parts that won't change. Say why you skipped them.

**Step 4: Code the core flow, in this order**
```java
// 1. enums and models (fields, constructor, getters; no setters for state)
enum SpotType { BIKE, CAR, TRUCK }
record Ticket(String id, String spotId, String plate, long entryMillis) {}

// 2. interfaces at the variation points
interface FeeStrategy { double fee(Ticket ticket, long exitMillis); }

// 3. one implementation each
class HourlyFee implements FeeStrategy { /* ceil(hours) * rate */ }

// 4. the service that runs the flow; dependencies come in through the constructor
class ParkingService {
  ParkingService(List<Level> levels, FeeStrategy fee, Clock clock) { ... }
  Ticket park(Vehicle v) { ... }        // find spot -> occupy -> issue ticket
  double exit(String ticketId) { ... }  // free spot -> compute fee
}

// 5. main: the happy path first, then one or two failure cases
```

**Step 5: Extend**
- When the interviewer adds a requirement, say which class changes and which don't, then code it. That is the moment that shows your design works.

**Interview questions:**

**Q28. ★ What do you do in the first 10 minutes?**
- Ask questions, not code: actors, 3–4 core use cases, out of scope, concurrency, input/output, what will change later.
- Write the agreed scope down. Then sketch entities.

**Q29. ★ (Tricky) It is minute 60, your core flow doesn't run yet, and the interviewer asks for a new feature. What do you do?**
- Say how you would add it (which class, which interface) in two sentences, then ask to finish the core flow first.
- A running core plus a clear extension plan scores better than two half-done features.

**Q30. Should you write unit tests in a machine-coding round?**
- At least a `main` that runs the happy path and the main failure cases. If JUnit is set up, a few tests on the core rule (fee, double booking) score extra.
- Either way, be ready to say how you would test it (section 9).

**Q31. Should you use Spring or a real database in the round?**
- Usually no. Use in-memory maps behind a repository interface, and say that a database adapter would plug into the same interface.
- Use a framework only if the interviewer asks for it; setting it up eats your time.

---

## 7. What interviewers score

| Area | What they look for | How to show it |
|---|---|---|
| Working code | It runs; the core flow works end to end | Run `main` early and often; demo at the end |
| Object design | Small classes with one job; private fields; behaviour next to its data | No god class; no public setters for status |
| Extensibility | A new type is a new class, not edits everywhere (open/closed principle) | Point to the interface and say "a new X goes here" |
| Right patterns | Each pattern answers a clue in the problem, and you can name the trade-off | "Fee rules change, so fee is a strategy" |
| Readability | Domain names, consistent style, short methods | `assignSpot()`, not `doWork()`; no one-letter names |
| Edge cases and errors | Invalid input and invalid state are rejected clearly | Custom exceptions such as `SpotNotAvailableException` |
| Concurrency | Shared mutable state is found and protected | Name the race, then the fix (section 5) |
| Testability | Dependencies injected; time and randomness passed in | Constructor injection; a `Clock` or `TimeSource` |
| Communication | Thinks aloud, asks before assuming, explains choices | Short summaries after each step |
| Time management | Core first, extras later | The minute plan in section 6 |

**Interview questions:**

**Q32. What separates an SDE-2 answer from an SDE-1 answer in machine coding?**
- SDE-1: working code with sensible classes.
- SDE-2: also names trade-offs, spots concurrency and extension points before being asked, keeps the code testable, and leads the discussion.

**Q33. Does using more design patterns get you a better score?**
- No. Patterns with no clue behind them are the golden hammer (section 1) and add noise.
- Use the few the problem calls for, and say why each one is there.

---

## 8. The 10 most common mistakes

| # | Mistake | Do this instead |
|---|---|---|
| 1 | Coding before clarifying, then building the wrong thing | Spend the first 10 minutes on questions and scope |
| 2 | Many features, none of them working | One core flow end to end, then extend |
| 3 | A god class: everything in `ParkingLotSystem` or `main` | One job per class; a thin service on top |
| 4 | Public fields or setters for everything; state changes with no rules | Private fields; methods that enforce rules (`ticket.close()`) |
| 5 | The same `switch (type)` in many places | Polymorphism: strategy or state |
| 6 | Forcing patterns: a singleton for every service, a factory for one class | Use a pattern only for a clue you can name |
| 7 | Ignoring shared state: check-then-act on seats or balances | Atomic check-and-act (section 5) |
| 8 | Weak error handling: returning `null`, printing errors, swallowing exceptions | Custom exceptions or a result type; fail loudly |
| 9 | Hard-wired dependencies: `new` inside methods, static calls, `System.currentTimeMillis()` | Constructor injection; pass in a `Clock` or `TimeSource` |
| 10 | Coding in silence, then running out of time with no demo | Think aloud; demo something working at the end |

- Two more that cost points: `double` for money (section 2), and returning your internal `List` so callers can change it (return `List.copyOf(...)` or an unmodifiable view).

**Interview questions:**

**Q34. (Tricky) Why is calling `System.currentTimeMillis()` inside your rate limiter a mistake?**
- A test can't control time, so testing "allowed again after 1 second" needs a real sleep and becomes slow and flaky.
- Pass in a clock (`java.time.Clock` or your own `TimeSource`). [rate_limiter](../src/main/java/com/lld/rate_limiter/) uses `ManualTimeSource` to move time forward in its demo.

**Q35. Why is returning `null` for "not found" a problem, and what do you use instead?**
- Every caller must remember to check, and one that forgets throws `NullPointerException` far from the real cause.
- Return `Optional<T>` for "maybe absent", or throw a clear exception (`BookingNotFoundException`) when absence is an error.

---

## 9. The follow-ups they ask

After the core flow runs, the interviewer changes the requirements. Your design is judged by how little has to change.

| Follow-up | Pattern or tool | One-line answer | Example in this repo |
|---|---|---|---|
| "Add a new payment type" | Strategy + registry/factory | New class, one registry entry; checkout unchanged | [movie_ticket_booking_system](../src/main/java/com/lld/movie_ticket_booking_system/) `PaymentStrategy` |
| "Add a new vehicle / item / split type" | Factory + polymorphism | New subclass; the factory learns one new case | [splitwise](../src/main/java/com/lld/splitwise/) `SplitStrategyFactory` |
| "Make it thread-safe" | Section 5 | Find the shared state; make check-and-act atomic per key | [rate_limiter](../src/main/java/com/lld/rate_limiter/), [key_value_store](../src/main/java/com/lld/key_value_store/) |
| "How would you test this?" | DI + fakes | Unit-test rules alone; fake clock and gateway; a race test | See below |
| "Notify users when X happens" | Observer / event bus | Publish an event; listeners subscribe; send async | [notification_system](../src/main/java/com/lld/notification_system/) |
| "Add undo" | Command or memento | Commands on a stack, or snapshots | [04](04-behavioural-patterns.md) sections 5 and 10 |
| "Store it in a database" | Repository port | Swap the in-memory adapter for a JPA one | Section 3 |
| "Payment failed or timed out" | Hold with expiry, retries, compensation | Release the hold; retry with backoff; refund if needed | [task_scheduler](../src/main/java/com/lld/task_scheduler/) `RetryPolicy` |
| "Run it on five servers" | Database or distributed lock | In-memory locks don't cross JVMs | See Q38 |
| "Limit requests per user" | Strategy per algorithm | Token bucket per client key | [rate_limiter](../src/main/java/com/lld/rate_limiter/) |

**"Add a new payment type":**
```java
// the only new code: one class and one registry line
class PayLaterPayment implements PaymentStrategy {
  public boolean pay(String bookingId, double amount) { /* call the pay-later provider */ }
}
registry.put(PaymentType.PAY_LATER, new PayLaterPayment());
// Checkout, BookingService and every other payment class stay unchanged
```

**"How would you test this?":**
- **Unit tests** for each rule alone: every strategy, the state transitions, `Money` math. These are pure and fast.
- **Service tests** with fakes: in-memory repository, a fake payment gateway that can be told to fail, a manual clock.
- **A race test** for the shared state: many threads, one seat, exactly one winner.
```java
@Test
void onlyOneUserGetsTheSeat() throws Exception {
  BookingService service = new BookingService(new InMemorySeatRepository(), new FakePaymentGateway());
  int users = 50;
  ExecutorService pool = Executors.newFixedThreadPool(users);
  CountDownLatch start = new CountDownLatch(1);
  AtomicInteger winners = new AtomicInteger();
  for (int i = 0; i < users; i++) {
    String user = "user-" + i;
    pool.submit(() -> {
      start.await();                              // every thread waits at the gate
      if (service.tryBook("SHOW-1", "A1", user)) winners.incrementAndGet();
      return null;
    });
  }
  start.countDown();                              // release all threads at once
  pool.shutdown();
  assertTrue(pool.awaitTermination(5, TimeUnit.SECONDS));
  assertEquals(1, winners.get());
}
```

**Interview questions:**

**Q36. ★ "Add a new payment type." What changes in your code?**
- One new class that implements `PaymentStrategy`, and one line where strategies are registered (a map, a factory case, or a Spring bean).
- Nothing else changes. If more than that changes, say which smell caused it (shotgun surgery) and how you'd fix it.

**Q37. ★ "How would you test this?"**
- Unit tests for each strategy and state move; service tests with fakes (in-memory repository, fake gateway, manual clock).
- A race test for the shared resource: start many threads together with a `CountDownLatch` and assert exactly one booking wins.

**Q38. ★ (Tricky) Your booking works on one server. Now it runs on five. What breaks?**
- `synchronized` and `ReentrantLock` only work inside one JVM, so two servers can book the same seat.
- Move the atomic step to shared storage: a conditional `UPDATE ... WHERE status = 'AVAILABLE'`, a unique key on (show, seat), or a distributed lock with an expiry (for example in Redis).

**Q39. (Tricky) The payment succeeded, but your server crashed before saving the booking. What now?**
- Send an **idempotency key** (a unique id per attempt) with each payment, so a retry doesn't charge twice.
- Keep the seat in `HELD` with an expiry, and run a job that matches payments with bookings: confirm the booking, or refund the payment.

**Q40. "Notify the user when the order ships." Where does that code go?**
- Not inside `OrderService`'s shipping method. Publish an `OrderShipped` event; a notification listener subscribes (observer).
- Send it asynchronously, and only after the transaction commits, so a rollback never sends a false message.

---

## 10. Map: the systems in this repo and their patterns

The README lists 37 systems with pattern tags. This table checks those tags against the code. "In the code" is what the classes actually do today. "README also lists" is what the README tags but the code doesn't show yet: good practice targets.

| # | System | In the code | README also lists |
|---|---|---|---|
| 1 | [parking_lot](../src/main/java/com/lld/parking_lot/) | Singleton (`ParkingLot`), Strategy (`FeeStrategy` + `FeeStrategyContext`), inheritance (`Vehicle` → `Car`, `Bike`) | Factory |
| 2 | [stack_overflow](../src/main/java/com/lld/stack_overflow/) | Small role interfaces `Votable` and `Commentable` (interface segregation) | Observer, Decorator, Strategy |
| 3 | [vending_machine](../src/main/java/com/lld/vending_machine/) | State (`VendingMachineState`: Idle, Ready, Dispense, ReturnChange), Singleton (`synchronized getInstance`) | Strategy |
| 4 | [logging_framework](../src/main/java/com/lld/logging_framework/) | Singleton (eager `Logger`), Strategy (`LogAppenderDest`: console, file, database; `LogFormatter`) | Chain of responsibility |
| 5 | [traffic_signal_system](../src/main/java/com/lld/traffic_signal_system/) | Not written yet (empty `App.java`) | State, Observer, Command |
| 6 | [coffee_vending_machine](../src/main/java/com/lld/coffee_vending_machine/) | Singleton (`CoffeeVendingMachine`) | Strategy, Builder, State |
| 7 | [task_management_system](../src/main/java/com/lld/task_management_system/) | Singleton (`TaskManager`), composite-style tree (a `Task` holds subtasks) | Observer, Factory |
| 8 | [ATM_system](../src/main/java/com/lld/ATM_system/) | Inheritance (`Transaction` → `WithdrawalTransaction`, `DepositTransaction`), `AtomicLong` ids | State, Strategy, Factory |
| 9 | [linkedin](../src/main/java/com/lld/linkedin/) | Observer (`NotificationSubject` / `NotificationObserver`), Singleton (the main service) | Builder, Factory |
| 10 | [lru](../src/main/java/com/lld/lru/) | Strategy (`EvictionPolicy`), hash map + doubly linked list | (all covered) |
| 11 | [tic_tac_toe](../src/main/java/com/lld/tic_tac_toe/) | State (`GameState`: XTurn, OTurn, Finish, run by `GameContext`) | Singleton, Strategy (`ValidationStratgey` is an empty class) |
| 12 | [pub_hub](../src/main/java/com/lld/pub_hub/) | Pub-sub (`Broker`, `Topic`, `Subscriber`), async delivery on an executor (`Dispatcher`) | (all covered) |
| 13 | [elevator](../src/main/java/com/lld/elevator/) | Producer-consumer by hand (`wait`/`notifyAll` on each elevator's request list), queued `Request` objects (command-like) | State, Strategy (the nearest-elevator choice is inline) |
| 14 | [car_rental_system](../src/main/java/com/lld/car_rental_system/) | Singleton (`RentalSystem`), Factory (`VehicleFactory`), Strategy (`PaymentStrategy`) | (all covered) |
| 15 | [online_auction_system](../src/main/java/com/lld/online_auction_system/) | Observer (`NotificationSubject` / `NotificationObserver`), Singleton (`AuctionSystem`), scheduled `Runnable` tasks (command) | Factory, Strategy |
| 16 | [hotel_management](../src/main/java/com/lld/hotel_management/) | Singleton, Strategy (`Payment`), status enums, `synchronized` booking methods | State (only enums today), Factory |
| 17 | [digital_wallet_system](../src/main/java/com/lld/digital_wallet_system/) | Singleton (`DigitalWallet`), Strategy (abstract `PaymentStrategy`) | Factory |
| 18 | [airline_management](../src/main/java/com/lld/airline_management/) | Singleton (`BookingManager`, `PaymentProcessor`), booking under one lock | Strategy, Factory, Observer |
| 19 | [library_management](../src/main/java/com/lld/library_management/) | Singleton (`LibraryManagementSystem`), `Catalog` search indexes | Factory, Strategy, Observer |
| 20 | [social_networking](../src/main/java/com/lld/social_networking/) | Singleton (`SocialNetworkingService`), notifications stored per user | Observer, Builder, Strategy |
| 21 | [restaurant_management](../src/main/java/com/lld/restaurant_management/) | Singleton, Strategy (`Payment`: cash, card, UPI) | Factory, Observer |
| 22 | [concert_ticket_booking_system](../src/main/java/com/lld/concert_ticket_booking_system/) | Singleton, one global lock for booking, `ConcurrentHashMap` | Strategy, Factory, Observer |
| 23 | [cricinfo_platform_system](../src/main/java/com/lld/cricinfo_platform_system/) | Facade (the top-level system class over `MatchService` and `ScorecardService`), Singleton (both services) | Observer, Strategy, Factory |
| 24 | [splitwise](../src/main/java/com/lld/splitwise/) | Strategy (`SplitStrategy`), Factory (`SplitStrategyFactory`), Builder (`Expense.Builder`), Singleton (`SplitwiseService`) | Observer |
| 25 | [chess_game](../src/main/java/com/lld/chess_game/) | Polymorphism (`Piece.canMove` per piece), turn switching | State, Strategy, Factory |
| 26 | [snakeandladder_game](../src/main/java/com/lld/snakeandladder_game/) | Builder (`Game.Builder`) | Strategy, Factory |
| 27 | [ride_sharing_system](../src/main/java/com/lld/ride_sharing_system/) | Strategy (`MatchingStrategy`, `FareStrategy`), Observer (`TripObserver`), Singleton, grid index for nearby drivers | GeoHashing (the grid is a simpler stand-in) |
| 28 | Course registration | Not in the repo yet | Factory, Strategy, Observer |
| 29 | [movie_ticket_booking_system](../src/main/java/com/lld/movie_ticket_booking_system/) | Singleton (double-checked locking), Strategy (`PricingStrategy`, `PaymentStrategy`), Observer (`SeatAvailabilityObserver`), seat holds with expiry | (all covered) |
| 30 | [online_shopping_system](../src/main/java/com/lld/online_shopping_system/) | Singleton (`ShoppingService`), Strategy (`PaymentStrategy`, staged `Discount`s), Observer (`OrderObserver`) | Factory |
| 31 | Stock brokerage | Not in the repo yet | Factory, Strategy, Observer |
| 32 | Music streaming | Not in the repo yet | Observer, Caching, Strategy |
| 33 | [food_delivery_system](../src/main/java/com/lld/food_delivery_system/) | Singleton, Strategy (`AssignmentStrategy`, `PaymentStrategy`), Observer (`OrderObserver`) | Factory |
| 34 | [rate_limiter](../src/main/java/com/lld/rate_limiter/) | Strategy (4 `RateLimiter` algorithms), Factory (`RateLimiterFactory`), clock port (`TimeSource`) | (all covered) |
| 35 | [key_value_store](../src/main/java/com/lld/key_value_store/) | Strategy (`EvictionPolicy`: LRU, LFU), Builder (`KeyValueStore.Builder`), one `ReentrantLock`, clock port | (all covered) |
| 36 | [task_scheduler](../src/main/java/com/lld/task_scheduler/) | Strategy (`RetryPolicy`), State (`TaskStatus` with compare-and-set), Producer-consumer (delay queue → ready queue → workers), Command (`Runnable` action) | (all covered) |
| 37 | [notification_system](../src/main/java/com/lld/notification_system/) | Strategy (`NotificationChannel`), Factory (`ChannelFactory`), Observer / pub-sub (`EventBus`) | (all covered) |

**The same map, by pattern (for revision):**

| Pattern | Systems that use it in the code | Guide |
|---|---|---|
| Strategy | parking_lot, logging_framework, lru, car_rental_system, hotel_management, digital_wallet_system, restaurant_management, splitwise, ride_sharing_system, movie_ticket_booking_system, online_shopping_system, food_delivery_system, rate_limiter, key_value_store, task_scheduler, notification_system | [04](04-behavioural-patterns.md) |
| Singleton | parking_lot, vending_machine, logging_framework, coffee_vending_machine, task_management_system, linkedin, car_rental_system, online_auction_system, hotel_management, digital_wallet_system, airline_management, library_management, social_networking, restaurant_management, concert_ticket_booking_system, cricinfo_platform_system, splitwise, ride_sharing_system, movie_ticket_booking_system, online_shopping_system, food_delivery_system | [02](02-creational-patterns.md) |
| Observer / pub-sub | linkedin, online_auction_system, ride_sharing_system, movie_ticket_booking_system, online_shopping_system, food_delivery_system, pub_hub, notification_system | [04](04-behavioural-patterns.md) |
| State | vending_machine, tic_tac_toe, task_scheduler | [04](04-behavioural-patterns.md) |
| Factory | car_rental_system, splitwise, rate_limiter, notification_system | [02](02-creational-patterns.md) |
| Builder | splitwise, snakeandladder_game, key_value_store | [02](02-creational-patterns.md) |
| Facade | cricinfo_platform_system | [03](03-structural-patterns.md) |
| Composite (tree) | task_management_system | [03](03-structural-patterns.md) |
| Command (tasks as objects) | task_scheduler, online_auction_system; elevator is command-like | [04](04-behavioural-patterns.md) |
| Producer-consumer | pub_hub, task_scheduler, elevator | Section 5 |
| Not in any system yet | Adapter, decorator, proxy, bridge, flyweight, prototype, abstract factory, chain of responsibility, template method, iterator, visitor, memento, interpreter | [02](02-creational-patterns.md)–[04](04-behavioural-patterns.md) |

**Good practice targets (from the "README also lists" column):**
- [logging_framework](../src/main/java/com/lld/logging_framework/): add a chain of log filters (level, module, masking).
- [stack_overflow](../src/main/java/com/lld/stack_overflow/): badges as decorators; reputation updates as observers.
- [ATM_system](../src/main/java/com/lld/ATM_system/): card-inserted / authenticated / transaction states as state classes.
- [traffic_signal_system](../src/main/java/com/lld/traffic_signal_system/): build it with state (light colours), observer (sensors) and command (scheduled changes).

**Interview questions:**

**Q41. Which three systems in this repo cover the most patterns for a last revision?**
- [movie_ticket_booking_system](../src/main/java/com/lld/movie_ticket_booking_system/): singleton, two strategies, observer, and seat-hold concurrency.
- [task_scheduler](../src/main/java/com/lld/task_scheduler/): strategy, state with compare-and-set, producer-consumer, command.
- [notification_system](../src/main/java/com/lld/notification_system/): strategy, factory, observer / pub-sub, constructor injection.

**Q42. (Tricky) The interviewer asks you to add log-level filtering to the logger. Is chain of responsibility the answer?**
- For one rule ("drop anything below WARN"), no: a level check in `Logger` is enough, and a chain would be the golden hammer.
- Use a chain when there are several filters that change by config (level, module, rate, masking of personal data), each able to drop or pass the message.

---

## All questions (self-test)

Cover the answers and try each one aloud. ★ = asked most often. (Tricky) = a trap question.

| # | Question | Section |
|---|---|---|
| 1 | ★ What is a god class, and how do you break one up? | [1. Anti-patterns](#1-anti-patterns) |
| 2 | (Tricky) Is an anemic domain model always wrong? Most Spring apps have one. | [1. Anti-patterns](#1-anti-patterns) |
| 3 | (Tricky) A service locator and DI both give you the dependency. Why is DI preferred? | [1. Anti-patterns](#1-anti-patterns) |
| 4 | ★ Why is singleton called an anti-pattern? Your repo uses `getInstance()` everywhere. | [1. Anti-patterns](#1-anti-patterns) |
| 5 | (Tricky) When is an interface with only one implementation not premature abstraction? | [1. Anti-patterns](#1-anti-patterns) |
| 6 | How does the golden hammer show up in a machine-coding round? | [1. Anti-patterns](#1-anti-patterns) |
| 7 | ★ Name five code smells and the fix for each. | [2. Code smells and their refactorings](#2-code-smells-and-their-refactorings) |
| 8 | (Tricky) You replaced every switch with polymorphism. Is a switch ever fine? | [2. Code smells and their refactorings](#2-code-smells-and-their-refactorings) |
| 9 | (Tricky) Why not use `double` for money? | [2. Code smells and their refactorings](#2-code-smells-and-their-refactorings) |
| 10 | Shotgun surgery vs divergent change? | [2. Code smells and their refactorings](#2-code-smells-and-their-refactorings) |
| 11 | If you keep moving logic into entities, won't they become god classes? | [2. Code smells and their refactorings](#2-code-smells-and-their-refactorings) |
| 12 | ★ Layered vs hexagonal: what is the key difference? | [3. Layered vs hexagonal vs clean architecture](#3-layered-vs-hexagonal-vs-clean-architecture) |
| 13 | (Tricky) My layered service already calls a `Repository` interface. Isn't that hexagonal? | [3. Layered vs hexagonal vs clean architecture](#3-layered-vs-hexagonal-vs-clean-architecture) |
| 14 | What is the dependency rule in clean architecture? | [3. Layered vs hexagonal vs clean architecture](#3-layered-vs-hexagonal-vs-clean-architecture) |
| 15 | Would you use hexagonal architecture for a small CRUD admin service? | [3. Layered vs hexagonal vs clean architecture](#3-layered-vs-hexagonal-vs-clean-architecture) |
| 16 | How does hexagonal architecture make testing easier? | [3. Layered vs hexagonal vs clean architecture](#3-layered-vs-hexagonal-vs-clean-architecture) |
| 17 | ★ Package by layer or by feature: which do you prefer, and why? | [4. Package by layer vs package by feature](#4-package-by-layer-vs-package-by-feature) |
| 18 | How does package by feature let you use package-private access? | [4. Package by layer vs package by feature](#4-package-by-layer-vs-package-by-feature) |
| 19 | How would you lay out packages in a 90-minute machine-coding round? | [4. Package by layer vs package by feature](#4-package-by-layer-vs-package-by-feature) |
| 20 | ★ Two users click "book" on the same seat at the same moment. How do you stop a double booking? | [5. Thread safety in LLD answers](#5-thread-safety-in-lld-answers) |
| 21 | ★ (Tricky) `synchronized` vs `ReentrantLock`: when do you pick the lock class? | [5. Thread safety in LLD answers](#5-thread-safety-in-lld-answers) |
| 22 | (Tricky) `ConcurrentHashMap` is thread-safe. So is `if (!map.containsKey(k)) map.put(k, v)` safe? | [5. Thread safety in LLD answers](#5-thread-safety-in-lld-answers) |
| 23 | Why are immutable objects thread-safe, and how do you write one? | [5. Thread safety in LLD answers](#5-thread-safety-in-lld-answers) |
| 24 | (Tricky) Why didn't [key_value_store](../src/main/java/com/lld/key_value_store/) use a `ReadWriteLock`, when most calls are reads? | [5. Thread safety in LLD answers](#5-thread-safety-in-lld-answers) |
| 25 | (Tricky) `volatile` vs `AtomicInteger`? | [5. Thread safety in LLD answers](#5-thread-safety-in-lld-answers) |
| 26 | How do you avoid deadlock when one booking locks several seats? | [5. Thread safety in LLD answers](#5-thread-safety-in-lld-answers) |
| 27 | ★ Optimistic vs pessimistic locking in the database? | [5. Thread safety in LLD answers](#5-thread-safety-in-lld-answers) |
| 28 | ★ What do you do in the first 10 minutes? | [6. The 90-minute machine-coding round](#6-the-90-minute-machine-coding-round) |
| 29 | ★ (Tricky) It is minute 60, your core flow doesn't run yet, and the interviewer asks for a new feature. What do you do? | [6. The 90-minute machine-coding round](#6-the-90-minute-machine-coding-round) |
| 30 | Should you write unit tests in a machine-coding round? | [6. The 90-minute machine-coding round](#6-the-90-minute-machine-coding-round) |
| 31 | Should you use Spring or a real database in the round? | [6. The 90-minute machine-coding round](#6-the-90-minute-machine-coding-round) |
| 32 | What separates an SDE-2 answer from an SDE-1 answer in machine coding? | [7. What interviewers score](#7-what-interviewers-score) |
| 33 | Does using more design patterns get you a better score? | [7. What interviewers score](#7-what-interviewers-score) |
| 34 | (Tricky) Why is calling `System.currentTimeMillis()` inside your rate limiter a mistake? | [8. The 10 most common mistakes](#8-the-10-most-common-mistakes) |
| 35 | Why is returning `null` for "not found" a problem, and what do you use instead? | [8. The 10 most common mistakes](#8-the-10-most-common-mistakes) |
| 36 | ★ "Add a new payment type." What changes in your code? | [9. The follow-ups they ask](#9-the-follow-ups-they-ask) |
| 37 | ★ "How would you test this?" | [9. The follow-ups they ask](#9-the-follow-ups-they-ask) |
| 38 | ★ (Tricky) Your booking works on one server. Now it runs on five. What breaks? | [9. The follow-ups they ask](#9-the-follow-ups-they-ask) |
| 39 | (Tricky) The payment succeeded, but your server crashed before saving the booking. What now? | [9. The follow-ups they ask](#9-the-follow-ups-they-ask) |
| 40 | "Notify the user when the order ships." Where does that code go? | [9. The follow-ups they ask](#9-the-follow-ups-they-ask) |
| 41 | Which three systems in this repo cover the most patterns for a last revision? | [10. Map: the systems in this repo and their patterns](#10-map-the-systems-in-this-repo-and-their-patterns) |
| 42 | (Tricky) The interviewer asks you to add log-level filtering to the logger. Is chain of responsibility the answer? | [10. Map: the systems in this repo and their patterns](#10-map-the-systems-in-this-repo-and-their-patterns) |
