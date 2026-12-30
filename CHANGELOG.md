# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project
adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

Each release's section is also the body of its
[GitHub Release](https://github.com/aether-framework/aether-weaver/releases) — the release workflow
reads it out of this file, so there is one copy of it and it cannot drift.

## [Unreleased]

Nothing yet.

## [0.1.4] - 2026-12-30

### Fixed

- **A declaration changes only the method it selects.** Resolved declarations were grouped by
  method name, and their positions — element indices of the selected body — were replayed in
  every method of that name. A handler meant for one overload ran in the others, an injection
  into one constructor ran in all of them, and a capturing handler, a `@Redirect` or a `@Wrap` on
  an overloaded method made a correct weave fail verification (`AW4001`, `AW4004`). A method with
  a compiler bridge — anything that implements a generic interface, such as `Comparable` or
  `Function` — was woven into its bridge as well, and the class passed the engine's own
  verification but was refused by the JVM with `VerifyError`. Declarations are now grouped by
  name and descriptor, and only that method is rewritten.
- **`HEAD` runs once when a method body starts with a loop.** The call was placed in front of the
  first instruction but behind the label before it, which is where the back edge of a loop at the
  start of the body jumps to. The handler then ran on every iteration and saw the current value of
  the argument rather than the argument. It is now placed ahead of every label of the body.
  Constructors were not affected.
- **A woven class keeps its own class annotations.** The `@Woven` stamp was written as a
  `RuntimeVisibleAnnotations` attribute of its own, which replaced the attribute the class already
  had, so every runtime-visible class annotation — `@Deprecated`, a framework's `@Entity` or
  `@Component` — was lost under the default detail level of every driver. The stamp now adds
  `@Woven` to the class's own annotations and replaces a `@Woven` already there.

### Security

- **The Maven plugin writes classes only below its configured output directories.** The `weave`
  goal with `weaveDependencies` writes each woven dependency class only below
  `dependencyOutputDirectory`, and the `stubs` goal writes each stub only below its stub tree. A
  class the goal is to write whose name would place it anywhere else fails the goal, with a message
  naming the class name, where it came from and the directory.

## [0.1.3] - 2026-12-09

### Fixed

- **Type annotations inside a method body now follow the code they describe.** A type annotation
  on a local variable, a cast, an `instanceof`, a `new` or a method reference names its target by
  bytecode offset, and one on a `catch` parameter by exception-table index. The Class-File API
  treats both attributes as unstable and copies them byte for byte into a transformed body, so
  after an injection they kept the offsets of the body as it was before. The annotation then
  described the wrong instructions — silently — or, where an offset landed inside an injected
  instruction, made the class unreadable: verification failed with `AW4090` (`Bytecode offset out
  of range`), and under `onError=fail` the class could not be loaded at all. Injection, member
  merging, extension call rewriting and class remapping now rebuild these attributes from their
  labels, and a `catch` parameter's annotation is pointed at its handler's entry after the
  exception table has been cut around injected code. Found weaving `SimpleTerminalConsole.start()`
  from terminalconsoleappender, whose local `terminal` carries a Checker Framework `@Nullable`.

## [0.1.2] - 2026-12-09

### Added

- **`Weaver.weave(String, ByteSupplier, ClassLoader)`**, the deferred-bytes overload with a
  loader to resolve the class hierarchy through. The two-argument form now delegates to it with
  `null`, so its behaviour is unchanged.

### Fixed

0.1.1 threaded a class loader into stack-map generation and verification, but three drivers still
called `Weaver.weave` without one, so the engine fell back to the platform class loader. A target
whose frames merge types the platform loader cannot see — two subclasses meeting at a branch join,
for instance — could not be written: `AW4004` (`Could not resolve class …`), and the class stayed
unwoven. Targets whose frames merge only JDK types were unaffected.

- **`WeavingClassLoader`** now hands itself to the engine.
- **The `weave` and `weave-tests` goals** resolve through a loader over the classes directory and
  the compile (or test) classpath, and **`weaveDependencies`** through one over each artefact,
  with that loader as its parent. Before, the build-time path could not weave a class of the
  module whose frames merge two of the module's own types.
- **The testkit's `Weaving.weave(Class)`** resolves through the target's own class loader, so a
  fixture defined by an isolated loader weaves as it would at load time.

## [0.1.1] - 2026-09-15

### Fixed

- **Load-time weaving of application types now verifies.** On the load-time path, stack-map
  generation and verification resolved the class hierarchy through the system class loader, so
  a weave into a class whose method frames merge the application's own types was rejected —
  dropped silently under `verification=report`, or reported as `AW4001` (or a
  `Could not resolve class` from the Class-File API) under `verification=strict`. The defining
  class loader is now threaded from the agent through the injection, merge and verification
  steps, all of which build through `FrameSupport.forLoadTime(loader)`. Weaves whose signatures
  reference only JDK types were unaffected, which is why the failure looked selective.

## [0.1.0] - 2026-08-31

The first release. Everything below is new, so this entry describes the shape of the framework
rather than a list of changes.

### Added

#### 🧬 The weaving model

- **`@Weave`** — a plain Java class becomes a weave and names the classes it modifies, by class
  literal or by binary name, never both.
- **Three handler annotations.** `@Inject` runs your code inside a target method and the matched
  instruction still runs; `@Redirect` replaces one operation — a call, a field access, a `new` —
  and the original never happens; `@Wrap` hands the operation over as an `Operation` the handler
  may perform, repeat or skip.
- **Four member annotations.** `@Shadow` declares a member the target already has, `@Unique` adds
  one that cannot collide, and `@Accessor` and `@Invoker` reach a field or method the target keeps
  to itself.
- **`@Local`** captures a local variable of the target method, optionally writing it back.
- **`@Group`** lets several declarations answer for one another, so a weave written against a
  target that legitimately varies can require that at least one of its alternatives matched.
- **Nine injection points** — `HEAD`, `RETURN`, `TAIL`, `INVOKE`, `INVOKE_AFTER`, `FIELD`, `NEW`,
  `CONSTANT` and `THROW` — each with slices, ordinals and shifts where the point supports them.
- **A selector grammar** for naming members: `greet()`, `Gateway.send(Payment)`, `get():String`,
  `*(*)`, and descriptor form for the cases a Java signature cannot express.
- **`@Woven`** stamps every class the engine rewrote, so a woven artefact says so about itself.

#### ⚙️ The engine

- A `byte[]` to `byte[]` weaving engine built on **`java.lang.classfile`** and nothing else. ASM,
  Javassist, Byte Buddy and cglib are banned dependencies in every module, tests included, and the
  build fails if one arrives transitively.
- **Deterministic planning.** Every modification for a class is ordered before a byte is written,
  and weaving the same class file under one plan, one weaver version and one detail level gives
  back the same bytes. Nothing woven records where it was built, or when.
- **A policy gate** that runs before any rewriting and refuses Aether Weaver's own classes,
  `java.*` and every other JDK prefix not explicitly reopened, class files below major version 50,
  and classes from signed jars. A refusal hands the original bytes back unchanged.
- **Structural weaving** — merged members, accessors and invokers — applied separately from the
  body-rewriting injectors, with self-checks that catch malformed exception ranges and unbound
  labels that `ClassFile.verify` does not.
- **132 diagnostics** in one enum: 127 reportable codes and 5 reserved, banded by number into 13
  categories, each carrying its own severity rather than deriving it from its digits.

#### 🚗 Four drivers, one engine

- **`aether-weaver-maven-plugin`** — build-time weaving with four goals: `weave`
  (`process-classes`), `weave-tests` (`process-test-classes`), `stubs` (`generate-sources`) and
  `audit`, which runs without a project.
- **`aether-weaver-agent`** — load-time weaving through `premain` and `agentmain`, declaring both
  `Can-Retransform-Classes` and `Can-Redefine-Classes`.
- **`aether-weaver-runtime`** — `WeavingClassLoader` for weaving inside a running application,
  plus classpath weave discovery and the layered configuration model.
- **`aether-weaver-testkit`** — a JUnit 5 extension that weaves in memory, `WovenAssert` for
  asserting on the result, and golden-file comparison for when the bytes themselves are the thing
  under review.

  The Maven plugin, the agent and the weaving class loader are proven to produce **byte-identical
  output** by an end-to-end test that weaves one fixture all three ways and compares digests — with
  a companion test asserting the fixture really was modified, so three drivers that all did nothing
  cannot pass it.

#### ✅ Compile-time checking

- **`aether-weaver-processor`**, a JSR 269 annotation processor that validates weaves against the
  source and emits the weave manifest (`META-INF/aether/weaves.json`) the build-time driver reads.
- The processor and the engine report the **same diagnostic code** for the same mistake, so a code
  learned once means the same thing at compile time, at build time and at load time.

#### 🧩 The plugin SPI

- **`WeaverPlugin`** contributes injection points and injectors under its own namespace, so two
  plugins cannot collide and a weave names a contribution as `@At(custom = "acme:AFTER_LOGGING")`.
- **Contained failure.** A plugin that throws while being instantiated, while contributing, while
  planning or while a class is being woven is caught at the perimeter and reported against *its*
  identity — `AW3114` through `AW3117` — rather than the engine's.
- **`PluginDiagnosticId`** lets a plugin report in its own namespace rather than borrowing an
  engine code.

#### 💻 Tooling

- An **IntelliJ IDEA plugin** with completion for merged members and selectors, six inspections
  whose codes match the annotation processor's, quick fixes, intentions, gutter markers in both
  directions between a weave and its target, inlay hints, and a *Weaves* tool window. On the
  [JetBrains Marketplace](https://plugins.jetbrains.com/vendor/splatgames-software), and buildable
  from source.

#### 📦 Distribution and build

- **`aether-weaver-bom`** versions every artefact from one import.
- **No third-party dependency reaches a consumer's runtime classpath.** The annotations the
  framework compiles against have CLASS retention and `provided` scope. What the Maven plugin and
  the testkit compile against — Maven's own API, JUnit — is `provided` too, and is what the build
  using them already has.
- **A classpath library.** No `module-info.java` anywhere; every published jar carries a stable
  `Automatic-Module-Name` instead.
- **Reproducible builds** — two clean builds produce byte-identical jars, and CI fails the run if
  they do not.
- CI builds on Linux, Windows and macOS, under a non-English locale and timezone, and against the
  next JDK's early-access build for warning.

#### 📚 Documentation

- A **58-page documentation site** at
  [software.splatgames.de/docs/aether-weaver](https://software.splatgames.de/docs/aether-weaver/).
  Every change to it is built by the real Writerside builder in CI, which fails on any error or
  warning in its report.
- **Complete JavaDoc**: every type, nested type, field, constant, constructor and method of the
  seven published modules, regardless of visibility, with a test that fails the build when one is
  missing.

### Known limitations

Stated here because a first release that hides its edges is worse than one that names them.

- **`api.experimental` is experimental**, and says so on every type in it. Extension methods live
  there, and no compatibility guarantee is stated for those declarations.
- **Plugin discovery is opt-in.** A `WeaverPlugin` is installed by a program that builds its own
  `Weaver` — `Weaver.builder().plugin(…)` or `discoverPlugins(loader)`. The shipped drivers do not
  scan the classpath for third-party plugins.
- **The agent jar is not self-contained.** `-javaagent:aether-weaver-agent.jar` needs
  `aether-weaver-runtime`, `-engine` and `-api` on the system classpath; the jar carries the
  manifest entries and the transformer, not its dependencies.
- **The agent stops reporting after start-up.** Diagnostics raised once start-up has finished are
  not drained, so they are never printed.
- **Build-time weaving is silently a no-op without the annotation processor**, and current `javac`
  releases do not run a classpath processor unless `<proc>full</proc>` asks them to. A build
  missing either one stays green and weaves nothing.
- **Four configuration keys parse and resolve without deciding anything**:
  `aether.weaver.phase`, `weave[name].priority`, `injector[name].enabled` and the package list in
  `policy.allowPackage`. They are documented as inert rather than removed.
- **There is no Gradle plugin.** A Gradle build can declare and compile-check weaves; applying them
  means the agent or the runtime driver.

[Unreleased]: https://github.com/aether-framework/aether-weaver/compare/v0.1.4...HEAD
[0.1.4]: https://github.com/aether-framework/aether-weaver/compare/v0.1.3...v0.1.4
[0.1.3]: https://github.com/aether-framework/aether-weaver/compare/v0.1.2...v0.1.3
[0.1.2]: https://github.com/aether-framework/aether-weaver/compare/v0.1.1...v0.1.2
[0.1.1]: https://github.com/aether-framework/aether-weaver/compare/v0.1.0...v0.1.1
[0.1.0]: https://github.com/aether-framework/aether-weaver/releases/tag/v0.1.0
