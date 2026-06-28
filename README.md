## lambda calculus interpreter

A small lambda calculus interpreter written in Scala 3. Supports α-conversion and β-reduction
with precise tracing output of replacements and renames.

### build & run

```shell
$ sbt compile          # compile
$ sbt run              # launch repl
$ sbt "run lib/ski.lc" # load file then repl
```

### syntax

Standard lambda calculus plus syntactic sugar:

```
λx y.x == λx.λy.x          # curried multi-argument
\x y -> x == \x -> \y -> x # haskell-style
let S = \x y z -> x z (y z) # let-bindings
f $ x y == f (x y)         # low-precedence application
```

### repl commands

| command | function |
|---------|----------|
| `:q`    | quit |
| `:t`    | toggle tracing (α/β steps) |
| `:v`    | toggle back-substitution |
| `:p`    | toggle parenthesis omission |
| `:c`    | toggle curried abbreviation |
| `:h`    | toggle haskell-style printing |
| `:load` | load a file |

### example

```
$ sbt "run lib/ski.lc"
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
