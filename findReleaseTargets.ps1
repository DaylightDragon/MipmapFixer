[CmdletBinding()]
param(
    [string]$ProjectRoot = ".",
    [string]$SrcDir = "src",
    [string]$PropertiesFile = "stonecutter.properties.toml"
)

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

# --- 1. Захардкоженные replacements из build-скрипта ---
$HardcodedReplacements = @(
    @{
        Name      = "replacement: ResourceLocation -> Identifier"
        Condition = 'current.parsed >= "1.21.11"'
        Source    = "replacements (build script)"
        Line      = 0
        Snippet   = 'replace("ResourceLocation", "Identifier")'
    },
    @{
        Name      = "replacement: classTweaker v2 named -> official"
        Condition = 'current.parsed >= "26.1"'
        Source    = "replacements (build script)"
        Line      = 0
        Snippet   = 'replace("classTweaker v2 named", "classTweaker v2 official")'
    }
)

# --- 2. Парсер и сравнение версий ---
function Parse-McVersion {
    param([Parameter(Mandatory)][string]$VersionStr)

    $clean = $VersionStr.Trim().Trim('"').Trim("'")
    if ($clean -match '^(\d+(?:\.\d+)*)') {
        $parts = $Matches[1].Split('.') | ForEach-Object { [int]$_ }
        return ,$parts
    }
    throw "Не удалось распарсить версию: '$VersionStr'"
}

function Compare-McVersion {
    param(
        [Parameter(Mandatory)][int[]]$Left,
        [Parameter(Mandatory)][int[]]$Right
    )

    $maxLen = [Math]::Max($Left.Count, $Right.Count)
    for ($i = 0; $i -lt $maxLen; $i++) {
        $l = if ($i -lt $Left.Count) { $Left[$i] } else { 0 }
        $r = if ($i -lt $Right.Count) { $Right[$i] } else { 0 }
        if ($l -lt $r) { return -1 }
        if ($l -gt $r) { return 1 }
    }
    return 0
}

# --- 3. Загрузка версий и таргетов из stonecutter.properties.toml ---
$resolvedRoot = (Resolve-Path -Path $ProjectRoot).Path
$propsPath = Join-Path $resolvedRoot $PropertiesFile

$versionsSet = [System.Collections.Generic.SortedSet[string]]::new(
    [System.Collections.Generic.Comparer[string]]::Create({
        param($a, $b)
        Compare-McVersion (Parse-McVersion $a) (Parse-McVersion $b)
    })
)
$loadersByVersion = @{} # version -> list of loaders

if (Test-Path -Path $propsPath) {
    foreach ($line in (Get-Content -Path $propsPath -Encoding UTF8)) {
        if ($line -match '^\s*\[(?:(fabric|neoforge)\.)?"([^"]+)"\s*\]') {
            $loader = $Matches[1]
            $ver = $Matches[2]
            [void]$versionsSet.Add($ver)
            if (-not $loadersByVersion.ContainsKey($ver)) {
                $loadersByVersion[$ver] = [System.Collections.Generic.List[string]]::new()
            }
            if ($loader -and -not $loadersByVersion[$ver].Contains($loader)) {
                $loadersByVersion[$ver].Add($loader)
            }
        }
    }
}

if ($versionsSet.Count -eq 0) {
    foreach ($v in @("1.21", "1.21.1", "1.21.2", "1.21.3", "1.21.4", "1.21.5", "1.21.6", "1.21.7", "1.21.8", "1.21.9", "1.21.10", "1.21.11", "26.1.2", "26.2", "26.3")) {
        [void]$versionsSet.Add($v)
    }
}

$allVersions = @($versionsSet)

# --- 4. Поиск условий Stonecutter в src ---
$srcPath = Join-Path $resolvedRoot $SrcDir
$foundConditions = [System.Collections.Generic.List[hashtable]]::new()

foreach ($item in $HardcodedReplacements) {
    $foundConditions.Add($item)
}

if (Test-Path -Path $srcPath) {
    $files = Get-ChildItem -Path $srcPath -Recurse -File
    foreach ($file in $files) {
        $fileLines = Get-Content -Path $file.FullName -Encoding UTF8
        for ($idx = 0; $idx -lt $fileLines.Count; $idx++) {
            $lineText = $fileLines[$idx]
            $lineNum = $idx + 1

            $matches = [System.Text.RegularExpressions.Regex]::Matches($lineText, '(?://\?\s*(.+)$|/\*\?\s*(.*?)\s*\*/)')
            foreach ($m in $matches) {
                $rawExpr = if ($m.Groups[1].Success) { $m.Groups[1].Value } else { $m.Groups[2].Value }
                $expr = $rawExpr.Trim()

                if ([string]::IsNullOrWhiteSpace($expr)) { continue }
                if ($expr -match '^(\}|else(\s*\{)?|\{)$') { continue }

                # Убираем ведущий "if " / "else if " и завершающую "{"
                $cleanExpr = ($expr -replace '^(?:else\s+)?if\s+', '') -replace '\s*\{\s*$', ''
                $cleanExpr = $cleanExpr.Trim()
                if ([string]::IsNullOrWhiteSpace($cleanExpr)) { continue }

                $relPath = [System.IO.Path]::GetRelativePath($resolvedRoot, $file.FullName)
                $foundConditions.Add(@{
                    Name      = "stonecutter condition"
                    Condition = $cleanExpr
                    Source    = $relPath
                    Line      = $lineNum
                    Snippet   = $lineText.Trim()
                })
            }
        }
    }
}

# --- 5. Вычислитель условий для пары (version, loader) ---
function Evaluate-SingleToken {
    param(
        [string]$Token,
        [int[]]$CurrentVer,
        [string]$Loader
    )

    $t = $Token.Trim()
    if ($t -match '^(fabric|neoforge)$') {
        if ([string]::IsNullOrWhiteSpace($Loader)) { return $null }
        return ($Loader -eq $t)
    }

    # Диапазон через "-" или "..", например: 1.21-1.21.11 или 1.21..1.21.11
    if ($t -match '^(\d+(?:\.\d+)*)\s*(?:-|\.\.)\s*(\d+(?:\.\d+)*)$') {
        $startV = Parse-McVersion $Matches[1]
        $endV = Parse-McVersion $Matches[2]
        return ((Compare-McVersion $CurrentVer $startV) -ge 0) -and ((Compare-McVersion $CurrentVer $endV) -le 0)
    }

    # Сравнения: >=, <=, ==, !=, >, <
    if ($t -match '^(?:current\.parsed|mc|version)?\s*(>=|<=|==|!=|>|<)\s*"?([^"\s\)]+)"?$') {
        $op = $Matches[1]
        $targetV = Parse-McVersion $Matches[2]
        $cmp = Compare-McVersion $CurrentVer $targetV

        switch ($op) {
            ">=" { return ($cmp -ge 0) }
            "<=" { return ($cmp -le 0) }
            ">"  { return ($cmp -gt 0) }
            "<"  { return ($cmp -lt 0) }
            "==" { return ($cmp -eq 0) }
            "!=" { return ($cmp -ne 0) }
        }
    }

    return $null
}

function Evaluate-ConditionExpression {
    param(
        [string]$Expression,
        [string]$VersionStr,
        [string]$Loader = ""
    )

    $curV = Parse-McVersion $VersionStr
    $expr = $Expression.Trim()

    $orParts = $expr -split '\s*\|\|\s*'
    $anyKnown = $false

    foreach ($orPart in $orParts) {
        $andParts = $orPart -split '\s*&&\s*'
        $andResult = $true
        $andKnown = $false

        foreach ($part in $andParts) {
            $p = $part.Trim().Trim('(', ')')
            $negate = $false
            if ($p.StartsWith('!')) {
                $negate = $true
                $p = $p.Substring(1).Trim().Trim('(', ')')
            }

            $res = Evaluate-SingleToken -Token $p -CurrentVer $curV -Loader $Loader
            if ($null -eq $res) {
                continue
            }

            $andKnown = $true
            $anyKnown = $true
            if ($negate) { $res = -not $res }
            if (-not $res) {
                $andResult = $false
                break
            }
        }

        if ($andKnown -and $andResult) {
            return $true
        }
    }

    if (-not $anyKnown) { return $null }
    return $false
}

# --- 6. Вывод найденных условий ---
Write-Host "=== НАЙДЕННЫЕ УСЛОВИЯ И REPLACEMENTS ===" -ForegroundColor Cyan
foreach ($c in $foundConditions) {
    $loc = if ($c.Line -gt 0) { "$($c.Source):$($c.Line)" } else { $c.Source }
    Write-Host ("[{0}] {1}" -f $loc, $c.Condition) -ForegroundColor Yellow
    Write-Host ("    -> {0}" -f $c.Snippet) -ForegroundColor DarkGray
}

# --- 7. Расчёт по каждому таргету (версия + лоадер) ---
$targets = [System.Collections.Generic.List[hashtable]]::new()
foreach ($ver in $allVersions) {
    $loaders = if ($loadersByVersion.ContainsKey($ver) -and $loadersByVersion[$ver].Count -gt 0) {
        @($loadersByVersion[$ver])
    } else {
        @("fabric", "neoforge")
    }

    foreach ($ldr in $loaders) {
        $bits = foreach ($c in $foundConditions) {
            $eval = Evaluate-ConditionExpression -Expression $c.Condition -VersionStr $ver -Loader $ldr
            if ($null -eq $eval) { "?" } elseif ($eval) { "1" } else { "0" }
        }
        $targets.Add(@{
            Version = $ver
            Loader  = $ldr
            Target  = "$ver-$ldr"
            Profile = ($bits -join "")
        })
    }
}

Write-Host "`n=== ТОЧКИ ПУБЛИКАЦИИ ПО КАЖДОМУ ЛОАДЕРУ ===" -ForegroundColor Green
foreach ($ldr in @("fabric", "neoforge")) {
    $ldrTargets = @($targets | Where-Object { $_.Loader -eq $ldr })
    if ($ldrTargets.Count -eq 0) { continue }

    Write-Host ("[{0}]" -f $ldr.ToUpper()) -ForegroundColor Magenta
    $prevProfile = $null
    foreach ($t in $ldrTargets) {
        if ($null -eq $prevProfile -or $t.Profile -ne $prevProfile) {
            Write-Host ("  * {0}  [profile: {1}]" -f $t.Target, $t.Profile)
            $prevProfile = $t.Profile
        }
    }
}

Write-Host "`nВсе версии в проекте: $($allVersions -join ', ')" -ForegroundColor DarkGray