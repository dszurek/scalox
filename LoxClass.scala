package com.craftinginterpreters.lox

import java.util.{Map => JMap}

class LoxClass(val name: String, val superclass: LoxClass, private val methods: JMap[String, LoxFunction]) extends LoxCallable {
  override def toString: String = name

  def findMethod(name: String): LoxFunction = {
    if (methods.containsKey(name)) {
      return methods.get(name)
    }
    if (superclass != null) {
      return superclass.findMethod(name)
    }
    null
  }

  override def call(interpreter: Interpreter, arguments: java.util.List[Any]): Any = {
    val instance = new LoxInstance(this)
    val initializer = findMethod("init")
    if (initializer != null) {
      initializer.bind(instance).call(interpreter, arguments)
    }
    instance
  }

  override def arity(): Int = {
    val initializer = findMethod("init")
    if (initializer == null) {
      return 0
    }
    initializer.arity()
  }
}
