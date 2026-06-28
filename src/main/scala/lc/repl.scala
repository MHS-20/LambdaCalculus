package lc

import scala.io.StdIn
import scala.util.Using
import scala.io.Source
import scala.util.boundary, boundary.break

object Repl:

  import Colour.*
  import Flags.*

  def run(ctx: Context): Unit =
    ctx.flags |= (TRACE | VAR_REPLACEMENT)

    var running = true
    while running do
      print("λ> ")
      Console.out.flush()
      val line = StdIn.readLine()
      if line == null then running = false
      else if line == ":q" then running = false
      else evalLine(ctx, line)

    println()

  def evalLine(ctx: Context, line: String): Unit =
    val input = trim(line)
    if input.isEmpty then return
    if input.startsWith("#") then return

    if input.startsWith(":") then
      runCommand(ctx, input)
      println()
      return

    Parser.parse(input) match
      case Left(err) =>
        parseError(err, input)
      case Right(expr) =>
        val result = Evaluator.evaluate(ctx, expr, ctx.flags)
        printReplacingVars(ctx, result)

  def loadFile(ctx: Context, path: String): Unit = boundary:
    val lines = try
      Using.resource(Source.fromFile(path)) { source =>
        source.getLines().toList
      }
    catch
      case e: Exception =>
        printError(s"failed to open file '$path': ${e.getMessage}")
        break(())

    for (line, i) <- lines.zipWithIndex do
      val trimmed = trim(line)
      if trimmed.isEmpty || trimmed.startsWith("#") then ()
      else if trimmed.startsWith(":") then
        runCommand(ctx, trimmed)
      else
        Parser.parse(trimmed) match
          case Left(err) =>
            val fullErr = err.copy(msg = s"(line ${i + 1}): ${err.msg}")
            parseError(fullErr, trimmed)
            println(s"$BLACK_BOLD*.$RESET ${YELLOW_BOLD}warning:$RESET file '$path' not loaded completely (${i + 1} line${if i == 0 then "" else "s"})")
            break(())
          case Right(expr) =>
            Evaluator.evaluate(ctx, expr, ctx.flags)

    println(s"$BLACK_BOLD*.$RESET loaded ${lines.size} line${if lines.size == 1 then "" else "s"} from '$path'")

  def runCommand(ctx: Context, input: String): Unit =
    def printToggle(thing: String, flag: Int): Unit =
      val enabled = (ctx.flags & flag) != 0
      println(s"$BLACK_BOLD*.$RESET $thing ${if enabled then GREEN_BOLD + "enabled" else RED_BOLD + "disabled"}$RESET")

    input match
      case ":p" =>
        ctx.flags ^= ABBREV_PARENS
        printToggle("parenthesis omission", ABBREV_PARENS)
      case ":h" =>
        ctx.flags ^= HASKELL_STYLE
        printToggle("haskell-style printing", HASKELL_STYLE)
      case ":c" =>
        ctx.flags ^= ABBREV_LAMBDA
        printToggle("curried abbreviation", ABBREV_LAMBDA)
      case ":t" =>
        ctx.flags ^= TRACE
        printToggle("tracing", TRACE)
      case ":v" =>
        ctx.flags ^= VAR_REPLACEMENT
        printToggle("reverse variable substitution", VAR_REPLACEMENT)
      case ":ft" =>
        ctx.flags ^= FULL_TRACE
        printToggle("full tracing", FULL_TRACE)
      case s if s.startsWith(":load ") =>
        val path = trim(s.drop(6))
        if path.isEmpty then
          printError(s"expected path for ':load'")
        else
          loadFile(ctx, path)
      case _ =>
        printError(s"unknown command '$input'")

  private def printReplacingVars(ctx: Context, expr: Expr): Unit =
    val normal = Printer.print(expr, ctx.flags)

    var replaced = ""
    if (ctx.flags & VAR_REPLACEMENT) != 0 then
      replaced = Printer.printWithReplace(expr, { e =>
        ctx.vars.collectFirst {
          case (name, value) if Evaluator.alphaEquivalent(ctx, e, value) => name
        }
      }, ctx.flags)

    println(normal)
    if (ctx.flags & VAR_REPLACEMENT) != 0 && normal != replaced && replaced.nonEmpty then
      println(s"= $replaced")
    println()

  def printError(msg: String): Unit =
    System.err.println(s"${RED_BOLD}error:$RESET $BLACK_BOLD$msg$RESET")

  def parseError(err: ParseError, input: String): Unit =
    printError(err.msg)
    System.err.println(s"${GREY_BOLD}here:$RESET  $input")

    val underline = if err.loc.length > 1 then "\u203e" * err.loc.length else "^"
    System.err.println(s"${" " * (7 + err.loc.begin)}$RED_BOLD$underline$RESET\n")

  private def trim(s: String): String =
    var result = s
    while result.nonEmpty && (result.head == ' ' || result.head == '\t') do
      result = result.tail
    while result.nonEmpty && (result.last == ' ' || result.last == '\t') do
      result = result.init
    result
