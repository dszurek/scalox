package com.craftinginterpreters.lox

/**
 * Scala translation of the Java AstPrinter.
 */
class AstPrinter extends Expr.Visitor[String] {
  def print(expr: Expr): String = expr.accept(this)

  override def visitBinaryExpr(expr: Expr.Binary): String =
    parenthesize(expr.operator.lexeme, expr.left, expr.right)

  override def visitGroupingExpr(expr: Expr.Grouping): String =
    parenthesize("group", expr.expression)

  override def visitLiteralExpr(expr: Expr.Literal): String =
    if (expr.value == null) "nil" else expr.value.toString

  override def visitUnaryExpr(expr: Expr.Unary): String =
    parenthesize(expr.operator.lexeme, expr.right)

  override def visitLogicalExpr(expr: Expr.Logical): String =
    parenthesize(expr.operator.lexeme, expr.left, expr.right)

  private def parenthesize(name: String, exprs: Expr*): String = {
    val builder = new StringBuilder
    builder.append("(").append(name)
    for (expr <- exprs) {
      builder.append(" ")
      builder.append(expr.accept(this))
    }
    builder.append(")")
    builder.toString
  }

  override def visitCallExpr(expr: Expr.Call): String = {
    val b = new StringBuilder
    b.append("(").append(expr.paren.lexeme)
    b.append(" ")
    b.append(expr.callee.accept(this))
    val it = expr.arguments.iterator()
    while (it.hasNext) {
      b.append(" ")
      b.append(it.next().accept(this))
    }
    b.append(")")
    b.toString
  }

  override def visitVariableExpr(expr: Expr.Variable): String = expr.name.lexeme

  override def visitAssignExpr(expr: Expr.Assign): String = parenthesize("= " + expr.name.lexeme, expr.value)

  override def visitGetExpr(expr: Expr.Get): String = parenthesize("get " + expr.name.lexeme, expr.`object`)
  override def visitSetExpr(expr: Expr.Set): String = parenthesize("set " + expr.name.lexeme, expr.`object`, expr.value)
  override def visitThisExpr(expr: Expr.This): String = expr.keyword.lexeme
  override def visitSuperExpr(expr: Expr.Super): String = "super." + expr.method.lexeme
}

object AstPrinter {
  def main(args: Array[String]): Unit = {
    val expression = new Expr.Binary(
      new Expr.Unary(
        new Token(TokenType.MINUS, "-", null, 1),
        new Expr.Literal(123.asInstanceOf[AnyRef])
      ),
      new Token(TokenType.STAR, "*", null, 1),
      new Expr.Grouping(
        new Expr.Literal(45.67.asInstanceOf[AnyRef])
      )
    )

    println(new AstPrinter().print(expression))
  }
}
