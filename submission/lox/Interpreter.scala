package com.craftinginterpreters.lox


class Interpreter extends Expr.Visitor[Any] with Stmt.Visitor[Unit] {

  import java.util.{HashMap => JHashMap}

  private val globals: Environment = new Environment()
  private var environment: Environment = globals
  private val locals: JHashMap[Expr, Integer] = new JHashMap()


  globals.define("clock", new LoxCallable {
    override def arity(): Int = 0
    override def call(interpreter: Interpreter, arguments: java.util.List[Any]): Any = {
      System.currentTimeMillis().toDouble / 1000.0
    }
    override def toString: String = "<native fn>"
  })

  def interpret(statements: java.util.List[Stmt]): Unit = {
    try {
      val it = statements.iterator()
      while (it.hasNext) {
        execute(it.next())
      }
    } catch {
      case error: RuntimeError => Lox.runtimeError(error)
    }
  }

  private def evaluate(expr: Expr): Any = expr.accept(this)

  def resolve(expr: Expr, depth: Int): Unit = {
    locals.put(expr, Integer.valueOf(depth))
  }
  override def visitLiteralExpr(expr: Expr.Literal): Any = expr.value

  override def visitGroupingExpr(expr: Expr.Grouping): Any = evaluate(expr.expression)

  override def visitUnaryExpr(expr: Expr.Unary): Any = {
    val right = evaluate(expr.right)

    expr.operator.`type` match {
      case TokenType.MINUS =>
        checkNumberOperand(expr.operator, right)
        -toDouble(right)
      case TokenType.BANG =>
        !isTruthy(right)
      case _ =>
        null
    }
  }

  private def isTruthy(obj: Any): Boolean = {
    if (obj == null) {
      return false
    }
    if (obj.isInstanceOf[java.lang.Boolean]) {
      return obj.asInstanceOf[java.lang.Boolean].booleanValue()
    }
    true
  }

  override def visitBinaryExpr(expr: Expr.Binary): Any = {
    val left = evaluate(expr.left)
    val right = evaluate(expr.right)

    expr.operator.`type` match {
      case TokenType.PLUS =>
        (left, right) match {
          case (l: java.lang.Double, r: java.lang.Double) => toDouble(l) + toDouble(r)
          case (l: Double, r: Double) => l + r
          case (l: String, r: String) => l + r
          case _ => throw new RuntimeError(expr.operator, "Operands must be two numbers or two strings.")
        }

      case TokenType.MINUS =>
        checkNumberOperands(expr.operator, left, right)
        toDouble(left) - toDouble(right)

      case TokenType.SLASH =>
        checkNumberOperands(expr.operator, left, right)
        toDouble(left) / toDouble(right)

      case TokenType.STAR =>
        checkNumberOperands(expr.operator, left, right)
        toDouble(left) * toDouble(right)

      case TokenType.GREATER =>
        checkNumberOperands(expr.operator, left, right)
        toDouble(left) > toDouble(right)

      case TokenType.GREATER_EQUAL =>
        checkNumberOperands(expr.operator, left, right)
        toDouble(left) >= toDouble(right)

      case TokenType.LESS =>
        checkNumberOperands(expr.operator, left, right)
        toDouble(left) < toDouble(right)

      case TokenType.LESS_EQUAL =>
        checkNumberOperands(expr.operator, left, right)
        toDouble(left) <= toDouble(right)

      case TokenType.BANG_EQUAL => !isEqual(left, right)
      case TokenType.EQUAL_EQUAL => isEqual(left, right)

      case _ => null
    }
  }

  override def visitCallExpr(expr: Expr.Call): Any = {
    val callee = evaluate(expr.callee)

    val arguments = new java.util.ArrayList[Any]()
    val it = expr.arguments.iterator()
    while (it.hasNext) {
      arguments.add(evaluate(it.next()))
    }

    if (!callee.isInstanceOf[LoxCallable]) {
      throw new RuntimeError(expr.paren, "Can only call functions and classes.")
    }

    val function = callee.asInstanceOf[LoxCallable]
    if (arguments.size() != function.arity()) {
      throw new RuntimeError(expr.paren, "Expected " + function.arity() + " arguments but got " + arguments.size() + ".")
    }

    function.call(this, arguments)
  }

  override def visitSetExpr(expr: Expr.Set): Any = {
    val obj = evaluate(expr.`object`)

    if (!obj.isInstanceOf[LoxInstance]) {
      throw new RuntimeError(expr.name, "Only instances have fields.")
    }

    val value = evaluate(expr.value)
    obj.asInstanceOf[LoxInstance].set(expr.name, value)
    value
  }

  override def visitThisExpr(expr: Expr.This): Any = {
    lookUpVariable(expr.keyword, expr)
  }

  override def visitGetExpr(expr: Expr.Get): Any = {
    val obj = evaluate(expr.`object`)
    if (obj.isInstanceOf[LoxInstance]) {
      return obj.asInstanceOf[LoxInstance].get(expr.name)
    }

    throw new RuntimeError(expr.name, "Only instances have properties.")
  }

  override def visitSuperExpr(expr: Expr.Super): Any = {
    val distance = locals.get(expr)
    val superclass = environment.getAt(distance.intValue(), "super").asInstanceOf[LoxClass]
    val obj = environment.getAt(distance.intValue() - 1, "this").asInstanceOf[LoxInstance]

    val method = superclass.findMethod(expr.method.lexeme)
    if (method == null) {
      throw new RuntimeError(expr.method, "Undefined property '" + expr.method.lexeme + "'.")
    }

    method.bind(obj)
  }

  override def visitVariableExpr(expr: Expr.Variable): Any = {
    lookUpVariable(expr.name, expr)
  }

  override def visitAssignExpr(expr: Expr.Assign): Any = {
    val value = evaluate(expr.value)
    val distance = locals.get(expr)
    if (distance != null) {
      environment.assignAt(distance.intValue(), expr.name, value)
    } else {
      globals.assign(expr.name, value)
    }
    value
  }

  private def lookUpVariable(name: Token, expr: Expr): Any = {
    val distance = locals.get(expr)
    if (distance != null) {
      environment.getAt(distance.intValue(), name.lexeme)
    } else {
      globals.get(name)
    }
  }

  override def visitLogicalExpr(expr: Expr.Logical): Any = {
    val left = evaluate(expr.left)

    if (expr.operator.`type` == TokenType.OR) {
      if (isTruthy(left)) return left
    } else {
      if (!isTruthy(left)) return left
    }

    evaluate(expr.right)
  }

  private def isEqual(a: Any, b: Any): Boolean = {
    if (a == null && b == null) return true
    if (a == null) return false
    a == b
  }

  private def checkNumberOperand(operator: Token, operand: Any): Unit = {
    if (isNumber(operand)) {
      return
    }
    throw new RuntimeError(operator, "Operand must be a number.")
  }

  private def checkNumberOperands(operator: Token, left: Any, right: Any): Unit = {
    if (isNumber(left) && isNumber(right)) {
      return
    }
    throw new RuntimeError(operator, "Operands must be numbers.")
  }

  private def isNumber(obj: Any): Boolean = {
    if (obj.isInstanceOf[Double]) {
      return true
    }
    if (obj.isInstanceOf[java.lang.Double]) {
      return true
    }
    false
  }

  private def toDouble(obj: Any): Double = {
    if (obj.isInstanceOf[Double]) {
      return obj.asInstanceOf[Double]
    }
    if (obj.isInstanceOf[java.lang.Double]) {
      return obj.asInstanceOf[java.lang.Double].doubleValue()
    }
    throw new RuntimeException("Value is not a number")
  }

  private def stringify(obj: Any): String = {
    if (obj == null) {
      return "nil"
    }
    if (obj.isInstanceOf[Double]) {
      var text = obj.asInstanceOf[Double].toString
      if (text.endsWith(".0")) {
        text = text.substring(0, text.length - 2)
      }
      return text
    }
    obj.toString
  }

  private def execute(stmt: Stmt): Unit = stmt.accept(this)

  def executeBlock(statements: java.util.List[Stmt], env: Environment): Unit = {
    val previous = environment
    try {
      environment = env
      val it = statements.iterator()
      while (it.hasNext) {
        execute(it.next())
      }
    } finally {
      environment = previous
    }
  }


  override def visitExpressionStmt(stmt: Stmt.Expression): Unit = {
    evaluate(stmt.expression)
  }

  override def visitPrintStmt(stmt: Stmt.Print): Unit = {
    val value = evaluate(stmt.expression)
    println(stringify(value))
  }

  override def visitBlockStmt(stmt: Stmt.Block): Unit = {
    executeBlock(stmt.statements, new Environment(environment))
  }

  override def visitClassStmt(stmt: Stmt.Class): Unit = {
    environment.define(stmt.name.lexeme, null)

    var superclass: Any = null
    if (stmt.superclass != null) {
      superclass = evaluate(stmt.superclass)
      if (!superclass.isInstanceOf[LoxClass]) {
        throw new RuntimeError(stmt.superclass.name, "Superclass must be a class.")
      }
    }

    var previousEnv: Environment = null
    if (superclass != null) {
      previousEnv = environment
      environment = new Environment(environment)
      environment.define("super", superclass)
    }

    val methods = new java.util.HashMap[String, LoxFunction]()
    val it = stmt.methods.iterator()
    while (it.hasNext) {
      val method = it.next()
      val function = new LoxFunction(method, environment, method.name.lexeme.equals("init"))
      methods.put(method.name.lexeme, function)
    }

    val klass = new LoxClass(stmt.name.lexeme, if (superclass != null) superclass.asInstanceOf[LoxClass] else null, methods)
    if (superclass != null) {
      // restore environment
      environment = previousEnv
    }

    environment.assign(stmt.name, klass)
  }

  override def visitIfStmt(stmt: Stmt.If): Unit = {
    if (isTruthy(evaluate(stmt.condition))) {
      execute(stmt.thenBranch)
    } else if (stmt.elseBranch != null) {
      execute(stmt.elseBranch)
    }
  }

  override def visitWhileStmt(stmt: Stmt.While): Unit = {
    while (isTruthy(evaluate(stmt.condition))) {
      execute(stmt.body)
    }
  }

  override def visitVarStmt(stmt: Stmt.Var): Unit = {
    val value = if (stmt.initializer != null) evaluate(stmt.initializer) else null
    environment.define(stmt.name.lexeme, value)
  }

  override def visitFunctionStmt(stmt: Stmt.Function): Unit = {
    val function = new LoxFunction(stmt, environment, false)
    environment.define(stmt.name.lexeme, function)
  }

  override def visitReturnStmt(stmt: Stmt.Return): Unit = {
    val value = if (stmt.value != null) evaluate(stmt.value) else null
    throw new Return(value)
  }
}
