# LocalBoost tests -> platform-api (same rules as migrate-localboost.ps1).
$ErrorActionPreference = 'Stop'
$root = (Resolve-Path '.').Path
$srcBase = Join-Path $root 'backend/localboost-api/src/test/java/in/fixna/platform'
$dstBase = Join-Path $root 'backend/platform-api/src/test/java/in/fixna/platform/localboost'
$exclude = @('FixnaApplicationTest.java','FixnaApplicationSecurityBootstrapTest.java','ApplicationContextLoadTest.java')
$internalPkgs = @('admin','ai','analytics','audience','business','campaign','creative','geo','lead','notification','platform','tenant','user')
$subs = @(
    'common.audit','common.observability','common.util.PasswordUtility',
    'common.web.RateLimiter','common.web.RateLimitFilter','common.web.RequestLoggingFilter',
    'common.web.HealthController','common.web.ReadinessController',
    'common.config.AiSettings','common.config.AppSettingsConfig',
    'common.config.LocalTestDataSeeder','common.config.OpenApiConfig',
    'common.config.PlatformSettings','common.config.ProdEnvironmentValidator',
    'common.config.SecurityStartupValidator','common.config.SecurityConfig',
    'common.tenant.AuthenticatedUser','common.tenant.TenantContext',
    'auth.dto','auth.AuthService','auth.AuthController','auth.JwtService',
    'auth.JwtProperties','auth.RefreshToken','auth.InvalidTokenException','auth.MembershipLookup',
    'auth.JwtAuthenticationFilter','e2e'
)
function Rewrite-Test([string]$path, [string]$pkgDir) {
    $pkg = 'in.fixna.platform.localboost'
    if (-not [string]::IsNullOrWhiteSpace($pkgDir)) { $pkg += '.' + ($pkgDir -replace '\\', '.') }
    $c = Get-Content -LiteralPath $path -Raw
    $c = [regex]::Replace($c, '(?m)^package\s+[\w.]+;', "package $pkg;")
    foreach ($p in $internalPkgs) {
        $c = $c.Replace("in.fixna.platform.$p", "in.fixna.platform.localboost.$p")
    }
    foreach ($s in $subs) {
        $c = $c.Replace("in.fixna.platform.$s", "in.fixna.platform.localboost.$s")
    }
    $c = $c.Replace('import in.fixna.platform.localboost.tenant.MembershipRole;',
                    'import in.fixna.platform.tenant.MembershipRole;')
    $c = $c.Replace('import in.fixna.platform.localboost.common.tenant.TenantContext;',
                    'import in.fixna.platform.common.tenant.TenantContext;')
    $c = $c.Replace('import in.fixna.platform.localboost.auth.JwtProperties;',
                    'import in.fixna.platform.identity.auth.JwtProperties;')
    [IO.File]::WriteAllText($path, $c, (New-Object Text.UTF8Encoding $false))
}
$copied = 0; $skipped = 0
Get-ChildItem -LiteralPath $srcBase -Recurse -Filter *.java -File | ForEach-Object {
    if ($exclude -contains $_.Name) { $skipped++; return }
    $rel = $_.FullName.Substring($srcBase.Length + 1)
    if ($rel -like 'localboost\billing\*') {
        $destRel = Join-Path 'billing' $rel.Substring('localboost\billing\'.Length)
    } else { $destRel = $rel }
    $dest = Join-Path $dstBase $destRel
    New-Item -ItemType Directory -Force -Path (Split-Path -Parent $dest) | Out-Null
    Copy-Item -LiteralPath $_.FullName -Destination $dest -Force
    Rewrite-Test -path $dest -pkgDir (Split-Path -Parent $destRel)
    $copied++
}
Write-Output "lb-test-files=$copied skipped=$skipped"