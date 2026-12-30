<#
.SYNOPSIS
  Crée les issues GitHub du backlog CityFix et le tableau GitHub Projects "CityFix".

.DESCRIPTION
  Lit Documentation/BACKLOG.md : chaque tâche non cochée "- [ ] [S5] ..." devient une issue
  avec un label de service (service:report, service:sla...) et un label de séance (S5...S10).
  Le script peut être relancé : une issue dont le titre existe déjà n'est pas recréée.

  Prérequis : GitHub CLI connecté avec le droit "project" :
      gh auth refresh -s project

.EXAMPLE
  .\scripts\create-backlog.ps1 -DryRun     # affiche ce qui serait créé, ne crée rien
  .\scripts\create-backlog.ps1             # crée labels, issues et tableau
  .\scripts\create-backlog.ps1 -SkipProject  # issues seulement, sans tableau
#>
param(
    [string]$Repo = "realbibo/CityFix",
    # Branche où se trouve Documentation/BACKLOG.md (lien dans chaque issue)
    [string]$Branch = "Signalement",
    # Propriétaire du tableau : "@me" (votre compte) ou le compte/organisation qui possède le dépôt
    [string]$ProjectOwner = "@me",
    [string]$ProjectTitle = "CityFix",
    [switch]$SkipProject,
    [switch]$DryRun
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$backlog = Join-Path $root "Documentation\BACKLOG.md"

# ---------- 1. Lecture du backlog ----------
$tasks = @()
$service = $null; $epic = $null
foreach ($line in Get-Content $backlog -Encoding UTF8) {
    if ($line -match '^###\s+(\w+)\s*:\s*(.+)$') { $service = $Matches[1]; $epic = $Matches[2].Trim(); continue }
    if ($service -and $line -match '^- \[ \] \[(S\d+)\]\s+(.+)$') {
        $tasks += [pscustomobject]@{ Service = $service; Epic = $epic; Sprint = $Matches[1]; Text = $Matches[2].Trim() }
    }
}
Write-Host "$($tasks.Count) tâches à faire trouvées dans BACKLOG.md" -ForegroundColor Cyan

if ($DryRun) {
    $tasks | ForEach-Object { Write-Host ("  [{0}] [{1}] {2}" -f $_.Service, $_.Sprint, $_.Text) }
    Write-Host "DryRun : rien n'a été créé." -ForegroundColor Yellow
    return
}

# ---------- 2. Vérifications ----------
if (-not (Get-Command gh -ErrorAction SilentlyContinue)) { throw "GitHub CLI (gh) introuvable : https://cli.github.com" }
$auth = (gh auth status 2>&1) -join "`n"
if (-not $SkipProject -and $auth -notmatch "'project'") {
    Write-Host "Le droit 'project' manque. Lancez d'abord :  gh auth refresh -s project" -ForegroundColor Red
    Write-Host "(ou relancez ce script avec -SkipProject pour créer seulement les issues)"
    exit 1
}

# ---------- 3. Labels ----------
$colors = @{ infra = "5319e7"; report = "0e8a16"; department = "1d76db"; intervention = "fbca04";
             engagement = "d93f0b"; sla = "b60205"; ai = "0052cc"; frontend = "c5def5"; quality = "bfdadc" }
foreach ($s in ($tasks.Service | Sort-Object -Unique)) {
    $color = if ($colors.ContainsKey($s)) { $colors[$s] } else { "ededed" }
    gh label create "service:$s" -R $Repo --color $color --force | Out-Null
}
foreach ($sp in ($tasks.Sprint | Sort-Object -Unique)) {
    gh label create $sp -R $Repo --color "f9d0c4" --description "Séance $($sp.Substring(1))" --force | Out-Null
}
Write-Host "Labels prêts" -ForegroundColor Green

# ---------- 4. Issues ----------
$existing = @{}
(gh issue list -R $Repo --state all --limit 1000 --json title,url | ConvertFrom-Json) |
    ForEach-Object { $existing[$_.title] = $_.url }

$urls = @()
foreach ($t in $tasks) {
    $title = "[$($t.Service)] $($t.Text)"
    if ($existing.ContainsKey($title)) {
        Write-Host "  = existe déjà : $title" -ForegroundColor DarkGray
        $urls += $existing[$title]; continue
    }
    $body = "**Epic :** $($t.Epic)`n**Séance visée :** $($t.Sprint)`n`nTâche issue de [Documentation/BACKLOG.md](https://github.com/$Repo/blob/$Branch/Documentation/BACKLOG.md). Cochez-la dans le fichier une fois terminée."
    $url = gh issue create -R $Repo --title $title --body $body --label "service:$($t.Service)" --label $t.Sprint
    Write-Host "  + $title" -ForegroundColor Green
    $urls += $url
}

# ---------- 5. Tableau GitHub Projects ----------
if ($SkipProject) { Write-Host "Terminé (sans tableau)." -ForegroundColor Cyan; return }

$project = (gh project list --owner $ProjectOwner --format json | ConvertFrom-Json).projects |
    Where-Object { $_.title -eq $ProjectTitle } | Select-Object -First 1
if (-not $project) {
    $project = gh project create --owner $ProjectOwner --title $ProjectTitle --format json | ConvertFrom-Json
    Write-Host "Tableau '$ProjectTitle' créé" -ForegroundColor Green
}
# Le lien tableau ↔ dépôt n'est possible que si les deux ont le même propriétaire : sinon on continue.
try { $ErrorActionPreference = "Continue"; gh project link $project.number --owner $ProjectOwner --repo $Repo 2>&1 | Out-Null }
finally { $ErrorActionPreference = "Stop" }

foreach ($u in $urls) { gh project item-add $project.number --owner $ProjectOwner --url $u | Out-Null }
Write-Host "$($urls.Count) issues ajoutées au tableau : $($project.url)" -ForegroundColor Cyan
Write-Host "Dans le tableau : passez en vue Board et ajoutez les colonnes À faire / En cours / Revue / Terminé."
