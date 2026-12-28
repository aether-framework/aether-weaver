# Documentation site - style and structure standard

This file is the contract for every page in `docs/`. Writers follow it, reviewers measure against it, and the page gate
checks what a script can check. The commands are in [README.md](README.md).

**The reader.** A Java developer who must change what a compiled class does without editing its source: a class of a library,
of a framework, or of their own code that many callers share. They know Java and Maven, have heard of bytecode, and may know Mixin
or an AOP framework, but do not know the Class-File API. They arrive with one question, scan, and leave when it is answered.

| Mark | Meaning |
| --- | --- |
| `[gate]` | A script checks it. A violation fails the page. |
| `[warn]` | A script reports it. The writer or reviewer decides. |
| no mark | A reviewer checks it. |

If two rules collide, the higher one in this order wins: true, useful, complete for the task, short, uniform.

---

## 1. Principles

1. **Answer first.** The first screen holds what the reader came for: the code, the table, the message. Background comes later.
2. **Start with the conversation, not with types.** Say who sends what to whom and what comes back, then show the code for it.
3. **One page, one question.** Every page is an entry page: it can be finished without following a link.
4. **Say what happens when it does not match.** A selector that finds nothing, a target that never loads, a class the policy
   refuses: say what the reader sees then, with its diagnostic code. Every task page ends with a check that the reader can perform:
   a line the woven class prints, a diagnostic in the build log, a test that passes. "No exception" is no check.
5. **One home per fact.** One page explains a fact fully; every other page says at most one sentence and links there. The
   API documentation owns signatures.

---

## 2. Truth

1. Every sample is compiled, and every output shown comes from a test that asserts it.
2. Every statement about behavior can be pointed to a line of code, a test, or a run. The API documentation is not proof.
3. Never name a class, method, option, property, message, or exception that does not exist.
4. The site describes the released version in `%version%` as it is specified. It does not describe defects, does not
   warn about them, shows no workaround, and names no issue number. Report a defect in the issue tracker instead.
5. State only what is certain. If an outcome is specified only in part, write the certain part: "the value is not
   overwritten".
6. A design limit is not a defect. State it openly where the reader would expect otherwise:
   - A weave changes a class only when that class passes through a driver. A class that never loads is never woven.
   - An instance weave is copied into its target; the weave class itself never loads.
   - A class that is already loaded cannot gain members. An agent attached late weaves it only if the weave adds none.
   - The standard policy never weaves `java.*`, other JDK packages, or Aether Weaver itself. The goal for dependencies and the
     weaving class loader refuse signed jars unless the configuration allows them.
   - A weave cannot add an interface to its target.
7. State what is lost where it can happen, on the page itself and not behind a link: a class that loads unwoven, a weave that
   matched nothing, a field initializer that does not travel with a merged field, a process that halts.
8. Say what happens to a declaration that matches nothing, matches too much, or does not fit, and name the diagnostic code:
   `AW1043`. Link a code with `<a href="diagnostic-codes.topic" anchor="aw1043">AW1043</a>` where its summary or cure helps the
   reader. A code on a page must exist in `DiagnosticCode`. `[gate]`
9. Name the time wherever it matters: whether something happens while `javac` runs, while the build weaves, when a class loads,
   or in a test.
10. Give advice only with a consequence you can show. "Always set `require`" is padding: say what `require = 1` protects and
    what the build prints when the method changes and the weave matches nothing.
11. No figures about speed, and no comparison with other libraries.
12. A security weakness never goes on a page, into a sample, or into a public issue. `SECURITY.md` says where it goes.

---

## 3. Structure of the site

`PAGES.tsv` lists every page with its section, file, kind, and title, and the table of contents is generated from it. A section is a
folder with one hub (order 0). Sections appear in the order of the file. A page's title in the topic is the title in `PAGES.tsv`.

**Order of ideas.** A page uses only ideas of its own step or an earlier one. A later idea gets one plain sentence or a link.

| Step | The reader's question | Idea |
| --- | --- | --- |
| 1 | How do I run my code inside a method of another class? | weave, target, handler, `@Inject`, `Point.HEAD`, selector, the annotation processor, the goal `weave` |
| 2 | How do I change what the method does? | `Callback`, `ReturnableCallback`, cancel, `@Redirect`, `@Wrap`, `@Local` |
| 3 | How do I reach the target's own members? | `@Shadow`, `@Unique`, `@Accessor`, `@Invoker`, instance and static weaves |
| 4 | When does the weaving happen? | driver: Maven plugin, Java agent, weaving class loader, testkit; configuration |
| 5 | How do I know that it works? | testkit, golden files |
| 6 | It did not apply. Why? | diagnostic codes, explain report, dump, `require` and `allow` |
| 7 | Several weaves meet in one method. | priority, order, groups |
| 8 | What may be woven, and by whom? | weave policy, manifests, signed jars, limits |
| 9 | I need a place or an operation that does not exist. | `WeaverPlugin`, injection point factory, injector factory |

---

## 4. Words

One word per thing, no synonym for variety. `[warn]`

| Word | Means | Not |
| --- | --- | --- |
| weave | the class annotated with `@Weave` that says what changes in another class | mixin, aspect |
| target | the class that a weave changes | host, victim |
| handler | a method of the weave that the woven code calls | advice, hook, callback method |
| selector | the text that names a member, such as `total()` or `Cart.add(Item)` | pointcut, pattern, if the selector is meant |
| injection point | the place inside a method where a handler runs: `HEAD`, `INVOKE`, and the others | join point, location |
| injector | what happens there: inject, redirect, wrap | |
| driver | what hands class files to the engine and decides when: Maven plugin, Java agent, weaving class loader, testkit | transformer, runner |
| engine | the part that turns the bytes of a class into woven bytes | weaver, unless the class `Weaver` is meant |
| woven | changed by a weave | patched, transformed |
| manifest | the file `META-INF/aether/weaves.json` that the annotation processor writes | index, descriptor |
| diagnostic code | `AW` and four digits | error code |
| plugin | a `WeaverPlugin` that adds injection points or injectors; say "Maven plugin" or "IntelliJ plugin" for the others | extension, unless extension methods are meant |

- **Introduce a term** by the situation, then what the reader does, then the name. "The checkout must log every payment, but its
  class belongs to a library. Write a class that names `Checkout` and says what to add. That class is a weave."
- Put the reader's words and ours together once, in the lead: "Inject a handler at the start of a method, the way a mixin does."
  Search finds both.
- **One story:** a shop library with a class `Checkout` that totals a `Cart` and asks a `PriceList` for prices. The reader cannot
  edit the library. Weaves log, change totals, refuse empty carts, and count calls. Another domain only where the task needs it.
  No games. Samples live in packages below `com.example`, never below `de.splatgames.aether.weaver`: the policy refuses those.

---

## 5. Page kinds

Leave out a part that has nothing true and specific to say. A heading that exists only because the kind has one is a fault.
Two pages of one kind can look different.

| Kind | Title form | Prose words | Payload | starts within |
| --- | --- | --- | --- | --- |
| `hub` | the section | up to 150 | cards | 40 words |
| `quickstart` | what runs | 250 - 600 | code, comparison | 100 words |
| `tutorial` | what gets built | 300 - 1,300 | code, comparison, procedure | 100 words |
| `howto` | imperative verb phrase | 200 - 900 | code, comparison, procedure | 150 words |
| `concept` | noun phrase or question | 400 - 1,400 | table, code, comparison | 200 words |
| `reference` | the thing listed | 40 per entry | table, definition list | 60 words |
| `troubleshooting` | the area | 150 per symptom | first symptom | 60 words |
| `example` | the example | 400 - 1,000 | code, file table | 150 words |
| `upgrade` | from which to which version | 200 - 1,400 | code, table | 150 words |

More words than the upper bound: split the page `[gate]`. Fewer than the lower bound: check whether something is missing;
do not pad `[warn]`. Code, tables, and cards do not count.

### 5.1 Hub

- One sentence says what the section is good for. Cards name the reader's situations, not our classes.
- No fact that exists nowhere else: search engines do not see the cards.
- At most 14 cards; the spotlight has exactly two `[gate]`.

### 5.2 Quickstart

- The complete build file, the target, the weave, and `main`, the exact output, and one deliberate surprise: without the annotation
  processor the build stays green and weaves nothing.
- No alternatives, options, or reasons.

### 5.3 Tutorial

- One set of weaves grows from part to part. The reader sees what the woven class prints after every step. No choices.
- Each part starts from code that compiles and ends with it. The complete code stands at the end, collapsed.
- A step group is named after its purpose ("Refuse empty carts"), not "Step 3".
- One "next" link `[gate]`.

### 5.4 How-to

- First screen: what changes in the target, and the weave for it. The title names the task in the reader's words.
- One recommended way. Another way only with the condition that makes it better.
- The edge behavior of this declaration: matches nothing, matches twice, wrong handler signature, target never loaded. Show the
  result for the case that matters, with its diagnostic code.
- Ends with a check: a line of output, a diagnostic, or a test.
- A `<procedure>` only if the reader performs several actions in order.

> **Bad:** nine ways to name a method and no recommendation.
> **Good:** "Name the method with its parameter types: `total(Cart)`." The weave with that selector. "A selector that names no method
> of `Checkout` fails the compilation with `AW1020`."

### 5.5 Concept

- Answers one "why does it behave like this" that changes a decision. No decision, no page.
- Prediction test: after reading, the reader can tell what a given weave does to a given class, and what it prints.
- Uses the checkout, and compares the two things readers confuse.

> **Bad:** "Weaves provide a powerful, expressive way to extend classes."
> **Good:** "An instance weave is copied into `Checkout`. Its field becomes a field of each checkout, and the weave class never loads. A
> static weave stays a class of its own; `Checkout` calls it." Then a table with both kinds and what each allows.

### 5.6 Reference

- Exists where the API documentation is a bad tool: comparing all encodings, annotations, limits, or diagnostic codes.
- Columns hold what differs and what surprises, not the signature. Complete, or it says what is left out.

> **Bad:** `ordinal` - "The ordinal." **Good:** what it counts from, what `-1` means, and which code a missing occurrence causes.

### 5.7 Troubleshooting

- The heading is the message as printed or what the reader observes. "The build passes, but nothing is woven" comes first.
- Per symptom: cause, a check that separates the causes, the correction. Likely causes first. A cause without a check is a guess.
- A diagnostic code stands in the heading, because readers search for it.

### 5.8 Upgrade

- First line: who must act. Then the changes, the most frequent first: how the reader notices it, before, after.

---

## 6. Every paragraph

Apply these tests. A sentence that fails is deleted or made specific.

1. **Swap.** Put another library's name in. Still true? Then it says nothing about ours.
2. **Deletion.** Remove it. Nobody notices? Leave it out.
3. **Opposite.** Would anybody claim the opposite of "robust" or "flexible"? No? Then it is empty.
4. **Question.** Which question does it answer?
5. **Source.** Which line of code or test makes it true?

| Reads as machine-written | Do instead |
| --- | --- |
| the same outline on every page | an outline from the reader's questions |
| "Overview", "Summary", "Best practices", "Next steps" as headings `[gate]` | stop after the last useful sentence |
| powerful, flexible, comprehensive, seamless | what happens to which input |
| a heading every few lines | a heading only where a reader would jump to |
| every variant listed | one way, and when it is wrong |
| a definition by synonyms | situation, action, name |
| a diagram as decoration | a table, or the output before and after weaving |
| bullets with "**Term:** description" `[gate]` | sentences, or a definition list |
| groups of three, "not X but Y" | say it once, directly |

Write like a colleague who explains it at the desk. Do not over-correct: no forced variety, no hunt for punctuation.

---

## 7. Anatomy of a page

1. **Lead:** 1 to 3 sentences, at most 50 words, before any heading, list, or box `[gate]`. It answers the title. It never
   announces the page ("This page describes ...") `[gate]`.
2. **Payload** (section 5), then the body in chapters.
3. **Closing:** at most one `<seealso>` with 1 to 5 links that the body does not have `[gate]`. Only pages the reader needs
   next; no link for completeness, none to the glossary. Without such a page, leave it out. Install, quickstart, and
   tutorial pages have exactly one link in the category `next`, first `[gate]`. No closing summary.

| Density | Limit | Mark |
| --- | --- | --- |
| Sentence | 25 words; page median 15 | `[gate]`, `[warn]` |
| Paragraph | 4 sentences, 80 words | `[gate]` |
| Paragraphs in a row | 3; one-sentence paragraphs 2 | `[gate]` |
| Prose directly under one heading | 300 words; aim for 80 to 200 | `[gate]` |
| Code on quickstart, tutorial, how-to, and example pages | one block per 300 words | `[gate]` |
| Every list, table, code block, or comparison | follows a `<p>` that says what it shows | `[gate]` |
| Two lists, tables, or boxes in a row | need a paragraph between them | `[gate]` |
| A chapter | has a sentence of its own, not only a block | `[gate]` |
| Concept page | 40 % of the words in paragraphs | `[gate]` |
| Bold | 5 words per run, 10 % of the prose, never a whole sentence | `[gate]` |

---

## 8. Wording

| Rule | Mark |
| --- | --- |
| "You" and the imperative; not "the user", "developers" | `[warn]` |
| No we, our, us, I, let's | `[gate]` |
| Present tense; no "will", "going to" | `[gate]` |
| Active voice, unless the actor does not matter | `[warn]` |
| No simply, just, easy, obviously, clearly, of course, basically, actually, very, really, quite, please, note that, in order to | `[gate]` |
| No currently, now, recently, soon, "in a future release" | `[gate]` |
| No e.g., i.e., etc., via, vs. | `[gate]` |
| No contractions: "do not" | `[gate]` |
| "must" is required, "can" is possible, "might" is uncertain; never "may" | `[gate]` |
| No "this page", "in this section", "as mentioned", "above", "below" | `[gate]` |
| Start from the reader, not "Aether Weaver allows you to" | `[warn]` |
| Acronyms spelled out at first use unless listed in `words/acronyms.txt` | `[gate]` |
| No exclamation marks, emoji, idioms, jokes | `[gate]` |
| US spelling: behavior, color, serialize | `[gate]` |

Code font is exempt from these checks. **Headings:** sentence case, at most 60 characters and 9 words, unique on the page, no
link, no end punctuation except "?" `[gate]`. The first words carry the topic: not "How to", "Using", "Understanding" `[warn]`.
Two chapter levels; a chapter has no single sub-chapter, and text stands before the first one `[gate]`. Read alone, the headings
tell what the page answers. Troubleshooting headings are literal: up to 110 characters, any case and punctuation.

**Never on a page:** notes to other writers, "not available yet", TODO, plans, working documents, issue numbers `[gate]`.

---

## 9. Data and code

### 9.1 Where it comes from

Java, JSON, and longer code are never typed into a page `[gate]`. They come from the test sources of
`aether-weaver-examples`, package `com.example` and below. The policy of the engine refuses to weave classes below
`de.splatgames.aether.weaver`, so no sample target may live there. The tests that run the samples live in
`de.splatgames.aether.weaver.examples.docs`, and shared helpers in `de.splatgames.aether.weaver.examples.support`; neither is shown.

| Source, below `aether-weaver-examples/src/test` | In the page |
| --- | --- |
| `java/com/example/**`: lines between `// @start region="quickstart-weave"` and `// @end` | `src="regions/quickstart-weave.java"` |
| `resources/com/example/**`, any file, such as `quickstart/output.txt` | `src="samples/quickstart/output.txt"` |

- One package per page or per group of pages, such as `com.example.quickstart`. Each sample brings its own small target from the
  shop story, so samples do not depend on each other.
- Region ids are unique over all files, without regard to case; letters, digits, and dashes; no nesting. Start them with
  the name of the page. In YAML, properties, and shell files the marker is `# @start region="..."`, in `.gradle` and
  `.kts` files `// @start region="..."`, in XML `<!-- @start region="..." -->`.
- Maven compiles the samples with the annotation processor (`<proc>full</proc>`), so a weave that the processor rejects fails the
  build. A sample that must show such a mistake is a data file that a test compiles with `Samples.compile`.
- The processor writes one manifest for all samples into `target/test-classes`. A test that runs a driver with discovery compiles
  its sample into a directory of its own with `Samples.compile`, so it sees only its own weaves.
- `extract-snippets.py` copies them into `docs/codeSnippets/`. Never edit there.
- A test runs the sample and asserts the result. Output is a data file (`output.txt`) that a test compares. Generated Java
  is shown from a data file that a test compares with the generator's result; name it `NAME.generated.txt`, not `.java.txt`.
- A diagnostic, an explain report, or a dump gets `lang="plain text"`.
- Samples pass Checkstyle, which also reads test sources: ASCII only, lines up to 120 characters, braces everywhere, no star
  imports, no unused imports. No license header, and no `module-info.java`.
- Up to 15 lines of shell, console, XML, Kotlin, Groovy, YAML, properties, or plain text may be typed, for example
  a command, a dependency, or a diagnostic message.

### 9.2 Comparisons

Always `<compare type="top-bottom">` with two blocks `[gate]`. The titles say what the reader sees: `Unwoven` and `Woven`,
`With the processor` and `Without the processor`, or `Before` and `After`.

- The same program on both sides, and only the relevant part differs.
- The output is what the test asserts. Do not tidy it. Paths, times, and hash values that change from run to run do not belong in
  a sample's output.
- Wherever a declaration has such a case, show one that is refused, with its diagnostic code.

### 9.3 Code

| Page | Shows |
| --- | --- |
| Quickstart | the complete files |
| Tutorial | the part that changes, and the complete state at the end |
| How-to | the complete weave, and the target where it matters; say where it goes and what it assumes ("`Checkout` is the class of the library") |
| Concept | the smallest region that shows the behavior, with input and output |
| Reference | at most one line per entry |

- One sample shows one pattern with all its parts, never a lone call without context.
- Readers copy samples into production. Every class loader is closed, every wait has a time limit, no handler swallows an exception,
  and no sample switches off a check of the policy without saying what it costs.
- After a sample, say what to notice, at most three points. Do not retell the code.
- Every block has a `lang`: `java json yaml toml xml properties kotlin groovy shell console plantuml`, or `plain text` (`plain` is
  unknown to the builder) `[gate]`.
- At most 30 lines on how-to, concept, and reference pages, 70 on the others; longer blocks are `collapsible="true"` with
  a `collapsed-title` `[gate]`.
- Lines up to 80 characters fit the column, 75 inside a procedure step `[warn]`; 100 is the limit, except for printed output `[gate]`.
- No `...`, no line numbers, no `$ ` typed into the code (use `prompt="$"`) `[gate]`. No foo, bar, MyClass `[gate]`.
- Versions and coordinates are variables: `%version%`, `%junit%`, `%group%:%api-module%` `[gate]`. Inside a code block they work only with
  `ignore-vars="false"`.
- Code font is for identifiers, file names, and values, never for emphasis.

---

## 10. Blocks

**Lists.** 2 to 7 items, two levels, at most two sentences per item `[gate]`. All items are sentences with a period or all
fragments without `[warn]`. Numbers only for a sequence. Term and description pairs are a `<deflist>` `[gate]`.

**Procedures.** For actions the reader performs. 2 to 10 steps, one action each, at most 60 words and one sample per step
`[gate]`; each starts with an imperative `[warn]`. A step that can fail says how to see that it worked.

**Tables.** For things with two or more attributes. A header row; a unique first column; no empty, merged, or multi-paragraph
cell; at most 5 columns `[gate]`. No paragraph repeats the table.
*Width:* cells wrap at spaces, inline code only at hyphens. Keep cells to a few words and inline code under 30 characters;
aim for two or three columns. With five or more, or with long code in several columns, the table scrolls.
Longer explanations belong in a `<deflist>`.

**Boxes.** `<warning>` for security, classes that load unwoven, and actions that cannot be undone. `<note>` for a condition that some readers need.
`<tip>` rarely. At most one per chapter and three per page, two sentences, 50 words, no block inside, never first on the page
or directly under a heading `[gate]`. A warning stands before the step it applies to. Most boxes are ordinary sentences.

**Links.** The text names the content: "what happens to a class that is already loaded". Never "here" or "more". Each target once in the
body, one link per sentence, two per paragraph, 15 per page; none in headings `[gate]`. Table cells of reference pages do not
count. No link carries a step the reader needs. A page that uses library types links its entry points, at most five, to the API
documentation.

**Tooltips.** At the first use of a glossary term that the page does not explain itself. At most one per term, two in the lead.

**Diagrams.** Only if all three hold: it shows order, containment, or a decision; the reader must hold more than three parts at
once; the code or a table does not already show it. PlantUML only, at most 12 nodes, labels up to 4 words, no colors
`[gate]`. The text carries the same information. *Width:* a wide diagram shrinks to the column and becomes hard to read. A
left-to-right chain fits with about 60 characters of box and label text; use short names, or draw it from top to bottom.

**Images.** `alt` with 40 to 150 characters `[gate]`, and a second file `NAME_dark.svg`. Code and terminal output are text, not pictures.

---

## 11. Markup

### 11.1 The page

The topic `id` equals the file name. File names are unique over all folders. `[gate]`

```xml
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE topic SYSTEM "https://resources.jetbrains.com/writerside/1.0/xhtml-entities.dtd">
<topic xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
       xsi:noNamespaceSchemaLocation="https://resources.jetbrains.com/writerside/1.0/topic.v2.xsd"
       id="replace-a-call-or-a-field-access" title="Replace a call or a field access">
    <link-summary id="summary">One sentence, 70 to 160 characters, that says what the reader gets here.</link-summary>
    <web-summary rel="summary"/>

    <p>Lead.</p>

    <p>The weave asks a fixed price list instead of the one that <code>Checkout</code> calls:</p>
    <code-block lang="java" src="regions/redirect-price.java"/>

    <chapter title="Check that it applies" id="check-that-it-applies">
        <p>What the program prints before and after the weave.</p>
        <compare type="top-bottom" first-title="Unwoven" second-title="Woven">
            <code-block lang="plain text" src="samples/redirect/unwoven.txt"/>
            <code-block lang="plain text" src="samples/redirect/woven.txt"/>
        </compare>
    </chapter>

    <seealso>
        <category ref="tasks">
            <a href="wrap-a-call.topic"/>
        </category>
    </seealso>
</topic>
```

The summary is one plain sentence without `&`, `<`, `>`, or variables, and no other page has it `[gate]`. It appears in search
results. Hubs take their `<web-summary>` the same way.

### 11.2 Elements

| Need | Element |
| --- | --- |
| Section of a page | `<chapter title="..." id="...">` |
| Code in a heading | `<chapter id="..."><title>Read <code>Connection</code></title>` |
| Steps | `<procedure title="..." id="..."><step><p>...</p></step>` |
| Terms | `<deflist type="medium"><def title="..." id="..."><p>...</p></def>`; code terms with a `<title>` child |
| Table | `<table><tr><td>...</td></tr>`; the first row is the header |
| List | `<list><li><p>...</p></li></list>`; `type="decimal"` for a sequence |
| Two results side by side | `<compare type="top-bottom" first-title="..." second-title="...">` |
| Alternatives | `<tabs group="build-tool">` with `<tab title="Maven" group-key="maven">`, then `Gradle`, `gradle` |
| Optional depth | `collapsible="true"` on a chapter or code block; never hide a step, a warning, or a loss |
| Link to a page | `<a href="wrap-a-call.topic">text</a>`: the bare file name, no folder, no `.html`; empty takes the page title |
| Link to a chapter | `<a href="wrap-a-call.topic" anchor="nested-wraps">text</a>` |
| Link to a class | `<a href="%api%/de/splatgames/aether/weaver/api/Inject.html"><code>Inject</code></a>` |
| Glossary term | `<tooltip term="selector">selector</tooltip>`, spelled as in `docs/cfg/glossary.xml` |
| Files, buttons | `<path>pom.xml</path>`, `<control>Run</control>` |
| Boxes | `<note><p>...</p></note>`, `<tip>`, `<warning>` |
| Shared text | `<include from="lib.topic" element-id="add-dependencies"/>` |
| Closing links | `<seealso><category ref="next">`; categories `next`, `concepts`, `tasks`, `reference`, `api` |

Variables: `%product% %version% %group% %bom% %api-module% %engine% %runtime% %agent% %processor% %testkit% %maven-plugin% %junit%
%compiler-plugin% %java% %maven% %api%`. `%api%` is the address of the API documentation; the module `aether-weaver-api` is
`%api-module%`. `%version%` is the newest release in `CHANGELOG.md`; the build may already carry the next one.

The only tab group is `build-tool`, spelled as shown: the site remembers the choice across pages `[gate]`.

### 11.3 A hub

```xml
<section-starting-page>
    <title>Write weaves</title>
    <description>One sentence.</description>
    <spotlight>
        <a href="run-code-when-a-method-starts-or-returns.topic" type="start" summary="What the reader gets.">Run code</a>
        <a href="how-a-weave-becomes-part-of-its-target.topic" type="learn" summary="What the reader gets."/>
    </spotlight>
    <primary>
        <title>Inside a method</title>
        <a href="wrap-a-call.topic" summary="What the reader gets."/>
    </primary>
    <misc>
        <links narrow="true">
            <group><title>Members</title><a href="..." summary="..."/><a href="..." summary="..."/></group>
        </links>
    </misc>
</section-starting-page>
```

Nothing else stands beside it except the summaries. Icons for `type`: `start learn tools data development documents idea install
integration key library search server settings check-list experiment`.

### 11.4 Traps of the builder

The builder says nothing about most of these; the page gate does.

| Mistake | What the reader gets |
| --- | --- |
| an element that does not exist: `<strong>`, `<ul>`, `<h2>`, `<quote>`, a typo | the element *and its text* are gone |
| an attribute that does not exist: `emphasize-lines`, `caption`, `title-before` | it is ignored |
| a chapter, procedure, or `def` without `id` | links to it break with the next build |
| an `id` inside a snippet of `lib.topic` | duplicate ids where it is included twice |
| `<` typed in text: `Codec<T>` | the text is gone; write `Codec&lt;T&gt;` |
| XML or generics in a typed code block without `<![CDATA[...]]>` | parts of the code are gone |
| a block inside a `<p>` | an error; blocks stand beside a `<p>` |
| malformed XML | "topic does not exist" at every link to the page |
| PlantUML other than activity or sequence without `!pragma layout smetana` | an error picture in the page |
| Mermaid, D2, `<math>` | nothing, or a build error |
| `<shortcut>`, an image without `_dark` pair | a build warning, which fails the site build |
| a comparison without exactly two code blocks | an error |

Not used: `<br>`, `<format>`, `<inline-frame>`, `<video>`, `<api-doc>`, `<tldr>`, remote images, `include-lines`,
`include-symbol`, Markdown topics.

### 11.5 Exceptions

A `[gate]` rule can be wrong for one block. Put the reason directly before the block. Markup, code source, and
planning rules cannot be suppressed.

```xml
<!-- gate: allow sentence-length - the sentence quotes the message as it is printed -->
```

---

## 12. Review

A page is done when the gate is clean and both reviews are closed.

1. **Gate.** No review before it is green.
2. **Truth review.** Reads the code first, then the page. Tries to break it: input that is too long, truncated, or
   ambiguous, a target that never loads, a class the policy refuses, a second weave in the same method. Questions 1 to 5.
3. **Reader review.** Gets the page and the reader's situation, not the writer's notes. Questions 6 to 19. Performs quickstart,
   tutorial, and how-to pages from an empty directory, typing only what the page says, and logs every guess.
4. **Findings only.** Location, quote, violated question, consequence for the reader, replacement text. No score, no praise. A
   request to *add* text names the reader's question that stays open.
5. **One fixer** decides each finding: fix, or decline with a reason. A truth finding is declined only with a run.
6. **Second review** only for a "no" on questions 1 to 5 or 7.
7. **Section pass.** One reader reads all pages of a section in order: contradictions, repeats, same openings, same outline.

Answer yes, no, or not applicable. A "no" needs a quote. **!** blocks the page.

| # | Question |
| --- | --- |
| 1 **!** | Is every sample from a compiled source, and is every output asserted? |
| 2 **!** | Can each statement about behavior be pointed to code, a test, or a run? |
| 3 **!** | Does every class, method, option, and exception exist in this release? |
| 4 **!** | Is each loss stated where it can happen: a class that loads unwoven, a weave that matches nothing? |
| 5 | Does it say what happens to a declaration that matches nothing or too much, and at which time? |
| 6 | Can you write the reader's question in one sentence, and does the first screen answer it? |
| 7 | Can the reader finish with this page alone? |
| 8 | Does a task page end with a check that the reader can perform? |
| 9 | Is exactly one way recommended? |
| 10 | Is each term introduced by a situation, before or with its name? |
| 11 | Do later ideas (section 3) stay off the page or get one plain sentence? |
| 12 | Is it clear at which time each sample runs: compilation, build, class loading, or test? |
| 13 | Is it clear where each fragment goes and what it assumes? |
| 14 | Would you accept the sample in production code? |
| 15 | Does each diagram meet the three conditions? |
| 16 | Does every paragraph pass the tests of section 6? |
| 17 | Is no part there only because the kind has one? |
| 18 | Do the headings alone tell what the page answers? |
| 19 | Is no fact explained at length on a second page? |

**Prediction test** for concept pages: the truth reviewer prepares three inputs, the reader reviewer predicts the results from the
page alone, then the inputs are run. A wrong prediction is a finding.
