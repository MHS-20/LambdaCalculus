package lc

@main def main(args: String*): Unit =
  val ctx = Context()

  for arg <- args do
    Repl.loadFile(ctx, arg)

  Repl.run(ctx)
