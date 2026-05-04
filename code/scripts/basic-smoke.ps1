param(
  [string]$GatewayBaseUrl = "http://localhost:7700",
  [string]$AdminMobile = "13300000000",
  [string]$AdminPassword = "123456",
  [string]$AdminCaptchaCode = "0000",
  [string]$LearnerMobile = "18800000000",
  [string]$LearnerPassword = "123456",
  [string]$LearnerCaptchaCode = "0000",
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

function Assert-Ok {
  param(
    [object]$Response,
    [string]$Step
  )
  Assert-True ($Response.code -eq 200) "$Step failed, code=$($Response.code), msg=$($Response.msg)"
  return $Response.data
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

function Login-User {
  param(
    [string]$Name,
    [string]$LoginPath,
    [string]$Mobile,
    [string]$Password,
    [string]$CaptchaCode,
    [object]$Website
  )

  Write-Host "[$Name] captcha"
  $captcha = Get-Captcha
  Write-Host "[$Name] login"
  $data = Assert-Ok (Invoke-Api -Method "Post" -Path $LoginPath -Body @{
      mobile = $Mobile
      mobilePwdEncrypt = Protect-Password -Password $Password -PublicKey $Website.rsaLoginPublicKey
      verCode = $CaptchaCode
      verToken = $captcha.verToken
    }) "$Name login"

  $accessToken = if ($data.accessToken) { $data.accessToken } else { $data.token }
  Assert-True (-not [string]::IsNullOrWhiteSpace($accessToken)) "$Name accessToken is empty"
  return @{
    accessToken = $accessToken
    refreshToken = $data.refreshToken
  }
}

if ($SkipNetwork) {
  Write-Host "basic-smoke.ps1 syntax and parameter check passed. Network calls skipped."
  exit 0
}

Write-Host "[public] website config"
$website = Get-WebsiteConfig

Write-Host "[public] course search"
[void](Assert-Ok (Invoke-Api -Method "Post" -Path "/course/api/course/search" -Body @{
      pageCurrent = 1
      pageSize = 10
    }) "public course search")

$adminToken = Login-User `
  -Name "admin" `
  -LoginPath "/system/admin/login/password" `
  -Mobile $AdminMobile `
  -Password $AdminPassword `
  -CaptchaCode $AdminCaptchaCode `
  -Website $website

Write-Host "[admin] current user"
$adminUser = Assert-Ok (Invoke-Api -Method "Get" -Path "/system/admin/sys/user/current" -AccessToken $adminToken.accessToken) "admin current user"
Assert-True ($null -ne $adminUser.routerList -or $null -ne $adminUser.menus) "admin menu summary is missing"

Write-Host "[admin] menu list"
[void](Assert-Ok (Invoke-Api -Method "Post" -Path "/system/admin/sys/menu/list" -Body @{} -AccessToken $adminToken.accessToken) "admin menu list")

Write-Host "[admin] course page"
[void](Assert-Ok (Invoke-Api -Method "Post" -Path "/course/admin/course/page" -Body @{
      pageCurrent = 1
      pageSize = 10
    } -AccessToken $adminToken.accessToken) "admin course page")

$learnerToken = Login-User `
  -Name "learner" `
  -LoginPath "/user/api/users/login" `
  -Mobile $LearnerMobile `
  -Password $LearnerPassword `
  -CaptchaCode $LearnerCaptchaCode `
  -Website $website

Write-Host "[learner] current user"
$learnerUser = Assert-Ok (Invoke-Api -Method "Get" -Path "/user/auth/users/view" -AccessToken $learnerToken.accessToken) "learner current user"
Assert-True (-not [string]::IsNullOrWhiteSpace([string]$learnerUser.userId)) "learner userId is empty"

Write-Host "[learner] my course page"
[void](Assert-Ok (Invoke-Api -Method "Post" -Path "/course/auth/user/course/page" -Body @{
      pageCurrent = 1
      pageSize = 10
    } -AccessToken $learnerToken.accessToken) "learner my course page")

Write-Host "basic smoke passed."
