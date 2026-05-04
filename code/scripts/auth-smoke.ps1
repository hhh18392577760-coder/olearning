param(
  [string]$GatewayBaseUrl = "http://localhost/gateway",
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

function Invoke-AuthFlow {
  param(
    [string]$Name,
    [string]$LoginPath,
    [string]$CurrentUserPath,
    [string]$RefreshPath,
    [string]$LogoutPath,
    [string]$Mobile,
    [string]$Password,
    [string]$CaptchaCode
  )

  Write-Host "[$Name] captcha"
  $captcha = Get-Captcha
  $website = Get-WebsiteConfig

  Write-Host "[$Name] login"
  $loginData = Assert-Ok (Invoke-Api -Method "Post" -Path $LoginPath -Body @{
      mobile = $Mobile
      mobilePwdEncrypt = Protect-Password -Password $Password -PublicKey $website.rsaLoginPublicKey
      verCode = $CaptchaCode
      verToken = $captcha.verToken
    }) "$Name login"

  $accessToken = if ($loginData.accessToken) { $loginData.accessToken } else { $loginData.token }
  Assert-True (-not [string]::IsNullOrWhiteSpace($accessToken)) "$Name accessToken is empty"
  Assert-True (-not [string]::IsNullOrWhiteSpace($loginData.refreshToken)) "$Name refreshToken is empty"

  Write-Host "[$Name] current user"
  $currentUser = Assert-Ok (Invoke-Api -Method "Get" -Path $CurrentUserPath -AccessToken $accessToken) "$Name current user"
  Assert-True (-not [string]::IsNullOrWhiteSpace([string]$currentUser.userId)) "$Name userId is empty"
  Assert-True (-not [string]::IsNullOrWhiteSpace($currentUser.clientType)) "$Name clientType is empty"

  Write-Host "[$Name] refresh token"
  $refreshData = Assert-Ok (Invoke-Api -Method "Post" -Path $RefreshPath -Body @{ refreshToken = $loginData.refreshToken }) "$Name refresh token"
  $newAccessToken = if ($refreshData.accessToken) { $refreshData.accessToken } else { $refreshData.token }
  Assert-True (-not [string]::IsNullOrWhiteSpace($newAccessToken)) "$Name refreshed accessToken is empty"

  Write-Host "[$Name] logout"
  [void](Assert-Ok (Invoke-Api -Method "Post" -Path $LogoutPath -Body @{
        accessToken = $newAccessToken
        refreshToken = $refreshData.refreshToken
      } -AccessToken $newAccessToken) "$Name logout")

  Write-Host "[$Name] done"
}

if ($SkipNetwork) {
  Write-Host "auth-smoke.ps1 syntax and parameter check passed. Network calls skipped."
  exit 0
}

Invoke-AuthFlow `
  -Name "admin" `
  -LoginPath "/system/admin/login/password" `
  -CurrentUserPath "/system/admin/sys/user/current" `
  -RefreshPath "/system/admin/login/refresh-token" `
  -LogoutPath "/system/admin/login/logout" `
  -Mobile $AdminMobile `
  -Password $AdminPassword `
  -CaptchaCode $AdminCaptchaCode

Invoke-AuthFlow `
  -Name "learner" `
  -LoginPath "/user/api/users/login" `
  -CurrentUserPath "/user/auth/users/view" `
  -RefreshPath "/user/api/users/refresh-token" `
  -LogoutPath "/user/api/users/logout" `
  -Mobile $LearnerMobile `
  -Password $LearnerPassword `
  -CaptchaCode $LearnerCaptchaCode

Write-Host "auth smoke passed."
