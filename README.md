# Lambda Calculus Interpreter

An interactive interpreter for the untyped lambda calculus, written in Scala 3. Supports α-conversion, β-reduction, step-by-step tracing, and back-substitution of named definitions.

## Setup

Requires **sbt** and **Scala 3**.

```shell
$ sbt compile          # compile
$ sbt run              # start repl
$ sbt "run lib/ski.lc" # load a file, then repl
```

## Syntax

### Lambda expressions

Both greek letter and haskell-style syntax are supported:

```
λx.x
λx y.x               # desugars to λx.λy.x
\x -> x
\x y -> x            # desugars to \x -> \y -> x
```

Variable names are multi-character and must be space-separated: `x y` not `xy`.

### Application

Application is left-associative and written with spaces:

```
f x y               # (f x) y
```

The `$` operator provides low-precedence application (like Haskell):

```
f $ g x y           # f (g x y)
```

### Let bindings

Bind a name to an expression with `let`:

```
let I = \x -> x
let K = \x y -> x
let S = \x y z -> x z (y z)
```

Let-bindings are automatically substituted during evaluation. Names can be any valid identifier, including digits for Church numerals:

```
let 0 = \f x -> x
let 1 = \f x -> f x
```

## Evaluation

The interpreter performs leftmost-outermost β-reduction with capture-avoiding α-conversion. Evaluation continues until no redexes remain (weak head normal form).

### Tracing

Toggle tracing with `:t` to see each reduction step:

```
λ> :t
*. tracing enabled
λ> S K K
0. (\x y z -> x z (y z)) (\x y -> x) (\x y -> x)
1. β-red: x <- (\x y -> x)
2. β-red: y <- (\x y -> x)
3. β-red: x <- z
4. β-red: y <- (\x y -> x) z
*. done.
(\z -> z)
= I
```

### Back-substitution

Toggle with `:v`. After evaluation, the interpreter checks if the result is α-equivalent to any named definition and displays it:

```
λ> :v
*. reverse variable substitution enabled
λ> S K K
...
(\z -> z)
= I
```

## Display flags

| flag | effect |
|------|--------|
| `:p` | omit unambiguous parentheses — `(λx.x) y` → `(λx.x) y` but `x (y z)` stays |
| `:c` | abbreviate curried lambdas — `λx.λy.x` → `λx y.x` |
| `:h` | haskell-style output — `\x -> x` instead of `λx.x` |

Flags can be set inline in `.lc` files by writing them on their own line (e.g. `:p`).

## Standard library

Three library files are provided in `lib/`:

### `lib/ski.lc` — SKI Combinators

```
let I = \x -> x
let K = \x y -> x
let S = \x y z -> x z (y z)
let B = (S (K S)) K        # B = \x y z -> x (y z)
```

### `lib/bool.lc` — Church Booleans

```
let true  = \x y -> x
let false = \x y -> y
let and = \x y -> x y x
let or  = \x y -> x x y
```

### `lib/num.lc` — Church Numerals

```
let 0 = \f x -> x
let succ = \n f x -> f (n f x)
let plus = \m n f x -> m f (n f x)
...
let 10 = succ 9
let exp = \a b -> b a
```

## REPL Commands

| command | action |
|---------|--------|
| `:q` | quit |
| `:t` | toggle step-by-step tracing |
| `:ft` | toggle full (detailed) tracing |
| `:v` | toggle back-substitution of results |
| `:p` | toggle parenthesis omission in output |
| `:c` | toggle curried abbreviation in output |
| `:h` | toggle haskell-style output |
| `:load <file>` | load and evaluate a `.lc` file |

## Examples

```
$ sbt "run lib/num.lc"
λ> succ 0
0. (\n f x -> f (n f x)) (\f x -> x)
1. β-red: n <- (\f x -> x)
*. done.
(\f x -> f x)
= 1

λ> plus 2 3
0. (\m n f x -> m f (n f x)) (...) (...)
...
*. done.
(\f x -> f (f (f (f (f x)))))
= 5

λ> exp 2 3
...
(\f x -> f (f (f (f (f (f (f (f x))))))))
= 8
```

```
$ sbt "run lib/bool.lc"
λ> and true false
...
(\x y -> y)
= false

λ> or true false
...
(\x y -> x)
= true
```

## Quirks

- There is no include-loop detection. Recursive `:load` directives will stack overflow.
- Lines starting with `#` are comments.
- Lines starting with `:` inside files are treated as REPL commands.
- Multi-character variable names need spaces: `f x` parses as application, `fx` parses as a single identifier.
