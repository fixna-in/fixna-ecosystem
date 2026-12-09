# LocalBoost -> platform-api module migration (precise, list-driven).
# Rules (spec 5-8): LB-internal classes -> in.fixna.platform.localboost.*;
# fixna-platform-common types STAY (imports never rewritten); single
# SecurityFilterChain/JWT filter (identity.auth); LB duplicate
# TenantContext / SecurityConfig / JwtAuthenticationFilter / JwtService /
# JwtProperties are NOT copied. Entities get schema="localboost".

$ErrorActionPreference = 'Stop'
$root = (Resolve-Path '.').Path
$srcBase = Join-Path $root 'backend/localboost-api/src/main/java/in/fixna/platform'
$dstBase = Join-Path $root 'backend/platform-api/src/main/java/in/fixna/platform/localboost'

$internalPkgs = @(
    'admin','ai','analytics','audience','business','campaign','creative',
    'geo','lead','notification','platform','tenant','user',
    'localboost/billing'
)
$internalFiles = @(
    'common/audit/AuditController.java','common/audit/AuditEvent.java',
    'common/audit/AuditLog.java','common/audit/AuditLogRepository.java',
    'common/audit/AuditPublisher.java','common/audit/AuditViewerService.java',
    'common/audit/LoggingAuditPublisher.java','common/audit/PersistedAuditPublisher.java',
    'common/observability/AppReadiness.java','common/observability/OperationTimer.java',
    'common/observability/PlatformHealthIndicator.java','common/observability/PlatformHealthService.java',
    'common/observability/TelemetryContext.java','common/observability/dto/ComponentHealthView.java',
    'common/observability/dto/PlatformHealthResponse.java',
    'common/tenant/AuthenticatedUser.java','common/tenant/LocalboostTenantScopeBridge.java',
    'common/util/PasswordUtility.java',
    'common/web/RateLimiter.java','common/web/RateLimitFilter.java',
    'common/web/RequestLoggingFilter.java',
    'common/config/AiSettings.java','common/config/AppSettingsConfig.java',
    'common/config/DeploymentStartupLogger.java','common/config/LocalTestDataSeeder.java',
    'common/config/OpenApiConfig.java','common/config/PlatformSettings.java',
    'common/config/ProdEnvironmentValidator.java','common/config/SecurityStartupValidator.java',
    'auth/AuthController.java','auth/AuthService.java','auth/InvalidTokenException.java',
    'auth/MembershipLookup.java','auth/RefreshToken.java','auth/RefreshTokenRepository.java',
    'auth/dto/AuthResponse.java','auth/dto/LoginRequest.java',
    'auth/dto/RefreshRequest.java','auth/dto/RegisterRequest.java'
)

function Rewrite-File([string]$path, [string]$pkgDir) {
    $pkg = 'in.fixna.platform.localboost'
    if (-not [string]::IsNullOrWhiteSpace($pkgDir)) {
        $pkg += '.' + ($pkgDir -replace '\\', '.')
    }
    $c = Get-Content -LiteralPath $path -Raw
    $c = [regex]::Replace($c, '(?m)^package\s+[\w.]+;', "package $pkg;")
    foreach ($p in $internalPkgs) {
        $dotted = $p -replace '/', '.'
        if ($dotted -eq 'localboost.billing') { continue }
        $c = $c.Replace("in.fixna.platform.$dotted", "in.fixna.platform.localboost.$dotted")
    }
    $subs = @(
        'common.audit','common.observability','common.util.PasswordUtility',
        'common.web.RateLimiter','common.web.RateLimitFilter',
        'common.web.RequestLoggingFilter',
        'common.config.AiSettings','common.config.AppSettingsConfig',
        'common.config.DeploymentStartupLogger','common.config.LocalTestDataSeeder',
        'common.config.OpenApiConfig','common.config.PlatformSettings',
        'common.config.ProdEnvironmentValidator','common.config.SecurityStartupValidator',
        'common.tenant.AuthenticatedUser','common.tenant.LocalboostTenantScopeBridge',
        'auth.dto','auth.AuthService','auth.AuthController',
        'auth.RefreshToken','auth.InvalidTokenException','auth.MembershipLookup'
    )
    foreach ($s in $subs) {
        $c = $c.Replace("in.fixna.platform.$s", "in.fixna.platform.localboost.$s")
    }
    $c = $c.Replace('import in.fixna.platform.auth.JwtService;',
                    'import in.fixna.platform.identity.auth.JwtService;')
    $c = $c.Replace('import in.fixna.platform.auth.JwtProperties;',
                    'import in.fixna.platform.identity.auth.JwtProperties;')
    $c = [regex]::Replace($c, '@Table\(\s*name\s*=\s*"([^"]+)"\s*,?\s*\)',
                          '@Table(name = "$1", schema = "localboost")')
    # BOM-less UTF8 (Windows PowerShell 5.1 Set-Content -Encoding UTF8 adds a BOM).
    [IO.File]::WriteAllText($path, $c, (New-Object Text.UTF8Encoding $false))
}

$files = @()
foreach ($p in $internalPkgs) {
    $dir = Join-Path $srcBase ($p -replace '/', '\')
    if (Test-Path -LiteralPath $dir) {
        $files += Get-ChildItem -LiteralPath $dir -Recurse -Filter *.java -File
    }
}
foreach ($rel in $internalFiles) {
    $f = Join-Path $srcBase ($rel -replace '/', '\')
    if (-not (Test-Path -LiteralPath $f)) { throw "Missing expected source: $rel" }
    $files += Get-Item -LiteralPath $f
}

$copied = 0
foreach ($file in $files) {
    $rel = $file.FullName.Substring($srcBase.Length + 1)
    if ($rel -like 'localboost\billing\*') {
        $destRel = Join-Path 'billing' $rel.Substring('localboost\billing\'.Length)
    } else {
        $destRel = $rel
    }
    $dest = Join-Path $dstBase $destRel
    New-Item -ItemType Directory -Force -Path (Split-Path -Parent $dest) | Out-Null
    Copy-Item -LiteralPath $file.FullName -Destination $dest -Force
    $relDir = Split-Path -Parent $destRel
    Rewrite-File -path $dest -pkgDir $relDir
    $copied++
}
Write-Output "lb-files=$copied"
