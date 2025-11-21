package com.craftinginterpreters.lox

import java.util.HashMap

class Environment(private val enclosing: Environment = null) {
  private val values: HashMap[String, Any] = new HashMap()

  def define(name: String, value: Any): Unit = {
    values.put(name, value)
  }

  def get(name: Token): Any = {
    val key = name.lexeme
    if (values.containsKey(key)) {
      return values.get(key)
    }
    if (enclosing != null) {
      return enclosing.get(name)
    }
    throw new RuntimeError(name, s"Undefined variable '" + key + "'.")
  }

  def assign(name: Token, value: Any): Unit = {
    val key = name.lexeme
    if (values.containsKey(key)) {
      values.put(key, value)
      return
    }
    if (enclosing != null) {
      enclosing.assign(name, value)
      return
    }
    throw new RuntimeError(name, s"Undefined variable '" + key + "'.")
  }

  def getAt(distance: Int, name: String): Any = {
    ancestor(distance).values.get(name)
  }

  private def ancestor(distance: Int): Environment = {
    var environment: Environment = this
    var i = 0
    while (i < distance) {
      environment = environment.enclosing
      i += 1
    }
    environment
  }

  def assignAt(distance: Int, name: Token, value: Any): Unit = {
    ancestor(distance).values.put(name.lexeme, value)
  }
}
