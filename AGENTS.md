# AGENTS.md

## Build & Run

- **Build:** `make` → outputs `build/lc`
- **Run:** `build/lc [files...]` — loads `.lc` files then drops into REPL
- **No unit tests.** `make test` just runs the REPL binary interactively.
- **Compiler:** `clang++` is hardcoded. GCC will not work.
- **C++17**, `-fno-exceptions` (no exceptions anywhere; use `Result<T,E>` from `result.h`)

## Architecture

```
Input String → lexer.cpp → vector<Token>
            → parser.cpp → ast::Expr*
            → util.cpp    (replace_vars — resolve let-bindings)
            → eval.cpp    (evaluate — α-conversion + β-reduction loop)
            → highlight.cpp (pretty-print with optional ANSI tracing)
```

- Entry point: `source/main.cpp`
- Core types in `source/include/ast.h` (AST nodes) and `source/include/defs.h` (Context, flags, public API declarations)
- Custom `Result<T,E>` type in `source/include/result.h` — used throughout instead of exceptions
- Precompiled header `source/include/precompile.h` is auto-injected into every `.cpp` via the Makefile

## External Dependencies (vendored)

- `external/zpr.h` — printf-style formatting
- `external/zbuf.h` — stretchy buffers / string views (`zbuf::str_view` used everywhere)
- `external/utf8proc/` — Unicode-aware identifier lexing (enables multi-byte/Unicode variable names)

## Standard Library

- `lib/ski.lc` — SKI combinators (I, K, S, B)
- `lib/bool.lc` — Church booleans
- `lib/num.lc` — Church numerals 0–10 with arithmetic
- Files can set REPL flags via `:p`, `:c`, `:h` directives inline

## Key Conventions

- **$ operator** — low-precedence application (Haskell-style), parsed as `Dollar` token
- **No visitor pattern** — AST dispatch uses `dynamic_cast` on the `TYPE` field
- **No include-loop detection** — recursive `:load` directives will crash the interpreter
- **Variable names are multi-character** and must be space-separated (`x y` not `xy`)
- **REPL directives** (lines starting with `:`) are handled in `repl.cpp`, not the parser
