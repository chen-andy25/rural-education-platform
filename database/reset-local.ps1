param(
    [string]$DbHost = "127.0.0.1",
    [int]$DbPort = 3306,
    [string]$DbUsername = "root",
    [string]$DbPassword = "8908",
    [string]$Database = "rural_education_platform",
    [string]$UploadDir = "uploads"
)

$ErrorActionPreference = "Stop"

$scriptRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
$repoRoot = Split-Path -Parent $scriptRoot
$schemaPath = Join-Path $scriptRoot "schema.sql"
$seedPath = Join-Path $scriptRoot "seed.sql"
$jdbcRunnerPath = Join-Path $scriptRoot "JdbcSqlRunner.java"
$seedAssetsPath = Join-Path $scriptRoot "seed-assets"
$runtimeUploadPath = Join-Path $repoRoot $UploadDir
$dropCreatePath = Join-Path ([System.IO.Path]::GetTempPath()) "rural-education-drop-create.sql"

Set-Content -LiteralPath $dropCreatePath -Value @"
DROP DATABASE IF EXISTS $Database;
CREATE DATABASE $Database DEFAULT CHARACTER SET utf8mb4 DEFAULT COLLATE utf8mb4_unicode_ci;
"@ -Encoding UTF8

if (Get-Command mysql -ErrorAction SilentlyContinue) {
    $mysqlCommand = (Get-Command mysql -ErrorAction Stop).Source
} elseif ($env:MYSQL_HOME) {
    $candidate = Join-Path $env:MYSQL_HOME "bin\\mysql.exe"
    if (Test-Path $candidate) {
        $mysqlCommand = $candidate
    }
}

if (-not $mysqlCommand) {
    $connectorJar = Get-ChildItem -Path (Join-Path $env:USERPROFILE ".m2\\repository\\com\\mysql\\mysql-connector-j") `
        -Recurse -Filter "mysql-connector-j-*.jar" -ErrorAction SilentlyContinue |
        Where-Object { $_.Name -notlike "*-sources.jar" } |
        Sort-Object FullName -Descending |
        Select-Object -First 1 -ExpandProperty FullName

    if (-not $connectorJar) {
        throw "MySQL client not found and MySQL JDBC driver jar is unavailable."
    }
}

New-Item -ItemType Directory -Force -Path $runtimeUploadPath | Out-Null
Get-ChildItem -Path $seedAssetsPath -File | ForEach-Object {
    Copy-Item -LiteralPath $_.FullName -Destination (Join-Path $runtimeUploadPath $_.Name) -Force
}

if ($mysqlCommand) {
    $commonArgs = @(
        "--protocol=TCP",
        "-h", $DbHost,
        "-P", "$DbPort",
        "-u", $DbUsername,
        "--password=$DbPassword"
    )

    (Get-Content -Raw $dropCreatePath) | & $mysqlCommand @commonArgs
    (Get-Content -Raw $schemaPath) | & $mysqlCommand @commonArgs
    (Get-Content -Raw $seedPath) | & $mysqlCommand @commonArgs
} else {
    $jdbcUrl = "jdbc:mysql://$DbHost`:$DbPort/?useUnicode=true&characterEncoding=UTF-8&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai"
    & java -cp $connectorJar $jdbcRunnerPath $jdbcUrl $DbUsername $DbPassword $dropCreatePath $schemaPath $seedPath
    if ($LASTEXITCODE -ne 0) {
        throw "JDBC SQL runner failed with exit code $LASTEXITCODE."
    }
}

Write-Host "Local database reset complete."
Write-Host "Database: $Database"
Write-Host "Seed assets copied to: $runtimeUploadPath"
