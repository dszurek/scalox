package com.craftinginterpreters.tool

import java.io.{IOException, PrintWriter}
import java.nio.charset.StandardCharsets
import java.nio.file.{Files, Paths}

object GenerateAst {
  @throws[IOException]
  def main(args: Array[String]): Unit = {
    if (args.length != 1) {
      System.err.println("Usage: generate_ast <output directory>")
      System.exit(64)
    }
    val outputDir = args(0)

    defineAst(outputDir, "Expr", List(
      "Binary   : Expr left, Token operator, Expr right",
      "Grouping : Expr expression",
      "Literal  : Object value",
      "Unary    : Token operator, Expr right",
      "Logical  : Expr left, Token operator, Expr right",
  "Get      : Expr `object`, Token name",
  "Set      : Expr `object`, Token name, Expr value",
  "This     : Token keyword",
  "Super    : Token keyword, Token method",
  "Call     : Expr callee, Token paren, List<Expr> arguments"
    ))

    defineAst(outputDir, "Stmt", List(
      "Expression : Expr expression",
      "Print      : Expr expression",
      "Block      : List<Stmt> statements",
      "If         : Expr condition, Stmt thenBranch, Stmt elseBranch",
      "While      : Expr condition, Stmt body",
      "Var        : Token name, Expr initializer",
      "Function   : Token name, List<Token> params, List<Stmt> body",
      "Return     : Token keyword, Expr value",
      "Class      : Token name, Expr.Variable superclass, List<Stmt.Function> methods"
    ))
  }

  @throws[IOException]
  private def defineAst(outputDir: String, baseName: String, types: List[String]): Unit = {
    val path = outputDir + java.io.File.separator + baseName + ".java"
    val writer = new PrintWriter(path, StandardCharsets.UTF_8.name())

    writer.println("package com.craftinginterpreters.lox;")
    writer.println()
    writer.println("import java.util.List;")
    writer.println()
    writer.println("abstract class " + baseName + " {")
    writer.println()

    defineVisitor(writer, baseName, types)

    writer.println()
    writer.println("  abstract <R> R accept(Visitor<R> visitor);")

    for (t <- types) {
      val parts = t.split(":")
      val className = parts(0).trim
      val fields = parts(1).trim
      defineType(writer, baseName, className, fields)
    }

    writer.println("}")
    writer.close()
  }

  private def defineVisitor(writer: PrintWriter, baseName: String, types: List[String]): Unit = {
    writer.println("  interface Visitor<R> {")
    writer.println()
    for (t <- types) {
      val typeName = t.split(":")(0).trim
      writer.println("    R visit" + typeName + baseName + "(" + typeName + " " + baseName.toLowerCase() + ");")
    }
    writer.println()
    writer.println("  }")
  }

  private def defineType(writer: PrintWriter, baseName: String, className: String, fieldList: String): Unit = {
    writer.println("  static class " + className + " extends " + baseName + " {")
    writer.println()

    writer.println("    " + className + "(" + fieldList + ") {")

    val fields = fieldList.split(", ")
    for (field <- fields) {
      val name = field.split(" ")(1)
      writer.println("      this." + name + " = " + name + ";")
    }

    writer.println("    }")
    writer.println()

    writer.println()
    writer.println("    @Override")
    writer.println("    <R> R accept(Visitor<R> visitor) {")
    writer.println("      return visitor.visit" + className + baseName + "(this);")
    writer.println("    }")
    writer.println()

    for (field <- fields) {
      writer.println("    final " + field + ";")
    }

    writer.println()
    writer.println("  }")
    writer.println()
  }
}
