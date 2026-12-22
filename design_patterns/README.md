# Design Patterns Guide

Everything an LLD or machine-coding round expects you to know about design: SOLID, all 23 classic patterns, anti-patterns, architecture styles, and how to run a 90-minute round. Each pattern has a small runnable Java demo and interview questions.

## The files, in study order

| # | File | What's inside | Questions |
|---|---|---|---|
| 1 | [Principles: SOLID, clean design and UML](01-principles-solid-and-uml.md) | each SOLID principle as a violation and its fix; DRY, KISS, YAGNI; composition over inheritance; coupling and cohesion; programming to interfaces; a UML class-diagram cheat sheet; the "problem clue → pattern" table for all 23 patterns | 39 |
| 2 | [Creational patterns](02-creational-patterns.md) | Singleton, Factory Method (and the simple factory), Abstract Factory, Builder, Prototype | 26 |
| 3 | [Structural patterns](03-structural-patterns.md) | Adapter, Decorator, Proxy, Facade, Composite, Bridge, Flyweight; decorator vs proxy vs adapter vs facade | 30 |
| 4 | [Behavioural patterns](04-behavioural-patterns.md) | Strategy, Observer, Template Method, Chain of Responsibility, Command, State, Iterator, Visitor, Mediator, Memento, Interpreter; strategy vs state vs template method vs command | 59 |
| 5 | [Anti-patterns, architecture and the machine-coding round](05-anti-patterns-architecture-and-machine-coding.md) | anti-patterns and code smells; layered vs hexagonal vs clean architecture; package by layer vs by feature; thread safety; the 90-minute round, what interviewers score, the 10 common mistakes and follow-ups; which patterns each system in this repo uses | 42 |
| | **Total** | | **196** |

★ marks the most-asked questions and (Tricky) marks traps where the obvious answer is wrong. Every file ends with a self-test table.

## Every pattern has

- **Picture this:** an everyday analogy.
- **Intent** and **Spot it when:** the clues in a problem statement that call for it.
- **Structure:** a small class diagram.
- **Code:** the key part, a link to the full demo, and its real output.
- **Where Java and Spring use it**, and **In this repo:** the systems here that use it.
- **Pitfalls** and **interview questions**.

## The demos

All 29 demos are in [`src/main/java/com/lld/design_patterns/`](../src/main/java/com/lld/design_patterns/), grouped as `principles/`, `creational/`, `structural/` and `behavioural/`. Each is one small file with a `main` that prints what happens.

| Group | Demos |
|---|---|
| Principles | SingleResponsibility, OpenClosed, LiskovSubstitution, InterfaceSegregation, DependencyInversion |
| Creational | Singleton, SingletonBreak, FactoryMethod, AbstractFactory, Builder, Prototype |
| Structural | Adapter, Decorator, Proxy, Facade, Composite, Bridge, Flyweight |
| Behavioural | Strategy, Observer, TemplateMethod, ChainOfResponsibility, Command, State, Iterator, Visitor, Mediator, Memento, Interpreter |

Run one from the repo root (Java 21):

```bash
javac -d out $(find src/main/java/com/lld/design_patterns -name '*.java')
java -cp out com.lld.design_patterns.creational.BuilderDemo
```

## How to use it

1. Read file 1, and learn the clue → pattern table at its end by heart.
2. Read files 2–4 one pattern at a time: read the section, run the demo, then answer its questions without looking.
3. Read file 5 before your first mock machine-coding round, and reread its 90-minute plan before every real one.
4. Practise on the systems in this repo: pick one, close the code, design it in 90 minutes, then compare with the folder.
