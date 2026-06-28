package lc

object Flags:
  val ABBREV_LAMBDA   = 0x1
  val ABBREV_PARENS   = 0x2
  val HASKELL_STYLE   = 0x4
  val NO_PRINT        = 0x8
  val TRACE           = 0x10
  val FULL_TRACE      = 0x20
  val VAR_REPLACEMENT = 0x40

class Context:
  var flags: Int = 0
  val vars: scala.collection.mutable.Map[String, Expr] = scala.collection.mutable.LinkedHashMap.empty

object Colour:
  val RESET     = "\u001b[0m"
  val YELLOW    = "\u001b[33m"
  val GREEN     = "\u001b[32m"
  val GREEN_BOLD  = "\u001b[1m\u001b[32m"
  val YELLOW_BOLD = "\u001b[1m\u001b[33m"
  val BLUE_BOLD   = "\u001b[1m\u001b[34m"
  val RED_BOLD    = "\u001b[1m\u001b[31m"
  val BLACK_BOLD  = "\u001b[1m"
  val GREY_BOLD   = "\u001b[30;1m"
