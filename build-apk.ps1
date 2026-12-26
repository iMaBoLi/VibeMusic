# Builds the Vibe Music APK on Windows 10/11 (64-bit): installs everything it needs, then builds.
#   powershell -ExecutionPolicy Bypass -File build-apk.ps1
# Run it again after a project update: it pulls the new source and rebuilds, without downloading the tools again.
# No administrator rights are needed: every tool is a portable copy inside one folder.
# This file stays pure ASCII, because Windows PowerShell misreads UTF-8 files without a BOM.

# Everything runs inside one block, so "irm ... | iex" leaves nothing behind in the PowerShell window.
& {
    $ErrorActionPreference = 'Stop'
    $ProgressPreference = 'SilentlyContinue'

    $RepoUrl = 'https://github.com/iMaBoLi/VibeMusic.git'
    $GradleVersion = '8.9'
    $CmdlineToolsZip = 'commandlinetools-win-11076708_latest.zip'
    $Platform = 'platforms;android-35'
    $BuildTools = 'build-tools;36.0.0'
    $JdkUrl = 'https://api.adoptium.net/v3/binary/latest/17/ga/windows/x64/jdk/hotspot/normal/eclipse'
    $GitUrl = 'https://github.com/git-for-windows/git/releases/download/v2.47.1.windows.1/MinGit-2.47.1-64-bit.zip'
    $TotalSteps = 6
    $ScriptFile = $PSCommandPath

    # Shared state that functions change.
    $ui = @{ Step = 0; Log = $null; Writer = $null; Failed = $false; Live = $true }
    try { $ui.Live = -not [Console]::IsOutputRedirected } catch { $ui.Live = $false }

    function Test-Ascii([string]$Text) { return $Text -notmatch '[^\x20-\x7E]' }

    function Show-Banner {
        $line = '  +----------------------------------------------+'
        Write-Host ''
        Write-Host $line -ForegroundColor Magenta
        Write-Host '  |     V I B E   M U S I C                      |' -ForegroundColor Magenta
        Write-Host '  |     APK Builder - Windows edition            |' -ForegroundColor Cyan
        Write-Host $line -ForegroundColor Magenta
    }

    # A step header with an overall progress bar.
    function Show-Step([string]$Title) {
        $ui.Step++
        $width = 30
        $done = [int][Math]::Floor($width * ($ui.Step - 1) / $TotalSteps)
        $bar = ([string][char]0x2588) * $done + ([string][char]0x2591) * ($width - $done)
        Write-Host ''
        Write-Host ("[{0}/{1}] {2}" -f $ui.Step, $TotalSteps, $Title) -ForegroundColor White
        Write-Host ("      {0} {1}%" -f $bar, [int][Math]::Floor(100 * ($ui.Step - 1) / $TotalSteps)) -ForegroundColor Magenta
    }

    function Show-Ok([string]$Text) { Write-Host "      [ok] $Text" -ForegroundColor Green }

    function Format-Clock([TimeSpan]$Span) { return '{0:00}:{1:00}' -f [int][Math]::Floor($Span.TotalMinutes), $Span.Seconds }

    function Clear-Status {
        if ($ui.Live) {
            try { [Console]::Write("`r" + (' ' * ([Console]::WindowWidth - 1)) + "`r") } catch { }
        }
    }

    # The status line is redrawn in place, so it must never be wider than the window.
    function Show-Status([string]$Text, [TimeSpan]$Elapsed) {
        if (-not $ui.Live) { return }
        try {
            $max = [Console]::WindowWidth - 1
            $line = '      {0} {1}' -f (Format-Clock $Elapsed), $Text
            if ($line.Length -gt $max) { $line = $line.Substring(0, $max) }
            [Console]::Write("`r" + $line.PadRight($max))
        } catch { }
    }

    # Runs a program, shows what it is doing and saves its full output to the log.
    # View "gradle" shows only the build steps, "quiet" shows only the status line.
    function Invoke-Step {
        param([string]$Message, [string]$Exe, [string[]]$Arguments, [string]$View = 'normal', [string[]]$InputLines)
        Write-Host "      > $Message" -ForegroundColor Cyan
        $ui.Writer.WriteLine("`r`n### $Message")
        $watch = [Diagnostics.Stopwatch]::StartNew()
        # Windows PowerShell treats any text on stderr as an error, so only the exit code decides.
        $ErrorActionPreference = 'Continue'
        $handle = {
            $text = "$_"
            $ui.Writer.WriteLine($text)
            $text = $text.Trim()
            if (-not $text) { return }
            $show = $false
            if ($View -eq 'gradle') {
                $show = $text -match '^(> |BUILD|FAILURE|\* What|e: |w: )|actionable task'
            } elseif ($View -eq 'normal') {
                $show = $text -notmatch '%|objects:|deltas:|^\[[= ]*\]'
            }
            if ($show) {
                Clear-Status
                Write-Host "        $text" -ForegroundColor DarkGray
            }
            Show-Status $text $watch.Elapsed
        }
        if ($InputLines) {
            $InputLines | & $Exe @Arguments 2>&1 | ForEach-Object $handle
        } else {
            & $Exe @Arguments 2>&1 | ForEach-Object $handle
        }
        $code = $LASTEXITCODE
        Clear-Status
        if ($code -ne 0) {
            Write-Host "      [x] $Message" -ForegroundColor Red
            throw "The command failed (exit code $code)."
        }
        Write-Host ("      [ok] {0} ({1})" -f $Message, (Format-Clock $watch.Elapsed)) -ForegroundColor Green
    }

    function Get-Download([string]$Message, [string]$Url, [string]$File) {
        Write-Host "      > $Message" -ForegroundColor Cyan
        $ui.Writer.WriteLine("`r`n### $Message`r`n$Url")
        $curl = Get-Command curl.exe -CommandType Application -ErrorAction SilentlyContinue | Select-Object -First 1
        if ($curl) {
            # curl draws its own progress bar.
            & $curl.Source -fL '-#' --retry 3 -o $File $Url
            if ($LASTEXITCODE -ne 0) { throw "Download failed (curl exit code $LASTEXITCODE): $Url" }
        } else {
            Invoke-WebRequest -Uri $Url -OutFile $File -UseBasicParsing
        }
        Show-Ok $Message
    }

    function Expand-Zip([string]$Zip, [string]$Destination) {
        if (Test-Path -LiteralPath $Destination) { Remove-Item -LiteralPath $Destination -Recurse -Force }
        Add-Type -AssemblyName System.IO.Compression.FileSystem
        [IO.Compression.ZipFile]::ExtractToDirectory($Zip, $Destination)
    }

    # The environment is restored at the end, so the user's PowerShell window is left as it was.
    $saved = @{}
    foreach ($name in 'PATH', 'JAVA_HOME', 'ANDROID_HOME', 'ANDROID_SDK_ROOT', 'ANDROID_USER_HOME', 'GRADLE_USER_HOME', 'GRADLE_OPTS', 'TEMP', 'TMP') {
        $saved[$name] = [Environment]::GetEnvironmentVariable($name, 'Process')
    }

    try {
        Show-Banner
        if ($env:OS -ne 'Windows_NT') { throw 'This script is made for Windows. On Ubuntu use build-apk.sh.' }
        if (-not [Environment]::Is64BitOperatingSystem) { throw 'A 64-bit Windows is needed.' }
        [Net.ServicePointManager]::SecurityProtocol = [Net.ServicePointManager]::SecurityProtocol -bor [Net.SecurityProtocolType]::Tls12

        # Android tools break on non-English folder names, such as a Persian user name.
        $asciiProfile = Test-Ascii $env:USERPROFILE
        if ($env:TOOLS_DIR) {
            $toolsDir = $env:TOOLS_DIR
        } elseif ($asciiProfile) {
            $toolsDir = Join-Path $env:USERPROFILE '.vibemusic-build'
        } else {
            $toolsDir = Join-Path "$env:SystemDrive\" 'vibemusic-build'
        }
        $sdk = if ($env:ANDROID_HOME -and (Test-Ascii $env:ANDROID_HOME)) { $env:ANDROID_HOME } else { Join-Path $toolsDir 'android-sdk' }
        New-Item -ItemType Directory -Force -Path $toolsDir, $sdk | Out-Null
        if (-not $asciiProfile) {
            $env:GRADLE_USER_HOME = Join-Path $toolsDir 'gradle-home'
            $env:ANDROID_USER_HOME = Join-Path $toolsDir 'android-user'
            $env:TEMP = Join-Path $toolsDir 'temp'
            $env:TMP = $env:TEMP
            New-Item -ItemType Directory -Force -Path $env:GRADLE_USER_HOME, $env:ANDROID_USER_HOME, $env:TEMP | Out-Null
        }

        $ui.Log = Join-Path $toolsDir 'build.log'
        $ui.Writer = New-Object IO.StreamWriter($ui.Log, $false, (New-Object Text.UTF8Encoding($false)))
        $ui.Writer.AutoFlush = $true
        $started = [Diagnostics.Stopwatch]::StartNew()

        $computer = Get-CimInstance Win32_ComputerSystem
        $ram = [int]($computer.TotalPhysicalMemory / 1MB)
        $cpus = [Environment]::ProcessorCount
        $drive = New-Object IO.DriveInfo([IO.Path]::GetPathRoot([IO.Path]::GetFullPath($toolsDir)))
        $freeGb = [Math]::Round($drive.AvailableFreeSpace / 1GB, 1)
        Write-Host ''
        Write-Host ("  Windows {0} - {1} CPU - {2} GB RAM - {3} GB free" -f [Environment]::OSVersion.Version, $cpus, [Math]::Round($ram / 1024, 1), $freeGb) -ForegroundColor DarkGray
        if (-not (Test-Path -LiteralPath (Join-Path $sdk 'platforms')) -and $freeGb -lt 6) {
            throw 'About 6 GB of free disk space is needed for the first build.'
        }

        Show-Step 'Java 17'
        $jdk = Join-Path $toolsDir 'jdk-17'
        $javac = Join-Path $jdk 'bin\javac.exe'
        if (Test-Path -LiteralPath $javac) {
            Show-Ok 'Already installed'
        } else {
            $zip = Join-Path $toolsDir 'jdk.zip'
            $unpacked = Join-Path $toolsDir 'jdk-unpack'
            Get-Download 'Downloading Java 17 (Eclipse Temurin)' $JdkUrl $zip
            Expand-Zip $zip $unpacked
            if (Test-Path -LiteralPath $jdk) { Remove-Item -LiteralPath $jdk -Recurse -Force }
            # The zip holds one folder named after the exact version.
            Move-Item -LiteralPath (Get-ChildItem -LiteralPath $unpacked -Directory | Select-Object -First 1).FullName -Destination $jdk
            Remove-Item -LiteralPath $unpacked, $zip -Recurse -Force
            Show-Ok 'Java 17 installed'
        }
        $env:JAVA_HOME = $jdk
        $env:PATH = "$jdk\bin;$env:PATH"

        Show-Step 'Git'
        $found = Get-Command git.exe -CommandType Application -ErrorAction SilentlyContinue | Select-Object -First 1
        if ($found) {
            $git = $found.Source
            Show-Ok 'Already installed'
        } else {
            $gitDir = Join-Path $toolsDir 'git'
            $git = Join-Path $gitDir 'cmd\git.exe'
            if (Test-Path -LiteralPath $git) {
                Show-Ok 'Already installed'
            } else {
                $zip = Join-Path $toolsDir 'git.zip'
                Get-Download 'Downloading portable Git' $GitUrl $zip
                Expand-Zip $zip $gitDir
                Remove-Item -LiteralPath $zip
                Show-Ok 'Git installed'
            }
        }

        Show-Step 'Android SDK'
        $env:ANDROID_HOME = $sdk
        $env:ANDROID_SDK_ROOT = $sdk
        $sdkmanager = Join-Path $sdk 'cmdline-tools\latest\bin\sdkmanager.bat'
        if (-not (Test-Path -LiteralPath $sdkmanager)) {
            $zip = Join-Path $toolsDir 'cmdline-tools.zip'
            $unpacked = Join-Path $toolsDir 'cmdline-unpack'
            Get-Download 'Downloading the command line tools' "https://dl.google.com/android/repository/$CmdlineToolsZip" $zip
            Expand-Zip $zip $unpacked
            $tools = Join-Path $sdk 'cmdline-tools'
            if (Test-Path -LiteralPath $tools) { Remove-Item -LiteralPath $tools -Recurse -Force }
            New-Item -ItemType Directory -Force -Path $tools | Out-Null
            Move-Item -LiteralPath (Join-Path $unpacked 'cmdline-tools') -Destination (Join-Path $tools 'latest')
            Remove-Item -LiteralPath $unpacked, $zip -Recurse -Force
        }
        $platformDir = Join-Path $sdk ('platforms\' + $Platform.Split(';')[1])
        $buildToolsDir = Join-Path $sdk ('build-tools\' + $BuildTools.Split(';')[1])
        if ((Test-Path -LiteralPath (Join-Path $sdk 'platform-tools')) -and (Test-Path -LiteralPath $platformDir) -and (Test-Path -LiteralPath $buildToolsDir)) {
            Show-Ok 'Already installed'
        } else {
            Invoke-Step -Message 'Accepting the SDK licenses' -Exe $sdkmanager -Arguments "--sdk_root=$sdk", '--licenses' -View quiet -InputLines (@('y') * 100)
            # The inner quotes keep cmd.exe from splitting the names at ";".
            Invoke-Step -Message 'Installing platform 35 and build tools' -Exe $sdkmanager -Arguments "--sdk_root=$sdk", 'platform-tools', "`"$Platform`"", "`"$BuildTools`""
        }

        Show-Step "Gradle $GradleVersion"
        $gradle = Join-Path $toolsDir "gradle-$GradleVersion\bin\gradle.bat"
        if (Test-Path -LiteralPath $gradle) {
            Show-Ok 'Already installed'
        } else {
            $zip = Join-Path $toolsDir 'gradle.zip'
            $unpacked = Join-Path $toolsDir 'gradle-unpack'
            Get-Download 'Downloading Gradle' "https://services.gradle.org/distributions/gradle-$GradleVersion-bin.zip" $zip
            Expand-Zip $zip $unpacked
            $target = Join-Path $toolsDir "gradle-$GradleVersion"
            if (Test-Path -LiteralPath $target) { Remove-Item -LiteralPath $target -Recurse -Force }
            Move-Item -LiteralPath (Join-Path $unpacked "gradle-$GradleVersion") -Destination $target
            Remove-Item -LiteralPath $unpacked, $zip -Recurse -Force
            Show-Ok 'Gradle installed'
        }

        Show-Step 'Project source'
        if ($ScriptFile -and (Test-Path -LiteralPath (Join-Path (Split-Path -Parent $ScriptFile) 'app\build.gradle.kts'))) {
            $project = Split-Path -Parent $ScriptFile
        } else {
            $base = if ($asciiProfile) { $env:USERPROFILE } else { $toolsDir }
            $project = Join-Path $base 'VibeMusic'
            if (-not (Test-Path -LiteralPath (Join-Path $project '.git'))) {
                Invoke-Step -Message 'Cloning the repository' -Exe $git -Arguments 'clone', '--progress', '--depth', '1', $RepoUrl, $project
            }
        }
        if (Test-Path -LiteralPath (Join-Path $project '.git')) {
            $before = & $git -C $project rev-parse --short HEAD
            $scriptBefore = & $git -C $project rev-parse 'HEAD:build-apk.ps1'
            Invoke-Step -Message 'Checking for updates' -Exe $git -Arguments '-C', $project, 'pull', '--progress', '--ff-only'
            $after = & $git -C $project rev-parse --short HEAD
            if ($before -eq $after) {
                Show-Ok "Source is up to date ($after)"
            } else {
                Show-Ok "Updated: $before -> $after"
                # If the update changed this script, continue with the new one.
                $scriptAfter = & $git -C $project rev-parse 'HEAD:build-apk.ps1'
                if ($ScriptFile -and ((Split-Path -Parent $ScriptFile) -eq $project) -and ($scriptBefore -ne $scriptAfter)) {
                    $ui.Writer.Dispose()
                    $ui.Writer = $null
                    & powershell.exe -NoProfile -ExecutionPolicy Bypass -File $ScriptFile
                    if ($LASTEXITCODE -ne 0) { $ui.Failed = $true }
                    return
                }
            }
        }
        Show-Ok "Project folder: $project"

        Show-Step 'Building the APK (the first build takes a few minutes)'
        $heap = [int][Math]::Min(2048, [Math]::Max(1024, $ram / 4))
        $workers = [Math]::Min(2, $cpus)
        Show-Ok "Using $heap MB of memory and $workers CPU"
        # One small Java process for Gradle itself; the build runs in a second one.
        $env:GRADLE_OPTS = '-Xmx64m -XX:+UseSerialGC'
        $jvm = "-Xmx${heap}m -XX:MaxMetaspaceSize=512m -XX:ReservedCodeCacheSize=192m -XX:+UseSerialGC -XX:ActiveProcessorCount=$workers -Dfile.encoding=UTF-8"
        $out = Join-Path $project 'app\build\outputs\apk\release'
        if (Test-Path -LiteralPath $out) { Get-ChildItem -LiteralPath $out -Filter *.apk | Remove-Item -Force }
        $arguments = @(
            '-p', $project, 'assembleRelease', '--no-daemon', '--console=plain', '--info', '--stacktrace',
            '--max-workers=1', '--no-parallel', '--no-watch-fs', "-Dorg.gradle.jvmargs=$jvm",
            '-Pkotlin.compiler.execution.strategy=in-process'
        )
        if (-not (Test-Ascii $project)) { $arguments += '-Pandroid.overridePathCheck=true' }
        Invoke-Step -Message 'Compiling Vibe Music' -Exe $gradle -Arguments $arguments -View gradle

        $apk = Get-ChildItem -LiteralPath $out -Filter *.apk | Select-Object -First 1
        if (-not $apk) { throw 'The build finished but no APK was found.' }
        $path = $apk.FullName
        try {
            # The Downloads folder can be moved by the user, so ask Windows where it is.
            $key = 'HKCU:\Software\Microsoft\Windows\CurrentVersion\Explorer\User Shell Folders'
            $downloads = [Environment]::ExpandEnvironmentVariables((Get-ItemProperty $key).'{374DE290-123F-4565-9164-39C4925E467B}')
            $copy = Join-Path $downloads $apk.Name
            Copy-Item -LiteralPath $apk.FullName -Destination $copy -Force
            $path = $copy
        } catch {
            $ui.Writer.WriteLine("Could not copy the APK to Downloads: $_")
        }

        $line = '  ' + ('-' * 46)
        Write-Host ''
        Write-Host ('      ' + ([string][char]0x2588) * 30 + ' 100%') -ForegroundColor Green
        Write-Host ''
        Write-Host $line -ForegroundColor Magenta
        Write-Host '  APK is ready!' -ForegroundColor Green
        Write-Host $line -ForegroundColor Magenta
        Write-Host "  File    : $($apk.Name)"
        Write-Host ('  Size    : {0:N1} MB' -f ($apk.Length / 1MB))
        Write-Host "  Time    : $(Format-Clock $started.Elapsed)"
        Write-Host "  SHA-256 : $((Get-FileHash -LiteralPath $path -Algorithm SHA256).Hash.ToLower())"
        Write-Host ''
        Write-Host '  Path:'
        Write-Host "  $path" -ForegroundColor Cyan
        Write-Host $line -ForegroundColor Magenta
        Write-Host '  To install: copy the APK to your phone and tap it.'
    } catch {
        $ui.Failed = $true
        Clear-Status
        Write-Host ''
        Write-Host "[x] Error: $($_.Exception.Message)" -ForegroundColor Red
        if ($ui.Writer) {
            $ui.Writer.WriteLine("ERROR: $($_.Exception.Message)`r`n$($_.ScriptStackTrace)")
            $ui.Writer.Dispose()
            $ui.Writer = $null
            # The real reason is usually far above the end of the log.
            $cause = Select-String -LiteralPath $ui.Log -Pattern 'Caused by:|error:|ERROR:|AAPT:|AAPT2 .*(rror|ailed)' | Select-Object -First 20
            if ($cause) {
                Write-Host "`nCause:" -ForegroundColor Yellow
                $cause | ForEach-Object { Write-Host $_.Line }
            }
            Write-Host "`nLast lines of the log:" -ForegroundColor Yellow
            Get-Content -LiteralPath $ui.Log -Tail 40 | ForEach-Object { Write-Host $_ }
            Write-Host "`nFull log: $($ui.Log)" -ForegroundColor DarkGray
        }
    } finally {
        if ($ui.Writer) { $ui.Writer.Dispose() }
        foreach ($name in $saved.Keys) { [Environment]::SetEnvironmentVariable($name, $saved[$name], 'Process') }
    }

    # "exit" would close the window when the script was piped into iex, so it is only used for a file.
    if ($ui.Failed -and $ScriptFile) { exit 1 }
}
