param(
    [string]$DbHost = "127.0.0.1",
    [int]$DbPort = 3306,
    [string]$DbUsername = "root",
    [string]$DbPassword = "8908",
    [string]$Database = "rural_education_platform",
    [string]$ServerPort = "3002",
    [string]$CorsOrigin = "http://localhost:5173,http://127.0.0.1:5173",
    [string]$UploadDir = "uploads",
    [string]$JwtSecret = "1Tm7ihJ8ZG0oejoAj8WD7BxDUJjR17f0Has8Ni5RZybkyTQ3ddOt2/m5Fpj33KRP",
    [string]$AiApiKey = "sk-a2c21e6bfcd04292881e4b8b2ad68f98",
    [string]$AiApiUrl = "https://dashscope.aliyuncs.com/compatible-mode/v1/chat/completions",
    [string]$AiModel = "qwen-plus"
)

$ErrorActionPreference = "Stop"

$scriptRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
$repoRoot = Split-Path -Parent $scriptRoot
$resolvedUploadDir = if ([System.IO.Path]::IsPathRooted($UploadDir)) {
    $UploadDir
} else {
    Join-Path $repoRoot $UploadDir
}

New-Item -ItemType Directory -Force -Path $resolvedUploadDir | Out-Null

$env:SPRING_PROFILES_ACTIVE = "local"
$env:SERVER_PORT = $ServerPort
$env:SPRING_DATASOURCE_URL = "jdbc:mysql://${DbHost}:$DbPort/${Database}?useUnicode=true&characterEncoding=UTF-8&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai"
$env:SPRING_DATASOURCE_USERNAME = $DbUsername
$env:SPRING_DATASOURCE_PASSWORD = $DbPassword
$env:JWT_SECRET = $JwtSecret
$env:CORS_ORIGIN = $CorsOrigin
$env:APP_UPLOAD_DIR = $resolvedUploadDir
$env:AI_ENABLED = "true"
$env:AI_API_KEY = $AiApiKey
$env:AI_API_URL = $AiApiUrl
$env:AI_MODEL = $AiModel
$env:DASHSCOPE_API_KEY = $AiApiKey

Set-Location $scriptRoot

Write-Host "Starting backend with local profile..."
Write-Host "Server port: $ServerPort"
Write-Host "Database: $DbHost`:$DbPort/$Database"
Write-Host "Upload dir: $resolvedUploadDir"

& .\mvnw.cmd spring-boot:run
