<#
.SYNOPSIS
    SnippetStudio（Android 移动端）本地仓库与 Google Drive 干净源码副本的双向/单向同步工具。

.DESCRIPTION
    Google Drive 桌面版不识别 .gitignore，直接同步整个仓库会导致 Gradle 构建产物、
    已废弃的 web/ 目录及归档 APK 反复上传、.tmp.driveupload 缓存膨胀以及 .git 目录损坏。
    本脚本基于 Windows 原生 robocopy，仅在本地仓库与云盘副本目录之间同步活跃的 Android
    干净源码、规范与交接文档：
      - Push  （默认）：本地 -> 云盘镜像（/MIR），并生成云盘端 .sync-meta.json 供智能体识别版本。
      - Pull          ：云盘 -> 本地拉回（严禁 /MIR 删除本地文件），拉回后展示 git diff 供审查。
      - Status        ：只读对比本地与云盘差异（/L），不改动任何文件。

.PARAMETER Mode
    同步模式：Push（本地推云盘）、Pull（云盘拉本地）、Status（只读差异检查）。默认 Push。

.PARAMETER Destination
    云盘目标目录。默认 "J:\我的云端硬盘\shareCode\SnippetStudio"。

.PARAMETER DryRun
    仅预览将要复制或删除的文件，不实际修改磁盘。

.PARAMETER Force
    仅在 Pull 模式下生效：当本地 Git 工作区存在未提交改动时，跳过拦截强制拉回。

.EXAMPLE
    powershell -NoProfile -File scripts/sync-drive.ps1 -Mode Push -DryRun
    powershell -NoProfile -File scripts/sync-drive.ps1 -Mode Push
    powershell -NoProfile -File scripts/sync-drive.ps1 -Mode Pull
    powershell -NoProfile -File scripts/sync-drive.ps1 -Mode Status
#>
[CmdletBinding()]
param(
    [ValidateSet("Push", "Pull", "Status")]
    [string]$Mode = "Push",

    [string]$Destination = "J:\我的云端硬盘\shareCode\SnippetStudio",

    [switch]$DryRun,

    [switch]$Force
)

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

# 解析仓库根目录（脚本位于 scripts\ 目录下，向上一级即仓库根目录）
$RepoRoot = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path.TrimEnd('\')
$Destination = $Destination.Trim().TrimEnd('\')
$MetaFileName = ".sync-meta.json"

# 防呆校验：禁止空路径、与仓库同目录或互为父子目录，防止 /MIR 误删本地源码
if ([string]::IsNullOrWhiteSpace($Destination)) {
    Write-Error "目标路径 -Destination 不能为空。"
    exit 1
}
$normRepo = $RepoRoot.ToLowerInvariant()
$normDest = $Destination.ToLowerInvariant()
if ($normDest -eq $normRepo -or $normDest.StartsWith($normRepo + "\") -or $normRepo.StartsWith($normDest + "\")) {
    Write-Error "目标路径不能与仓库目录相同或互为父子目录：`n  仓库：$RepoRoot`n  目标：$Destination"
    exit 1
}

# 排除目录清单：
# 1. 对已废弃的 web/、被忽略且含大体积 APK 的 docs/、以及 release/realease/scratch/ 使用精确根路径排除，
#    避免误伤 app/src 下可能出现的同名子包。
# 2. 对构建产物、版本控制、IDE 与云盘临时缓存目录使用通配名称排除（任意层级生效）。
$ExcludeDirs = @(
    (Join-Path $RepoRoot "web"),
    (Join-Path $Destination "web"),
    (Join-Path $RepoRoot "docs"),
    (Join-Path $Destination "docs"),
    (Join-Path $RepoRoot "apks"),
    (Join-Path $Destination "apks"),
    (Join-Path $RepoRoot "release"),
    (Join-Path $Destination "release"),
    (Join-Path $RepoRoot "realease"),
    (Join-Path $Destination "realease"),
    (Join-Path $RepoRoot "scratch"),
    (Join-Path $Destination "scratch"),
    "build",
    (Join-Path $RepoRoot "app\build"),
    (Join-Path $Destination "app\build"),
    ".gradle",
    ".kotlin",
    ".git",
    ".idea",
    ".vscode",
    ".tmp.driveupload",
    ".tmp.drivedownload",
    "__pycache__",
    "captures",
    ".cxx",
    ".externalNativeBuild",
    "node_modules"
)

# 排除文件清单：过滤构建产物、本地调试数据、敏感密钥、本地配置及同步元信息文件
# 注意：刻意保留 .env.example、metadata.json 与 version.properties
$ExcludeFiles = @(
    "*.apk",
    "*.aab",
    "*.ap_",
    "*.dex",
    "*.class",
    "*.hprof",
    "*.log",
    "*.tmp",
    "*.swp",
    "*.swo",
    "*.iml",
    "*.iws",
    "*.ipr",
    "*.pyc",
    "*.pyo",
    "*.bin",
    "*.sqlite",
    "dump_*.py",
    "preload.js",
    "local.properties",
    ".env",
    ".env.local",
    ".env.*.local",
    "debug.keystore",
    "*.keystore",
    "*.jks",
    "*.p12",
    "*.key",
    "Thumbs.db",
    "Desktop.ini",
    ".DS_Store",
    $MetaFileName
)

# 校验云盘父目录是否已挂载（防止 J: 盘未启动 Google Drive 桌面版时静默失败）
$DestParent = Split-Path -Parent $Destination
if (-not (Test-Path -LiteralPath $DestParent)) {
    Write-Error "云盘父目录不存在或未挂载：$DestParent`n请确认 Google Drive 桌面版已启动，或通过 -Destination 指定有效路径。"
    exit 1
}

function Invoke-RobocopySync {
    <#
    .SYNOPSIS
        封装 robocopy 调用并按官方退出码口径（0-7 成功，>=8 失败）判定成败。
    #>
    param(
        [Parameter(Mandatory = $true)][string]$SourceDir,
        [Parameter(Mandatory = $true)][string]$TargetDir,
        [Parameter(Mandatory = $true)][bool]$Mirror,
        [Parameter(Mandatory = $true)][bool]$ListOnly
    )

    $argsList = [System.Collections.Generic.List[string]]::new()
    $argsList.Add($SourceDir)
    $argsList.Add($TargetDir)

    if ($Mirror) {
        # /MIR 等价于 /E /PURGE，仅用于本地 -> 云盘，保证云盘端无残留废文件
        $argsList.Add("/MIR")
    } else {
        # Pull 模式严禁 /PURGE，避免误删本地独有的 .git / app\build / .gradle / docs / web / local.properties
        $argsList.Add("/E")
    }

    if ($ListOnly) {
        $argsList.Add("/L")
    }

    # /FFT 兼容云盘文件系统 2 秒时间戳精度，/R:2 /W:2 避免单文件锁死长期挂起
    $argsList.Add("/FFT")
    $argsList.Add("/R:2")
    $argsList.Add("/W:2")
    $argsList.Add("/NJH")
    $argsList.Add("/NDL")
    $argsList.Add("/NP")

    $argsList.Add("/XD")
    foreach ($d in $ExcludeDirs) {
        $argsList.Add($d)
    }

    $argsList.Add("/XF")
    foreach ($f in $ExcludeFiles) {
        $argsList.Add($f)
    }

    # 将 robocopy 输出定向到宿主控制台，避免污染函数返回值（确保函数仅返回退出码）
    & robocopy @argsList | Out-Host
    $exitCode = $LASTEXITCODE

    # Robocopy 退出码 0..7 均为正常状态，8 及以上表示复制出错
    if ($exitCode -ge 8) {
        throw "robocopy 执行失败，退出码：$exitCode"
    }

    return $exitCode
}

function Write-SyncMetadata {
    <#
    .SYNOPSIS
        在云盘副本根目录写入 .sync-meta.json，标注同步时间与 Git 基线版本，便于智能体核对。
    #>
    param(
        [Parameter(Mandatory = $true)][string]$TargetDir
    )

    $branch = ""
    $commit = ""
    $dirty = $false
    try {
        $branch = (& git -C $RepoRoot rev-parse --abbrev-ref HEAD 2>$null | Out-String).Trim()
        $commit = (& git -C $RepoRoot rev-parse --short HEAD 2>$null | Out-String).Trim()
        $statusLines = @(& git -C $RepoRoot status --porcelain 2>$null)
        $dirty = ($statusLines.Count -gt 0)
    } catch {
        # Git 不可用时降级为未知，不阻断同步
        $branch = "unknown"
        $commit = "unknown"
    }

    $meta = [ordered]@{
        project            = "SnippetStudio"
        platform           = "Android (Xiaomi 17 HyperOS)"
        syncedAtLocal      = (Get-Date).ToString("yyyy-MM-dd HH:mm:ss zzz")
        sourceBranch       = $branch
        sourceCommit       = $commit
        sourceHasDirtyWork = $dirty
        note               = "此目录为 SnippetStudio 本地仓库的 Android 干净源码镜像，已排除已废弃的 web/、docs/（含归档 APK）、.git、Gradle 构建产物及本地密钥（local.properties / debug.keystore）。请先阅读 AGENTS.md、.agents\rules\xiaomi17_hyperos_guidelines.md 与 CLOUD-SYNC-HANDOVER.md。"
    }

    $metaPath = Join-Path $TargetDir $MetaFileName
    $json = $meta | ConvertTo-Json -Depth 4
    # 使用 UTF-8 无 BOM 写入 JSON，确保跨平台解析器与智能体工具直接兼容
    $utf8NoBom = New-Object System.Text.UTF8Encoding($false)
    [System.IO.File]::WriteAllText($metaPath, $json, $utf8NoBom)
}

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "SnippetStudio 云盘源码同步" -ForegroundColor Cyan
Write-Host "模式：$Mode | 预览(DryRun)：$($DryRun.IsPresent)" -ForegroundColor Cyan
Write-Host "本地：$RepoRoot" -ForegroundColor Gray
Write-Host "云盘：$Destination" -ForegroundColor Gray
Write-Host "========================================" -ForegroundColor Cyan

switch ($Mode) {
    "Push" {
        if (-not $DryRun -and -not (Test-Path -LiteralPath $Destination)) {
            New-Item -ItemType Directory -Path $Destination -Force | Out-Null
        }

        $code = Invoke-RobocopySync -SourceDir $RepoRoot -TargetDir $Destination -Mirror $true -ListOnly $DryRun.IsPresent

        if (-not $DryRun) {
            Write-SyncMetadata -TargetDir $Destination
            $totalBytes = (Get-ChildItem -Force -Recurse -File -LiteralPath $Destination -ErrorAction SilentlyContinue | Measure-Object -Property Length -Sum).Sum
            if (-not $totalBytes) { $totalBytes = 0 }
            $totalMB = [math]::Round($totalBytes / 1MB, 2)
            Write-Host "推送完成（robocopy 退出码：$code）。云盘副本当前体积：$totalMB MB。" -ForegroundColor Green
            Write-Host "已更新云盘版本元信息：$(Join-Path $Destination $MetaFileName)" -ForegroundColor Green
        } else {
            Write-Host "预览完成（DryRun，未修改任何文件，robocopy 退出码：$code）。" -ForegroundColor Yellow
        }
    }

    "Pull" {
        if (-not (Test-Path -LiteralPath $Destination)) {
            Write-Error "云盘副本目录不存在：$Destination"
            exit 1
        }

        # 拉回前安全门闩：若本地存在未提交改动，默认阻止覆盖，除非显式传入 -Force
        if (-not $DryRun -and -not $Force) {
            $dirtyCheck = @(& git -C $RepoRoot status --porcelain 2>$null)
            if ($dirtyCheck.Count -gt 0) {
                Write-Warning "检测到本地 Git 工作区有未提交改动（$($dirtyCheck.Count) 项）。为防止被云盘文件覆盖，已中止拉回。"
                Write-Host "请先提交/暂存本地改动，或先用 -Mode Pull -DryRun 预览差异；确认需要覆盖请追加 -Force。" -ForegroundColor Yellow
                exit 2
            }
        }

        # Pull 模式显式禁用 Mirror（/MIR），仅复制云盘新增与修改的源码文件
        $code = Invoke-RobocopySync -SourceDir $Destination -TargetDir $RepoRoot -Mirror $false -ListOnly $DryRun.IsPresent

        if (-not $DryRun) {
            Write-Host "拉回完成（robocopy 退出码：$code）。以下为本地 Git 变更概览：" -ForegroundColor Green
            & git -C $RepoRoot status --short
            & git -C $RepoRoot diff --stat
            Write-Host "请先用 git diff 审查智能体改动，确认无误后在本地执行 .\gradlew :app:testDebugUnitTest 验证。" -ForegroundColor Cyan
        } else {
            Write-Host "拉回预览完成（DryRun，未修改任何本地文件，robocopy 退出码：$code）。" -ForegroundColor Yellow
        }
    }

    "Status" {
        if (-not (Test-Path -LiteralPath $Destination)) {
            Write-Warning "云盘副本目录尚未创建：$Destination（可先运行 -Mode Push 初始化）"
            exit 0
        }

        Write-Host "`n[1/2] 本地 -> 云盘待推送差异：" -ForegroundColor Cyan
        $null = Invoke-RobocopySync -SourceDir $RepoRoot -TargetDir $Destination -Mirror $true -ListOnly $true

        Write-Host "`n[2/2] 云盘 -> 本地待拉回差异：" -ForegroundColor Cyan
        $null = Invoke-RobocopySync -SourceDir $Destination -TargetDir $RepoRoot -Mirror $false -ListOnly $true
    }
}
