# PowerShell Test Runner for Lox Interpreter
# Runs all tests and reports pass/fail statistics

$testDir = "tests"
$testFiles = Get-ChildItem -Path $testDir -Filter "*.lox" | Sort-Object Name

Write-Host "============================================================" -ForegroundColor Cyan
Write-Host "LOX INTERPRETER TEST SUITE" -ForegroundColor Cyan
Write-Host "============================================================" -ForegroundColor Cyan
Write-Host ""

$passed = 0
$failed = 0
$results = @()

foreach ($testFile in $testFiles) {
    $testName = $testFile.BaseName
    Write-Host "Running test: $testName ... " -NoNewline
    
    $output = & scala-cli run . --main-class com.craftinginterpreters.lox.Lox -- $testFile.FullName 2>&1
    $exitCode = $LASTEXITCODE

    $expectedFailures = @{
        "error" = "Operands must be numbers."
    }

    $hasError = ($exitCode -ne 0) -or ($output -match "Error|Exception")

    $isExpected = $false
    if ($hasError -and $expectedFailures.ContainsKey($testName)) {
        $expectedPattern = [regex]::Escape($expectedFailures[$testName])
        if ($output -match $expectedPattern) { $isExpected = $true }
    }

    if (-not $hasError) {
        Write-Host "✓ PASSED" -ForegroundColor Green
        $passed++
        $results += [PSCustomObject]@{
            Name = $testName
            Status = "PASSED"
            Output = $output -join "`n"
            Error = $null
        }
    } elseif ($isExpected) {
        Write-Host "✓ PASSED" -ForegroundColor Green
        $passed++
        $results += [PSCustomObject]@{
            Name = $testName
            Status = "PASSED_EXPECTED_FAILURE"
            Output = $output -join "`n"
            Error = $output -join "`n"
        }
    } else {
        Write-Host "✗ FAILED" -ForegroundColor Red
        $failed++
        $results += [PSCustomObject]@{
            Name = $testName
            Status = "FAILED"
            Output = $output -join "`n"
            Error = if ($exitCode -ne 0) { "Exit code: $exitCode" } else { "Runtime error detected" }
        }
    }
}

Write-Host ""
Write-Host "============================================================" -ForegroundColor Cyan
Write-Host "TEST SUMMARY" -ForegroundColor Cyan
Write-Host "============================================================" -ForegroundColor Cyan
Write-Host "Total Tests: $($passed + $failed)"
Write-Host "Passed:      " -NoNewline
Write-Host "$passed" -ForegroundColor Green
Write-Host "Failed:      " -NoNewline
Write-Host "$failed" -ForegroundColor Red
$successRate = if ($passed + $failed -gt 0) { [math]::Round(($passed * 100) / ($passed + $failed), 1) } else { 0 }
Write-Host "Success Rate: $successRate%"
Write-Host "============================================================" -ForegroundColor Cyan

if ($failed -gt 0) {
    Write-Host ""
    Write-Host "FAILED TESTS:" -ForegroundColor Red
    Write-Host "------------------------------------------------------------"
    
    foreach ($result in $results | Where-Object { $_.Status -eq "FAILED" }) {
        Write-Host "`n$($result.Name):" -ForegroundColor Yellow
        if ($result.Error) {
            Write-Host "  Error: $($result.Error)" -ForegroundColor Red
        }
        if ($result.Output) {
            Write-Host "  Output:" -ForegroundColor Gray
            $result.Output -split "`n" | ForEach-Object { Write-Host "    $_" -ForegroundColor Gray }
        }
    }
}

Write-Host ""
if ($failed -eq 0) {
    Write-Host "All tests passed! ✓" -ForegroundColor Green
    exit 0
} else {
    Write-Host "$failed test(s) failed." -ForegroundColor Red
    exit 1
}
