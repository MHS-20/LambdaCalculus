# AGENTS.md

## Build & Run

- **Build:** `sbt compile` — outputs to `target/`
- **Run REPL:** `sbt run [files...]` — loads `.lc` files then drops into REPL
- **No unit tests.** Use `sbt run` and type expressions to verify.
- **Scala 3.3.1**, sbt 1.9.7

## Architecture

```
Input String → lexer.scala → List[Token]
            → parser.scala → Expr (sealed trait + case classes)
            → evaluator.scala (replaceVars → evaluate: α-conversion + β-reduction loop)
            → printer.scala (pretty-print with optional ANSI tracing)
```

- Entry point: `src/main/scala/lc/Main.scala`
- Core types in `src/main/scala/lc/ast.scala` (Expr ADT) and `src/main/scala/lc/defs.scala` (Context, flags)
- No external dependencies — uses only Scala 3 standard library

## Standard Library

- `lib/ski.lc` — SKI combinators (I, K, S, B)
- `lib/bool.lc` — Church booleans
- `lib/num.lc` — Church numerals 0–10 with arithmetic
- Files set REPL flags via inline `:p`, `:c`, `:h` directives

## Key Conventions

- **$ operator** — low-precedence application (Haskell-style), parsed as `Dollar` token
- **Sealed trait dispatch** — pattern matching on `Expr` subtypes (no dynamic_cast)
- **No include-loop detection** — recursive `:load` directives will crash
- **Variable names are multi-character** and must be space-separated (`x y` not `xy`)
- **REPL directives** (lines starting with `:`) are handled in `repl.scala`, not the parser
