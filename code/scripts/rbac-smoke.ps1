param(
  [string]$GatewayBaseUrl = "http://localhost/gateway",
  [string]$AdminToken = "",
  [long]$RoleId = 1,
  [long]$UserId = 1,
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

function Invoke-AdminApi {
  param(
    [string]$Method,
    [string]$Path,
    [object]$Body
  )

  $headers = @{
    token = $AdminToken
    Authorization = "Bearer $AdminToken"
  }

  $uri = "$GatewayBaseUrl$Path"
  if ($null -ne $Body) {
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

function Assert-HasPermission {
  param(
    [object[]]$Permissions,
    [string]$Permission
  )
  Assert-True ($Permissions -contains $Permission) "permission list does not contain $Permission"
}

function Assert-HasMenuCode {
  param(
    [object[]]$Menus,
    [string]$MenuCode
  )
  $matched = $Menus | Where-Object { $_.menuCode -eq $MenuCode }
  Assert-True ($null -ne $matched) "menu list does not contain menuCode=$MenuCode"
}

if ($SkipNetwork) {
  Write-Host "rbac-smoke.ps1 syntax and parameter check passed. Network calls skipped."
  exit 0
}

Assert-True (-not [string]::IsNullOrWhiteSpace($AdminToken)) "AdminToken is required when SkipNetwork is not set."

Write-Host "[RBAC] current user"
$currentUser = Assert-Ok (Invoke-AdminApi -Method "Get" -Path "/system/admin/sys/user/current") "current user"
Assert-True ($null -ne $currentUser.permissionList) "current user permissionList is empty"
Assert-True ($null -ne $currentUser.menus) "current user menus is empty"

$permissions = @($currentUser.permissionList)
Assert-HasPermission -Permissions $permissions -Permission "sys:role:list"
Assert-HasPermission -Permissions $permissions -Permission "sys:menu:list"
Assert-HasPermission -Permissions $permissions -Permission "sys:user:role:grant"
Assert-HasPermission -Permissions $permissions -Permission "sys:role:menu:grant"

$menus = @($currentUser.menus)
Assert-HasMenuCode -Menus $menus -MenuCode "admin.system.role"
Assert-HasMenuCode -Menus $menus -MenuCode "admin.system.menu"

Write-Host "[RBAC] role page"
$rolePage = Assert-Ok (Invoke-AdminApi -Method "Post" -Path "/system/admin/sys/role/page" -Body @{
    pageCurrent = 1
    pageSize = 10
  }) "role page"
Assert-True ($null -ne $rolePage) "role page data is empty"

Write-Host "[RBAC] menu list"
$menuList = Assert-Ok (Invoke-AdminApi -Method "Post" -Path "/system/admin/sys/menu/list" -Body @{}) "menu list"
Assert-True ($null -ne $menuList) "menu list data is empty"

Write-Host "[RBAC] role menu grant view"
$roleMenuIds = Assert-Ok (Invoke-AdminApi -Method "Post" -Path "/system/admin/sys/menu/role/list" -Body @{
    roleId = $RoleId
  }) "role menu grant view"
Assert-True ($null -ne $roleMenuIds) "role menu grant response is empty"

Write-Host "[RBAC] user role grant view"
$userRoleIds = Assert-Ok (Invoke-AdminApi -Method "Post" -Path "/system/admin/sys/role/user/list" -Body @{
    userId = $UserId
  }) "user role grant view"
Assert-True ($null -ne $userRoleIds) "user role grant response is empty"

Write-Host "rbac smoke passed."
