$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
Expand-Archive -Path (Join-Path $root "project-assets.zip") -DestinationPath $root -Force
Write-Host "项目图片资源已恢复。"
