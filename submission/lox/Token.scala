package com.craftinginterpreters.lox


class Token(val `type`: TokenType, val lexeme: String, val literal: AnyRef, val line: Int) {
  override def toString: String = s"${`type`} $lexeme ${if (literal != null) literal.toString else "null"}"
}
