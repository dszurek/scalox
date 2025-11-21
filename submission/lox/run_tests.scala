import scala.sys.process._
import java.io.File
import scala.util.{Try, Success, Failure}

object TestRunner {
  case class TestResult(name: String, passed: Boolean, expected: Boolean, output: String, error: Option[String])

  val expectedFailures: Map[String, String] = Map(
    "error" -> "Operands must be numbers."
  )

  def main(args: Array[String]): Unit = {
    val testDir = new File("tests")
    val testFiles = testDir.listFiles()
      .filter(_.getName.endsWith(".lox"))
      .sortBy(_.getName)

    println("=" * 60)
    println("LOX INTERPRETER TEST SUITE")
    println("=" * 60)
      println()

      var passed = 0
      var failed = 0
    val results = scala.collection.mutable.ListBuffer[TestResult]()

    for (testFile <- testFiles) {
      val testName = testFile.getName.replace(".lox", "")
      print(s"Running test: $testName ... ")

      val result = runTest(testFile)
      results += result

      if (result.passed) {
        if (result.expected) println("✓ PASSED (expected failure)") else println("✓ PASSED")
        passed += 1
      } else {
        println("✗ FAILED")
        failed += 1
      }
    }

    println()
    println("=" * 60)
    println("TEST SUMMARY")
    println("=" * 60)
    println(s"Total Tests: ${passed + failed}")
    println(s"Passed:      $passed")
    println(s"Failed:      $failed")
    println(s"Success Rate: ${if (passed + failed > 0) (passed * 100) / (passed + failed) else 0}%")
    println("=" * 60)

    if (failed > 0) {
      println()
      println("FAILED TESTS:")
      println("-" * 60)
      for (result <- results if !result.passed) {
        println(s"\n${result.name}:")
        result.error.foreach(err => println(s"  Error: $err"))
        if (result.output.nonEmpty) {
          println("  Output:")
          result.output.split("\n").foreach(line => println(s"    $line"))
        }
      }
    }

    println()
    if (failed == 0) {
      println("All tests passed! ✓")
      System.exit(0)
    } else {
      println(s"$failed test(s) failed.")
      System.exit(1)
    }
  }

  private def runTest(testFile: File): TestResult = {
    val testName = testFile.getName.replace(".lox", "")
    
    try {
      val cmd = Seq(
        "scala-cli", "run", ".", 
        "--main-class", "com.craftinginterpreters.lox.Lox",
        "--", testFile.getPath
      )
      
      val output = new StringBuilder
      val error = new StringBuilder
      
      val processLogger = ProcessLogger(
        line => output.append(line).append("\n"),
        line => error.append(line).append("\n")
      )
      
      val exitCode = cmd.!(processLogger)
      
      val errorStr = error.toString.trim
      val outStr = output.toString.trim
      val hasError = errorStr.nonEmpty || exitCode != 0

      val expectedMsgOpt = expectedFailures.get(testName)
      val isExpectedFailure = hasError && expectedMsgOpt.exists(msg => errorStr.contains(msg) || outStr.contains(msg))

      if (hasError && isExpectedFailure) {
        TestResult(testName, passed = true, expected = true, outStr, Some(errorStr))
      } else {
        TestResult(testName, !hasError, expected = false, outStr, if (hasError) Some(errorStr) else None)
      }
    } catch {
      case e: Exception =>
        TestResult(testFile.getName.replace(".lox", ""), false, expected = false, "", Some(e.getMessage))
    }
  }
}
