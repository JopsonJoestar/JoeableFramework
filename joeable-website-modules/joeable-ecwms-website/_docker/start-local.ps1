#Requires -Version 7.4
$ErrorActionPreference = 'Stop'
$PSNativeCommandUseErrorActionPreference = $true
$website = Split-Path $PSScriptRoot
$repo = (Resolve-Path "$website/../..").Path
$frontend = "$repo/joeable-frontend-modules/joeable-admin-monorepo"
$project = 'joeable-admin-local'

function Invoke-LocalMySql([string]$Sql) {
    # 使用 Compose 容器内的本地库账号，SQL 从标准输入传递。
    $Sql | docker @compose exec -T mysql sh -ec 'MYSQL_PWD="$MYSQL_PASSWORD" exec mysql -u "$MYSQL_USER" -D "$MYSQL_DATABASE" --default-character-set=utf8mb4 --batch --skip-column-names'
}

function New-LocalPasswordFile {
    $directory = Join-Path ([Environment]::GetFolderPath('LocalApplicationData')) 'Joeable/ECWMS'
    [void][IO.Directory]::CreateDirectory($directory)
    $file = [IO.FileInfo]::new((Join-Path $directory "admin-$([guid]::NewGuid().ToString('N')).txt"))
    if ($IsWindows) {
        $security = [Security.AccessControl.FileSecurity]::new()
        $security.SetAccessRuleProtection($true, $false)
        $user = [Security.Principal.WindowsIdentity]::GetCurrent().User
        $security.AddAccessRule([Security.AccessControl.FileSystemAccessRule]::new($user, 'FullControl', 'Allow'))
        $stream = [IO.FileSystemAclExtensions]::Create($file, 'CreateNew', 'Write', 'None', 4096, 'None', $security)
    } else {
        $options = [IO.FileStreamOptions]::new()
        $options.Mode = 'CreateNew'
        $options.Access = 'Write'
        $options.UnixCreateMode = 'UserRead, UserWrite'
        $stream = $file.Open($options)
    }
    $stream.Dispose()
    return $file.FullName
}

function Initialize-LocalAdmin {
    # 包括逻辑删除数据在内，已有任何业务数据均跳过初始化。
    $tables = Invoke-LocalMySql "SELECT table_name FROM information_schema.tables WHERE table_schema = DATABASE() AND table_type = 'BASE TABLE';"
    $empty = ($tables | ForEach-Object {
        if ($_ -notmatch '^[a-z][a-z0-9_]*$') { throw '本地表名不符合约定，停止初始化。' }
        "NOT EXISTS (SELECT 1 FROM $_)"
    }) -join ' AND '
    if (!$empty -or (Invoke-LocalMySql "SELECT $empty;") -ne '1') {
        Write-Host '保留已有数据及登录凭证。'
        return
    }

    # 仅使用本次 JAR 中的 Spring Security，避免依赖特定 Maven 仓库路径或散列版本。
    Push-Location "$website/target"
    try {
        $jar = (Get-Item 'joeable-ecwms-website-*.jar').Name
        $libs = & "$env:JAVA_HOME/bin/jar" tf $jar |
            Where-Object { $_ -match '^BOOT-INF/lib/(spring-security-crypto|spring-core|commons-logging)-[0-9].*\.jar$' }
        if ($libs.Count -ne 3) { throw '无法定位密码编码所需的依赖。' }
        & "$env:JAVA_HOME/bin/jar" xf $jar @libs
        $passwordFile = New-LocalPasswordFile
        $hash = & "$env:JAVA_HOME/bin/java" --class-path 'BOOT-INF/lib/*' "$PSScriptRoot/LocalAdminPassword.java" $passwordFile
        if ($hash -notmatch '^\{bcrypt\}\$2[aby]\$[0-9]{2}\$[./A-Za-z0-9]{53}$') { throw '初始密码编码失败。' }
    } finally {
        Pop-Location
    }

    # 在同一事务内再次检查空库，避免两个启动脚本同时预置账号。
    $created = Invoke-LocalMySql @"
SET TRANSACTION ISOLATION LEVEL SERIALIZABLE;
START TRANSACTION;
SET @seed = ($empty);
SET @org = REPLACE(UUID(), '-', ''), @role = REPLACE(UUID(), '-', ''), @user = REPLACE(UUID(), '-', '');
INSERT INTO sys_org (sys_org_id, sys_org_code, sys_org_name, sys_org_type, create_id, create_time)
SELECT @org, '001', '默认公司', 'C', @user, NOW(3) WHERE @seed;
INSERT INTO sys_role (sys_role_id, sys_role_code, sys_role_name, create_id, create_time)
SELECT @role, 'ADMINISTRATOR', '超级管理员', @user, NOW(3) WHERE @seed;
INSERT INTO sys_user (sys_user_id, sys_user_code, sys_user_name, sys_user_pwd, create_id, create_time)
SELECT @user, 'admin', '超级管理员', '$hash', @user, NOW(3) WHERE @seed;
INSERT INTO sys_rights (sys_rights_id, sys_user_id, sys_org_id, sys_role_id, data_scope, create_id, create_time)
SELECT REPLACE(UUID(), '-', ''), @user, @org, @role, '9', @user, NOW(3) WHERE @seed;
COMMIT;
SELECT @seed;
"@
    if ($created -eq '1') {
        Write-Host "已创建本地 admin 账号，初始密码文件为 $passwordFile"
    }
}

Get-Command mvn, node, pnpm, docker, "$env:JAVA_HOME/bin/javac" | Out-Null
if ((& "$env:JAVA_HOME/bin/javac" -version) -notmatch '^javac 21\.') { throw '请将 JAVA_HOME 指向 JDK 21。' }
$context = docker context show
$endpoint = docker context inspect $context --format '{{.Endpoints.docker.Host}}'
if ($endpoint -notmatch '^(npipe|unix)://') { throw '仅允许本机 Docker 引擎。' }
$compose = @('--context', $context, 'compose', '-p', $project, '-f', "$PSScriptRoot/compose.yml")
docker @compose config --quiet
$running = @(docker @compose ps --services --status running)
$ports = [Net.NetworkInformation.IPGlobalProperties]::GetIPGlobalProperties().GetActiveTcpListeners().Port
foreach ($service in @('website', 'redis')) {
    $port = if ($service -eq 'website') { 18081 } else { 16379 }
    if ($port -in $ports -and $service -notin $running) { throw "本机端口 $port 已被占用。" }
}

Push-Location $frontend
try {
    $workspace = Get-Content package.json -Raw | ConvertFrom-Json
    Write-Host "Node.js $(node --version)，工作区要求 $($workspace.engines.node)"
    if ("pnpm@$(pnpm --version)" -ne $workspace.packageManager) {
        throw '请使用前端工作区 package.json 指定的 pnpm 版本。'
    }
} finally {
    Pop-Location
}

mvn -B -f "$repo/pom.xml" -pl ':joeable-ecwms-website' -am clean package
docker @compose up -d --wait --wait-timeout 150 mysql redis
Initialize-LocalAdmin
docker @compose up -d --build --wait --wait-timeout 150 website
docker @compose ps
Write-Host 'ECWMS 已就绪 http://localhost:18081/'
