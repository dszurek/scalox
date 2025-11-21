package com.craftinginterpreters.lox

import java.util.List

class LoxFunction(val declaration: Stmt.Function, val closure: Environment, private val isInitializer: Boolean = false) extends LoxCallable {
  override def call(interpreter: Interpreter, arguments: List[Any]): Any = {
    val environment = new Environment(closure)
    var i = 0
    while (i < declaration.params.size()) {
      environment.define(declaration.params.get(i).lexeme, arguments.get(i))
      i += 1
    }

    try {
      interpreter.executeBlock(declaration.body, environment)
      if (isInitializer) return closure.getAt(0, "this")
      null
    } catch {
      case r: Return =>
        if (isInitializer) return closure.getAt(0, "this")
        r.value
    }
  }

  override def arity(): Int = declaration.params.size()

  def bind(instance: LoxInstance): LoxFunction = {
    val environment = new Environment(closure)
    environment.define("this", instance)
    new LoxFunction(declaration, environment, isInitializer)
  }

  override def toString: String = "<fn " + declaration.name.lexeme + ">"
}
