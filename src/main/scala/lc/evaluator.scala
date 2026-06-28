package lc

object Evaluator:

  import Colour.*
  import Flags.*

  def evaluate(ctx: Context, expr: Expr, printFlags: Int): Expr =
    expr match
      case Let(_, name, value) =>
        val exists = ctx.vars.contains(name)
        ctx.vars(name) = value
        tracePrint(printFlags, s"$BLACK_BOLD*.$RESET ${BLUE_BOLD}${if exists then "re" else ""}defined:$RESET $BLACK_BOLD$name$RESET")
        value

      case _ =>
        var current = replaceVars(ctx, expr)
        tracePrint(printFlags, s"${BLACK_BOLD}0.$RESET ${Printer.print(current, printFlags)}")

        var step = 1
        var changed = true
        while changed do
          eval(current, printFlags, step) match
            case Some(next) =>
              current = next
              step += 1
            case None =>
              changed = false

        tracePrint(printFlags, s"$BLACK_BOLD*.$RESET ${BLUE_BOLD}done.$RESET")
        current

  private def tracePrint(flags: Int, msg: String): Unit =
    if (flags & TRACE) != 0 then println(msg)

  private def eval(expr: Expr, printFlags: Int, step: Int): Option[Expr] =
    expr match
      case Apply(_, Lambda(_, _, arg, body), argVal) =>
        tracePrint(printFlags, s"$BLACK_BOLD$step.$RESET ${YELLOW}β-red:$RESET $BLACK_BOLD$arg$RESET <- ${Printer.print(argVal, printFlags)}")
        Some(substitute(body, arg, argVal))

      case Apply(loc, fn, arg) =>
        eval(fn, printFlags, step).map(newFn => Apply(loc, newFn, arg))
          .orElse(eval(arg, printFlags, step).map(newArg => Apply(loc, fn, newArg)))

      case Lambda(loc, argloc, arg, body) =>
        eval(body, printFlags, step).map(newBody => Lambda(loc, argloc, arg, newBody))

      case Var(_, _) => None
      case _ => None

  def freshName(name: String): String = name + "'"

  def substitute(expr: Expr, varName: String, value: Expr): Expr =
    expr match
      case Var(_, name) =>
        if name == varName then copyExpr(value) else expr
      case Apply(loc, fn, arg) =>
        Apply(loc, substitute(fn, varName, value), substitute(arg, varName, value))
      case Lambda(loc, argloc, arg, body) =>
        if arg == varName then expr
        else
          val freeInValue = findFreeVars(value)
          if freeInValue.contains(arg) then
            val fresh = freshName(arg)
            val newBody = alphaConvert(body, arg, fresh)
            Lambda(loc, argloc, fresh, substitute(newBody, varName, value))
          else
            Lambda(loc, argloc, arg, substitute(body, varName, value))
      case _ => expr

  def alphaConvert(expr: Expr, oldName: String, newName: String): Expr =
    expr match
      case Var(loc, name) =>
        if name == oldName then Var(loc, newName) else expr
      case Apply(loc, fn, arg) =>
        Apply(loc, alphaConvert(fn, oldName, newName), alphaConvert(arg, oldName, newName))
      case Lambda(loc, argloc, arg, body) =>
        if arg == newName then
          val fresher = freshName(newName)
          Lambda(loc, argloc, fresher, alphaConvert(alphaConvert(body, newName, fresher), oldName, newName))
        else if arg == oldName then
          Lambda(loc, argloc, newName, alphaConvert(body, oldName, newName))
        else
          Lambda(loc, argloc, arg, alphaConvert(body, oldName, newName))
      case _ => expr

  def copyExpr(expr: Expr): Expr = expr match
    case v: Var => v.copy()
    case a: Apply => Apply(a.loc, copyExpr(a.fn), copyExpr(a.arg))
    case l: Lambda => Lambda(l.loc, l.argloc, l.arg, copyExpr(l.body))
    case lt: Let => Let(lt.loc, lt.name, copyExpr(lt.value))

  def findFreeVars(expr: Expr): Set[String] =
    findVars(expr, Set.empty)

  private def findVars(expr: Expr, seen: Set[String]): Set[String] =
    expr match
      case Var(_, name) =>
        if seen.contains(name) then Set.empty else Set(name)
      case Apply(_, fn, arg) =>
        findVars(fn, seen) ++ findVars(arg, seen)
      case Lambda(_, _, arg, body) =>
        findVars(body, seen + arg)
      case _ => Set.empty

  def replaceVars(ctx: Context, expr: Expr): Expr =
    var current = expr
    var changed = true
    while changed do
      val free = findFreeVars(current)
      val (next, c) = replaceVarsOnce(ctx, free, current)
      changed = c
      current = next
    current

  private def replaceVarsOnce(ctx: Context, freeVars: Set[String], expr: Expr): (Expr, Boolean) =
    expr match
      case Var(loc, name) =>
        if freeVars.contains(name) then
          ctx.vars.get(name) match
            case Some(value) => (copyExpr(value), true)
            case None => (Var(loc, name), false)
        else
          (Var(loc, name), false)
      case Apply(loc, fn, arg) =>
        val (newFn, c1) = replaceVarsOnce(ctx, freeVars, fn)
        val (newArg, c2) = replaceVarsOnce(ctx, freeVars, arg)
        (Apply(loc, newFn, newArg), c1 || c2)
      case Lambda(loc, argloc, arg, body) =>
        val (newBody, c) = replaceVarsOnce(ctx, freeVars, body)
        (Lambda(loc, argloc, arg, newBody), c)
      case _ => (expr, false)

  def alphaEquivalent(ctx: Context, a: Expr, b: Expr): Boolean =
    val reduced = evaluate(ctx, b, 0)
    alphaEquivalentCheck(a, reduced, 0, CheckState(Map.empty, Map.empty), CheckState(Map.empty, Map.empty))

  private case class CheckState(
    varDepths: Map[String, Int],
    bindings: Map[String, Lambda],
  )

  private def alphaEquivalentCheck(
    a: Expr, b: Expr,
    curDepth: Int,
    sta: CheckState, stb: CheckState,
  ): Boolean =
    if a.tag != b.tag then return false

    val freeA = findVarsTop(a, sta.bindings)
    val freeB = findVarsTop(b, stb.bindings)
    if freeA != freeB then return false

    (a, b) match
      case (Var(_, n1), Var(_, n2)) =>
        (sta.varDepths.get(n1), stb.varDepths.get(n2)) match
          case (Some(d1), Some(d2)) => d1 == d2
          case _ => false
      case (Apply(_, f1, a1), Apply(_, f2, a2)) =>
        alphaEquivalentCheck(f1, f2, curDepth, sta, stb) &&
        alphaEquivalentCheck(a1, a2, curDepth, sta, stb)
      case (Lambda(_, _, arg1, b1), Lambda(_, _, arg2, b2)) =>
        val sta1 = CheckState(
          sta.varDepths + (arg1 -> curDepth),
          sta.bindings + (arg1 -> a.asInstanceOf[Lambda]),
        )
        val stb1 = CheckState(
          stb.varDepths + (arg2 -> curDepth),
          stb.bindings + (arg2 -> b.asInstanceOf[Lambda]),
        )
        alphaEquivalentCheck(b1, b2, curDepth + 1, sta1, stb1)
      case _ => false

  private def findVarsTop(expr: Expr, bindings: Map[String, Lambda]): Set[String] =
    expr match
      case Var(_, name) =>
        if bindings.contains(name) then Set.empty else Set(name)
      case Apply(_, fn, arg) =>
        findVarsTop(fn, bindings) ++ findVarsTop(arg, bindings)
      case Lambda(_, _, arg, body) =>
        findVarsTop(body, bindings + (arg -> expr.asInstanceOf[Lambda]))
      case _ => Set.empty
