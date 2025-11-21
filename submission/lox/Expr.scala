package com.craftinginterpreters.lox

abstract class Expr {
  def accept[R](visitor: Expr.Visitor[R]): R
}

object Expr {
  trait Visitor[R] {
    def visitBinaryExpr(expr: Binary): R
    def visitGroupingExpr(expr: Grouping): R
    def visitLiteralExpr(expr: Literal): R
    def visitUnaryExpr(expr: Unary): R
    def visitLogicalExpr(expr: Logical): R
    def visitCallExpr(expr: Call): R
    def visitGetExpr(expr: Get): R
    def visitSetExpr(expr: Set): R
    def visitThisExpr(expr: This): R
    def visitVariableExpr(expr: Variable): R
    def visitAssignExpr(expr: Assign): R
    def visitSuperExpr(expr: Super): R
  }

  class Binary(val left: Expr, val operator: Token, val right: Expr) extends Expr {
    override def accept[R](visitor: Visitor[R]): R = visitor.visitBinaryExpr(this)
  }

  class Grouping(val expression: Expr) extends Expr {
    override def accept[R](visitor: Visitor[R]): R = visitor.visitGroupingExpr(this)
  }

  class Literal(val value: AnyRef) extends Expr {
    override def accept[R](visitor: Visitor[R]): R = visitor.visitLiteralExpr(this)
  }

  class Unary(val operator: Token, val right: Expr) extends Expr {
    override def accept[R](visitor: Visitor[R]): R = visitor.visitUnaryExpr(this)
  }

  class Logical(val left: Expr, val operator: Token, val right: Expr) extends Expr {
    override def accept[R](visitor: Visitor[R]): R = visitor.visitLogicalExpr(this)
  }

  class Call(val callee: Expr, val paren: Token, val arguments: java.util.List[Expr]) extends Expr {
    override def accept[R](visitor: Visitor[R]): R = visitor.visitCallExpr(this)
  }

  class Get(val `object`: Expr, val name: Token) extends Expr {
    override def accept[R](visitor: Visitor[R]): R = visitor.visitGetExpr(this)
  }

  class Set(val `object`: Expr, val name: Token, val value: Expr) extends Expr {
    override def accept[R](visitor: Visitor[R]): R = visitor.visitSetExpr(this)
  }

  class This(val keyword: Token) extends Expr {
    override def accept[R](visitor: Visitor[R]): R = visitor.visitThisExpr(this)
  }

  class Super(val keyword: Token, val method: Token) extends Expr {
    override def accept[R](visitor: Visitor[R]): R = visitor.visitSuperExpr(this)
  }

  class Variable(val name: Token) extends Expr {
    override def accept[R](visitor: Visitor[R]): R = visitor.visitVariableExpr(this)
  }

  class Assign(val name: Token, val value: Expr) extends Expr {
    override def accept[R](visitor: Visitor[R]): R = visitor.visitAssignExpr(this)
  }
}
