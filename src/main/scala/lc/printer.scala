package lc

object Printer:

  import Flags.*

  private val underline = "\u203e"

  private case class RenderState(
    flags: Int,
    pred: Expr => Option[String],
    argPred: Lambda => Option[String],
    replacer: Option[Expr => Option[String]],
    ulines: List[String] = Nil,
    combinedArgs: Set[String] = Set.empty,
  )

  def highlight(
    expr: Expr,
    pred: Expr => Option[String],
    argPred: Lambda => Option[String],
    flags: Int
  ): (String, String) =
    val st = RenderState(flags, pred, argPred, None)
    val top = StringBuilder()
    val bot = StringBuilder()
    renderExpr(st, top, bot, expr, combine = false, omitLambdaParens = false)
    (top.result(), bot.result())

  def print(expr: Expr, flags: Int = 0): String =
    highlight(expr, _ => None, _ => None, flags)._1

  def printWithReplace(expr: Expr, replace: Expr => Option[String], flags: Int): String =
    val st = RenderState(flags, _ => None, _ => None, Some(replace))
    val top = StringBuilder()
    val bot = StringBuilder()
    renderExpr(st, top, bot, expr, combine = false, omitLambdaParens = false)
    top.result()

  private def renderExpr(
    st: RenderState,
    top: StringBuilder,
    bot: StringBuilder,
    expr: Expr,
    combine: Boolean,
    omitLambdaParens: Boolean,
  ): Unit =
    var popUl = false
    var matchUl = false

    val under: String = st.pred(expr) match
      case Some(u) =>
        popUl = true
        matchUl = true
        u
      case None =>
        st.ulines.headOption match
          case Some(u) =>
            matchUl = true
            u
          case None => " "

    val ulines1 = if popUl then st.ulines else under :: st.ulines
    val st1 = st.copy(ulines = ulines1)

    def add(t: String, b: String): Unit =
      top.append(t)
      bot.append(b)

    def rep(c: String, n: Int): String = c * n

    st.replacer.flatMap(_(expr)) match
      case Some(replacement) =>
        add(replacement, rep(under, replacement.length))
        return
      case None => ()

    expr match
      case Var(_, name) =>
        add(name, rep(under, name.length))
      case Apply(_, fn, arg) =>
        renderExpr(st1, top, bot, fn, combine = false, omitLambdaParens = false)
        add(" ", under)

        var closeParen = false
        if (st.flags & ABBREV_PARENS) == 0 || !arg.isInstanceOf[Var] then
          closeParen = true
          add("(", under)

        var omitNextParens = false
        if (st.flags & ABBREV_PARENS) != 0 && arg.isInstanceOf[Lambda] then
          omitNextParens = true

        renderExpr(st1, top, bot, arg, combine = false, omitLambdaParens = omitNextParens)

        if closeParen then add(")", under)

      case Lambda(_, argloc, arg, body) =>
        var closeParen = false
        if !combine then
          if !omitLambdaParens then
            closeParen = true
            add("(", under)

          if (st.flags & HASKELL_STYLE) != 0 then add("\\", under)
          else add("λ", under)

        st.argPred(expr.asInstanceOf[Lambda]) match
          case Some(u) =>
            add(arg, rep(u, arg.length))
          case None =>
            add(arg, rep(under, arg.length))

        if (st.flags & ABBREV_LAMBDA) != 0 then
          val st2 = st1.copy(combinedArgs = st1.combinedArgs + arg)
          body match
            case inner: Lambda if (st.flags & ABBREV_LAMBDA) != 0 =>
              if st2.combinedArgs.contains(inner.arg) then
                val st3 = st2.copy(combinedArgs = Set.empty)
                add(" ", under)

                if (st.flags & HASKELL_STYLE) != 0 then
                  add("\\", under)
                  add(inner.arg, rep(under, inner.arg.length))
                  add(" -> ", rep(under, 4))
                else
                  add("λ", under)
                  add(inner.arg, rep(under, inner.arg.length))
                  add(".", under)

                renderExpr(st3, top, bot, inner.body, combine = false, omitLambdaParens = true)
              else
                add(" ", under)
                renderExpr(st2, top, bot, inner, combine = true, omitLambdaParens = false)
            case _ =>
              if (st.flags & HASKELL_STYLE) != 0 then add(" -> ", rep(under, 4))
              else add(".", under)
              renderExpr(st2, top, bot, body, combine = false, omitLambdaParens = false)
        else
          if (st.flags & HASKELL_STYLE) != 0 then add(" -> ", rep(under, 4))
          else add(".", under)
          renderExpr(st1, top, bot, body, combine = false, omitLambdaParens = false)

        if closeParen then add(")", under)

      case Let(_, name, value) =>
        add("let ", rep(" ", 4))
        add(name, rep(under, name.length))
        add(" = ", rep(" ", 3))
        renderExpr(st1, top, bot, value, combine = false, omitLambdaParens = false)
