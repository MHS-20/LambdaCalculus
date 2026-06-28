package lc

case class Location(begin: Int, length: Int)

case class ParseError(msg: String, loc: Location)

enum TokenType:
  case Invalid
  case LParen
  case RParen
  case RightArrow
  case Period
  case Lambda
  case Equal
  case Dollar
  case Let
  case In
  case Identifier
  case EndOfFile

case class Token(loc: Location, text: String, tpe: TokenType)

sealed trait Expr:
  def loc: Location
  def tag: Int

case class Var(loc: Location, name: String) extends Expr:
  val tag = 1

case class Apply(loc: Location, fn: Expr, arg: Expr) extends Expr:
  val tag = 2

case class Lambda(loc: Location, argloc: Location, arg: String, body: Expr) extends Expr:
  val tag = 3

case class Let(loc: Location, name: String, value: Expr) extends Expr:
  val tag = 4
