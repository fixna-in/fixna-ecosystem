# Consulting -> platform-api module migration (precise, list-driven).
# Target: in.fixna.platform.consulting.* (module), schema "consulting".
# EXCLUDED (documented): consulting-api's embedded invoiceassist +
# websiteaudit submodules (duplicate the standalone invoiceassistant /
# websiteaudit modules already in platform-api; same /api/v1 controllers
# and tables). Also excluded: ConsultingApplication, SecurityConfig,
# JwtAuthenticationFilter (shared filter + TenantTokenAuthenticator SPI),
# duplicate TenantContext (shared common TenantContext used instead).
# Consulting identity/auth endpoints + services move into the module;
# PortalAuthController preserved. JwtService/JwtProperties are copied
# module-scoped (backed by shared fixna.security.jwt.* via identity
# JwtProperties) to preserve the tenantId/role/clientId claim contract.

$ErrorActionPreference = 'Stop'
$root = (Resolve-Path '.').Path
$srcBase = Join-Path $root 'backend/consulting-api/src/main/java/in/fixna/platform'
$dstBase = Join-Path $root 'backend/platform-api/src/main/java/in/fixna/platform/consulting'

$internalPkgs = @('ai','audit','event','file','membership','notification','rbac','scheduling','tenancy','consulting')
$internalFiles = @(
    'billing/ManualPaymentProvider.java',
    'common/observability/AppReadiness.java',
    'common/observability/PlatformHealthIndicator.java',
    'common/observability/PlatformHealthService.java',
    'common/observability/dto/ComponentHealthView.java',
    'common/observability/dto/PlatformHealthResponse.java',
    'common/web/PageResponse.java',
    'common/web/RateLimiter.java',
    'common/web/RateLimitFilter.java',
    'common/config/LocalTestDataSeeder.java',
    'common/config/ProdEnvironmentValidator.java',
    'common/config/ProductionSecurityValidator.java',
    'identity/User.java',
    'identity/UserRepository.java',
    'identity/auth/AuthController.java',
    'identity/auth/AuthService.java',
    'identity/auth/InvalidTokenException.java',
    'identity/auth/JwtService.java',
    'identity/auth/MembershipLookup.java',
    'identity/auth/PortalAuthController.java',
    'identity/auth/RefreshToken.java',
    'identity/auth/RefreshTokenRepository.java',
    'identity/auth/dto/AuthResponse.java',
    'identity/auth/dto/LoginRequest.java',
    'identity/auth/dto/PortalLoginRequest.java',
    'identity/auth/dto/RefreshRequest.java',
    'identity/auth/dto/RegisterRequest.java'
)

function Rewrite-File([string]$path, [string]$pkgDir) {
    $pkg = 'in.fixna.platform.consulting'
    if (-not [string]::IsNullOrWhiteSpace($pkgDir)) { $pkg += '.' + ($pkgDir -replace '\\', '.') }
    $c = Get-Content -LiteralPath $path -Raw
    $c = [regex]::Replace($c, '(?m)^package\s+[\w.]+;', "package $pkg;")
    foreach ($p in $internalPkgs) {
        # 'consulting' package already IS the target namespace (no doubling).
        if ($p -eq 'consulting') { continue }
        $c = $c.Replace("in.fixna.platform.$p", "in.fixna.platform.consulting.$p")
    }
    $subs = @(
        'billing.ManualPaymentProvider',
        'common.observability','common.web.PageResponse','common.web.RateLimiter',
        'common.web.RateLimitFilter','common.config.LocalTestDataSeeder',
        'common.config.ProdEnvironmentValidator','common.config.ProductionSecurityValidator',
        'identity.User','identity.UserRepository','identity.auth',
        'tenancy.AuthenticatedUser','tenancy.ConsultingTenantScopeBridge',
        'tenancy.Tenant','tenancy.TenantType','tenancy.TenantRepository'
    )
    foreach ($s in $subs) {
        $c = $c.Replace("in.fixna.platform.$s", "in.fixna.platform.consulting.$s")
    }
    # Consulting TenantContext (own copy) -> shared common TenantContext.
    $c = $c.Replace('in.fixna.platform.tenancy.TenantContext', 'in.fixna.platform.common.tenant.TenantContext')
    $c = $c.Replace('in.fixna.platform.localboost.tenant.MembershipRole', 'in.fixna.platform.tenant.MembershipRole')
    $c = $c.Replace('import in.fixna.platform.consulting.identity.auth.JwtProperties;',
                    'import in.fixna.platform.identity.auth.JwtProperties;')
    $c = [regex]::Replace($c, '@Table\(\s*name\s*=\s*"([^"]+)"\s*,?\s*\)',
                          '@Table(name = "$1", schema = "consulting")')
    [IO.File]::WriteAllText($path, $c, (New-Object Text.UTF8Encoding $false))
}

$files = @()
foreach ($p in $internalPkgs) {
    $dir = Join-Path $srcBase $p
    if (Test-Path -LiteralPath $dir) {
        $files += Get-ChildItem -LiteralPath $dir -Recurse -Filter *.java -File |
            Where-Object { $_.Name -notlike '.LCK*' }
    }
}
foreach ($rel in $internalFiles) {
    $f = Join-Path $srcBase ($rel -replace '/', '\')
    if (-not (Test-Path -LiteralPath $f)) { throw "Missing expected source: $rel" }
    $files += Get-Item -LiteralPath $f
}
# tenancy/TenantContext.java intentionally excluded (shared class used).
$files = $files | Where-Object { $_.Name -ne 'TenantContext.java' }

$copied = 0
foreach ($file in $files) {
    $rel = $file.FullName.Substring($srcBase.Length + 1)
    $dest = Join-Path $dstBase $rel
    New-Item -ItemType Directory -Force -Path (Split-Path -Parent $dest) | Out-Null
    Copy-Item -LiteralPath $file.FullName -Destination $dest -Force
    Rewrite-File -path $dest -pkgDir (Split-Path -Parent $rel)
    $copied++
}
Write-Output "consulting-files=$copied"
# tenancy/TenantContext is NOT copied (shared common TenantContext instead);
# tenancy/AuthenticatedUser + ConsultingTenantScopeBridge move with module.