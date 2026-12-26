# Builds the Vibe Music APK on Windows 10/11 (64-bit): installs everything it needs, then builds.
#   powershell -ExecutionPolicy Bypass -File build-apk.ps1
# Run it again after a project update: it pulls the new source and rebuilds, without downloading the tools again.
# No administrator rights are needed: every tool is a portable copy inside one folder.
# Java, the Android SDK and Gradle that are already on this computer are used instead of new downloads.
# This file stays pure ASCII, because Windows PowerShell misreads UTF-8 files without a BOM.

# Everything runs inside one block, so "irm ... | iex" leaves nothing behind in the PowerShell window.
& {
    $ErrorActionPreference = 'Stop'
    $ProgressPreference = 'SilentlyContinue'

    $RepoUrl = 'https://github.com/iMaBoLi/VibeMusic.git'
    $GradleVersion = '8.9'
    # Google blocks dl.google.com in some countries, so every download has a second address.
    $SdkMirrors = 'https://dl.google.com/android/repository', 'https://mirrors.cloud.tencent.com/AndroidSDK',
        'https://redirector.gvt1.com/edgedl/android/repository'
    $GradleMirrors = 'https://services.gradle.org/distributions', 'https://mirrors.cloud.tencent.com/gradle'
    # The checksums prove that a mirror serves the official files.
    $PlatformZip = @{ Name = 'platform-35_r02.zip'; Sha1 = '0bb560a90a7a2cbd0dd8348224d518b638fe7949'; Path = 'platforms\android-35' }
    $BuildToolsZip = @{ Name = 'build-tools_r36_windows.zip'; Sha1 = 'f16ccffd34de8790dede813a6c7d8e2c11a27b50'; Path = 'build-tools\36.0.0' }
    $GradleSha256 = 'd725d707bfabd4dfdc958c624003b3c80accc03f7037b5122c4b1d0ef15cecab'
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
    # View "gradle" shows only the build steps.
    function Invoke-Step {
        param([string]$Message, [string]$Exe, [string[]]$Arguments, [string]$View = 'normal')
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
        & $Exe @Arguments 2>&1 | ForEach-Object $handle
        $code = $LASTEXITCODE
        Clear-Status
        if ($code -ne 0) {
            Write-Host "      [x] $Message" -ForegroundColor Red
            throw "The command failed (exit code $code)."
        }
        Write-Host ("      [ok] {0} ({1})" -f $Message, (Format-Clock $watch.Elapsed)) -ForegroundColor Green
    }

    # Tries each address until one gives the file with the right checksum.
    function Get-Download([string]$Message, [string[]]$Urls, [string]$File, [string]$Hash, [string]$Algorithm = 'SHA1') {
        Write-Host "      > $Message" -ForegroundColor Cyan
        $ui.Writer.WriteLine("`r`n### $Message")
        $curl = Get-Command curl.exe -CommandType Application -ErrorAction SilentlyContinue | Select-Object -First 1
        foreach ($url in $Urls) {
            $ui.Writer.WriteLine($url)
            if (Test-Path -LiteralPath $File) { Remove-Item -LiteralPath $File -Force }
            $problem = $null
            if ($curl) {
                # curl draws its own progress bar.
                & $curl.Source -fL '-#' --retry 2 --connect-timeout 20 -o $File $url
                if ($LASTEXITCODE -ne 0) { $problem = "curl exit code $LASTEXITCODE" }
            } else {
                try { Invoke-WebRequest -Uri $url -OutFile $File -UseBasicParsing } catch { $problem = $_.Exception.Message }
            }
            if (-not $problem -and $Hash -and (Get-FileHash -LiteralPath $File -Algorithm $Algorithm).Hash -ne $Hash) {
                $problem = 'the file is damaged (wrong checksum)'
            }
            if (-not $problem) {
                Show-Ok $Message
                return
            }
            $ui.Writer.WriteLine("Failed: $problem")
            Write-Host "      [!] $(([Uri]$url).Host) did not work ($problem)" -ForegroundColor Yellow
        }
        throw "Download failed from every address: $($Urls[0]). Check the internet connection or try with a VPN."
    }

    function Expand-Zip([string]$Zip, [string]$Destination) {
        if (Test-Path -LiteralPath $Destination) { Remove-Item -LiteralPath $Destination -Recurse -Force }
        Add-Type -AssemblyName System.IO.Compression.FileSystem
        [IO.Compression.ZipFile]::ExtractToDirectory($Zip, $Destination)
    }

    # Folders close to the project, where tools from earlier manual builds may be.
    function Get-NearbyFolders([string]$Project) {
        if (-not (Test-Path -LiteralPath $Project)) { return }
        foreach ($root in $Project, (Split-Path -Parent $Project)) {
            # The whole user profile or a drive is too big to search.
            if ($root -and $root -ne $env:USERPROFILE -and $root -ne [IO.Path]::GetPathRoot($root)) {
                $root
                Get-ChildItem -LiteralPath $root -Directory -Recurse -Depth 2 -ErrorAction SilentlyContinue | ForEach-Object { $_.FullName }
            }
        }
    }

    # Java 17 to 21 with a compiler.
    function Test-Jdk([string]$Folder) {
        if (-not $Folder -or -not (Test-Path -LiteralPath (Join-Path $Folder 'bin\javac.exe'))) { return $false }
        if (-not (Test-Path -LiteralPath (Join-Path $Folder 'bin\jlink.exe'))) { return $false }
        $release = Join-Path $Folder 'release'
        if (-not (Test-Path -LiteralPath $release)) { return $false }
        $match = Select-String -LiteralPath $release -Pattern '^JAVA_VERSION="(\d+)' | Select-Object -First 1
        if (-not $match) { return $false }
        $major = [int]$match.Matches[0].Groups[1].Value
        return ($major -ge 17 -and $major -le 21)
    }

    # Gradle 8.9 or a later 8.x.
    function Test-Gradle([string]$Folder) {
        if (-not $Folder -or -not (Test-Path -LiteralPath (Join-Path $Folder 'bin\gradle.bat'))) { return $false }
        $jar = Get-ChildItem -Path (Join-Path $Folder 'lib\gradle-core-8.*.jar') -ErrorAction SilentlyContinue | Select-Object -First 1
        return [bool]($jar -and $jar.Name -match '^gradle-core-8\.(\d+)' -and [int]$Matches[1] -ge 9)
    }

    # A tool found inside an old project folder is copied to the builder's own folder, so that folder is no longer needed.
    function Import-Tool([string]$Source, [string]$Target, [string[]]$OldFolders) {
        foreach ($old in $OldFolders) {
            if ($Source.StartsWith($old.TrimEnd('\') + '\', [StringComparison]::OrdinalIgnoreCase) -and -not (Test-Path -LiteralPath $Target)) {
                Write-Host "      > Copying $Source" -ForegroundColor Cyan
                New-Item -ItemType Directory -Force -Path (Split-Path -Parent $Target) | Out-Null
                Copy-Item -LiteralPath $Source -Destination $Target -Recurse -Force
                return $Target
            }
        }
        return $Source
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
        New-Item -ItemType Directory -Force -Path $toolsDir | Out-Null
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
        if ($freeGb -lt 6) {
            Write-Host '  [!] Less than 6 GB free: downloading missing tools may fail.' -ForegroundColor Yellow
        }

        # The app is built from the builder's own clean copy of GitHub, never from a folder that may hold old source.
        $documents = [Environment]::GetFolderPath('MyDocuments')
        $candidates = @(
            $env:PROJECT_DIR
            if ($ScriptFile -and (Test-Path -LiteralPath (Join-Path (Split-Path -Parent $ScriptFile) '.git'))) { Split-Path -Parent $ScriptFile }
        )
        $project = $candidates | Where-Object { $_ -and (Test-Path -LiteralPath (Join-Path $_ 'app\build.gradle.kts')) } | Select-Object -First 1
        $own = -not $project
        if ($own) { $project = Join-Path $toolsDir 'source' }

        # Earlier manual copies are only searched for tools that can be reused.
        $base = if ($asciiProfile) { $env:USERPROFILE } else { $toolsDir }
        $candidates = @(
            if ($documents) { Join-Path $documents 'Projects\VibeMusic' }
            (Get-Location).ProviderPath
            Join-Path $base 'VibeMusic'
        )
        $oldFolders = @($candidates | Where-Object { $_ -ne $project -and (Test-Path -LiteralPath (Join-Path $_ 'app\build.gradle.kts')) } | Select-Object -Unique)
        $nearby = @(foreach ($folder in @($oldFolders) + $project) { Get-NearbyFolders $folder }) | Select-Object -Unique

        Show-Step 'Java 17'
        $ownJdk = Join-Path $toolsDir 'jdk-17'
        $onPath = Get-Command javac.exe -CommandType Application -ErrorAction SilentlyContinue | Select-Object -First 1
        $candidates = @(
            $ownJdk
            $env:JAVA_HOME
            if ($onPath) { Split-Path -Parent (Split-Path -Parent $onPath.Source) }
            foreach ($pattern in "$env:ProgramFiles\Eclipse Adoptium\*", "$env:ProgramFiles\Java\*", "$env:ProgramFiles\Microsoft\jdk*",
                "$env:ProgramFiles\Android\Android Studio\jbr", "$env:USERPROFILE\.jdks\*", "$env:USERPROFILE\.gradle\jdks\*") {
                Get-Item -Path $pattern -ErrorAction SilentlyContinue | ForEach-Object { $_.FullName }
            }
            $nearby
        )
        $jdk = $candidates | Where-Object { Test-Jdk $_ } | Select-Object -First 1
        if ($jdk) {
            $jdk = Import-Tool $jdk $ownJdk $oldFolders
            Show-Ok "Using $jdk"
        } else {
            $jdk = $ownJdk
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
        # An SDK named in local.properties comes first.
        $localSdk = @(foreach ($folder in @($project) + $oldFolders) {
                $localProperties = Join-Path $folder 'local.properties'
                if (Test-Path -LiteralPath $localProperties) {
                    $match = Select-String -LiteralPath $localProperties -Pattern '^\s*sdk\.dir\s*=\s*(.+?)\s*$' | Select-Object -First 1
                    # The file escapes ":" and "\" with a backslash.
                    if ($match) { $match.Matches[0].Groups[1].Value -replace '\\(.)', '$1' }
                }
            })
        $candidates = @(
            $localSdk
            $env:ANDROID_HOME
            $env:ANDROID_SDK_ROOT
            Join-Path $toolsDir 'android-sdk'
            Join-Path $env:LOCALAPPDATA 'Android\Sdk'
            "$env:SystemDrive\Android\Sdk"
            "$env:SystemDrive\Android"
            $nearby
        )
        $sdks = @($candidates | Where-Object {
                $_ -and (Test-Ascii $_) -and ((Test-Path -LiteralPath (Join-Path $_ 'platforms')) -or (Test-Path -LiteralPath (Join-Path $_ 'cmdline-tools')))
            })
        # A complete SDK first, then an incomplete one that only needs the missing parts.
        $sdk = $sdks | Where-Object { (Test-Path -LiteralPath (Join-Path $_ $PlatformZip.Path)) -and (Test-Path -LiteralPath (Join-Path $_ $BuildToolsZip.Path)) } | Select-Object -First 1
        $complete = [bool]$sdk
        if (-not $sdk) { $sdk = $sdks | Select-Object -First 1 }
        if (-not $sdk) { $sdk = Join-Path $toolsDir 'android-sdk' }
        $ownSdk = Join-Path $toolsDir 'android-sdk'
        if ($sdk -ne $ownSdk) {
            # Copy only the parts the build needs out of an old project folder.
            $copied = $false
            foreach ($part in $PlatformZip.Path, $BuildToolsZip.Path, 'licenses') {
                $from = Join-Path $sdk $part
                if ((Test-Path -LiteralPath $from) -and (Import-Tool $from (Join-Path $ownSdk $part) $oldFolders) -ne $from) { $copied = $true }
            }
            if ($copied) {
                $sdk = $ownSdk
                $complete = (Test-Path -LiteralPath (Join-Path $sdk $PlatformZip.Path)) -and (Test-Path -LiteralPath (Join-Path $sdk $BuildToolsZip.Path))
            }
        }
        New-Item -ItemType Directory -Force -Path $sdk | Out-Null
        $env:ANDROID_HOME = $sdk
        $env:ANDROID_SDK_ROOT = $sdk
        if ($complete) {
            Show-Ok "Using $sdk"
        } else {
            # Only the missing parts, unpacked directly: sdkmanager can only download from dl.google.com.
            foreach ($package in $PlatformZip, $BuildToolsZip) {
                $target = Join-Path $sdk $package.Path
                if (Test-Path -LiteralPath $target) { continue }
                $zip = Join-Path $toolsDir $package.Name
                $unpacked = Join-Path $toolsDir 'sdk-unpack'
                Get-Download "Downloading $($package.Name)" @($SdkMirrors | ForEach-Object { "$_/$($package.Name)" }) $zip $package.Sha1
                Expand-Zip $zip $unpacked
                New-Item -ItemType Directory -Force -Path (Split-Path -Parent $target) | Out-Null
                # The zip holds one folder with its own name.
                Move-Item -LiteralPath (Get-ChildItem -LiteralPath $unpacked -Directory | Select-Object -First 1).FullName -Destination $target
                Remove-Item -LiteralPath $unpacked, $zip -Recurse -Force
                Show-Ok "Installed $($package.Path)"
            }
        }

        Show-Step "Gradle $GradleVersion"
        $ownGradle = Join-Path $toolsDir "gradle-$GradleVersion"
        $onPath = Get-Command gradle.bat -CommandType Application -ErrorAction SilentlyContinue | Select-Object -First 1
        $userHome = if ($env:GRADLE_USER_HOME) { $env:GRADLE_USER_HOME } else { Join-Path $env:USERPROFILE '.gradle' }
        $candidates = @(
            $ownGradle
            if ($onPath) { Split-Path -Parent (Split-Path -Parent $onPath.Source) }
            foreach ($pattern in "$userHome\wrapper\dists\gradle-8.*\*\gradle-8.*", "$env:USERPROFILE\.gradle\wrapper\dists\gradle-8.*\*\gradle-8.*",
                "$env:SystemDrive\Gradle\gradle-8.*") {
                Get-Item -Path $pattern -ErrorAction SilentlyContinue | ForEach-Object { $_.FullName }
            }
            $nearby
        )
        $gradleHome = $candidates | Where-Object { (Test-Gradle $_) -and (Test-Ascii $_) } | Select-Object -First 1
        if ($gradleHome) {
            $gradleHome = Import-Tool $gradleHome (Join-Path $toolsDir (Split-Path -Leaf $gradleHome)) $oldFolders
            Show-Ok "Using $gradleHome"
        } else {
            $gradleHome = $ownGradle
            $zip = Join-Path $toolsDir 'gradle.zip'
            $unpacked = Join-Path $toolsDir 'gradle-unpack'
            $name = "gradle-$GradleVersion-bin.zip"
            Get-Download 'Downloading Gradle' @($GradleMirrors | ForEach-Object { "$_/$name" }) $zip $GradleSha256 'SHA256'
            Expand-Zip $zip $unpacked
            if (Test-Path -LiteralPath $gradleHome) { Remove-Item -LiteralPath $gradleHome -Recurse -Force }
            Move-Item -LiteralPath (Join-Path $unpacked "gradle-$GradleVersion") -Destination $gradleHome
            Remove-Item -LiteralPath $unpacked, $zip -Recurse -Force
            Show-Ok 'Gradle installed'
        }
        $gradle = Join-Path $gradleHome 'bin\gradle.bat'

        Show-Step 'Project source'
        if ($own) {
            if (-not (Test-Path -LiteralPath (Join-Path $project '.git'))) {
                if (Test-Path -LiteralPath $project) { Remove-Item -LiteralPath $project -Recurse -Force }
                Invoke-Step -Message 'Downloading the latest source' -Exe $git -Arguments 'clone', '--progress', '--depth', '1', '--branch', 'main', $RepoUrl, $project
            } else {
                try {
                    Invoke-Step -Message 'Downloading the latest source' -Exe $git -Arguments '-C', $project, 'fetch', '--progress', '--depth', '1', 'origin', 'main'
                    # This folder belongs to the builder, so it is made identical to GitHub.
                    Invoke-Step -Message 'Updating the source' -Exe $git -Arguments '-C', $project, 'reset', '--hard', 'FETCH_HEAD'
                    Invoke-Step -Message 'Removing leftover files' -Exe $git -Arguments '-C', $project, 'clean', '-fd'
                } catch {
                    Write-Host '      [!] Could not reach GitHub. This build may be an OLD version of the app.' -ForegroundColor Yellow
                }
            }
        }
        if (-not $own -and (Test-Path -LiteralPath (Join-Path $project '.git'))) {
            $before = & $git -C $project rev-parse --short HEAD
            $scriptBefore = & $git -C $project rev-parse 'HEAD:build-apk.ps1'
            # Local edits from manual builds can block the update; they are kept and the build goes on.
            try {
                Invoke-Step -Message 'Checking for updates' -Exe $git -Arguments '-C', $project, 'pull', '--progress', '--ff-only'
            } catch {
                Write-Host '      [!] Could not update (local changes or no internet). Building the files as they are.' -ForegroundColor Yellow
            }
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
        $match = Select-String -LiteralPath (Join-Path $project 'app\build.gradle.kts') -Pattern 'versionName\s*=\s*"([^"]+)"' | Select-Object -First 1
        $version = if ($match) { $match.Matches[0].Groups[1].Value } else { '?' }
        $commit = if (Test-Path -LiteralPath (Join-Path $project '.git')) { & $git -C $project rev-parse --short HEAD } else { 'no git' }
        Show-Ok "Building version $version ($commit)"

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
            '-p', $project, 'clean', 'assembleRelease', '--no-build-cache', '--no-daemon', '--console=plain', '--info', '--stacktrace',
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
        Write-Host "  Version : $version ($commit)"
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
