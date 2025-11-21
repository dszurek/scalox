Lox Interpreter Project
Daniel Szurek - 12203416
CS 503 - Dr. Yessick - Fall 2025

COMPILATION:
scala-cli compile .
OR
scalac \*.scala

RUNNING SCRIPTS:
scala-cli run . --main-class com.craftinginterpreters.lox.Lox -- <filename>.lox
OR
scalac com.craftinginterpreters.lox.Lox <filename>.lox

RUNNING REPL:
scala-cli run . --main-class com.craftinginterpreters.lox.Lox
OR
scalac com.craftinginterpreters.lox.Lox

FILE STRUCTURE:
lox_danielszurek.pdf: Document containing an overview, file structure and compilation instructions, and validation & test methodology and results.
lox/: All source code files detailed in the book, along with run_tests.ps1, which is a powershell script to run the test suite
lox/tests/: Directory containing all test .lox files used to test the interpreter
