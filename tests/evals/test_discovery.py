"""Regression checks for matching declarations and retrieving their evidence."""
import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[2] / "scripts"))
from eval_discovery import Member, choose_member, load_members, member_passage


class MemberLookupTest(unittest.TestCase):
    def test_index_parity_and_anchor_decoding(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            (root / "index-all.html").write_text("""
                <dl class="index"><dt><a href="pkg/A.B.html#m(java.util.List)"
                class="member-name-link">m(List&lt;E&gt;)</a></dt><dd>Computes a sum.</dd>
                <dt><a href="pkg/package-summary.html">pkg</a></dt><dd>Package.</dd></dl>
            """)
            (root / "index-all.md").write_text(
                "- [`m(List<E>)`](pkg/A.B.md#m%28java.util.List%29), method in A.B: Computes a sum.\n"
                "- [Other](guides/setup.md), guide: Setup.\n")
            expected = [Member("pkg/A.B", "m(java.util.List)", "m(List<E>)", "Computes a sum.")]
            for fmt in ("html", "markdown"):
                self.assertEqual(load_members(root, fmt), expected)

    def test_owner_qualified_markdown_index_preserves_member_lookup(self):
        rows = [
            ("Planner.Local", "Local", "pkg/Planner.Local.md", "class in pkg", "class in pkg"),
            ("Planner.Local(String[])", "Local(String[])", "pkg/Planner.Local.md#%3Cinit%3E%28java.lang.String%5B%5D%29",
             "constructor", "constructor in Planner.Local"),
            ("Planner.Local.read(Item)", "read(Item)", "pkg/Planner.Local.md#read%28a.Item%29",
             "method", "method in Planner.Local"),
            ("Planner.Local.read(Item)", "read(Item)", "pkg/Planner.Local.md#read%28b.Item%29",
             "method", "method in Planner.Local"),
            ("Target.JVM", "JVM", "pkg/Target.md#JVM", "enum constant", "enum constant in Target"),
            ("pkg.ext.String.inspect()", "String.inspect()", "pkg/ext/index.md#inspect%28kotlin.String%29",
             "function", "function in pkg.ext"),
            ("Name", "Name", "pkg/ext/index.md#Name", "type alias in pkg.ext", "type alias in pkg.ext"),
        ]
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            results = []
            for label_at, kind_at in [(0, 3), (1, 4)]:
                (root / "index-all.md").write_text("".join(
                    f"- [`{r[label_at]}`]({r[2]}), {r[kind_at]}: Visible [contract](doc.md).\n" for r in rows))
                results.append(load_members(root, "markdown"))
        self.assertEqual(results[0], results[1])
        self.assertEqual([m.label for m in results[0]], [r[1] for r in rows])
        from eval_discovery import choose_declaration
        from eval_rank import rank_contract
        chosen = choose_declaration("What does Planner.Local.read(b.Item) do?", results[0], rank_contract)
        self.assertEqual(chosen.anchor, "read(b.Item)")
        self.assertEqual(chosen.summary, "Visible contract.")

    def test_shards_resolve_citations_and_preserve_overloads(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            (root / "index-all.md").write_text(
                "- [B](index-all/B.md): 2 declarations\n"
                "- [R](index-all/R.md): 2 declarations\n"
                "- [R](index-all/R.md): 2 declarations\n"
                "- [#](index-all/other.md): 1 declaration\n")
            shards = root / "index-all"
            shards.mkdir()
            (shards / "B.md").write_text(
                "- `A.B` — A type. — p/A.B.html\n"
                "- `A.B(String[])` (deprecated) — p/A.B.html#%3Cinit%3E(java.lang.String%5B%5D)\n")
            (shards / "R.md").write_text(
                "- `A.B.read(Item)` — Reads — from A. — p/A.B.html#read(a.Item)\n"
                "- `A.B.read(Item)` (deprecated for removal) — Reads B. — p/A.B.html#read%28b.Item%29\n")
            (shards / "other.md").write_text("- `A.B._CODE` — p/A.B.html#_CODE\n")
            (shards / "Z.md").write_text("- `Stale` — Stale.html\n")
            self.assertEqual(load_members(root, "markdown"), [
                Member("p/A.B", "", "B", "A type."),
                Member("p/A.B", "<init>(java.lang.String[])", "B(String[])", ""),
                Member("p/A.B", "read(a.Item)", "read(Item)", "Reads — from A."),
                Member("p/A.B", "read(b.Item)", "read(Item)", "Reads B."),
                Member("p/A.B", "_CODE", "_CODE", ""),
            ])

    def test_directory_reference_joins_shards_to_contracts(self):
        from query_docs import Reference
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            (root / "index-all.md").write_text("- [R](index-all/R.md): 1 declaration\n")
            (root / "index-all").mkdir()
            (root / "index-all/R.md").write_text("- `Value.read(String)` — p/Value.html#read%28java.lang.String%29\n")
            (root / "contracts.ndjson").write_text(
                '{"name":"read","href":"p/Value.html#read(java.lang.String)","returns":{"doc":"a string"}}\n')
            answer = Reference(root, "markdown").lookup("What does Value.read(String) return?", 600)
            self.assertEqual(answer["anchor"], "read(java.lang.String)")
            self.assertIn("a string", answer["excerpt"])

    def test_shards_reject_paths_outside_the_site(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory) / "site"
            (root / "index-all").mkdir(parents=True)
            (root / "index-all.md").write_text(
                "- [A](index-all/A.md)\n- [B](index-all/../B.md)\n- [C](https://example.invalid/index-all/C.md)\n")
            shard = root / "index-all/A.md"
            shard.write_text("- `A` — p/A.html\n- `B` — %2E%2E/B.html\n- `C` — https://example.invalid/C.html\n"
                             "- `D` — ..%5CD.html\n- `E` — /E.html\n")
            self.assertEqual(load_members(root, "markdown"), [Member("p/A", "", "A", "")])
            (root / "p").symlink_to(root.parent, target_is_directory=True)
            with self.assertRaisesRegex(ValueError, "escaped site root"):
                load_members(root, "markdown")
            shard.unlink()
            shard.symlink_to(root.parent / "outside.md")
            with self.assertRaisesRegex(ValueError, "escaped site root"):
                load_members(root, "markdown")

    def test_full_index_signature_can_retrieve_beyond_an_abbreviated_glance(self):
        md = """## Methods

### join(A, B, …)
<a id="join(A,B,C,D)"></a>
First contract.

### join(A, B, …)
<a id="join(A,B,C,E)"></a>
Second contract.
"""
        selected = Member("Tree", "join(A,B,C,E)", "join(A, B, C, E)", "Index.")
        details = member_passage(md, "markdown", selected)
        self.assertIn("Second contract.", details)
        self.assertNotIn("First contract.", details)

    def test_nested_qualified_name_precedes_word_overlap(self):
        options = [Member("pkg/A", "read()", "read()", "Reads a value."),
                   Member("pkg/A.B", "open()", "open()", "Opens a value."),
                   Member("pkg/A.B", "read()", "read()", "Reads a value.")]
        selected = choose_member("What does A.B.read return?", options, lambda _, docs: sorted(docs))
        self.assertEqual(selected, options[2])

    def test_record_accessor_follows_only_its_component(self):
        html = """<section class="class-description"><dl><dd><span id="param-x">x</span> - hours</dd>
            <dd><span id="param-y">y</span> - days</dd></dl></section>
            <section class="detail" id="x()"><h3>x</h3>Returns the <a href="#param-x">x</a>.</section>"""
        member = Member("R", "x()", "x()", "")
        passage = member_passage(html, "html", member)
        self.assertIn("hours", passage)
        self.assertNotIn("days", passage)

    def test_overload_beyond_quick_summary_uses_full_section(self):
        md = """## API at a glance

- put(int): Integer only.

## Methods

### put(int)
An integer.

### put(String)
Text content.
"""
        member = Member("T", "put(java.lang.String)", "put(String)", "From index")
        self.assertIn("Text content.", member_passage(md, "markdown", member))

    def test_duplicate_display_signature_uses_disambiguated_description(self):
        md = """## Methods

### put(Item)
Writes package A.

### put(Item)
Writes package B.
"""
        member = Member("T", "put(b.Item)", "put(Item)", "Writes package B.")
        passage = member_passage(md, "markdown", member)
        self.assertIn("package B", passage)
        self.assertNotIn("package A", passage)

    def test_contract_ranking_can_use_details_while_index_control_stays_frozen(self):
        from eval_discovery import choose_contract, enrich_jdk_members
        options = [Member("Calendar", "", "Calendar", "Maps timestamps."),
                   Member("Calendar", "epoch()", "epoch()", "Computes a date."),
                   Member("Calendar", "tick()", "tick()", "Computes a duration.")]
        html = """<section id="class-description">Calendar</section>
        <section class="detail" id="epoch()">epoch() has zero-based months.</section>
        <section class="detail" id="tick()">tick() includes leap seconds.</section>"""
        with tempfile.TemporaryDirectory() as directory:
            site = Path(directory)
            (site / "Calendar.html").write_text(html)
            enriched = enrich_jdk_members(site, options)
        self.assertEqual(options[2].summary, enriched[2].summary)
        self.assertEqual(options[2].search_text, "")
        self.assertIn("leap seconds", enriched[2].search_text)
        rank = lambda q, docs: sorted(docs, key=lambda key: "leap seconds" not in docs[key])
        self.assertEqual(choose_contract("Which method includes leap seconds?", enriched, rank), enriched[2])
        self.assertEqual(choose_member("Which method includes leap seconds?", enriched, rank), enriched[0])

    def test_explicit_overload_respects_type_names_arity_and_erasure(self):
        from eval_discovery import choose_contract
        methods = [Member("pkg/Queue", "write()", "write()", "preferred"),
                   Member("pkg/Queue", "write(java.util.List,a.Item)", "write(List<E>, Item)", ""),
                   Member("pkg/Queue", "write(java.util.List,b.Item)", "write(List<E>, Item)", ""),
                   Member("pkg/Queue", "write(java.lang.String...)", "write(String...)", "")]
        # The ranker favors the wrong overload whenever lookup fails to narrow the set.
        rank = lambda _, docs: sorted(docs)
        cases = [("How does Queue#write() behave?", 0),
                 ("When can Queue.write(List<Map<K,V>>, b.Item) fail?", 2),
                 ("What does pkg.Queue.write(String[]) return?", 3)]
        for question, index in cases:
            with self.subTest(question=question):
                self.assertEqual(choose_contract(question, methods, rank), methods[index])

    def test_method_name_in_scoped_prose_beats_incidental_description(self):
        from eval_discovery import choose_contract
        methods = [Member("pkg/Queue", "add()", "add()", "Implements purge."),
                   Member("pkg/Queue", "purge()", "purge()", ""),
                   Member("other/Stack", "purge()", "purge()", "")]
        rank = lambda _, docs: sorted(docs)
        self.assertEqual(choose_contract("When does purge on Queue return?", methods, rank), methods[1])


    def test_declaration_intent_after_owner_and_camel_case_signal(self):
        from eval_discovery import choose_declaration
        from eval_rank import rank_contract
        members = [Member("Mode", "", "Mode", "States whether input is valid."),
                   Member("Mode", "<init>(boolean)", "Mode(boolean)", "States whether input is valid."),
                   Member("Mode", "isEmpty()", "isEmpty()", ""),
                   Member("Mode", "isValid()", "isValid()", "")]
        self.assertEqual(choose_declaration("On Mode, which predicate checks whether input is valid?",
                                           members, rank_contract), members[3])

    def test_declaration_abstains_on_unsupported_or_ambiguous_signatures(self):
        from eval_discovery import choose_declaration
        from eval_rank import rank_contract
        members = [Member("Stream", "read(a.Item)", "read(Item)", "Reads an item from disk."),
                   Member("Stream", "read(b.Item)", "read(Item)", "Reads an item from memory.")]
        for question in ["What does Stream.read(Item) return?",
                         "What does Stream.read(int) return?",
                         "What does Stream.missing return?",
                         "What does Stream.read return?"]:
            with self.subTest(question=question):
                self.assertIsNone(choose_declaration(question, members, rank_contract))
        self.assertEqual(choose_declaration("What does Stream.read(b.Item) return?", members,
                                           rank_contract), members[1])
        self.assertEqual(choose_declaration("What does Stream.read return from memory?", members,
                                           rank_contract), members[1])
