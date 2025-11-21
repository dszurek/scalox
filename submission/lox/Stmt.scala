package com.craftinginterpreters.lox

import java.util.List


abstract class Stmt {
  def accept[R](visitor: Stmt.Visitor[R]): R
}

object Stmt {
  trait Visitor[R] {
    def visitExpressionStmt(stmt: Expression): R
    def visitPrintStmt(stmt: Print): R
    def visitBlockStmt(stmt: Block): R
    def visitIfStmt(stmt: If): R
    def visitWhileStmt(stmt: While): R
    def visitVarStmt(stmt: Var): R
    def visitFunctionStmt(stmt: Function): R
    def visitReturnStmt(stmt: Return): R
    def visitClassStmt(stmt: Class): R

  }

  class Expression(val expression: Expr) extends Stmt {
    override def accept[R](visitor: Visitor[R]): R = visitor.visitExpressionStmt(this)
  }

  class Print(val expression: Expr) extends Stmt {
    override def accept[R](visitor: Visitor[R]): R = visitor.visitPrintStmt(this)
  }

  class Block(val statements: List[Stmt]) extends Stmt {
    override def accept[R](visitor: Visitor[R]): R = visitor.visitBlockStmt(this)
  }

  class If(val condition: Expr, val thenBranch: Stmt, val elseBranch: Stmt) extends Stmt {
    override def accept[R](visitor: Visitor[R]): R = visitor.visitIfStmt(this)
  }

  class While(val condition: Expr, val body: Stmt) extends Stmt {
    override def accept[R](visitor: Visitor[R]): R = visitor.visitWhileStmt(this)
  }

  class Var(val name: Token, val initializer: Expr) extends Stmt {
    override def accept[R](visitor: Visitor[R]): R = visitor.visitVarStmt(this)
  }

  class Function(val name: Token, val params: java.util.List[Token], val body: java.util.List[Stmt]) extends Stmt {
    override def accept[R](visitor: Visitor[R]): R = visitor.visitFunctionStmt(this)
  }

  class Return(val keyword: Token, val value: Expr) extends Stmt {
    override def accept[R](visitor: Visitor[R]): R = visitor.visitReturnStmt(this)
  }

  class Class(val name: Token, val superclass: Expr.Variable, val methods: java.util.List[Function]) extends Stmt {
    override def accept[R](visitor: Visitor[R]): R = visitor.visitClassStmt(this)
  }
}
