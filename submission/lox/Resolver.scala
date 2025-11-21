package com.craftinginterpreters.lox

import java.util.{HashMap => JHashMap, List => JList, Map => JMap, Stack => JStack}


class Resolver(private val interpreter: Interpreter) extends Expr.Visitor[Unit] with Stmt.Visitor[Unit] {

  private val scopes: JStack[JMap[String, java.lang.Boolean]] = new JStack()
  private object FunctionType extends Enumeration {
    val NONE, FUNCTION, METHOD, INITIALIZER = Value
  }
  private var currentFunction: FunctionType.Value = FunctionType.NONE
  private object ClassType extends Enumeration {
    val NONE, CLASS, SUBCLASS = Value
  }
  private var currentClass: ClassType.Value = ClassType.NONE

  def resolve(statements: JList[Stmt]): Unit = {
    val it = statements.iterator()
    while (it.hasNext) resolve(it.next())
  }

  private def resolve(stmt: Stmt): Unit = stmt.accept(this)
  private def resolve(expr: Expr): Unit = expr.accept(this)


  override def visitBlockStmt(stmt: Stmt.Block): Unit = {
    beginScope()
    resolve(stmt.statements)
    endScope()
  }


  override def visitVarStmt(stmt: Stmt.Var): Unit = {
    declare(stmt.name)
    if (stmt.initializer != null) resolve(stmt.initializer)
    define(stmt.name)
  }

  override def visitExpressionStmt(stmt: Stmt.Expression): Unit = {
    resolve(stmt.expression)
  }

  override def visitFunctionStmt(stmt: Stmt.Function): Unit = {
    declare(stmt.name)
    define(stmt.name)
    resolveFunction(stmt, FunctionType.FUNCTION)
  }

  override def visitIfStmt(stmt: Stmt.If): Unit = {
    resolve(stmt.condition)
    resolve(stmt.thenBranch)
    if (stmt.elseBranch != null) resolve(stmt.elseBranch)
  }

  override def visitPrintStmt(stmt: Stmt.Print): Unit = {
    resolve(stmt.expression)
  }

  override def visitReturnStmt(stmt: Stmt.Return): Unit = {
    if (stmt.value != null) resolve(stmt.value)
    if (currentFunction == FunctionType.INITIALIZER) {
      Lox.error(stmt.keyword, "Can't return a value from an initializer.")
    }
  }

  override def visitWhileStmt(stmt: Stmt.While): Unit = {
    resolve(stmt.condition)
    resolve(stmt.body)
  }


  override def visitAssignExpr(expr: Expr.Assign): Unit = {
    resolve(expr.value)
    resolveLocal(expr, expr.name)
  }

  override def visitBinaryExpr(expr: Expr.Binary): Unit = {
    resolve(expr.left)
    resolve(expr.right)
  }

  override def visitCallExpr(expr: Expr.Call): Unit = {
    resolve(expr.callee)
    val it = expr.arguments.iterator()
    while (it.hasNext) resolve(it.next())
  }

  override def visitGetExpr(expr: Expr.Get): Unit = {
    resolve(expr.`object`)
  }

  override def visitSetExpr(expr: Expr.Set): Unit = {
    resolve(expr.value)
    resolve(expr.`object`)
  }

  override def visitThisExpr(expr: Expr.This): Unit = {
    if (currentClass == ClassType.NONE) {
      Lox.error(expr.keyword, "Can't use 'this' outside of a class.")
      return
    }
    resolveLocal(expr, expr.keyword)
  }
  
  override def visitSuperExpr(expr: Expr.Super): Unit = {
    if (currentClass == ClassType.NONE) {
      Lox.error(expr.keyword, "Can't use 'super' outside of a class.")
      return
    } else if (currentClass != ClassType.SUBCLASS) {
      Lox.error(expr.keyword, "Can't use 'super' in a class with no superclass.")
      return
    }
    resolveLocal(expr, expr.keyword)
  }
  override def visitGroupingExpr(expr: Expr.Grouping): Unit = {
    resolve(expr.expression)
  }

  override def visitLiteralExpr(expr: Expr.Literal): Unit = {
    // nothing to do
  }

  override def visitLogicalExpr(expr: Expr.Logical): Unit = {
    resolve(expr.left)
    resolve(expr.right)
  }

  override def visitUnaryExpr(expr: Expr.Unary): Unit = {
    resolve(expr.right)
  }

  override def visitVariableExpr(expr: Expr.Variable): Unit = {
    if (!scopes.isEmpty && scopes.peek().get(expr.name.lexeme) == java.lang.Boolean.FALSE) {
      Lox.error(expr.name, "Can't read local variable in its own initializer.")
    }
    resolveLocal(expr, expr.name)
  }

  // Scoping helpers
  private def beginScope(): Unit = {
    scopes.push(new JHashMap[String, java.lang.Boolean]())
  }
  
  private def endScope(): Unit = {
    scopes.pop()
  }

  private def declare(name: Token): Unit = {
    if (scopes.isEmpty) {
      return
    }
    val scope = scopes.peek()
    if (scope.containsKey(name.lexeme)) {
      Lox.error(name, "Already a variable with this name in this scope.")
    }
    scope.put(name.lexeme, java.lang.Boolean.FALSE)
  }

  private def define(name: Token): Unit = {
    if (scopes.isEmpty) {
      return
    }
    scopes.peek().put(name.lexeme, java.lang.Boolean.TRUE)
  }

  private def resolveLocal(expr: Expr, name: Token): Unit = {
    var i = scopes.size() - 1
    while (i >= 0) {
      if (scopes.get(i).containsKey(name.lexeme)) {
        interpreter.resolve(expr, scopes.size() - 1 - i)
        return
      }
      i -= 1
    }
  }

  private def resolveFunction(function: Stmt.Function, ftype: FunctionType.Value): Unit = {
    val enclosing = currentFunction
    currentFunction = ftype
    beginScope()
    val it = function.params.iterator()
    while (it.hasNext) {
      val param = it.next()
      declare(param)
      define(param)
    }
    resolve(function.body)
    endScope()
    currentFunction = enclosing
  }

  override def visitClassStmt(stmt: Stmt.Class): Unit = {
    val enclosingClass = currentClass

    if (stmt.superclass != null) {
      resolve(stmt.superclass)
      if (stmt.name.lexeme.equals(stmt.superclass.name.lexeme)) {
        Lox.error(stmt.superclass.name, "A class can't inherit from itself.")
      }
      currentClass = ClassType.SUBCLASS
    } else {
      currentClass = ClassType.CLASS
    }

    declare(stmt.name)
    define(stmt.name)

    if (stmt.superclass != null) {
      beginScope()
      scopes.peek().put("super", java.lang.Boolean.TRUE)
    }

    beginScope()
    scopes.peek().put("this", java.lang.Boolean.TRUE)

    val it = stmt.methods.iterator()
    while (it.hasNext) {
      val method = it.next()
      var declaration = FunctionType.METHOD
      if (method.name.lexeme.equals("init")) declaration = FunctionType.INITIALIZER
      resolveFunction(method, declaration)
    }

    endScope()
    if (stmt.superclass != null) endScope()

    currentClass = enclosingClass
  }
}
