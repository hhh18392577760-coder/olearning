param(
  [string]$GatewayBaseUrl = "http://localhost:7700",
  [string]$AdminMobile = "13300000000",
  [string]$AdminPassword = "123456",
  [string]$AdminCaptchaCode = "0000",
  [string]$TestMobilePrefix = "13988",
  [switch]$SkipNetwork
)

$ErrorActionPreference = "Stop"

function Assert-True {
  param(
    [bool]$Condition,
    [string]$Message
  )
  if (-not $Condition) {
    throw $Message
  }
}

function Invoke-Api {
  param(
    [string]$Method,
    [string]$Path,
    [object]$Body,
    [string]$AccessToken
  )

  $headers = @{}
  if ($AccessToken) {
    $headers["token"] = $AccessToken
    $headers["Authorization"] = "Bearer $AccessToken"
  }

  $uri = "$GatewayBaseUrl$Path"
  if ($Body) {
    return Invoke-RestMethod -Method $Method -Uri $uri -Headers $headers -Body ($Body | ConvertTo-Json -Depth 8) -ContentType "application/json"
  }
  return Invoke-RestMethod -Method $Method -Uri $uri -Headers $headers
}

function Invoke-BinaryPost {
  param(
    [string]$Path,
    [object]$Body,
    [string]$AccessToken
  )

  $headers = @{}
  if ($AccessToken) {
    $headers["token"] = $AccessToken
    $headers["Authorization"] = "Bearer $AccessToken"
  }

  $uri = "$GatewayBaseUrl$Path"
  return Invoke-WebRequest -Method Post -Uri $uri -Headers $headers -Body ($Body | ConvertTo-Json -Depth 8) -ContentType "application/json"
}

function Invoke-BinaryGet {
  param(
    [string]$Path,
    [string]$AccessToken
  )

  $headers = @{}
  if ($AccessToken) {
    $headers["token"] = $AccessToken
    $headers["Authorization"] = "Bearer $AccessToken"
  }

  return Invoke-WebRequest -Method Get -Uri "$GatewayBaseUrl$Path" -Headers $headers
}

function Invoke-MultipartFile {
  param(
    [string]$Path,
    [string]$FilePath,
    [string]$AccessToken
  )

  Add-Type -AssemblyName System.Net.Http
  $client = [System.Net.Http.HttpClient]::new()
  $content = [System.Net.Http.MultipartFormDataContent]::new()
  $stream = [System.IO.File]::OpenRead($FilePath)
  try {
    $fileContent = [System.Net.Http.StreamContent]::new($stream)
    $fileContent.Headers.ContentType = [System.Net.Http.Headers.MediaTypeHeaderValue]::Parse("application/octet-stream")
    $content.Add($fileContent, "file", [System.IO.Path]::GetFileName($FilePath))
    if ($AccessToken) {
      $client.DefaultRequestHeaders.Add("token", $AccessToken)
      $client.DefaultRequestHeaders.Authorization = [System.Net.Http.Headers.AuthenticationHeaderValue]::new("Bearer", $AccessToken)
    }
    $response = $client.PostAsync("$GatewayBaseUrl$Path", $content).Result
    $json = $response.Content.ReadAsStringAsync().Result
    if ([string]::IsNullOrWhiteSpace($json)) {
      return $null
    }
    return $json | ConvertFrom-Json
  } finally {
    $stream.Dispose()
    $content.Dispose()
    $client.Dispose()
  }
}

function Assert-Ok {
  param(
    [object]$Response,
    [string]$Step
  )
  Assert-True ($Response.code -eq 200) "$Step failed, code=$($Response.code), msg=$($Response.msg)"
  return $Response.data
}

function Assert-BizError {
  param(
    [object]$Response,
    [string]$Step
  )
  Assert-True ($null -ne $Response) "$Step response is empty"
  Assert-True ($Response.code -ne 200) "$Step should fail but returned code=200"
}

function Protect-Password {
  param(
    [string]$Password,
    [string]$PublicKey
  )

  $publicKeyText = $PublicKey.Replace("-----BEGIN PUBLIC KEY-----", "").Replace("-----END PUBLIC KEY-----", "")
  $publicKeyText = ($publicKeyText -replace "\s", "")
  $publicKeyBytes = [Convert]::FromBase64String($publicKeyText)
  $rsa = [System.Security.Cryptography.RSA]::Create()
  try {
    $bytesRead = 0
    $rsa.ImportSubjectPublicKeyInfo($publicKeyBytes, [ref]$bytesRead)
    $encrypted = $rsa.Encrypt([System.Text.Encoding]::UTF8.GetBytes($Password), [System.Security.Cryptography.RSAEncryptionPadding]::Pkcs1)
    return [Convert]::ToBase64String($encrypted)
  } finally {
    $rsa.Dispose()
  }
}

function Get-Captcha {
  $data = Assert-Ok (Invoke-Api -Method "Get" -Path "/system/api/common/code") "captcha"
  Assert-True (-not [string]::IsNullOrWhiteSpace($data.verToken)) "captcha verToken is empty"
  return $data
}

function Get-WebsiteConfig {
  $data = Assert-Ok (Invoke-Api -Method "Get" -Path "/system/api/sys/config/website") "website config"
  Assert-True (-not [string]::IsNullOrWhiteSpace($data.rsaLoginPublicKey)) "rsaLoginPublicKey is empty"
  return $data
}

function Login-Admin {
  $website = Get-WebsiteConfig
  $captcha = Get-Captcha
  $loginData = Assert-Ok (Invoke-Api -Method "Post" -Path "/system/admin/login/password" -Body @{
      mobile = $AdminMobile
      mobilePwdEncrypt = Protect-Password -Password $AdminPassword -PublicKey $website.rsaLoginPublicKey
      verCode = $AdminCaptchaCode
      verToken = $captcha.verToken
    }) "admin login"

  $accessToken = if ($loginData.accessToken) { $loginData.accessToken } else { $loginData.token }
  Assert-True (-not [string]::IsNullOrWhiteSpace($accessToken)) "admin accessToken is empty"
  return @{
    accessToken = $accessToken
    rsaLoginPublicKey = $website.rsaLoginPublicKey
  }
}

if ($SkipNetwork) {
  Write-Host "org-user-smoke.ps1 syntax and parameter check passed. Network calls skipped."
  exit 0
}

$admin = Login-Admin

Write-Host "[org] department tree"
$deptTree = Assert-Ok (Invoke-Api -Method "Get" -Path "/system/admin/sys/dept/tree" -AccessToken $admin.accessToken) "department tree"
Assert-True ($null -ne $deptTree) "department tree data is null"

$suffix = Get-Date -Format "yyMMddHHmmss"
$mobileSuffix = $suffix.Substring($suffix.Length - 6, 6)
$mobile = "$TestMobilePrefix$mobileSuffix"
$username = "smoke_$suffix"
$employeeNo = "EMP_$suffix"
$realName = "Smoke User $suffix"
$password = Protect-Password -Password "Aa123456" -PublicKey $admin.rsaLoginPublicKey

Write-Host "[user] create"
[void](Assert-Ok (Invoke-Api -Method "Post" -Path "/system/admin/sys/user/save" -Body @{
      mobile = $mobile
      username = $username
      employeeNo = $employeeNo
      realName = $realName
      mobilePwdEncrypt = $password
      userType = "EMPLOYEE"
      status = "ACTIVE"
      remark = "org user smoke"
    } -AccessToken $admin.accessToken) "user create")

Write-Host "[user] page by keyword"
$pageData = Assert-Ok (Invoke-Api -Method "Post" -Path "/system/admin/sys/user/page" -Body @{
      keyword = $employeeNo
      pageCurrent = 1
      pageSize = 10
    } -AccessToken $admin.accessToken) "user page by keyword"
$created = @($pageData.list | Where-Object { $_.mobile -eq $mobile -or $_.employeeNo -eq $employeeNo }) | Select-Object -First 1
Assert-True ($null -ne $created) "created user is not found by keyword"
Assert-True (-not [string]::IsNullOrWhiteSpace([string]$created.id)) "created user id is empty"

Write-Host "[user] duplicate mobile"
$duplicateMobile = Invoke-Api -Method "Post" -Path "/system/admin/sys/user/save" -Body @{
  mobile = $mobile
  username = "$username`_dup"
  employeeNo = "$employeeNo`_DUP"
  realName = "$realName Duplicate"
  mobilePwdEncrypt = $password
  userType = "EMPLOYEE"
  status = "ACTIVE"
} -AccessToken $admin.accessToken
Assert-BizError -Response $duplicateMobile -Step "duplicate mobile"

Write-Host "[user] duplicate username"
$duplicateUsername = Invoke-Api -Method "Post" -Path "/system/admin/sys/user/save" -Body @{
  mobile = "$TestMobilePrefix$($mobileSuffix.Substring(0, 5))1"
  username = $username
  employeeNo = "$employeeNo`_U"
  realName = "$realName Username Duplicate"
  mobilePwdEncrypt = $password
  userType = "EMPLOYEE"
  status = "ACTIVE"
} -AccessToken $admin.accessToken
Assert-BizError -Response $duplicateUsername -Step "duplicate username"

Write-Host "[user] disable"
[void](Assert-Ok (Invoke-Api -Method "Put" -Path "/system/admin/sys/user/status" -Body @{
      id = $created.id
      status = "DISABLED"
    } -AccessToken $admin.accessToken) "user disable")

Write-Host "[user] view disabled"
$viewData = Assert-Ok (Invoke-Api -Method "Post" -Path "/system/admin/sys/user/view" -Body @{
      id = $created.id
    } -AccessToken $admin.accessToken) "user view disabled"
Assert-True ($viewData.status -eq "DISABLED" -or $viewData.statusId -eq 2) "user disabled status is not reflected"

Write-Host "[user] filter disabled"
$disabledPage = Assert-Ok (Invoke-Api -Method "Post" -Path "/system/admin/sys/user/page" -Body @{
      keyword = $employeeNo
      status = "DISABLED"
      pageCurrent = 1
      pageSize = 10
    } -AccessToken $admin.accessToken) "user filter disabled"
$disabledUser = @($disabledPage.list | Where-Object { $_.id -eq $created.id }) | Select-Object -First 1
Assert-True ($null -ne $disabledUser) "disabled user is not returned by status filter"

Write-Host "[user] import template"
$template = Invoke-BinaryGet -Path "/system/admin/sys/user/import/template" -AccessToken $admin.accessToken
Assert-True ($template.StatusCode -eq 200) "import template http status is $($template.StatusCode)"
Assert-True ($template.RawContentLength -gt 0) "import template is empty"

Write-Host "[user] export filtered"
$export = Invoke-BinaryPost -Path "/system/admin/sys/user/export" -Body @{
  keyword = $employeeNo
  status = "DISABLED"
  pageCurrent = 1
  pageSize = 10
} -AccessToken $admin.accessToken
Assert-True ($export.StatusCode -eq 200) "export http status is $($export.StatusCode)"
Assert-True ($export.RawContentLength -gt 0) "export file is empty"

Write-Host "[user] invalid import"
$invalidFile = [System.IO.Path]::Combine([System.IO.Path]::GetTempPath(), "olearning-invalid-user-import-$suffix.txt")
[System.IO.File]::WriteAllText($invalidFile, "not an xlsx file", [System.Text.Encoding]::UTF8)
try {
  $invalidImport = Invoke-MultipartFile -Path "/system/admin/sys/user/import" -FilePath $invalidFile -AccessToken $admin.accessToken
  Assert-BizError -Response $invalidImport -Step "invalid import file"
} finally {
  if (Test-Path -LiteralPath $invalidFile) {
    Remove-Item -LiteralPath $invalidFile
  }
}

Write-Host "org user smoke passed."
