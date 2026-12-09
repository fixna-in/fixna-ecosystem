# Consulting tests -> platform-api (same rules as migrate-consulting.ps1).
# Excludes: embedded invoiceassist/websiteaudit tests (superseded modules),
# standalone application-boot tests (replaced by platform context tests).
$ErrorActionPreference = 'Stop'
$root = (Resolve-Path '.').Path
$srcBase = Join-Path $root 'backend/consulting-api/src/test/java/in/fixna/platform'
$dstBase = Join-Path $root 'backend/platform-api/src/test/java/in/fixna/platform/consulting'
$excludeDirs = @('invoiceassist','websiteaudit')
$excludeNames = @('ConsultingApplicationTest.java','ConsultingApplicationSecurityBootstrapTest.java','ApplicationContextLoadTest.java')
$internalPkgs = @('ai','audit','event','file','membership','notification','rbac','scheduling','tenancy')
$subs = @(
    'billing.ManualPaymentProvider','common.observability','common.web.PageResponse',
    'common.web.RateLimiter','common.web.RateLimitFilter',
    'common.config.LocalTestDataSeeder','common.config.ProdEnvironmentValidator',
    'common.config.ProductionSecurityValidator','common.config.SecurityConfig',
    'identity.User','identity.UserRepository','identity.auth',
    'tenancy.AuthenticatedUser','tenancy.ConsultingTenantScopeBridge',
    'tenancy.TenantContext','tenancy.Tenant','tenancy.TenantType','tenancy.TenantRepository'
)
function Rewrite-Test([string]$path, [string]$pkgDir) {
    $pkg = 'in.fixna.platform.consulting'
    if (-not [string]::IsNullOrWhiteSpace($pkgDir)) { $pkg += '.' + ($pkgDir -replace '\\', '.') }
    $c = Get-Content -LiteralPath $path -Raw
    $c = [regex]::Replace($c, '(?m)^package\s+[\w.]+;', "package $pkg;")
    foreach ($p in $internalPkgs) {
        $c = $c.Replace("in.fixna.platform.$p", "in.fixna.platform.consulting.$p")
    }
    foreach ($s in $subs) {
        $c = $c.Replace("in.fixna.platform.$s", "in.fixna.platform.consulting.$s")
    }
    $c = $c.Replace('import in.fixna.platform.consulting.identity.auth.JwtProperties;',
                    'import in.fixna.platform.identity.auth.JwtProperties;')
    $c = $c.Replace('import in.fixna.platform.consulting.identity.auth.JwtService;',
                    'import in.fixna.platform.consulting.identity.auth.JwtService;')
    [IO.File]::WriteAllText($path, $c, (New-Object Text.UTF8Encoding $false))
}
$copied = 0; $skipped = 0
Get-ChildItem -LiteralPath $srcBase -Recurse -Filter *.java -File | ForEach-Object {
    $rel = $_.FullName.Substring($srcBase.Length + 1)
    $top = ($rel -split '\\')[0]
    if ($excludeDirs -contains $top -or $excludeNames -contains $_.Name -or $_.Name -like '.LCK*') { $skipped++; return }
    $destRel = $rel
    if ($rel -like 'consulting\*') { $destRel = $rel.Substring('consulting\'.Length) }
    $dest = Join-Path $dstBase $destRel
    New-Item -ItemType Directory -Force -Path (Split-Path -Parent $dest) | Out-Null
    Copy-Item -LiteralPath $_.FullName -Destination $dest -Force
    Rewrite-Test -path $dest -pkgDir (Split-Path -Parent $destRel)
    $copied++
}
Write-Output "consulting-test-files=$copied skipped=$skipped"