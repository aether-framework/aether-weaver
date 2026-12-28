# How to write a page

The documentation is a Writerside module in `docs/`. Its pages are XML topics in `docs/topics/SECTION/`. The rules are in
[STYLE.md](STYLE.md). You need Python 3 and nothing else to write and check a page; run all commands from the repository root.

## Write one page

1. Find the page in `PAGES.tsv`: `id`, `file`, `kind`, `title`. Create `docs/topics/FILE` from the template in STYLE.md 11.1.
2. Take code and data from `aether-weaver-examples/src/test`. To add a sample, write the target and the weave in a package below
   `com.example`, and a test that runs them and asserts the result in `de.splatgames.aether.weaver.examples.docs`. Build files and
   printed output go into the sample's package below `src/test/resources/com/example`. `Samples` in
   `de.splatgames.aether.weaver.examples.support` compiles a sample from its text, runs the goal `weave`, and starts a JVM. Mark the
   part to show:

   ```java
   // @start region="redirect-price"
   ...
   // @end
   ```

   Then copy it into the module and run the tests of the samples:

   ```shell
   python3 build-config/docsite/extract-snippets.py PATH/TO/SOURCE.java PATH/TO/output.txt
   mvn -o test -pl aether-weaver-examples -am '-Dtest=de/splatgames/aether/weaver/examples/**/*Test' -Dsurefire.failIfNoSpecifiedTests=false
   ```

   In the page: `src="regions/redirect-price.java"`, and for the file `com/example/redirect/woven.txt` `src="samples/redirect/woven.txt"`.
   Markers in other files, and what Checkstyle asks of a sample, stand in STYLE.md 9.1.
3. Check the page:

   ```shell
   python3 build-config/docsite/check-pages.py --page GS-home
   ```

   `[gate]` findings must go. `[warn]` findings are questions: correct the page or leave it for a reason you can name. A link to a
   planned page that nobody has written yet is only a warning.
4. Commit the topic, the sample sources, and the extracted files together.

The check takes less than a second, changes nothing, and looks only at the named page, so any number of writers can run it
at the same time. `extract-snippets.py` takes a lock and touches only the snippets of the files you name.

## Commands

| Command, below `build-config/docsite/` | Does |
| --- | --- |
| `check-pages.py --page ID` / `--area AREA` | checks one page, or all pages of one writing area (column `stage`) |
| `check-pages.py --measure ID` | prints word, sentence, and link counts of a page |
| `check-pages.py` | checks all pages, the inventory, and every generated file |
| `check-pages.py --complete` | the same, and every planned page must exist and be linked |
| `extract-snippets.py [FILE ...]` | copies samples; without files also deletes stale ones |
| `gen-tree.py` | writes `docs/weaver.tree` from `PAGES.tsv` and the topics that exist |
| `gen-glossary.py` | writes the glossary page from `docs/cfg/glossary.xml` and `glossary-sources.tsv`, which names the page that explains a term |
| `gen-codes.py` | writes the page of the diagnostic codes from the library source and `diagnostic-codes.tsv` |
| `gen-packages.py` | writes the page of the packages from the imports of the samples; run it when a sample uses a new class |
| `build-site.py --out DIR` | builds and checks the whole site; needs the Writerside builder, 5 GB of memory, and a minute |
| `build-javadoc.py --out DIR --jars JARS` | builds one API documentation for all modules and looks up every `%api%` link |
| `COMMAND --self-test` | tests the script itself |

## Who changes what

| Files | Changed by |
| --- | --- |
| `docs/topics/SECTION/*.topic` | the writer of the page |
| `aether-weaver-examples/src/test/**` | the writer of the sample |
| `docs/codeSnippets/**`, `docs/weaver.tree`, `docs/topics/reference/glossary.topic`, `docs/topics/reference/diagnostic-codes.topic`, `docs/topics/reference/packages-for-imports.topic` | generated, never by hand |
| `diagnostic-codes.tsv` | the writer of the diagnostic codes; then run `gen-codes.py` |
| `PAGES.tsv`, `docs/topics/lib.topic`, `docs/v.list`, `docs/c.list`, `docs/cfg/**`, `glossary-sources.tsv`, `words/`, the scripts | the maintainers of the site: ask, because every page depends on them |

A new page needs a row in `PAGES.tsv` first. Then run `gen-tree.py`. A new section needs nothing else: it is a block of rows with the
folder name in `section`, a hub with `order` 0, and ids that share a prefix of two capital letters. The table of contents names a
section by the title of its hub, or by the column `label` of the hub if that is not `-`. The scripts and the footer expect
`get-started/home.topic`, `reference/reference.topic`, and `reference/glossary.topic`. A new release of the library needs `version` in
`docs/v.list` and the instance version in `docs/writerside.cfg`; the check compares them with the newest release in `CHANGELOG.md`.

A new diagnostic code in `DiagnosticCode` needs a row in `diagnostic-codes.tsv`. Until then the check fails. `gen-codes.py` takes
the summary, the severity, and the category from the source, and finds out from the modules that name the constant who reports it.

## Build the site and the API documentation for upload

Nothing here publishes. Each command writes a folder that a maintainer uploads.

1. Bring the generated files up to date and check everything:

   ```shell
   python3 build-config/docsite/extract-snippets.py
   python3 build-config/docsite/gen-glossary.py
   python3 build-config/docsite/gen-codes.py
   python3 build-config/docsite/gen-packages.py
   python3 build-config/docsite/gen-tree.py
   python3 build-config/docsite/check-pages.py --complete
   ```

2. Build the API documentation. Upload the content of `DIR/api` to the address in the variable `api` of `docs/v.list`,
   **before** the site: every class link of the site points there.

   ```shell
   mvn package -DskipTests dependency:copy-dependencies -DoutputDirectory=DIR/jars -DexcludeGroupIds=de.splatgames.aether.weaver
   python3 build-config/docsite/build-javadoc.py --out DIR/api --jars DIR/jars
   ```

3. Build the site. Upload the content of `DIR/docs/site` to the address in `web-root` of `docs/cfg/buildprofiles.xml`.

   ```shell
   python3 build-config/docsite/build-site.py --out DIR/docs
   ```

`DIR` is an absolute path outside the repository. Run one site build at a time. While planned pages are missing, the build
fails with REF002 and CNF024, which is correct. To look at such a site, add `--keep`: the command prints the scratch folder,
whose `out/webHelpWEAVER2-all.zip` holds the pages. Unpack it, serve it with `python3 -m http.server`, and delete the folder.

## Common findings

| Finding | Correction |
| --- | --- |
| `markup-schema: unknown element` | the builder would delete the element and its text; use one from STYLE.md 11.2 |
| `code-src: no compiled sample ...` | the region id or data file does not exist in the example tests |
| `diagnostic-code` | the code is not in `DiagnosticCode.java` |
| `code-src: ... run extract-snippets.py` | the source changed after the last extraction |
| `block-intro` | put a sentence before the block |
| `web-description` | the summary has fewer than 70 or more than 160 characters, or another page has the same |
| `word-*` | reword; put identifiers into `<code>` |
| `markup-format: malformed XML` | often an unescaped `<` or `&` |
