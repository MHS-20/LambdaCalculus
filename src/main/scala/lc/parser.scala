package lc

import TokenType as TT

object Parser:

  private val eofToken = Token(Location(0, 0), "", TT.EndOfFile)

  private type ParseResult = Either[ParseError, Expr]

  private class State(val tokens: List[Token]):
    private var remaining: List[Token] = tokens

    def peek(n: Int = 0): Token =
      val dropped = remaining.drop(n)
      if dropped.isEmpty then eofToken else dropped.head

    def pop(): Token =
      remaining match
        case head :: tail =>
          remaining = tail
          head
        case Nil => eofToken

    def `match`(t: TT): Boolean =
      if peek().tpe == t then { pop(); true } else false

    def isEmpty: Boolean = remaining.isEmpty

    def headLoc: Location = if remaining.isEmpty then Location(0, 0) else remaining.head.loc

  private def makeError(loc: Location, msg: String): ParseResult =
    Left(ParseError(msg, loc))

  def parse(input: String): ParseResult =
    if input.isEmpty then return makeError(Location(0, 0), "empty input")

    Lexer.lex(input) match
      case Left(err) => Left(err)
      case Right(tokens) =>
        val st = State(tokens)
        val ret = parseStmt(st)
        ret.flatMap { expr =>
          if !st.isEmpty then
            makeError(st.headLoc, s"junk at end of expression: '${st.peek().text}'")
          else
            Right(expr)
        }

  private def parseStmt(st: State): ParseResult =
    if st.peek().tpe == TT.Let then parseLet(st)
    else parseExpr(st)

  private def parseExpr(st: State): ParseResult =
    parseUnary(st) match
      case Left(err) => Left(err)
      case Right(left) => parseApply(st, left)

  private def parseUnary(st: State): ParseResult =
    st.peek().tpe match
      case TT.LParen => parseParenthesised(st)
      case TT.Identifier =>
        val tok = st.pop()
        Right(Var(tok.loc, tok.text))
      case TT.Lambda => parseLambda(st)
      case _ =>
        if st.isEmpty then
          makeError(Location(0, 0), "unexpected end of input")
        else
          makeError(st.peek().loc, s"unexpected token '${st.peek().text}'")

  private def parseParenthesised(st: State): ParseResult =
    val open = st.pop().loc
    if st.peek().tpe == TT.RParen then
      st.pop()
      return makeError(open, "empty parentheses")

    val expr = parseExpr(st)
    expr.flatMap { e =>
      if st.peek().tpe == TT.RParen then
        st.pop()
        Right(e)
      else
        makeError(open, "expected ')' to match this '('")
    }

  private def parseLambda(st: State): ParseResult =
    val lambdaLoc = st.peek().loc
    if st.peek().tpe == TT.Lambda then st.pop()

    val argTok = st.peek()
    if argTok.tpe != TT.Identifier then
      return makeError(argTok.loc, s"expected identifier, found '${argTok.text}'")

    val arg = st.pop()

    st.peek().tpe match
      case TT.RightArrow | TT.Period =>
        st.pop()
        val body = parseExpr(st)
        body.map { b =>
          val endLoc = b.loc.begin + b.loc.length
          Lambda(Location(lambdaLoc.begin, endLoc - lambdaLoc.begin), arg.loc, arg.text, b)
        }
      case TT.Identifier =>
        val sub = parseLambda(st)
        sub.map { s =>
          val endLoc = s.loc.begin + s.loc.length
          Lambda(Location(lambdaLoc.begin, endLoc - lambdaLoc.begin), arg.loc, arg.text, s)
        }
      case _ =>
        val x = st.peek()
        makeError(x.loc, s"expected '.' or '->' or identifier; found '${x.text}'")

  private def parseApply(st: State, left: Expr): ParseResult =
    var current: Expr = left
    var done = false
    while !done && !st.isEmpty do
      st.peek().tpe match
        case TT.RParen | TT.EndOfFile => done = true
        case TT.Dollar =>
          st.pop()
          parseExpr(st) match
            case Left(err) => return Left(err)
            case Right(r) =>
              val begin = current.loc.begin
              val end = r.loc.begin + r.loc.length
              current = Apply(Location(begin, end - begin), current, r)
        case _ =>
          parseUnary(st) match
            case Left(err) => return Left(err)
            case Right(r) =>
              val begin = current.loc.begin
              val end = r.loc.begin + r.loc.length
              current = Apply(Location(begin, end - begin), current, r)
    Right(current)

  private def parseLet(st: State): ParseResult =
    assert(st.peek().tpe == TT.Let)
    st.pop()

    val name = st.pop()
    if name.tpe != TT.Identifier then
      return makeError(name.loc, s"expected identifier for 'let', found '${name.text}'")

    val eq = st.pop()
    if eq.tpe != TT.Equal then
      return makeError(eq.loc, s"expected '=', found '${eq.text}'")

    val value = parseExpr(st)
    value.map(v => Let(name.loc, name.text, v))
