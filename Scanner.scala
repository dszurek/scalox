package com.craftinginterpreters.lox

import java.util.{ArrayList, HashMap, List, Map}

import TokenType.*

class Scanner(private val source: String) {
	private val tokens: ArrayList[Token] = new ArrayList[Token]()
	private var start: Int = 0
	private var current: Int = 0
	private var line: Int = 1

	private val keywords: Map[String, TokenType] = {
		val m = new HashMap[String, TokenType]()
		m.put("and", AND)
		m.put("class", CLASS)
		m.put("else", ELSE)
		m.put("false", FALSE)
		m.put("for", FOR)
		m.put("fun", FUN)
		m.put("if", IF)
		m.put("nil", NIL)
		m.put("or", OR)
		m.put("print", PRINT)
		m.put("return", RETURN)
		m.put("super", SUPER)
		m.put("this", THIS)
		m.put("true", TRUE)
		m.put("var", VAR)
		m.put("while", WHILE)
		m
	}

	def scanTokens(): List[Token] = {
		while (!isAtEnd) {
			start = current
			scanToken()
		}
		tokens.add(new Token(EOF, "", null, line))
		tokens
	}

	private def scanToken(): Unit = {
		val c = advance()

		if (c == '(') addToken(LEFT_PAREN)
		else if (c == ')') addToken(RIGHT_PAREN)
		else if (c == '{') addToken(LEFT_BRACE)
		else if (c == '}') addToken(RIGHT_BRACE)
		else if (c == ',') addToken(COMMA)
		else if (c == '.') addToken(DOT)
		else if (c == '-') addToken(MINUS)
		else if (c == '+') addToken(PLUS)
		else if (c == ';') addToken(SEMICOLON)
		else if (c == '*') addToken(STAR)

		else if (c == '!') {
			if (matchChar('=')) addToken(BANG_EQUAL)
			else addToken(BANG)
		}
		else if (c == '=') {
			if (matchChar('=')) addToken(EQUAL_EQUAL)
			else addToken(EQUAL)
		}
		else if (c == '<') {
			if (matchChar('=')) addToken(LESS_EQUAL)
			else addToken(LESS)
		}
		else if (c == '>') {
			if (matchChar('=')) addToken(GREATER_EQUAL)
			else addToken(GREATER)
		}

		else if (c == '/') {
			if (matchChar('/')) {
				while (peek() != '\n' && !isAtEnd) advance()
			} else {
				addToken(SLASH)
			}
		}

		else if (c == ' ' || c == '\r' || c == '\t') {

		}
		else if (c == '\n') {
			line = line + 1
		}

		else if (c == '"') {
			string()
		}

		else if (isAlpha(c)) {
			identifier()
		}

		else if (isDigit(c)) {
			number()
		}

		else {
			Lox.error(line, "Unexpected character.")
		}
	}

	private def identifier(): Unit = {
		while (isAlphaNumeric(peek())) advance()
		val text = source.substring(start, current)
		val ttype = keywords.get(text)
		val tokenType = if (ttype == null) IDENTIFIER else ttype
		addToken(tokenType)
	}

	private def number(): Unit = {
		while (isDigit(peek())) advance()
		if (peek() == '.' && isDigit(peekNext())) {
			advance()
			while (isDigit(peek())) advance()
		}
		val numText = source.substring(start, current)
		val num = java.lang.Double.valueOf(numText.toDouble)
		addToken(NUMBER, num)
	}

	private def string(): Unit = {
		while (peek() != '"' && !isAtEnd) {
			if (peek() == '\n') line += 1
			advance()
		}
		if (isAtEnd) {
			Lox.error(line, "Unterminated string.")
			return
		}

		advance()

		val value = source.substring(start + 1, current - 1)
		addToken(STRING, value)
	}

	private def matchChar(expected: Char): Boolean = {
		if (isAtEnd) return false
		if (source.charAt(current) != expected) return false
		current += 1
		true
	}

	private def peek(): Char = if (isAtEnd) '\u0000' else source.charAt(current)

	private def peekNext(): Char = if (current + 1 >= source.length) '\u0000' else source.charAt(current + 1)

	private def isAlpha(c: Char): Boolean = c.isLetter || c == '_'

	private def isAlphaNumeric(c: Char): Boolean = isAlpha(c) || isDigit(c)

	private def isDigit(c: Char): Boolean = c >= '0' && c <= '9'

	private def isAtEnd: Boolean = current >= source.length

	private def advance(): Char = {
		val ch = source.charAt(current)
		current += 1
		ch
	}

	private def addToken(tType: TokenType): Unit = addToken(tType, null)

	private def addToken(tType: TokenType, literal: AnyRef): Unit = {
		val text = source.substring(start, current)
		tokens.add(new Token(tType, text, literal, line))
	}
}

