package com.craftinginterpreters.lox

import java.util.List
import java.util.ArrayList
import java.util.Arrays
import TokenType.*

class Parser(private val tokens: List[Token]) {
  private var current: Int = 0

  def parse(): java.util.List[Stmt] = {
    val statements = new java.util.ArrayList[Stmt]()
    while (!isAtEnd()) {
      statements.add(declaration())
    }
    statements
  }

  private def declaration(): Stmt = {
    try {
      if (`match`(VAR)) return varDeclaration()
      if (`match`(CLASS)) return classDeclaration()
      if (`match`(FUN)) return function("function")
      statement()
    } catch {
      case _: ParseError =>
        synchronize()
        null
    }
  }

  private def varDeclaration(): Stmt = {
    val name = consume(IDENTIFIER, "Expect variable name.")
    var initializer: Expr = null
    if (`match`(EQUAL)) initializer = expression()
    consume(SEMICOLON, "Expect ';' after variable declaration.")
    new Stmt.Var(name, initializer)
  }

  private def function(kind: String): Stmt = {
    val name = consume(IDENTIFIER, "Expect " + kind + " name.")
    consume(LEFT_PAREN, "Expect '(' after " + kind + " name.")
    val parameters = new java.util.ArrayList[Token]()
    if (!check(RIGHT_PAREN)) {
      // first parameter
      if (parameters.size() >= 255) error(peek(), "Can't have more than 255 parameters.")
      parameters.add(consume(IDENTIFIER, "Expect parameter name."))
      while (`match`(COMMA)) {
        if (parameters.size() >= 255) error(peek(), "Can't have more than 255 parameters.")
        parameters.add(consume(IDENTIFIER, "Expect parameter name."))
      }
    }
    consume(RIGHT_PAREN, "Expect ')' after parameters.")
    consume(LEFT_BRACE, "Expect '{' before " + kind + " body.")
    val body = block()
    new Stmt.Function(name, parameters, body)
  }

  private def classDeclaration(): Stmt = {
    val name = consume(IDENTIFIER, "Expect class name.")
    var superclass: Expr.Variable = null
    if (`match`(LESS)) {
      consume(IDENTIFIER, "Expect superclass name.")
      superclass = new Expr.Variable(previous())
    }

    consume(LEFT_BRACE, "Expect '{' before class body.")

    val methods = new java.util.ArrayList[Stmt.Function]()
    while (!check(RIGHT_BRACE) && !isAtEnd()) {
      methods.add(function("method").asInstanceOf[Stmt.Function])
    }

    consume(RIGHT_BRACE, "Expect '}' after class body.")

    new Stmt.Class(name, superclass, methods)
  }

  private def statement(): Stmt = {
    if (`match`(IF)) return ifStatement()
    if (`match`(FOR)) return forStatement()
    if (`match`(WHILE)) return whileStatement()
    if (`match`(RETURN)) return returnStatement()
    if (`match`(PRINT)) return printStatement()
    if (`match`(LEFT_BRACE)) return new Stmt.Block(block())
    expressionStatement()
  }

  private def returnStatement(): Stmt = {
    val keyword = previous()
    var value: Expr = null
    if (!check(SEMICOLON)) {
      value = expression()
    }
    consume(SEMICOLON, "Expect ';' after return value.")
    new Stmt.Return(keyword, value)
  }

  private def ifStatement(): Stmt = {
    consume(LEFT_PAREN, "Expect '(' after 'if'.")
    val condition = expression()
    consume(RIGHT_PAREN, "Expect ')' after if condition.")

    val thenBranch = statement()
    var elseBranch: Stmt = null
    if (`match`(ELSE)) {
      elseBranch = statement()
    }

    new Stmt.If(condition, thenBranch, elseBranch)
  }

  private def printStatement(): Stmt = {
    val value = expression()
    consume(SEMICOLON, "Expect ';' after value.")
    new Stmt.Print(value)
  }

  private def expressionStatement(): Stmt = {
    val expr = expression()
    consume(SEMICOLON, "Expect ';' after expression.")
    new Stmt.Expression(expr)
  }

  private def block(): java.util.List[Stmt] = {
    val statements = new java.util.ArrayList[Stmt]()
    while (!check(RIGHT_BRACE) && !isAtEnd()) {
      statements.add(declaration())
    }
    consume(RIGHT_BRACE, "Expect '}' after block.")
    statements
  }

  private def whileStatement(): Stmt = {
    consume(LEFT_PAREN, "Expect '(' after 'while'.")
    val condition = expression()
    consume(RIGHT_PAREN, "Expect ')' after condition.")
    val body = statement()
    new Stmt.While(condition, body)
  }

  private def forStatement(): Stmt = {
    consume(LEFT_PAREN, "Expect '(' after 'for'.")

    var initializer: Stmt = null
    if (`match`(SEMICOLON)) {
      initializer = null
    } else if (`match`(VAR)) {
      initializer = varDeclaration()
    } else {
      initializer = expressionStatement()
    }

    var condition: Expr = null
    if (!check(SEMICOLON)) {
      condition = expression()
    }
    consume(SEMICOLON, "Expect ';' after loop condition.")

    var increment: Expr = null
    if (!check(RIGHT_PAREN)) {
      increment = expression()
    }
    consume(RIGHT_PAREN, "Expect ')' after for clauses.")

    var body: Stmt = statement()

    if (increment != null) {
      body = new Stmt.Block(java.util.Arrays.asList(body, new Stmt.Expression(increment)))
    }

    if (condition == null) condition = new Expr.Literal(true.asInstanceOf[AnyRef])
    body = new Stmt.While(condition, body)

    if (initializer != null) {
      body = new Stmt.Block(java.util.Arrays.asList(initializer, body))
    }

    body
  }

  private def expression(): Expr = assignment()

  private def assignment(): Expr = {
    val expr = or()
    if (`match`(EQUAL)) {
      val equals = previous()
      val value = assignment()

      expr match {
        case v: Expr.Variable =>
          return new Expr.Assign(v.name, value)
        case g: Expr.Get =>
          return new Expr.Set(g.`object`, g.name, value)
        case _ =>
          error(equals, "Invalid assignment target.")
      }
    }

    expr
  }

  private def or(): Expr = {
    var expr = and()
    while (`match`(OR)) {
      val operator = previous()
      val right = and()
      expr = new Expr.Logical(expr, operator, right)
    }
    expr
  }

  private def and(): Expr = {
    var expr = equality()
    while (`match`(AND)) {
      val operator = previous()
      val right = equality()
      expr = new Expr.Logical(expr, operator, right)
    }
    expr
  }

  private def equality(): Expr = {
    var expr = comparison()

    while (`match`(BANG_EQUAL, EQUAL_EQUAL)) {
      val operator = previous()
      val right = comparison()
      expr = new Expr.Binary(expr, operator, right)
    }

    expr
  }

  private def comparison(): Expr = {
    var expr = term()

    while (`match`(GREATER, GREATER_EQUAL, LESS, LESS_EQUAL)) {
      val operator = previous()
      val right = term()
      expr = new Expr.Binary(expr, operator, right)
    }

    expr
  }

  private def term(): Expr = {
    var expr = factor()

    while (`match`(MINUS, PLUS)) {
      val operator = previous()
      val right = factor()
      expr = new Expr.Binary(expr, operator, right)
    }

    expr
  }

  private def factor(): Expr = {
    var expr = unary()

    while (`match`(SLASH, STAR)) {
      val operator = previous()
      val right = unary()
      expr = new Expr.Binary(expr, operator, right)
    }

    expr
  }

  private def unary(): Expr = {
    if (`match`(BANG, MINUS)) {
      val operator = previous()
      val right = unary()
      return new Expr.Unary(operator, right)
    }

    call()
  }

  private def call(): Expr = {
    var expr = primary()

    var cont = true
    while (cont) {
      if (`match`(LEFT_PAREN)) {
        expr = finishCall(expr)
      } else if (`match`(DOT)) {
        val name = consume(IDENTIFIER, "Expect property name after '.'.")
        expr = new Expr.Get(expr, name)
      } else {
        cont = false
      }
    }

    expr
  }

  private def finishCall(callee: Expr): Expr = {
    val arguments = new java.util.ArrayList[Expr]()
    if (!check(RIGHT_PAREN)) {
      if (arguments.size() >= 255) error(peek(), "Can't have more than 255 arguments.")
      arguments.add(expression())
      while (`match`(COMMA)) {
        if (arguments.size() >= 255) error(peek(), "Can't have more than 255 arguments.")
        arguments.add(expression())
      }
    }

    val paren = consume(RIGHT_PAREN, "Expect ')' after arguments.")
    new Expr.Call(callee, paren, arguments)
  }

  private def primary(): Expr = {
    if (`match`(FALSE)) return new Expr.Literal(false.asInstanceOf[AnyRef])
    if (`match`(TRUE)) return new Expr.Literal(true.asInstanceOf[AnyRef])
    if (`match`(NIL)) return new Expr.Literal(null)

    if (`match`(NUMBER, STRING)) {
      return new Expr.Literal(previous().literal)
    }

    if (`match`(THIS)) return new Expr.This(previous())

    if (`match`(SUPER)) {
      val keyword = previous()
      consume(DOT, "Expect '.' after 'super'.")
      val method = consume(IDENTIFIER, "Expect superclass method name.")
      return new Expr.Super(keyword, method)
    }

    if (`match`(IDENTIFIER)) return new Expr.Variable(previous())

    if (`match`(LEFT_PAREN)) {
      val expr = expression()
      consume(RIGHT_PAREN, "Expect ')' after expression.")
      return new Expr.Grouping(expr)
    }

    throw error(peek(), "Expect expression.")
  }

  private def `match`(types: TokenType*): Boolean = {
    var i = 0
    while (i < types.length) {
      if (check(types(i))) {
        advance()
        return true
      }
      i = i + 1
    }
    false
  }

  private def check(tType: TokenType): Boolean = {
    if (isAtEnd()) return false
    peek().`type` == tType
  }

  private def advance(): Token = {
    if (!isAtEnd()) current += 1
    previous()
  }

  private def isAtEnd(): Boolean = peek().`type` == EOF

  private def peek(): Token = tokens.get(current)

  private def previous(): Token = tokens.get(current - 1)

  private def consume(tType: TokenType, message: String): Token = {
    if (check(tType)) return advance()
    throw error(peek(), message)
  }

  private def error(token: Token, message: String): ParseError = {
    Lox.error(token, message)
    new ParseError()
  }

  private def synchronize(): Unit = {
    advance()

    while (!isAtEnd()) {
      if (previous().`type` == SEMICOLON) return

      peek().`type` match {
        case CLASS | FUN | VAR | FOR | IF | WHILE | PRINT | RETURN => return
        case _ =>
      }

      advance()
    }
  }

  private class ParseError extends RuntimeException
}
