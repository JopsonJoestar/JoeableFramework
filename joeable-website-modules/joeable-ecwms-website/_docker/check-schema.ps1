#Requires -Version 7.4
param([Parameter(Mandatory)][string[]]$Compose)

$ErrorActionPreference = 'Stop'
$PSNativeCommandUseErrorActionPreference = $true
$logical = "$PSScriptRoot/../../../joeable-logical-modules"
$schemas = @(
    "$logical/joeable-logical-admin/_database/joeable-admin-schema.sql"
    "$logical/joeable-logical-ecwms/_database/joeable-ecwms-schema.sql"
)

# 仅识别本工程两份建表脚本的写法。新增语法时先补充校验，不能静默漏掉对象。
$required = @{}
foreach ($schema in $schemas) {
    $startCount = $required.Count
    $ddl = (Get-Content -LiteralPath $schema -Raw).Replace([string][char]96, '')
    $ddl = $ddl -replace '(?m)^\s*--[^\r\n]*', '' -replace '\s*\r?\n\s+\(', ' ('
    $table = $null
    foreach ($line in $ddl -split '\r?\n') {
        $part = ($line.Trim() -replace '\s+', ' ').TrimEnd(',')
        if (!$part -or $part -match '^SET NAMES ') { continue }
        if ($part -match '^CREATE TABLE (\w+) \($') {
            $table = $Matches[1]
            $required.Add($table, 'InnoDB')
        } elseif (!$table) {
            throw "无法识别 $schema 中的建表语句 $part"
        } elseif ($part -match '^\) ENGINE\s*=\s*InnoDB\b') {
            $table = $null
        } elseif ($part -match '^(PRIMARY KEY|(?:UNIQUE )?KEY (\w+)) \((.+)\)(?: USING BTREE)?$') {
            $key = if ($Matches[2]) { $Matches[2] } else { 'PRIMARY' }
            $unique = if ($Matches[1] -eq 'KEY ' + $key) { 'index' } else { 'unique' }
            # MySQL 会为费用表的 IF 表达式补充括号和标识符引号。
            $required.Add("$table.index.$key", "$unique " + ($Matches[3] -replace '[ ()]', ''))
        } elseif ($part -match '^CONSTRAINT (\w+) CHECK \(') {
            $required.Add("$table.check.$($Matches[1])", 'YES')
        } elseif ($part -match '^(\w+) (\w+(?:\(\d+(?:,\d+)?\))?(?: unsigned)?) (?:collate \w+ )?((?:not )?null)\b') {
            $required.Add("$table.column.$($Matches[1])", "$($Matches[2]) $($Matches[3])")
        } else {
            throw "无法校验 $table 的定义 $part"
        }
    }
    if ($table -or $required.Count -eq $startCount) { throw "$schema 缺少完整的建表定义。" }
}

$sql = @'
SELECT table_name, engine FROM information_schema.tables
 WHERE table_schema = DATABASE() AND table_type = 'BASE TABLE';
SELECT CONCAT(table_name,'.column.',column_name), CONCAT(column_type,IF(is_nullable='NO',' NOT NULL',' NULL'))
  FROM information_schema.columns WHERE table_schema = DATABASE();
SELECT CONCAT(table_name,'.index.',index_name),
       CONCAT(IF(non_unique=0,'unique ','index '),
              GROUP_CONCAT(COALESCE(column_name,REGEXP_REPLACE(expression,'[ ()`]','')) ORDER BY seq_in_index))
  FROM information_schema.statistics WHERE table_schema = DATABASE() AND is_visible = 'YES'
 GROUP BY table_name, index_name, non_unique;
SELECT CONCAT(table_name,'.check.',constraint_name), enforced FROM information_schema.table_constraints
 WHERE table_schema = DATABASE() AND constraint_type = 'CHECK';
'@
$actual = @{}
$rows = $sql | docker @Compose exec -T mysql sh -c 'MYSQL_PWD="$MYSQL_PASSWORD" mysql -u "$MYSQL_USER" -BN "$MYSQL_DATABASE"'
foreach ($row in $rows) {
    $key, $value = $row -split '\t', 2
    $actual.Add($key, $value)
}
$diff = foreach ($key in $required.Keys | Sort-Object) {
    # 整表缺失时只报表名，避免成千条列差异淹没根因。
    if ($key.Contains('.') -and !$actual.ContainsKey($key.Split('.')[0])) { continue }
    if (!$actual.ContainsKey($key)) { "缺少 $key" }
    elseif ($actual[$key] -ne $required[$key]) { "$key 需要 $($required[$key])，实际 $($actual[$key])" }
}
if ($diff) {
    $diff | ForEach-Object { Write-Warning $_ }
    throw "数据库与当前 Admin / ECWMS 建表脚本不符。请保留原数据卷，核对上述差异及其对已有数据的影响。不要在已有库重放全量脚本。"
}
Write-Host "数据库结构检查通过，共 $($required.Count) 项（表、字段、索引及 CHECK 约束）。"
