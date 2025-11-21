package com.craftinginterpreters.lox

class LoxInstance(private val klass: LoxClass) {
  private val fields = new java.util.HashMap[String, Any]()

  override def toString: String = klass.name + " instance"

  def get(name: Token): Any = {
    if (fields.containsKey(name.lexeme)) {
      return fields.get(name.lexeme)
    }

    val method = klass.findMethod(name.lexeme)
    if (method != null) {
      return method.bind(this)
    }

    throw new RuntimeError(name, "Undefined property '" + name.lexeme + "'.")
  }

  def set(name: Token, value: Any): Unit = {
    fields.put(name.lexeme, value)
  }
}
