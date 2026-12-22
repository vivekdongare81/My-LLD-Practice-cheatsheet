# 04 · Behavioural Patterns

How objects share work and talk to each other, without knowing too much about each other.

## What's in this file
1. [Strategy](#1-strategy)
2. [Observer](#2-observer) (and pub-sub, Spring events)
3. [Template Method](#3-template-method) (vs strategy)
4. [Chain of Responsibility](#4-chain-of-responsibility) (servlet filters, Spring Security)
5. [Command](#5-command) (undo/redo, queues)
6. [State](#6-state) (vs strategy, vending machine)
7. [Iterator](#7-iterator) (fail-fast vs fail-safe)
8. [Visitor](#8-visitor) (double dispatch, sealed types)
9. [Mediator](#9-mediator)
10. [Memento](#10-memento)
11. [Interpreter](#11-interpreter) (briefly)
12. [Strategy vs State vs Template Method vs Command](#12-strategy-vs-state-vs-template-method-vs-command)
13. [All questions (self-test)](#all-questions-self-test)

## The big picture
- Creational patterns ([02](02-creational-patterns.md)) decide **how objects are made**. Structural patterns ([03](03-structural-patterns.md)) decide **how objects are wired**. Behavioural patterns decide **who does what, and who tells whom**.
- Most of them do one thing: they move a piece of behaviour into its own object, so you can swap it, queue it, chain it or undo it.
- In an LLD round, strategy, observer and state cover most problems. Command, chain of responsibility and template method are the next tier.
- The clue that you need one: a growing `if-else`/`switch`, a class that must "notify" others, or an object whose behaviour depends on its status.
- Every pattern here follows two rules from [01](01-principles-solid-and-uml.md): program to an interface, and keep classes open for extension but closed for modification (the open/closed principle, OCP).
- Each pattern has a small runnable demo in `src/main/java/com/lld/design_patterns/behavioural/`.

---

## 1. Strategy

**Picture this:** You can go to the airport by cab, metro or bus. The goal is the same; you pick the way on the day, based on time and money.

**Intent:** Put each algorithm in its own class behind one interface, so the caller can swap them at runtime.

**Spot it when:**
- The problem says "support multiple payment methods / pricing rules / eviction policies / matching algorithms".
- You are about to write `switch (type)` to decide **how** to compute something.
- The interviewer says "we may add a new one later".

**Structure:**
```text
Checkout (context) ----has-a----> <<interface>> PaymentStrategy
  placeOrder()                      + pay(amount)
                                     ^            ^
                                     |            |
                               CardPayment    UpiPayment
```
- The context holds a reference to the interface. It never names a concrete class.

**Code:**
```java
interface PaymentStrategy {
  String pay(double amount);
}

static class Checkout {
  private PaymentStrategy strategy;               // the "has-a"
  void setStrategy(PaymentStrategy s) { this.strategy = s; }
  void placeOrder(String orderId, double amount) {
    System.out.println(orderId + ": " + strategy.pay(amount));
  }
}

Checkout checkout = new Checkout(new CardPayment("4242"));
checkout.placeOrder("ORD-1", 1000);
checkout.setStrategy(new UpiPayment("asha@bank"));       // swap at runtime
checkout.placeOrder("ORD-2", 1000);
checkout.setStrategy(amount -> "paid " + amount + " from wallet"); // lambda
checkout.placeOrder("ORD-3", 250);
Map<String, PaymentStrategy> registry =                  // no switch needed
    Map.of("CARD", new CardPayment("1111"), "UPI", new UpiPayment("ravi@bank"));
checkout.setStrategy(registry.get("UPI"));
checkout.placeOrder("ORD-4", 500);
```
Full demo: [StrategyDemo.java](../src/main/java/com/lld/design_patterns/behavioural/StrategyDemo.java)

Output:
```text
ORD-1: paid 1020.0 by card ****4242
ORD-2: paid 1000.0 by UPI asha@bank
ORD-3: paid 250.0 from wallet
ORD-4: paid 500.0 by UPI ravi@bank
```

**Where Java and Spring use it:**
- `Comparator`: `list.sort(Comparator.comparing(Order::amount))`. The sort is fixed; the comparison is the strategy.
- `ThreadPoolExecutor` takes a `RejectedExecutionHandler` (abort, caller-runs, discard).
- Spring Security's `PasswordEncoder` (BCrypt, Argon2, and others) behind one interface.
- Spring can inject `Map<String, PaymentStrategy>`: every bean of that type, keyed by bean name. That map is a ready-made registry.

**In this repo:**
- [parking_lot](../src/main/java/com/lld/parking_lot/) (`FeeStrategy`), [lru](../src/main/java/com/lld/lru/) and [key_value_store](../src/main/java/com/lld/key_value_store/) (`EvictionPolicy`), [rate_limiter](../src/main/java/com/lld/rate_limiter/) (`RateLimiter` algorithms), [splitwise](../src/main/java/com/lld/splitwise/) (`SplitStrategy`).
- [ride_sharing_system](../src/main/java/com/lld/ride_sharing_system/) (`MatchingStrategy`, `FareStrategy`), [food_delivery_system](../src/main/java/com/lld/food_delivery_system/) (`AssignmentStrategy`), [movie_ticket_booking_system](../src/main/java/com/lld/movie_ticket_booking_system/) (`PricingStrategy`), [task_scheduler](../src/main/java/com/lld/task_scheduler/) (`RetryPolicy`).
- [notification_system](../src/main/java/com/lld/notification_system/) (`NotificationChannel`), [logging_framework](../src/main/java/com/lld/logging_framework/) (`LogAppenderDest`, `LogFormatter`), [online_shopping_system](../src/main/java/com/lld/online_shopping_system/) (`Discount`).
- Payment strategies: [car_rental_system](../src/main/java/com/lld/car_rental_system/), [digital_wallet_system](../src/main/java/com/lld/digital_wallet_system/), [hotel_management](../src/main/java/com/lld/hotel_management/), [restaurant_management](../src/main/java/com/lld/restaurant_management/).

**Pitfalls:**
- The caller now has to pick the strategy. Pair it with a factory or a registry map, or the `switch` just moves to the caller.
- One class per tiny rule leads to "class explosion". For a one-line rule, a lambda is enough.
- If each strategy needs different inputs, the interface grows fat. Pass one context object (for example, an `Order`) instead of many parameters.

**Interview questions:**

**Q1. ★ Why use strategy instead of an if-else on the payment type?**
- With if-else, every new type edits the same method. That breaks OCP and risks the old types.
- With strategy, a new type is a new class. Each one is tested alone and can be swapped at runtime.

**Q2. ★ How would you add a new payment type, say "pay later"?**
- Write `PayLaterPayment implements PaymentStrategy` and register it in the map (or as a Spring bean).
- `Checkout` does not change. That is the whole point.

**Q3. Do you still need one class per strategy in modern Java?**
- No. A one-method interface is a functional interface, so you can pass a lambda.
- Use a class when the strategy has its own fields, config or name, or needs its own tests.

**Q4. (Tricky) The caller picks the strategy with a switch. Did we gain anything?**
- Only if the switch lives in one place. Move it into a factory or a `Map<Type, Strategy>` built at startup.
- Then the business code never branches on type.

**Q5. (Tricky) Is a strategy object thread-safe?**
- A stateless strategy (no fields that change) is safe to share as one instance.
- A stateful one (like a rate limiter's counters) needs one instance per user, or locking.
- If the context swaps its strategy while other threads read it, make the field `volatile`. `RideSharingService` in this repo does this.

**Q6. Strategy vs dependency injection: are they the same?**
- Dependency injection (DI) is how the object gets its collaborator. Strategy is why the collaborator is an interface with many versions.
- They fit together: Spring injects the strategy.

---

## 2. Observer

**Picture this:** You follow a delivery app's order page. You don't keep calling the shop; the shop sends you a message each time the order moves.

**Intent:** When one object (the **subject**) changes, it tells all the objects that signed up (the **observers**), without knowing what they are.

**Spot it when:**
- The problem says "notify", "alert", "subscribe", "follow", "live updates", "when X happens, also do Y".
- One event has many reactions (email, SMS, inventory, analytics) and more will come.
- You want the core flow (placing an order) not to know about side jobs (sending mail).

**Structure:**
```text
Order (subject)                         <<interface>> OrderListener
  - listeners: List<OrderListener> ---->  + onStatusChange(id, status)
  + subscribe(l) / unsubscribe(l)            ^            ^
  + setStatus(s): for each l -> l.on...()    |            |
                                       EmailListener   SmsListener
```

**Code:**
```java
static class Order {
  // copy-on-write: safe when a listener subscribes or leaves while we loop
  private final List<OrderListener> listeners = new CopyOnWriteArrayList<>();
  void subscribe(OrderListener l)   { listeners.add(l); }
  void unsubscribe(OrderListener l) { listeners.remove(l); }

  void setStatus(String status) {
    System.out.println("[order] " + id + " -> " + status);
    for (OrderListener l : listeners) {
      try {
        l.onStatusChange(id, status);
      } catch (RuntimeException e) {   // one bad listener must not stop the rest
        System.out.println("  listener failed: " + e.getMessage());
      }
    }
  }
}
// main: subscribe email, sms, warehouse (fails on SHIPPED); later unsubscribe email
```
Full demo: [ObserverDemo.java](../src/main/java/com/lld/design_patterns/behavioural/ObserverDemo.java)

Output:
```text
[order] ORD-7 -> PAID
  email: your order ORD-7 is PAID
  sms: ORD-7 PAID
  warehouse: noted PAID
[order] ORD-7 -> SHIPPED
  email: your order ORD-7 is SHIPPED
  sms: ORD-7 SHIPPED
  listener failed: warehouse service down
[order] ORD-7 -> DELIVERED
  sms: ORD-7 DELIVERED
  warehouse: noted DELIVERED
```

**Observer vs publish-subscribe (pub-sub):**

| | Observer | Pub-sub |
|---|---|---|
| Who knows whom | Subject holds the list of observers | Neither side knows the other; both know a broker or topic |
| Middleman | None | Broker / event bus / topic |
| Timing | Usually synchronous, same thread | Usually asynchronous |
| Scope | Inside one process | Can cross processes (message queues such as Kafka or RabbitMQ) |
| In this repo | `TripObserver`, `OrderObserver` | [pub_hub](../src/main/java/com/lld/pub_hub/) `Broker`/`Topic`, [notification_system](../src/main/java/com/lld/notification_system/) `EventBus` |

**Where Java and Spring use it:**
- GUI listeners: `button.addActionListener(...)` in Swing; `PropertyChangeListener` in `java.beans`.
- `java.util.concurrent.Flow` (Java 9): `Publisher` / `Subscriber` for reactive streams.
- Spring events: `ApplicationEventPublisher.publishEvent(e)` and `@EventListener` methods. `@TransactionalEventListener` runs only after the transaction commits.
- `java.util.Observable` is the old version. It was deprecated in Java 9.

**In this repo:**
- [online_auction_system](../src/main/java/com/lld/online_auction_system/) and [linkedin](../src/main/java/com/lld/linkedin/) (`NotificationSubject` / `NotificationObserver`).
- [food_delivery_system](../src/main/java/com/lld/food_delivery_system/) and [online_shopping_system](../src/main/java/com/lld/online_shopping_system/) (`OrderObserver`), [ride_sharing_system](../src/main/java/com/lld/ride_sharing_system/) (`TripObserver`), [movie_ticket_booking_system](../src/main/java/com/lld/movie_ticket_booking_system/) (`SeatAvailabilityObserver`).
- Pub-sub style: [pub_hub](../src/main/java/com/lld/pub_hub/) (async `Dispatcher`) and [notification_system](../src/main/java/com/lld/notification_system/) (`EventBus`).

**Pitfalls:**
- A slow or failing observer blocks or breaks the subject's thread. Catch per observer, or hand off to an executor.
- **Lapsed listener** (a memory leak): the subject keeps a strong reference to an observer nobody uses, so it is never garbage collected. Always unsubscribe.
- Order of calls is not guaranteed by the pattern. If observer B needs observer A to run first, the design is wrong.

**Interview questions:**

**Q7. ★ Observer vs pub-sub: what is the difference?**
- Observer: the subject keeps the list and calls each observer directly, usually in the same thread.
- Pub-sub: a broker sits in the middle. Publishers and subscribers never meet, and delivery is often async and can cross services.

**Q8. ★ (Tricky) One observer throws an exception or takes 5 seconds. What happens to the order?**
- In a plain loop, the exception stops the other observers and can fail the order itself. A slow one makes the user wait.
- Fix: try/catch per observer, or submit each call to an executor (as `pub_hub`'s `Dispatcher` does), with retries for failures.

**Q9. How do you make the subject thread-safe?**
- Keep listeners in a `CopyOnWriteArrayList`. Each loop reads a snapshot, so subscribe/unsubscribe during a notify is safe.
- With a plain `ArrayList`, removing during the loop throws `ConcurrentModificationException`.
- Copy-on-write fits because listeners change rarely and are read on every event.

**Q10. (Tricky) What is the lapsed listener problem?**
- The subject holds a strong reference to each observer. If an observer is "done" but never unsubscribes, it can't be garbage collected and keeps getting events.
- Fix: unsubscribe in a close/shutdown method, or tie listeners to a lifecycle (Spring beans do this for you).

**Q11. ★ How do Spring events work? When would you use `@TransactionalEventListener`?**
- `publishEvent(new OrderPlaced(id))`; any bean method with `@EventListener(OrderPlaced.class)` runs. By default it runs in the same thread and transaction.
- `@TransactionalEventListener(phase = AFTER_COMMIT)` waits for the commit, so you never email "order placed" for a rolled-back order. Add `@Async` to run it on another thread.

**Q12. Push model vs pull model?**
- Push: the subject sends the data (`onStatusChange(id, status)`). Simple, but the method changes when data grows.
- Pull: the subject sends itself and the observer reads what it needs. The interface stays stable.
- `java.util.Observable` mixed both, was a class you had to extend, and was deprecated in Java 9.

---

## 3. Template Method

**Picture this:** Every coffee shop drink follows the same recipe card: heat water, brew, pour, add extras. Tea and coffee only differ in "brew" and "extras".

**Intent:** A base class fixes the order of steps in one `final` method; subclasses fill in some of the steps.

**Spot it when:**
- Several flows share the same skeleton and differ in one or two steps (export CSV vs PDF, pay by card vs bank).
- You see copy-pasted methods that differ in a few lines in the middle.
- Some steps must always run in a fixed order (validate, then process, then audit).

**Structure:**
```text
<<abstract>> ReportExporter
  + export(rows)  final  -- the template: header? -> rows -> footer
  # formatRow(row)  abstract   (must override)
  # includeHeader() hook       (may override, default true)
  # footer(n)       hook       (may override, default "")
          ^                     ^
          |                     |
     CsvExporter           TextExporter
```
- Words: an **abstract step** must be overridden. A **hook** has a default and may be overridden.

**Code:**
```java
abstract static class ReportExporter {
  public final String export(List<String[]> rows) {   // order of steps is fixed
    StringBuilder out = new StringBuilder();
    if (includeHeader()) out.append(header()).append('\n');
    for (String[] row : rows) out.append(formatRow(row)).append('\n');
    return out.append(footer(rows.size())).toString();
  }
  protected abstract String formatRow(String[] row);  // must override
  protected boolean includeHeader() { return true; }  // hook
  protected String footer(int count) { return ""; }   // hook
  protected String header() { return "orderId,amount"; }
}

static class TextExporter extends ReportExporter {
  protected String formatRow(String[] r) { return "Order " + r[0] + " paid Rs " + r[1]; }
  protected boolean includeHeader() { return false; }
  protected String footer(int count) { return "-- " + count + " orders --\n"; }
}
```
Full demo: [TemplateMethodDemo.java](../src/main/java/com/lld/design_patterns/behavioural/TemplateMethodDemo.java)

Output:
```text
== CSV ==
orderId,amount
ORD-1,250
ORD-2,990
== Text ==
Order ORD-1 paid Rs 250
Order ORD-2 paid Rs 990
-- 2 orders --
```

**Where Java and Spring use it:**
- `HttpServlet.service()` reads the HTTP method and calls your `doGet()` / `doPost()`.
- `AbstractList`: write `get()` and `size()`, and you get `iterator()`, `indexOf()`, `equals()` for free.
- `InputStream.read(byte[])` is built on the one abstract `read()`.
- Spring's `JdbcTemplate` and `RestTemplate` fix the steps (open, run, map, close, translate errors). They take your part as a callback (`RowMapper`) instead of a subclass.

**In this repo:**
- None yet. [ATM_system](../src/main/java/com/lld/ATM_system/)'s `Transaction` has an abstract `process()`, but no fixed skeleton around it.
- A template version would be `final execute() { validate(); process(); audit(); }`, with only `process()` different for withdraw and deposit.

**Pitfalls:**
- It uses inheritance, so it has the **fragile base class** problem: a change in the parent can break every child (see [01](01-principles-solid-and-uml.md)).
- Java has single inheritance. A class can't extend two templates.
- Too many hooks make the flow hard to follow. Readers must jump between parent and child to see what runs.

**Interview questions:**

**Q13. ★ Template method vs strategy?**
- Template method uses inheritance and replaces **some steps**. It is fixed when you write the class.
- Strategy uses composition and replaces the **whole algorithm**. It can be swapped at runtime.
- Prefer strategy when you need runtime switching or want to test the varying part alone.

**Q14. Why should the template method be `final`?**
- So no subclass can reorder or skip steps, for example skip validation before payment.
- The parent owns the flow; children own only the steps they are given.

**Q15. What is a hook method? How is it different from an abstract method?**
- An abstract step must be overridden. A hook has a default (often empty or `true`) and may be overridden.
- Hooks let a subclass switch optional steps on or off.

**Q16. (Tricky) Is Spring's `JdbcTemplate` a template method?**
- Same idea, different mechanism. The steps are fixed, but your step comes in as a callback (`RowMapper`), not a subclass.
- That is the composition version of template method, and close to strategy. It avoids the inheritance problems.

**Q17. What does "Hollywood principle" mean here?**
- "Don't call us, we'll call you." The parent calls the subclass steps; the subclass never calls the parent's flow.
- It is a form of inversion of control (the framework drives your code), the same idea Spring is built on.

---

## 4. Chain of Responsibility

**Picture this:** At an office gate, the guard checks your ID, then reception checks your appointment, then the floor manager lets you in. Any of them can stop you.

**Intent:** Pass a request along a chain of handlers. Each handler either deals with it, passes it on, or stops it. The sender doesn't know who will handle it.

**Spot it when:**
- A request goes through several checks in order: auth, rate limit, validation, fraud check.
- "Escalate": L1 support, then L2, then L3; or a manager approves up to 1,000, a director up to 10,000.
- You want to add, remove or reorder checks without touching the others.

**Structure:**
```text
client --> [Auth] --next--> [RateLimit] --next--> [Validation]
             |                  |                    |
       fail: REJECTED     fail: REJECTED     fail: REJECTED
                                             pass: ACCEPTED

<<abstract>> Handler
  - next: Handler
  + linkWith(next): Handler
  + handle(req): if !check(req) stop, else next.handle(req)
  # check(req)  abstract
```

**Code:**
```java
abstract static class Handler {
  private Handler next;
  Handler linkWith(Handler next) { this.next = next; return next; }

  boolean handle(Request request) {
    if (!check(request)) {
      return false;                                // stop the chain here
    }
    return next == null || next.handle(request);   // or pass it on
  }
  protected abstract boolean check(Request request);
}

Handler chain = new AuthHandler();
chain.linkWith(new RateLimitHandler(2)).linkWith(new ValidationHandler());
chain.handle(new Request("asha", "valid-token", 3));
```
- Note: `handle()` is itself a small template method (section 3). The fixed part is "check, then pass on".

Full demo: [ChainOfResponsibilityDemo.java](../src/main/java/com/lld/design_patterns/behavioural/ChainOfResponsibilityDemo.java)

Output:
```text
asha places an order:
  auth: ok
  rate limit: ok 1/2
  validation: ok
  => ACCEPTED
ravi places an order:
  auth: rejected, bad token
  => REJECTED
asha places an order:
  auth: ok
  rate limit: ok 2/2
  validation: rejected, empty cart
  => REJECTED
asha places an order:
  auth: ok
  rate limit: rejected, too many
  => REJECTED
```

**Two flavours you should name in an interview:**

| | Classic (GoF) | Filter chain / pipeline |
|---|---|---|
| Who acts | The first handler that can handle it; the rest are skipped | Every handler runs, any one can stop it |
| Example | Expense approval, support escalation, ATM note dispenser | Servlet filters, Spring Security, interceptors |
| Link | Each handler holds `next` | Often a chain object holds a list and an index |

**Where Java and Spring use it:**
- Servlet `Filter.doFilter(req, res, chain)`: call `chain.doFilter(req, res)` to pass on; don't call it to stop.
- Spring Security's `SecurityFilterChain`: an ordered list of filters (CORS, CSRF, authentication, authorization). `FilterChainProxy` runs them for each request.
- Spring MVC `HandlerInterceptor.preHandle()` returns `false` to stop the request.
- `java.util.logging.Logger` passes a record up to parent loggers' handlers. A `try/catch` going up the call stack works the same way.

**In this repo:**
- [logging_framework](../src/main/java/com/lld/logging_framework/): the README lists "ChainOfResponsibility - Log Filters", but the code has one appender and the level check is commented out. A chain of level filters is the next step there.
- [online_shopping_system](../src/main/java/com/lld/online_shopping_system/): `Discount`s run in stage order, each on the total left by the one before. That is a pipeline (the filter flavour, without stopping).

**Pitfalls:**
- No handler takes the request, and it silently falls off the end. Always end with a default handler that rejects or escalates.
- Long chains are hard to debug. Log which handler stopped the request (as the demo does).
- Handlers are shared across request threads. A handler with a counter (like the demo's `RateLimitHandler`) is not thread-safe as written.

**Interview questions:**

**Q18. ★ Where have you seen chain of responsibility in real code?**
- Servlet filters and the Spring Security filter chain. Each filter does one job (logging, auth, CORS) and calls `chain.doFilter()` to pass on.
- Not calling `chain.doFilter()` stops the request, for example with a 401 response.

**Q19. (Tricky) In chain of responsibility, does only one handler act, or all of them?**
- Both versions exist. In the classic one, the first handler that can handle it does, and the rest are skipped.
- In a filter chain, all run in order and any can stop it. Say which one you mean before you code.

**Q20. What if nobody in the chain handles the request?**
- It is lost with no error. Put a terminal handler at the end ("reject: no approver found") or throw an exception.

**Q21. ★ How would you design an ATM cash dispenser with this pattern?**
- Chain of note handlers: 2000, then 500, then 100. Each takes `amount / note` notes (limited by its stock) and passes the rest on.
- If anything is left at the end, the amount can't be paid. Work out the plan first and only then take the notes out, so a failure leaves stock unchanged.

**Q22. How do you make a chain thread-safe and easy to change?**
- Keep handlers stateless so one chain can serve all threads. Move state to thread-safe objects (an `AtomicInteger`, or a per-client limiter as in [rate_limiter](../src/main/java/com/lld/rate_limiter/)).
- Build the chain in one place (a factory or config, `@Order` in Spring), not inside the handlers.

**Q23. Chain of responsibility vs decorator?**
- Both link objects that share one interface. A decorator always calls the next one and adds behaviour around it.
- A chain handler decides: handle it, pass it on, or stop. Decorator is covered in [03](03-structural-patterns.md).

---

## 5. Command

**Picture this:** A waiter writes your order on a slip and pins it in the kitchen queue. The slip can wait, be cancelled, or be cooked by any free cook.

**Intent:** Turn a request into an object (with `execute()`, and often `undo()`), so you can queue it, log it, retry it or undo it.

**Spot it when:**
- The problem says "undo/redo", "history", "replay", "macro".
- Work must be queued, scheduled or retried later (job queues, schedulers, elevator requests).
- A button or menu should trigger an action without knowing what the action does.

**Structure:**
```text
Client --creates--> AppendCommand(doc, "Hello")
                        | implements
                   <<interface>> Command
                     + execute()
                     + undo()
Editor (invoker)                         Document (receiver)
  - undoStack, redoStack                   + insert(), delete()
  + run(c) / undo() / redo()  --calls-->  command --does work on--> receiver
```
- Words: the **receiver** does the real work. The **invoker** runs commands and keeps history. The **client** builds commands.

**Code:**
```java
static class AppendCommand implements Command {
  private int at;                       // remembered so undo() knows what to remove
  public void execute() { at = doc.length(); doc.insert(at, s); }
  public void undo()    { doc.delete(at, s.length()); }
}

static class Editor {
  private final Deque<Command> undoStack = new ArrayDeque<>();
  private final Deque<Command> redoStack = new ArrayDeque<>();
  void run(Command c) { c.execute(); undoStack.push(c); redoStack.clear(); }
  void undo() {
    Command c = undoStack.poll();       // null when there is nothing to undo
    if (c != null) { c.undo(); redoStack.push(c); }
  }
  void redo() {
    Command c = redoStack.poll();
    if (c != null) { c.execute(); undoStack.push(c); }
  }
}
// commands as data: Queue<Runnable> jobs, run later with jobs.poll().run()
```
Full demo: [CommandDemo.java](../src/main/java/com/lld/design_patterns/behavioural/CommandDemo.java)

Output:
```text
typed:      "Hello world"
undo:       "Hello"
redo:       "Hello world"
undo + new: "Hello there"
queued 2 jobs
job: send invoice for ORD-1
job: refund ORD-2
```

**Where Java and Spring use it:**
- `Runnable` and `Callable` handed to an `ExecutorService`: the task is the command, the pool is the invoker, and its work queue holds the commands.
- Swing's `Action` interface: the same action object is shared by a menu item and a toolbar button.
- Spring's `TaskExecutor`, `@Async` and `@Scheduled` methods are run as tasks (commands) later.
- Job queues and CQRS (command query responsibility segregation): a `PlaceOrderCommand` message is a command sent to a handler.

**In this repo:**
- [task_scheduler](../src/main/java/com/lld/task_scheduler/): `ScheduledTask` wraps a `Runnable` action. The dispatcher queues it and workers run it later.
- [online_auction_system](../src/main/java/com/lld/online_auction_system/): `startBidding` and `closeBidding` are scheduled as `Runnable`s on a `ScheduledExecutorService`.
- [elevator](../src/main/java/com/lld/elevator/): each `Request` is queued per elevator and processed later. It is a request object without `execute()`, so it is command-like rather than the full pattern.

**Pitfalls:**
- Undo only works if commands are undone in reverse order (last in, first out). That is why history is a stack.
- Some actions can't be undone (an email was sent, a card was charged). They need a **compensating action** (a refund), not an undo.
- The invoker's stacks are not thread-safe. Keep one history per user or session.

**Interview questions:**

**Q24. ★ How would you design undo/redo for a text editor?**
- Every edit is a command with `execute()` and `undo()`. The command stores what it needs to reverse itself (position, deleted text).
- Keep two stacks. Undo pops from undo and pushes to redo; redo does the reverse; a new command clears redo.

**Q25. (Tricky) Why must a new action clear the redo stack?**
- The redo commands were recorded against the old text. After a new edit, their positions may point to the wrong place.
- Replaying them would corrupt the document.

**Q26. ★ Command vs strategy?**
- Strategy answers "**how** do I do this one job?" (several ways to pay, all for the same checkout).
- Command answers "**what** should be done?" It packs an action with its receiver and data, so it can be stored, queued, logged or undone.

**Q27. Is `Runnable` an example of the command pattern?**
- Yes, a command without undo. A lambda captures the action and its data, and an `ExecutorService` runs it later on another thread.

**Q28. (Tricky) How do you "undo" a payment or a sent email?**
- You can't undo them. Run a compensating command instead (refund, "please ignore" mail), and keep such commands off the undo stack.
- Another option is to store a snapshot of state and restore it. That is the memento pattern (section 10).

**Q29. How would you make commands survive a crash?**
- Write each command to a log before running it (like a database's write-ahead log). On restart, replay the log.
- Storing the full list of commands and rebuilding state from it is called **event sourcing**.

---

## 6. State

**Picture this:** A traffic light's button does different things at red, green and yellow. The light is the same object; its current state decides what happens.

**Intent:** Let an object change its behaviour when its internal state changes, by moving each state's behaviour into its own class.

**Spot it when:**
- The object has a clear lifecycle: vending machine, ATM, order (`PLACED -> PAID -> SHIPPED`), elevator, game turns.
- Every method starts with `if (status == X) ... else if (status == Y) ...`.
- The same action is allowed in one state and illegal in another ("can't dispense before payment").

**Structure:**
```text
VendingMachine (context)           <<interface>> State
  - state: State  ---------------->  + insertCoin(m, amount)
  - balance, stock                   + select(m, price)
  + insertCoin() -> state.insertCoin(this, ..)   ^        ^           ^
  + setState(next)                               |        |           |
                                         IdleState  HasMoneyState  SoldOutState

Transitions:  Idle --coin--> HasMoney --select, enough money--> Idle
                                       --select, last item-----> SoldOut
```

**Code:**
```java
static class HasMoneyState implements State {
  public void insertCoin(VendingMachine m, int amount) { m.balance += amount; }
  public void select(VendingMachine m, int price) {
    if (m.balance < price) {
      System.out.println("  need " + (price - m.balance) + " more");
      return;
    }
    m.stock--;
    System.out.println("  dispensed, change " + (m.balance - price));
    m.balance = 0;
    m.setState(m.stock == 0 ? new SoldOutState() : new IdleState()); // state picks next
  }
}

static class VendingMachine {                 // context: no if/else on status
  private State state = new IdleState();
  void insertCoin(int amount) { state.insertCoin(this, amount); }
  void select(int price)      { state.select(this, price); }
}
```
Full demo: [StateDemo.java](../src/main/java/com/lld/design_patterns/behavioural/StateDemo.java)

Output:
```text
select with no money:
  insert money first
insert 20, select:
  inserted 20, balance 20
  state IdleState -> HasMoneyState
  need 10 more
insert 20 more, select:
  inserted 20, balance 40
  dispensed, change 10
  state HasMoneyState -> SoldOutState
insert 10 after the last item:
  sold out, returned 10
```

**Where Java and Spring use it:**
- The Spring Statemachine project: states, events and transitions defined as config.
- Order, payment and booking lifecycles in most backends (`PENDING -> CONFIRMED -> CANCELLED`), often as an enum plus a table of allowed moves.
- Java enums can have a method body per constant, which is a compact state pattern for small machines.
- `Thread.State` is only an enum of states. It is not the pattern, because behaviour does not live in it.

**In this repo:**
- Full pattern: [vending_machine](../src/main/java/com/lld/vending_machine/) (`VendingMachineState`: Idle, Ready, Dispense, ReturnChange) and [tic_tac_toe](../src/main/java/com/lld/tic_tac_toe/) (`GameState`: XTurn, OTurn, Finish, run by `GameContext`).
- Enum + compare-and-set: [task_scheduler](../src/main/java/com/lld/task_scheduler/) moves `TaskStatus` with `AtomicReference.compareAndSet`, so two threads can't both start the same task.
- Status enums only: [hotel_management](../src/main/java/com/lld/hotel_management/) (`RoomStatus`), [movie_ticket_booking_system](../src/main/java/com/lld/movie_ticket_booking_system/) (`BookingStatus`), [chess_game](../src/main/java/com/lld/chess_game/) (turn switching).

**Pitfalls:**
- Too many tiny classes for a 3-state machine with one action. An enum with an allowed-moves map is enough there.
- Transitions are spread across state classes, so nobody sees the whole machine. Draw the transition table in your answer.
- Two threads acting on the same machine can both pass the same state check. Lock the context or use compare-and-set.

**Interview questions:**

**Q30. ★ (Tricky) State and strategy have the same class diagram. What is the difference?**
- Strategy is chosen by the client and rarely changes. Strategies don't know each other.
- State changes **itself** as actions happen. States know the next state (`Idle -> HasMoney`).
- Short version: strategy = "how to do it", state = "what I am right now".

**Q31. ★ Design a vending machine. What are the states and what happens on a wrong action?**
- States: Idle, HasMoney, Dispensing, SoldOut. Actions: insert coin, select, cancel, refill.
- A wrong action in a state (select in Idle) prints a message or throws `IllegalStateException`. It never changes the state.
- [vending_machine](../src/main/java/com/lld/vending_machine/) in this repo is the full version.

**Q32. (Tricky) When is an enum with a switch better than state classes?**
- When there are few states and the only question is "is this move allowed?". Use `EnumMap<Status, Set<Status>>` for allowed moves.
- Use classes when each state has real, different behaviour for several actions.

**Q33. Who should decide the next state: the state classes or the context?**
- States deciding: easy to add a state, but the full machine is spread out.
- Context or a transition table deciding: one place shows every move, easy to validate and test.
- Both are fine in an interview; say which one and why.

**Q34. ★ How do you make state changes thread-safe?**
- Two users on one machine can both see `HasMoney` and both get an item. Make the context's public methods `synchronized` (one lock per machine).
- For a status-only machine, use `AtomicReference.compareAndSet(expected, next)` as [task_scheduler](../src/main/java/com/lld/task_scheduler/) does.
- In a database: `UPDATE ... SET status = 'PAID' WHERE id = ? AND status = 'PENDING'`, and check the row count.

**Q35. Should you create a new state object on every transition?**
- If states have no fields (data lives in the context), create each one once and reuse it, or use enum constants.
- The demo uses `new` for clarity. The repo's `VendingMachine` builds its four states once in the constructor.

---

## 7. Iterator

**Picture this:** A TV remote's "next channel" button. You don't know how channels are stored inside the TV; you just press next until you are back at the start.

**Intent:** Give a way to visit each element of a collection one by one, without showing how the collection is stored.

**Spot it when:**
- You built a custom collection (playlist, order book, tree, paged results) and callers want `for (x : collection)`.
- The data is too big to load at once (pages from an API, rows from a database) and should be fetched as you go.
- Callers need several independent walks over the same data at the same time.

**Structure:**
```text
<<interface>> Iterable<T>                 <<interface>> Iterator<T>
  + iterator(): Iterator<T>  --creates-->   + hasNext(): boolean
          ^                                 + next(): T
          |                                 + remove()   (optional)
       Playlist (array inside)                    ^
                                                  |
                                     anonymous iterator (own cursor: index)
```
- Words: **external iteration** = you call `next()` yourself (for-each). **Internal iteration** = you pass a function and the collection loops (`forEach`, streams).

**Code:**
```java
static class Playlist implements Iterable<String> {
  private final String[] songs;
  public Iterator<String> iterator() {
    return new Iterator<>() {
      private int index = 0;                 // each iterator has its own cursor
      public boolean hasNext() { return index < songs.length; }
      public String next() {
        if (!hasNext()) throw new NoSuchElementException();
        return songs[index++];
      }
    };
  }
}

List<String> trap = new ArrayList<>(List.of("ORD-1", "ORD-2", "ORD-3"));
for (String o : trap) {                        // removing the second-last element
  if (o.equals("ORD-2")) trap.remove(o);       // does not throw, but skips ORD-3
}
Iterator<String> it = trap.iterator();         // the safe way to remove
while (it.hasNext()) { if (it.next().equals("ORD-1")) it.remove(); }
```
Full demo: [IteratorDemo.java](../src/main/java/com/lld/design_patterns/behavioural/IteratorDemo.java)

Output:
```text
play intro
play chorus
play outro
remove in for-each -> ConcurrentModificationException
  saw ORD-1
  saw ORD-2
no exception, ORD-3 never seen, list = [ORD-1, ORD-3]
iterator.remove() -> [ORD-3]
CopyOnWriteArrayList add in loop -> no exception, list = [A, B, A2, B2]
```

**Fail-fast vs fail-safe:**

| | Fail-fast | Fail-safe (snapshot or weakly consistent) |
|---|---|---|
| Examples | `ArrayList`, `HashMap`, `HashSet` iterators | `CopyOnWriteArrayList` (snapshot), `ConcurrentHashMap` (weakly consistent) |
| Change during the loop | Throws `ConcurrentModificationException`, best effort | No exception |
| How it works | Compares the list's `modCount` (change counter) with the value it saw at start | Loops over a copy, or reads the live table without locking |
| Sees changes made during the loop | Not applicable | Snapshot: never. Weakly consistent: maybe |
| Cost | Nothing extra | Snapshot: a full copy on every write |

**Where Java and Spring use it:**
- Every `Collection` is `Iterable`, which is what makes the for-each loop work.
- `Scanner` implements `Iterator<String>`. JDBC's `ResultSet.next()` is a database cursor in the same spirit.
- `Spliterator` is the iterator behind streams. It can split the data in parts for parallel streams.
- Spring Data returns `Page`/`Slice` for paged reads, and repositories can return a `Stream<T>` that reads rows lazily.

**In this repo:**
- None yet. Systems loop over their own lists and maps directly.
- Good places for it: [cricinfo_platform_system](../src/main/java/com/lld/cricinfo_platform_system/) (one iterator over every ball across innings and overs), and [lru](../src/main/java/com/lld/lru/) (walk from most to least recently used).

**Pitfalls:**
- Changing a collection inside its own for-each loop (see the trap in the demo).
- Calling `next()` without `hasNext()`. A correct iterator throws `NoSuchElementException`, not a wrong value.
- Returning the inner list itself instead of an iterator or a read-only view. Callers can then change your data.

**Interview questions:**

**Q36. ★ Fail-fast vs fail-safe iterators?**
- Fail-fast (`ArrayList`, `HashMap`) throw `ConcurrentModificationException` if the collection changes during the loop. They check a change counter.
- Fail-safe ones (`CopyOnWriteArrayList`, `ConcurrentHashMap`) never throw. They loop over a snapshot or a live, weakly consistent view.

**Q37. (Tricky) Removing the second-last element in a for-each loop doesn't throw. Why?**
- `hasNext()` only checks `cursor != size`. After the remove, size drops to the cursor value, so `hasNext()` is false.
- The loop ends before `next()` can check the change counter. No exception, and the last element is silently skipped.

**Q38. (Tricky) Does `ConcurrentModificationException` mean two threads are involved?**
- No. The usual cause is one thread changing a list inside its own loop.
- Also, it is "best effort": Java doesn't promise to throw it. Never use it to make code correct.

**Q39. How do you remove elements while looping?**
- `iterator.remove()`, or `list.removeIf(o -> ...)` (simplest).
- Or collect what to remove, then `removeAll` after the loop. Use `ListIterator` to add or replace while looping.

**Q40. (Tricky) Iterable vs Iterator: why not make the collection its own iterator?**
- `Iterable` is "I can give you a cursor". `Iterator` is the cursor, with a position.
- If the collection were its own iterator, two loops at once (a nested loop) would share one position and break. Each `iterator()` call returns a fresh cursor.

**Q41. How would you iterate over 10 million rows or a paged API without running out of memory?**
- Write a lazy iterator: hold one page; in `hasNext()`, when the page is used up, fetch the next page. Memory stays at one page.
- Spring Data's `Slice` or a repository `Stream<T>` (closed after use) do the same.

---

## 8. Visitor

**Picture this:** A tax inspector visits a bakery, a bookshop and a phone shop. Each shop just lets the inspector in; the inspector knows the rules for each kind of shop.

**Intent:** Add new operations to a fixed set of classes without editing those classes, by putting each operation in its own visitor class.

**Spot it when:**
- The set of types is stable (item kinds, AST nodes, file types), but new operations keep coming (tax, shipping, export, validation).
- You would otherwise add `calculateTax()`, `calculateShipping()`, `toXml()` ... to every class.
- You walk a tree of mixed node types (a composite, see [03](03-structural-patterns.md)) and do something different per type.

**Structure:**
```text
<<sealed interface>> Item                  <<interface>> ItemVisitor<R>
  + accept(visitor)                          + visitBook(Book)
     ^        ^          ^                   + visitFood(Food)
     |        |          |                   + visitElectronics(Electronics)
   Book     Food   Electronics                  ^                 ^
     accept(v) { return v.visitBook(this); }    |                 |
                                           TaxVisitor      ShippingVisitor
```

**Double dispatch, in two steps:**
- Java picks an **overridden** method by the object's real type at runtime, but picks an **overloaded** method by the variable's declared type at compile time.
- So `visitor.visit(item)` with `Item item` can't reach `visit(Book)`. Step 1: `item.accept(v)` runs `Book.accept` (real type of the item). Step 2: inside it, `this` is a `Book`, so `v.visitBook(this)` runs the right visitor method.

**Code:**
```java
record Book(String title, double price) implements Item {
  public <R> R accept(ItemVisitor<R> v) { return v.visitBook(this); }  // dispatch 2
}

static class TaxVisitor implements ItemVisitor<Double> {
  public Double visitBook(Book b)               { return 0.0; }        // tax-free
  public Double visitFood(Food f)               { return f.price() * 0.05; }
  public Double visitElectronics(Electronics e) { return e.price() * 0.18; }
}

// Java 21 alternative: sealed type + pattern matching switch, no accept() at all
static double tax(Item item) {
  return switch (item) {           // compile error if a permitted type is missing
    case Book b        -> 0.0;
    case Food f        -> f.price() * 0.05;
    case Electronics e -> e.price() * 0.18;
  };
}
```
Full demo: [VisitorDemo.java](../src/main/java/com/lld/design_patterns/behavioural/VisitorDemo.java)

Output:
```text
Book[title=LLD, price=500.0] tax=0.0 shipping=40.0 tax(switch)=0.0
Food[name=Rice, price=200.0, kg=5.0] tax=10.0 shipping=50.0 tax(switch)=10.0
Electronics[name=Mouse, price=1000.0] tax=180.0 shipping=100.0 tax(switch)=180.0
total tax = 190.0
```

**Where Java and Spring use it:**
- `Files.walkFileTree(path, FileVisitor)`: you get `visitFile()`, `preVisitDirectory()` and others while Java walks the tree.
- Annotation processors use `ElementVisitor` from `javax.lang.model`. Compilers walk syntax trees with visitors.
- Bytecode libraries (ASM's `ClassVisitor`), which Spring and Hibernate use under the hood.
- Spring's `BeanDefinitionVisitor` walks bean definitions to resolve `${...}` placeholders.

**In this repo:**
- None yet. [online_shopping_system](../src/main/java/com/lld/online_shopping_system/) would fit if tax and shipping rules differed by product category.

**Pitfalls:**
- Adding a new element type breaks every visitor: each needs a new `visitX` method. Use visitor only when types are stable.
- Visitors need to read the elements' data, so elements expose getters they might otherwise hide.
- It is hard to read for people who haven't seen double dispatch. In Java 21, the sealed switch is clearer.

**Interview questions:**

**Q42. ★ (Tricky) What is double dispatch, and why does visitor need `accept()`?**
- Java picks overloads by the declared type at compile time, so `visit(item)` on an `Item` variable can't choose `visit(Book)`.
- `accept()` first dispatches on the item's real type; inside it `this` has the exact type, so the second call picks the right visitor method.

**Q43. When should you use visitor, and when not?**
- Types fixed, operations growing: use visitor (or a sealed switch). Each new operation is one new class.
- Types growing, operations fixed: put a method on each class (plain polymorphism). Visitor would make every new type painful.

**Q44. (Tricky) How do sealed types and pattern matching replace visitor in Java 21?**
- A `sealed` interface lists all its subtypes. A `switch` over it with `case Book b ->` needs no `default`, and the compiler fails if a type is missing.
- That gives visitor's safety without `accept()` methods. Keep the classic visitor when operations must be objects you pass around or pick at runtime.

**Q45. Why not just write an `instanceof` chain?**
- Before sealed types, an `if/else instanceof` chain silently fell to `else` when a new type was added. Visitor gave a compile error instead.
- With a sealed type and a switch with no `default`, the compiler checks again, so that old reason is gone.

**Q46. Visitor vs strategy?**
- Strategy swaps **one algorithm** for one job, and it treats all inputs the same way.
- Visitor is **one operation with a branch per element type**, often run over a whole tree (a composite).

---

## 9. Mediator

**Picture this:** Planes at an airport don't talk to each other. Each one talks only to the control tower, and the tower decides who lands next.

**Intent:** Put the communication between many objects into one mediator object, so the objects don't refer to each other directly.

**Spot it when:**
- Many objects call each other in a web (A calls B and C, C calls A and D). Each change ripples everywhere.
- A flow has several steps across components (reserve stock, charge, ship) and a failure must undo earlier steps.
- Chat rooms, auction rooms, control towers, UI forms where one field enables another.

**Structure:**
```text
Without mediator (every pair linked):      With mediator (a star):

 Inventory <----> Payment                  Inventory    Payment    Shipping
     ^  \          ^                            \          |          /
     |   \         |                             +---> OrderMediator <--+
     v    +---> Shipping                          notify(event, id): decides
                                                  who acts next
```

**Code:**
```java
static class Payment {                      // a colleague: knows only the mediator
  void charge(String id) {
    boolean ok = !id.equals("ORD-2");       // pretend ORD-2's card is declined
    mediator.notify(ok ? Event.PAID : Event.PAYMENT_FAILED, id);
  }
}

static final class OrderMediator implements Mediator {
  private final Inventory inventory = new Inventory(this);
  private final Payment payment = new Payment(this);
  private final Shipping shipping = new Shipping();

  public void notify(Event event, String id) {   // the whole flow, in one place
    switch (event) {
      case STOCK_RESERVED -> payment.charge(id);
      case PAID           -> shipping.ship(id);
      case PAYMENT_FAILED -> inventory.release(id); // undo the earlier step
    }
  }
}
```
Full demo: [MediatorDemo.java](../src/main/java/com/lld/design_patterns/behavioural/MediatorDemo.java)

Output:
```text
order ORD-1:
  inventory: reserved stock for ORD-1
  payment: charged ORD-1
  shipping: shipped ORD-1
order ORD-2:
  inventory: reserved stock for ORD-2
  payment: declined ORD-2
  inventory: released stock for ORD-2
```

**Where Java and Spring use it:**
- Spring MVC's `DispatcherServlet` sits between handler mappings, controllers, view resolvers and exception handlers. None of them call each other.
- `ExecutorService` and `java.util.Timer`: tasks are handed to one coordinator instead of managing each other's threads.
- A message broker or event bus is a mediator for messages.
- In microservices, a **saga orchestrator** (one service that tells the others what to do, and undoes steps on failure) is a mediator.

**In this repo:**
- [notification_system](../src/main/java/com/lld/notification_system/) `EventBus` and [pub_hub](../src/main/java/com/lld/pub_hub/) `Broker`: publishers and subscribers only know the middle object.
- The service classes act as mediators: [ride_sharing_system](../src/main/java/com/lld/ride_sharing_system/) `RideSharingService` (riders, drivers, matching, fare) and [food_delivery_system](../src/main/java/com/lld/food_delivery_system/) `FoodDeliveryService` (customer, restaurant, delivery agent).

**Pitfalls:**
- The mediator becomes a **god class** that knows everything (see [05](05-anti-patterns-architecture-and-machine-coding.md)).
- All traffic goes through one object, so it can become a bottleneck and a single point of failure.
- Vague events (`notify("UPDATED")`) hide the flow. Use clear, named events.

**Interview questions:**

**Q47. ★ Mediator vs observer?**
- Observer: one subject broadcasts to many listeners, and doesn't care who reacts.
- Mediator: many objects talk through one coordinator, which knows them and decides who acts next. An event bus mixes the two ideas.

**Q48. (Tricky) Mediator vs facade?**
- Facade is one-way: clients call a simple front door, and the subsystem doesn't know the facade exists.
- Mediator is two-way: the colleagues know the mediator and call it, and it calls them back.

**Q49. Your mediator has grown to 2,000 lines. What do you do?**
- It has turned into a god class. Split it by flow (`OrderFlow`, `RefundFlow`), or model each flow as a state machine (section 6).
- If the steps are truly independent, switch to events (observer) so each component reacts on its own.

**Q50. (Tricky) Orchestration vs choreography: how do they map to patterns?**
- Orchestration = mediator: one orchestrator calls each service in turn and runs the undo steps on failure. The flow is easy to see, but it is a central point.
- Choreography = observer/pub-sub: each service reacts to events. Loosely coupled, but the full flow is hard to trace.

---

## 10. Memento

**Picture this:** A video game "save point". The game stores everything about your progress; later you load it and are back at that exact moment. You never see what is inside the save file.

**Intent:** Capture an object's state as a snapshot so it can be restored later, without exposing the object's private details.

**Spot it when:**
- "Undo", "restore", "rollback", "checkpoint", "save draft", "revert to the last version".
- Reversing each action one by one is hard, but saving "the state before" is easy.
- A long job must restart from where it stopped.

**Structure:**
```text
Cart (originator)                    History (caretaker)
  - items, coupon (private)            - stack: Deque<Memento>
  + save(): Memento   ----creates--->  + push(m) / pop()
  + restore(m)        <---gives back--   (holds snapshots, can't read them)

<<interface>> Memento  (no methods: opaque)
      ^
      |
Cart.State (private record: items copy, coupon)
```
- Words: the **originator** makes and reads snapshots. The **caretaker** only stores them.

**Code:**
```java
interface Memento {}                         // the caretaker sees nothing inside

static class Cart {
  private final List<String> items = new ArrayList<>();
  private String coupon = "none";
  private record State(List<String> items, String coupon) implements Memento {}

  Memento save() { return new State(List.copyOf(items), coupon); }  // copy the list
  Memento saveShallow() { return new State(items, coupon); }        // BUG on purpose

  void restore(Memento memento) {
    State s = (State) memento;               // only Cart knows the real type
    items.clear();
    items.addAll(s.items());
    coupon = s.coupon();
  }
}
```
Full demo: [MementoDemo.java](../src/main/java/com/lld/design_patterns/behavioural/MementoDemo.java)

Output:
```text
now:       [book, phone, laptop] coupon=SAVE10
restore 2: [book, phone] coupon=SAVE10
restore 1: [book] coupon=none
shallow restore lost everything: [] coupon=none
```
- The last line is the shallow-copy bug. The snapshot shares the live list, so `items.clear()` in `restore()` empties the snapshot too.

**Where Java and Spring use it:**
- JDBC savepoints: `connection.setSavepoint()` and later `connection.rollback(savepoint)`.
- `Serializable`: write an object's state to bytes and read it back later.
- Spring Batch saves a step's progress in an `ExecutionContext`, so a failed job restarts from the last checkpoint.
- Hibernate keeps a snapshot of each loaded entity and compares it at flush time to find changed fields ("dirty checking").

**In this repo:**
- None yet. [chess_game](../src/main/java/com/lld/chess_game/) would use it for "undo last move" (save the board before each move). An editor or a form "save draft" are other common asks.

**Pitfalls:**
- Shallow copies: a snapshot that shares a mutable list or object with the live state is not a snapshot (see the demo).
- Memory: full snapshots of a big object, taken often, add up fast. Cap the history or store only changes.
- A memento with public getters lets anyone read private state. Keep it opaque to the caretaker.

**Interview questions:**

**Q51. ★ Memento vs command for undo: which would you choose?**
- Command stores how to reverse each action. Small in memory, but every action must be reversible.
- Memento stores the whole state before the change. Always works and is simple, but costs memory.
- They mix well: a command can save a memento before it runs and restore it on `undo()`.

**Q52. How can the caretaker hold a snapshot without reading it?**
- Give it an opaque type: an empty `Memento` interface. The real class is a private nested record inside the originator.
- Only the originator can cast it back and read it.

**Q53. (Tricky) What goes wrong with a shallow copy in a memento?**
- The snapshot points to the same mutable list as the live object, so later edits change the "saved" state.
- In the demo it is worse: `restore()` clears the live list, which is the snapshot's list, so everything is lost. Copy every mutable field (`List.copyOf`) or keep state immutable.

**Q54. How do you stop snapshots from using too much memory?**
- Keep a bounded history (drop the oldest), or save a full snapshot every N steps and replay commands in between.
- Store only the fields that changed, or move old snapshots to disk.

---

## 11. Interpreter

**Picture this:** A recipe written in a short code ("2C flour + 1C milk") that any cook who knows the code can read and follow.

**Intent:** Represent the rules of a small language as a tree of objects, where each node knows how to evaluate itself.

**Spot it when:**
- Business rules must be data, not code: "free shipping if amount > 1000 AND (member OR first order)".
- Search filters, feature-flag conditions, simple formulas typed by users.
- Rare in LLD rounds. Mention it, but use a library (regex, an expression language) for anything big.

**Structure:**
```text
<<interface>> Expr  + eval(order): boolean
   ^ terminal (reads one fact)      ^ non-terminal (combines others)
   |                                |
 AmountAbove, IsMember,           And(left, right), Or(left, right)
 IsFirstOrder

Tree:          And
             /     \
   amount > 1000    Or
                  /    \
             member   firstOrder
```

**Code:**
```java
record AmountAbove(double limit) implements Expr {
  public boolean eval(Order o) { return o.amount() > limit; }
}
record And(Expr left, Expr right) implements Expr {
  public boolean eval(Order o) { return left.eval(o) && right.eval(o); }
}

Expr freeShipping = new And(new AmountAbove(1000), new Or(new IsMember(), new IsFirstOrder()));
freeShipping.eval(new Order(1500, true, false));   // true
```
Full demo: [InterpreterDemo.java](../src/main/java/com/lld/design_patterns/behavioural/InterpreterDemo.java)

Output:
```text
rule: (amount > 1000.0 AND (member OR firstOrder))
Order[amount=1500.0, member=true, firstOrder=false] -> free shipping: true
Order[amount=1500.0, member=false, firstOrder=false] -> free shipping: false
Order[amount=500.0, member=true, firstOrder=true] -> free shipping: false
```

**Where Java and Spring use it:**
- `java.util.regex.Pattern` compiles a regex into a tree of nodes, then runs it against text.
- Spring Expression Language (SpEL): `parser.parseExpression("amount > 1000").getValue(ctx)`. `@PreAuthorize("hasRole('ADMIN')")` and `@Value("#{...}")` use it.
- `SimpleDateFormat` and `MessageFormat` read small pattern languages.

**In this repo:**
- None yet. [online_shopping_system](../src/main/java/com/lld/online_shopping_system/) discounts would use it if offers were written as rules by an admin.

**Pitfalls:**
- Each grammar rule becomes a class. A big grammar becomes many classes and is slow. Use a parser library instead.
- The pattern does not include parsing text into the tree. That is a separate job.

**Interview questions:**

**Q55. When does interpreter make sense in an LLD answer?**
- When rules change often and are set by non-developers (discount rules, alert conditions). The rules are stored as data and evaluated at runtime.
- For anything larger, say you would use SpEL, regex or a rules engine instead of hand-writing classes.

**Q56. Interpreter vs composite?**
- Same tree shape. Terminal expressions are the leaves; `And`/`Or` are the composite nodes.
- Composite is about part-whole structure; interpreter gives that tree a meaning through `eval()`.

**Q57. (Tricky) Is it safe to let users type expressions that the server evaluates?**
- Not with a full expression language: a user-written SpEL string can call any method. Use a restricted context (SpEL's `SimpleEvaluationContext`) or your own small grammar, like the demo, that only knows safe operations.

---

## 12. Strategy vs State vs Template Method vs Command

These four are the most confused in interviews. Three of them have nearly the same class diagram; the difference is **intent** and **who decides**.

| | Strategy | State | Template Method | Command |
|---|---|---|---|---|
| Question it answers | How should this one job be done? | What am I now, and what does this action do now? | Which steps of a fixed recipe differ? | What should be done, now or later? |
| Mechanism | Composition: context has an interface | Composition: context hands each call to its current state | Inheritance: abstract base class | An object that wraps an action, its receiver and data |
| Who picks or changes it | The client, at setup or runtime | The states themselves, as actions happen | Fixed when you pick the subclass | The client creates it; an invoker runs or queues it |
| Do the variants know each other? | No | Yes: a state knows the next state | No; each child knows its parent | No |
| Swap at runtime? | Yes, by the client | Yes, by itself | No | Not applicable: each command is one request |
| Undo, queue, log? | No | No | No | Yes, that is its purpose |
| Typical LLD use | Payment, pricing, eviction, matching | Vending machine, ATM, order lifecycle | Report export, payment flow steps | Undo/redo, job queue, scheduler |
| In this repo | [parking_lot](../src/main/java/com/lld/parking_lot/) `FeeStrategy` | [vending_machine](../src/main/java/com/lld/vending_machine/) | none yet ([ATM_system](../src/main/java/com/lld/ATM_system/) could) | [task_scheduler](../src/main/java/com/lld/task_scheduler/) |

**Tell them apart in 10 seconds:**
- "Pick one of several ways" → strategy.
- "It behaves differently depending on its status, and the status moves on its own" → state.
- "Same steps, one or two steps differ" → template method.
- "Store the action to run later, retry, or undo" → command.

**Q58. ★ (Tricky) The interviewer says your state classes "are just strategy". How do you answer?**
- The diagrams match, but in state the objects change the context's state themselves (`m.setState(new SoldOutState())`), and each state knows the next one.
- In strategy, the client picks it once and the strategies never swap each other.

**Q59. Which of these four can you write with plain lambdas?**
- Strategy and command: yes, they are often one-method interfaces (`Comparator`, `Runnable`).
- Template method: pass lambdas into one fixed method instead of subclassing (the `JdbcTemplate` style).
- State: awkward, because a state usually has several methods plus transitions. Use classes or enum constants.

---

## All questions (self-test)

Cover the answers and try each one aloud. ★ = asked most often. (Tricky) = a trap question.

| # | Question | Section |
|---|---|---|
| 1 | ★ Why use strategy instead of an if-else on the payment type? | [1. Strategy](#1-strategy) |
| 2 | ★ How would you add a new payment type, say "pay later"? | [1. Strategy](#1-strategy) |
| 3 | Do you still need one class per strategy in modern Java? | [1. Strategy](#1-strategy) |
| 4 | (Tricky) The caller picks the strategy with a switch. Did we gain anything? | [1. Strategy](#1-strategy) |
| 5 | (Tricky) Is a strategy object thread-safe? | [1. Strategy](#1-strategy) |
| 6 | Strategy vs dependency injection: are they the same? | [1. Strategy](#1-strategy) |
| 7 | ★ Observer vs pub-sub: what is the difference? | [2. Observer](#2-observer) |
| 8 | ★ (Tricky) One observer throws an exception or takes 5 seconds. What happens to the order? | [2. Observer](#2-observer) |
| 9 | How do you make the subject thread-safe? | [2. Observer](#2-observer) |
| 10 | (Tricky) What is the lapsed listener problem? | [2. Observer](#2-observer) |
| 11 | ★ How do Spring events work? When would you use `@TransactionalEventListener`? | [2. Observer](#2-observer) |
| 12 | Push model vs pull model? | [2. Observer](#2-observer) |
| 13 | ★ Template method vs strategy? | [3. Template Method](#3-template-method) |
| 14 | Why should the template method be `final`? | [3. Template Method](#3-template-method) |
| 15 | What is a hook method? How is it different from an abstract method? | [3. Template Method](#3-template-method) |
| 16 | (Tricky) Is Spring's `JdbcTemplate` a template method? | [3. Template Method](#3-template-method) |
| 17 | What does "Hollywood principle" mean here? | [3. Template Method](#3-template-method) |
| 18 | ★ Where have you seen chain of responsibility in real code? | [4. Chain of Responsibility](#4-chain-of-responsibility) |
| 19 | (Tricky) In chain of responsibility, does only one handler act, or all of them? | [4. Chain of Responsibility](#4-chain-of-responsibility) |
| 20 | What if nobody in the chain handles the request? | [4. Chain of Responsibility](#4-chain-of-responsibility) |
| 21 | ★ How would you design an ATM cash dispenser with this pattern? | [4. Chain of Responsibility](#4-chain-of-responsibility) |
| 22 | How do you make a chain thread-safe and easy to change? | [4. Chain of Responsibility](#4-chain-of-responsibility) |
| 23 | Chain of responsibility vs decorator? | [4. Chain of Responsibility](#4-chain-of-responsibility) |
| 24 | ★ How would you design undo/redo for a text editor? | [5. Command](#5-command) |
| 25 | (Tricky) Why must a new action clear the redo stack? | [5. Command](#5-command) |
| 26 | ★ Command vs strategy? | [5. Command](#5-command) |
| 27 | Is `Runnable` an example of the command pattern? | [5. Command](#5-command) |
| 28 | (Tricky) How do you "undo" a payment or a sent email? | [5. Command](#5-command) |
| 29 | How would you make commands survive a crash? | [5. Command](#5-command) |
| 30 | ★ (Tricky) State and strategy have the same class diagram. What is the difference? | [6. State](#6-state) |
| 31 | ★ Design a vending machine. What are the states and what happens on a wrong action? | [6. State](#6-state) |
| 32 | (Tricky) When is an enum with a switch better than state classes? | [6. State](#6-state) |
| 33 | Who should decide the next state: the state classes or the context? | [6. State](#6-state) |
| 34 | ★ How do you make state changes thread-safe? | [6. State](#6-state) |
| 35 | Should you create a new state object on every transition? | [6. State](#6-state) |
| 36 | ★ Fail-fast vs fail-safe iterators? | [7. Iterator](#7-iterator) |
| 37 | (Tricky) Removing the second-last element in a for-each loop doesn't throw. Why? | [7. Iterator](#7-iterator) |
| 38 | (Tricky) Does `ConcurrentModificationException` mean two threads are involved? | [7. Iterator](#7-iterator) |
| 39 | How do you remove elements while looping? | [7. Iterator](#7-iterator) |
| 40 | (Tricky) Iterable vs Iterator: why not make the collection its own iterator? | [7. Iterator](#7-iterator) |
| 41 | How would you iterate over 10 million rows or a paged API without running out of memory? | [7. Iterator](#7-iterator) |
| 42 | ★ (Tricky) What is double dispatch, and why does visitor need `accept()`? | [8. Visitor](#8-visitor) |
| 43 | When should you use visitor, and when not? | [8. Visitor](#8-visitor) |
| 44 | (Tricky) How do sealed types and pattern matching replace visitor in Java 21? | [8. Visitor](#8-visitor) |
| 45 | Why not just write an `instanceof` chain? | [8. Visitor](#8-visitor) |
| 46 | Visitor vs strategy? | [8. Visitor](#8-visitor) |
| 47 | ★ Mediator vs observer? | [9. Mediator](#9-mediator) |
| 48 | (Tricky) Mediator vs facade? | [9. Mediator](#9-mediator) |
| 49 | Your mediator has grown to 2,000 lines. What do you do? | [9. Mediator](#9-mediator) |
| 50 | (Tricky) Orchestration vs choreography: how do they map to patterns? | [9. Mediator](#9-mediator) |
| 51 | ★ Memento vs command for undo: which would you choose? | [10. Memento](#10-memento) |
| 52 | How can the caretaker hold a snapshot without reading it? | [10. Memento](#10-memento) |
| 53 | (Tricky) What goes wrong with a shallow copy in a memento? | [10. Memento](#10-memento) |
| 54 | How do you stop snapshots from using too much memory? | [10. Memento](#10-memento) |
| 55 | When does interpreter make sense in an LLD answer? | [11. Interpreter](#11-interpreter) |
| 56 | Interpreter vs composite? | [11. Interpreter](#11-interpreter) |
| 57 | (Tricky) Is it safe to let users type expressions that the server evaluates? | [11. Interpreter](#11-interpreter) |
| 58 | ★ (Tricky) The interviewer says your state classes "are just strategy". How do you answer? | [12. Strategy vs State vs Template Method vs Command](#12-strategy-vs-state-vs-template-method-vs-command) |
| 59 | Which of these four can you write with plain lambdas? | [12. Strategy vs State vs Template Method vs Command](#12-strategy-vs-state-vs-template-method-vs-command) |
