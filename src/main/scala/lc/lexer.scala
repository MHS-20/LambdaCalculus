package lc

import Character.*

object Lexer:

  import TokenType.*

  private def isValidIdentifierStart(cp: Int): Boolean =
    isLetter(cp) ||
    getType(cp) == DECIMAL_DIGIT_NUMBER ||
    getType(cp) == COMBINING_SPACING_MARK ||
    getType(cp) == ENCLOSING_MARK ||
    getType(cp) == NON_SPACING_MARK ||
    getType(cp) == CONNECTOR_PUNCTUATION

  private def isWhitespace(cp: Int): Boolean =
    getType(cp) == SPACE_SEPARATOR ||
    getType(cp) == LINE_SEPARATOR ||
    getType(cp) == PARAGRAPH_SEPARATOR ||
    Character.isWhitespace(cp)

  def lex(input: String): Either[ParseError, List[Token]] =
    var tokens = List.empty[Token]
    var idx = 0
    val chars = input.toCharArray
    val n = chars.length

    def peek(offset: Int = 0): Char =
      if idx + offset < n then chars(idx + offset) else '\u0000'

    def peekCp(offset: Int = 0): Int =
      if idx + offset < n then
        val ch = chars(idx + offset)
        if Character.isHighSurrogate(ch) && idx + offset + 1 < n then
          Character.toCodePoint(ch, chars(idx + offset + 1))
        else ch.toInt
      else -1

    def advance(amount: Int = 1): Unit =
      idx += amount

    def currentCp(): Int = peekCp()

    def cpLength(cp: Int): Int = if cp > 0xFFFF then 2 else 1

    def takeWhileCp(pred: Int => Boolean): String =
      val sb = new StringBuilder
      while idx < n do
        val cp = currentCp()
        if cp == -1 || !pred(cp) then return sb.result()
        val len = cpLength(cp)
        sb.appendAll(chars, idx, len)
        idx += len
      sb.result()

    def skipWhitespace(): Unit =
      while idx < n do
        val cp = currentCp()
        if cp == -1 then return
        if !isWhitespace(cp) then return
        val len = cpLength(cp)
        idx += len

    def makeError(msg: String, loc: Location): Left[ParseError, List[Token]] =
      Left(ParseError(msg, loc))

    while idx < n do
      skipWhitespace()
      if idx >= n then return Right(tokens)

      val start = idx

      if peek() == '-' && peek(1) == '>' then
        tokens = Token(Location(start, 2), "->", RightArrow) :: tokens
        advance(2)
      else if peekCp() == 0x03BB then
        val len = cpLength(0x03BB)
        tokens = Token(Location(start, len), "λ", Lambda) :: tokens
        advance(len)
      else
        val cp = currentCp()
        if isValidIdentifierStart(cp) then
          val text = takeWhileCp(isValidIdentifierStart)
          val tpe = text match
            case "let" => Let
            case "in"  => In
            case _     => Identifier
          tokens = Token(Location(start, text.length), text, tpe) :: tokens
        else
          val ch = peek()
          val tpeOpt: Option[TokenType] = ch match
            case '(' => Some(LParen)
            case ')' => Some(RParen)
            case '.' => Some(Period)
            case '$' => Some(Dollar)
            case '=' => Some(Equal)
            case '\\'=> Some(Lambda)
            case _   => None
          tpeOpt match
            case Some(tpe) =>
              tokens = Token(Location(start, 1), ch.toString, tpe) :: tokens
              advance(1)
            case None =>
              val cplen = if Character.isHighSurrogate(ch) && peek(1) != '\u0000' then 2 else 1
              val badText = new String(chars, start, cplen.min(n - start))
              return makeError(s"invalid token '$badText'", Location(start, cplen))

    Right(tokens.reverse)
