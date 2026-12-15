#Requires -Version 5.1
param(
    [uri] $BaseUrl = 'http://localhost:8082/',
    [string] $ProjectRoot = 'C:\Users\kwi07\OneDrive\Desktop\project\my_potpolio\portfolio',
    [switch] $ExportOnly
)

$ErrorActionPreference = 'Stop'
$repo = 'https://github.com/woojin0603/my-potpolio.git'
$publicUrl = 'https://woojin0603.github.io/my-potpolio/'
$runRoot = [IO.Path]::Combine([IO.Path]::GetTempPath(), 'portfolio-pages-' + [guid]::NewGuid())
New-Item -ItemType Directory -Path $runRoot | Out-Null
$Destination = Join-Path $runRoot 'public'

function Export-PublicSite([uri] $BaseUrl, [string] $ProjectRoot, [string] $Destination) {
    if (!$BaseUrl.IsLoopback -or $BaseUrl.Scheme -ne 'http') { throw 'Use the local HTTP portfolio URL.' }
    if (Test-Path -LiteralPath $Destination) { throw 'Choose a fresh export directory.' }
    $export = (New-Item -ItemType Directory -Path $Destination).FullName
    $pages = [ordered]@{'/'='index.html'; '/projects'='projects.html'; '/experience'='experience.html'; '/certificates'='certificates.html'; '/education'='education.html'; '/activities'='activities.html'}
    $assets = [Collections.Generic.HashSet[string]]::new()

    function Read-Page([string] $Route) {
        $response = Invoke-WebRequest -Uri ([uri]::new($BaseUrl, $Route)) -UseBasicParsing -MaximumRedirection 0 -TimeoutSec 20
        if ($response.Headers['Content-Type'] -notlike '*text/html*') { throw "Expected HTML for $Route" }
        $response.Content
    }

    $homeHtml = Read-Page '/'
    foreach ($link in [regex]::Matches($homeHtml, 'href="(?<route>/projects/(?<number>[1-9][0-9]*))"')) {
        $pages[$link.Groups['route'].Value] = 'project-' + $link.Groups['number'].Value + '.html'
    }
    foreach ($route in $pages.Keys) {
        $html = if ($route -eq '/') { $homeHtml } else { Read-Page $route }
        $html = [regex]::Replace($html, '<a\b[^>]*\bhref="/edit/login"[^>]*>[^<]*</a>', '')
        $html = [regex]::Replace($html, '(?<name>href|src)="(?<url>/(?!/)[^"]*)"', {
            param($match)
            $raw = $match.Groups['url'].Value
            $path, $suffix = $raw -split '(?=[?#])', 2
            $name = $match.Groups['name'].Value
            if ($pages.Contains($path)) { return $name + '="' + $pages[$path] + $suffix + '"' }
            if ($path -notmatch '^/(portfolio\.css|portfolio-(navigation|gallery)\.js|portfolio\.pdf|skill-icons/[a-z0-9-]+\.svg|media/[a-f0-9-]{36}\.(png|jpg|pdf|md|txt)|media/previews/[a-f0-9-]{36}-page-([1-9]|1[0-2])\.png|images/[A-Za-z0-9_.-]+\.(png|jpg|jpeg|webp|avif))$') {
                throw "Unexpected local URL in export: $path"
            }
            [void]$assets.Add($path)
            return $name + '="' + $raw.Substring(1) + '"'
        })
        [IO.File]::WriteAllText((Join-Path $export $pages[$route]), $html)
    }
    foreach ($asset in $assets) {
        $file = Join-Path $export $asset.Substring(1)
        $parent = Split-Path $file
        if (!(Test-Path -LiteralPath $parent)) { New-Item -ItemType Directory -Path $parent | Out-Null }
        Invoke-WebRequest -Uri ([uri]::new($BaseUrl, $asset)) -UseBasicParsing -MaximumRedirection 0 -TimeoutSec 20 -OutFile $file
        if ((Get-Item -LiteralPath $file).Length -eq 0) { throw "Empty asset: $asset" }
    }
    $css = Join-Path $export 'portfolio.css'
    $cssText = [IO.File]::ReadAllText($css).Replace('url("/fonts/', 'url("fonts/')
    [IO.File]::WriteAllText($css, $cssText)
    $fonts = New-Item -ItemType Directory -Path (Join-Path $export 'fonts')
    Copy-Item -LiteralPath @(
        (Join-Path $ProjectRoot 'src/main/resources/fonts/GothicA1-Regular.ttf'),
        (Join-Path $ProjectRoot 'src/main/resources/fonts/OFL.txt')
    ) -Destination $fonts.FullName
    Copy-Item -LiteralPath (Join-Path $ProjectRoot 'src/main/resources/static/skill-icons/DEVICON-LICENSE.txt') -Destination $export
    New-Item -ItemType File -Path (Join-Path $export '.nojekyll') | Out-Null
    $pdfBytes = [IO.File]::ReadAllBytes((Join-Path $export 'portfolio.pdf'))
    if ($pdfBytes.Length -lt 5 -or [Text.Encoding]::ASCII.GetString($pdfBytes, 0, 5) -ne '%PDF-') {
        throw 'The portfolio PDF response is invalid.'
    }
    "Exported $($pages.Count) pages and $($assets.Count) referenced assets"
}

function Invoke-DeploymentGit {
    & git @args
    if ($LASTEXITCODE -ne 0) { throw "Git 명령이 실패했습니다 (종료 코드 $LASTEXITCODE)." }
}

try {
    if (!(Test-Path -LiteralPath (Join-Path $ProjectRoot 'pom.xml') -PathType Leaf)) {
        throw '포트폴리오 프로젝트 폴더가 맞는지 확인해 주세요.'
    }
    Write-Host '1/3  로컬에서 공개용 파일을 생성합니다.'
    Export-PublicSite -BaseUrl $BaseUrl -ProjectRoot $ProjectRoot -Destination $Destination

    $allowedExtensions = @('.html', '.css', '.js', '.svg', '.png', '.jpg', '.jpeg', '.webp', '.avif', '.pdf', '.md', '.txt', '.ttf')
    foreach ($file in Get-ChildItem -LiteralPath $Destination -File -Recurse -Force) {
        if ($file.Name -ne '.nojekyll' -and $file.Extension -notin $allowedExtensions) {
            throw "공개 파일 목록에 예상하지 못한 파일이 있습니다: $($file.Name)"
        }
    }
    foreach ($page in Get-ChildItem -LiteralPath $Destination -Filter '*.html') {
        $html = [IO.File]::ReadAllText($page.FullName)
        if ($html -match '(?:href|src)="/(?!/)|/edit/login|portfolio-edit\.js') {
            throw "페이지에 절대 경로 또는 편집 링크가 남아 있습니다: $($page.Name)"
        }
        foreach ($match in [regex]::Matches($html, '(?:href|src)="([^"]+)"')) {
            $url = $match.Groups[1].Value
            if ($url -match '^(https?:|mailto:|#|//)') { continue }
            $target = ($url -split '[?#]', 2)[0]
            if ($target -and !(Test-Path -LiteralPath (Join-Path $Destination $target) -PathType Leaf)) {
                throw "연결된 파일이 없습니다: $target"
            }
        }
    }
    Write-Host "공개용 파일 검증 완료: $Destination"
    if ($ExportOnly) { return }

    Write-Host '2/3  별도 임시 복제본에서 gh-pages의 docs를 갱신합니다.'
    $checkout = Join-Path $runRoot 'deploy'
    Invoke-DeploymentGit clone --branch gh-pages --single-branch $repo $checkout
    $branch = Invoke-DeploymentGit -C $checkout branch --show-current
    if ($branch -ne 'gh-pages') { throw '배포 브랜치 확인에 실패했습니다.' }

    $docs = Join-Path $checkout 'docs'
    Invoke-DeploymentGit -C $checkout rm -r --ignore-unmatch -- docs
    New-Item -ItemType Directory -Path $docs -Force | Out-Null
    Get-ChildItem -LiteralPath $Destination -Force | Copy-Item -Destination $docs -Recurse
    Invoke-DeploymentGit -C $checkout add -- docs
    $changes = @(Invoke-DeploymentGit -C $checkout diff --cached --name-only)
    if ($changes.Count -eq 0) {
        Write-Host '공개 파일이 이전 배포와 같습니다. 업로드를 건너뜁니다.'
        return
    }
    if ($changes | Where-Object { $_ -notlike 'docs/*' }) {
        throw 'docs 폴더 밖의 변경사항이 발견되어 배포를 중단했습니다.'
    }

    Write-Host '3/3  gh-pages에만 커밋하고 업로드합니다.'
    Invoke-DeploymentGit -C $checkout -c user.name=woojin0603 -c user.email=woojin0603@users.noreply.github.com commit -m 'Update public portfolio'
    Invoke-DeploymentGit -C $checkout push origin HEAD:refs/heads/gh-pages
    Write-Host "업로드 완료. GitHub Pages 빌드 후 다음 주소에 반영됩니다: $publicUrl"
} catch {
    Write-Error -Message "배포 중단: $($_.Exception.Message). 로컬 서버 주소와 GitHub Git 인증 상태를 확인해 주세요." -ErrorAction Continue
    exit 1
}
