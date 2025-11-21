# Scala Lox Interpreter

This project is a Scala implementation of the Lox interpreter from the first 13 chapters of the book [Crafting Interpreters](https://craftinginterpreters.com/) by Robert Nystrom, done for a course taken at the University of Alabama. It is a tree-walk interpreter that supports the full Lox language.

## Project Overview

**Author:** Daniel Szurek  

This interpreter implements the core features of the Lox language, including:
- **Scanning:** Tokenizing source code.
- **Parsing:** Constructing an Abstract Syntax Tree (AST) from tokens.
- **Evaluation:** Executing the AST directly.
- **Control Flow:** `if`, `while`, `for` loops.
- **Functions:** First-class functions, closures, and return statements.
- **Classes:** Classes, inheritance, methods, and `this`.
- **Resolving:** Static variable resolution.

## Prerequisites

To run this project, you need **Scala CLI** installed.

## Usage

### Compilation

You can compile the project using Scala CLI or `scalac`:

```bash
scala-cli compile .
# OR
scalac *.scala
```

### Running a Script

To run a Lox script file:

```bash
scala-cli run . --main-class com.craftinginterpreters.lox.Lox -- <filename>.lox
# OR (if compiled with scalac)
scala com.craftinginterpreters.lox.Lox <filename>.lox
```

### Running the REPL

To start the interactive Read-Eval-Print Loop (REPL):

```bash
scala-cli run . --main-class com.craftinginterpreters.lox.Lox
# OR (if compiled with scalac)
scala com.craftinginterpreters.lox.Lox
```

## Testing

The project includes a PowerShell script to run the test suite located in the `tests/` directory.

```powershell
./run_tests.ps1
```

This script executes the interpreter against various `.lox` test files and reports the results.

## Project Structure

- **`lox.scala`**: The main entry point for the application (`com.craftinginterpreters.lox.Lox`). Handles command-line arguments and initiates the REPL or file execution.
- **`Scanner.scala`**: Converts source code into a list of tokens.
- **`Token.scala` & `TokenType.scala`**: Defines the token structure and types.
- **`Parser.scala`**: Parses tokens into an AST.
- **`Expr.scala` & `Stmt.scala`**: Define the AST nodes for expressions and statements.
- **`Interpreter.scala`**: Traverses the AST and executes the code.
- **`Environment.scala`**: Manages variable scopes and bindings.
- **`Resolver.scala`**: Performs a static analysis pass to resolve variable usage.
- **`LoxFunction.scala`, `LoxClass.scala`, `LoxInstance.scala`**: Runtime representations of functions and classes.
- **`RuntimeError.scala`**: Custom exception for runtime errors.
- **`tests/`**: Directory containing `.lox` test files.

## Credits

Based on the "jlox" implementation from [Crafting Interpreters](https://craftinginterpreters.com/) by Robert Nystrom.
