package com.craftinginterpreters.lox

import java.io.{BufferedReader, IOException, InputStreamReader}
import java.nio.charset.Charset
import java.nio.file.{Files, Paths}


object Lox {
	private var hadError: Boolean = false

	private var hadRuntimeError: Boolean = false
	@throws[IOException]
	def main(args: Array[String]): Unit = {
		if (args.length > 1) {
			println("Usage: jlox [script]")
			// match Java's exit code for command line usage error
			System.exit(64)
		} else if (args.length == 1) {
			runFile(args(0))
		} else {
			runPrompt()
		}
	}

	@throws[IOException]
	private def runFile(path: String): Unit = {
		val bytes = Files.readAllBytes(Paths.get(path))
		val source = new String(bytes, Charset.defaultCharset())
		run(source)
		// Indicate an error in the exit code.
		if (hadError) System.exit(65)
		if (hadRuntimeError) System.exit(70)
	}


	private val interpreter: Interpreter = new Interpreter()

	private def run(source: String): Unit = {
		val scanner = new Scanner(source)
		val tokens = scanner.scanTokens()
			val parser = new Parser(tokens)
			val statements = parser.parse()
			if (hadError) return

			val resolver = new Resolver(interpreter)
			resolver.resolve(statements)

			if (hadError) return

			interpreter.interpret(statements)
	}

	def error(line: Int, message: String): Unit = {
		report(line, "", message)
	}

	private def report(line: Int, where: String, message: String): Unit = {
		System.err.println(s"[line $line] Error$where: $message")
		hadError = true
	}

	def error(token: Token, message: String): Unit = {
		if (token.`type` == TokenType.EOF) {
			report(token.line, " at end", message)
		} else {
			report(token.line, s" at '${token.lexeme}'", message)
		}
	}

	def runtimeError(error: RuntimeError): Unit = {
		System.err.println(error.getMessage + "\n[line " + error.token.line + "]")
		hadRuntimeError = true
	}

	@throws[IOException]
	private def runPrompt(): Unit = {
		val input = new InputStreamReader(System.in)
		val reader = new BufferedReader(input)
		while (true) {
			print("> ")
			System.out.flush()
			val line = reader.readLine()
			if (line == null) return

			hadError = false
			run(line)
		}
	}
}
