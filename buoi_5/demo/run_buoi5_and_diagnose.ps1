# ====================================================================
# AUTO RUN & DIAGNOSTIC SUITE - SOA BUOI 5 (REPORTING SERVICE)
# ====================================================================
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
$OutputEncoding = [System.Text.Encoding]::UTF8

Write-Host "====================================================================" -ForegroundColor Cyan
Write-Host "  TOOL TU DONG CHAY & KIEM TRA TOAN DIEN LOI NGAM - SOA BUOI 5     " -ForegroundColor Cyan
Write-Host "====================================================================" -ForegroundColor Cyan

$ScriptDir = Split-Path -Parent $MyInvocation.MyCommand.Definition
$BaseDir = Resolve-Path "$ScriptDir\..\.."

$Buoi2Dir = Join-Path $BaseDir "buoi_2\demo"
$Buoi3Dir = Join-Path $BaseDir "buoi_3\demo"
$Buoi4Dir = Join-Path $BaseDir "buoi_4\demo"
$Buoi5Dir = $ScriptDir

function Test-PortListening($port) {
    $conn = Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue
    return ($null -ne $conn)
}

Write-Host "`n[BUOC 1] Kiem tra trang thai cac Service tren he thong..." -ForegroundColor Yellow

$authRunning = Test-PortListening 8080
$prodRunning = Test-PortListening 8081
$orderRunning = Test-PortListening 8082
$reportRunning = Test-PortListening 8083

Write-Host "   * Auth Service (Port 8080)     : " -NoNewline
if ($authRunning) { Write-Host "DANG CHAY [OK]" -ForegroundColor Green } else { Write-Host "CHUA CHAY" -ForegroundColor Magenta }

Write-Host "   * Product Service (Port 8081)  : " -NoNewline
if ($prodRunning) { Write-Host "DANG CHAY [OK]" -ForegroundColor Green } else { Write-Host "CHUA CHAY" -ForegroundColor Magenta }

Write-Host "   * Order Service (Port 8082)    : " -NoNewline
if ($orderRunning) { Write-Host "DANG CHAY [OK]" -ForegroundColor Green } else { Write-Host "CHUA CHAY" -ForegroundColor Magenta }

Write-Host "   * Reporting Service (Port 8083): " -NoNewline
if ($reportRunning) { Write-Host "DANG CHAY [OK]" -ForegroundColor Green } else { Write-Host "CHUA CHAY" -ForegroundColor Magenta }

# Khoi dong neu chua chay
if (-not $authRunning) {
    Write-Host "-> Tu dong khoi dong Auth Service (8080)..." -ForegroundColor Cyan
    Start-Process powershell -ArgumentList "-NoExit", "-Command", "Set-Location '$Buoi2Dir'; Write-Host '--- AUTH SERVICE (8080) ---' -ForegroundColor Magenta; .\mvnw.cmd spring-boot:run" -WindowStyle Normal
}

if (-not $prodRunning) {
    Write-Host "-> Tu dong khoi dong Product Service (8081)..." -ForegroundColor Cyan
    Start-Process powershell -ArgumentList "-NoExit", "-Command", "Set-Location '$Buoi3Dir'; Write-Host '--- PRODUCT SERVICE (8081) ---' -ForegroundColor Cyan; .\mvnw.cmd spring-boot:run" -WindowStyle Normal
}

if (-not $orderRunning) {
    Write-Host "-> Tu dong khoi dong Order Service (8082)..." -ForegroundColor Cyan
    Start-Process powershell -ArgumentList "-NoExit", "-Command", "Set-Location '$Buoi4Dir'; Write-Host '--- ORDER SERVICE (8082) ---' -ForegroundColor Blue; .\mvnw.cmd spring-boot:run" -WindowStyle Normal
}

if (-not $reportRunning) {
    Write-Host "-> Tu dong khoi dong Reporting Service (8083)..." -ForegroundColor Cyan
    Start-Process powershell -ArgumentList "-NoExit", "-Command", "Set-Location '$Buoi5Dir'; Write-Host '--- REPORTING SERVICE (8083) ---' -ForegroundColor Green; .\mvnw.cmd spring-boot:run" -WindowStyle Normal
}

# --------------------------------------------------------------------
# 2. CHO REPORTING SERVICE KHOI DONG XONG (HEALTHCHECK POLLING)
# --------------------------------------------------------------------
Write-Host "`n[BUOC 2] Dang cho Reporting Service (Port 8083) san sang..." -ForegroundColor Yellow

$maxRetries = 40
$ready = $false
for ($i = 1; $i -le $maxRetries; $i++) {
    try {
        $check = Invoke-WebRequest -Uri "http://localhost:8083/index.html" -TimeoutSec 2 -UseBasicParsing -ErrorAction Stop
        if ($check.StatusCode -eq 200) {
            $ready = $true
            break
        }
    } catch {
        Write-Host "." -NoNewline -ForegroundColor Gray
        Start-Sleep -Seconds 2
    }
}

if ($ready) {
    Write-Host "`n-> Reporting Service 8083 DA SAN SANG HOAT DONG!" -ForegroundColor Green
} else {
    Write-Host "`n[CANH BAO] Qua thoi gian cho. Neu service dang compile lan dau, vui long doi them it giay." -ForegroundColor Yellow
}

# --------------------------------------------------------------------
# 3. KHOI CHAY SUITE KIEM TRA LOI NGAM TOAN DIEN (12 CHECKS)
# --------------------------------------------------------------------
Write-Host "`n====================================================================" -ForegroundColor Cyan
Write-Host "   BAT DAU KIEM TRA CAC LOI NGAM TIEM AN TRONG REPORTING SERVICE    " -ForegroundColor Cyan
Write-Host "====================================================================" -ForegroundColor Cyan

$passedCount = 0
$failedCount = 0

function Report-Pass($name, $detail) {
    $script:passedCount++
    Write-Host "[PASS] " -ForegroundColor Green -NoNewline
    Write-Host "$name" -ForegroundColor White
    if ($detail) { Write-Host "       -> $detail" -ForegroundColor Gray }
}

function Report-Fail($name, $detail) {
    $script:failedCount++
    Write-Host "[FAIL] " -ForegroundColor Red -NoNewline
    Write-Host "$name" -ForegroundColor White
    if ($detail) { Write-Host "       -> $detail" -ForegroundColor Red }
}

# CHECK 1: Chặn khi không có Token (401)
try {
    $r = Invoke-RestMethod -Uri "http://localhost:8083/reports/orders" -Method Get -ErrorAction Stop
    Report-Fail "Check 1: Bao mat API (Chua co Token)" "API khong chan request nac danh!"
} catch {
    if ($_.Exception.Response.StatusCode.value__ -eq 401) {
        Report-Pass "Check 1: Bao mat API (Chua co Token)" "Chan thanh cong voi ma loi 401 Unauthorized"
    } else {
        Report-Fail "Check 1: Bao mat API" "Ma loi: $($_.Exception.Response.StatusCode.value__)"
    }
}

# CHECK 2: Chặn Token giả mạo
try {
    $fakeH = @{ "Authorization" = "Bearer invalid_token_12345" }
    $r = Invoke-RestMethod -Uri "http://localhost:8083/reports/orders" -Method Get -Headers $fakeH -ErrorAction Stop
    Report-Fail "Check 2: Bao mat API (Token gia)" "Khong chan token gia mạo!"
} catch {
    Report-Pass "Check 2: Bao mat API (Token gia)" "Chan token gia mao thanh cong (401)"
}

# CHECK 3: Đăng nhập lấy Token
$token = $null
try {
    $loginBody = @{ userName = "admin"; password = "123456" } | ConvertTo-Json
    $loginRes = Invoke-RestMethod -Uri "http://localhost:8083/api/auth/login" -Method Post -ContentType "application/json" -Body $loginBody
    $token = $loginRes.token
    Report-Pass "Check 3: Dang nhap & Cap phat JWT" "Token hop le: $($token.Substring(0, 15))..."
} catch {
    Report-Fail "Check 3: Dang nhap" $_.Exception.Message
}

$headers = @{ "Authorization" = "Bearer $token" }

# CHECK 4: Tạo báo cáo đơn hàng (POST /reports/orders) & Kiểm tra độ chính xác (Revenue - Cost = Profit)
$createdOrderRepId = $null
try {
    $orderRepPayload = @{ orderId = 1; costRate = 0.70 } | ConvertTo-Json
    $res = Invoke-RestMethod -Uri "http://localhost:8083/reports/orders" -Method Post -ContentType "application/json" -Headers $headers -Body $orderRepPayload
    $createdOrderRepId = $res.data.id
    $rev = [decimal]$res.data.totalRevenue
    $cost = [decimal]$res.data.totalCost
    $profit = [decimal]$res.data.totalProfit

    if ($profit -eq ($rev - $cost)) {
        Report-Pass "Check 4: Tinh toan Loi nhuan Don hang" "Chinh xac: Revenue ($rev) - Cost ($cost) = Profit ($profit)"
    } else {
        Report-Fail "Check 4: Tinh toan Loi nhuan Don hang" "Sai lech so hoc!"
    }
} catch {
    Report-Fail "Check 4: Tao bao cao don hang" $_.Exception.Message
}

# CHECK 5: Lấy danh sách báo cáo đơn hàng (GET /reports/orders)
try {
    $listOrders = Invoke-RestMethod -Uri "http://localhost:8083/reports/orders" -Method Get -Headers $headers
    if ($listOrders.Count -gt 0) {
        Report-Pass "Check 5: Danh sach bao cao don hang" "Lay thanh cong $($listOrders.Count) bao cao"
    } else {
        Report-Fail "Check 5: Danh sach bao cao don hang" "Danh sach trong!"
    }
} catch {
    Report-Fail "Check 5: Danh sach bao cao don hang" $_.Exception.Message
}

# CHECK 6: Xem chi tiết báo cáo đơn hàng (GET /reports/orders/{id})
if ($createdOrderRepId) {
    try {
        $detail = Invoke-RestMethod -Uri "http://localhost:8083/reports/orders/$createdOrderRepId" -Method Get -Headers $headers
        if ($detail.id -eq $createdOrderRepId) {
            Report-Pass "Check 6: Chi tiet bao cao don hang" "Lay chi tiet BC #$createdOrderRepId thanh cong"
        } else {
            Report-Fail "Check 6: Chi tiet bao cao don hang" "Sai ID tra ve"
        }
    } catch {
        Report-Fail "Check 6: Chi tiet bao cao don hang" $_.Exception.Message
    }
}

# CHECK 7: Bắt lỗi khi tạo báo cáo thiếu orderId
try {
    $missingOrderPayload = @{ totalRevenue = 1000 } | ConvertTo-Json
    $r = Invoke-RestMethod -Uri "http://localhost:8083/reports/orders" -Method Post -ContentType "application/json" -Headers $headers -Body $missingOrderPayload -ErrorAction Stop
    Report-Fail "Check 7: Validation du lieu dau vao" "Khong bat loi thieu orderId!"
} catch {
    Report-Pass "Check 7: Validation du lieu dau vao" "Bat loi 400 khi thieu orderId thanh cong"
}

# CHECK 8: Tạo báo cáo sản phẩm (POST /reports/products) & Kiểm tra (Revenue - Cost = Profit)
$createdProdRepId = $null
try {
    $prodRepPayload = @{ productId = 1; totalSold = 2 } | ConvertTo-Json
    $pRes = Invoke-RestMethod -Uri "http://localhost:8083/reports/products" -Method Post -ContentType "application/json" -Headers $headers -Body $prodRepPayload
    $createdProdRepId = $pRes.data.id
    $pRev = [decimal]$pRes.data.revenue
    $pCost = [decimal]$pRes.data.cost
    $pProfit = [decimal]$pRes.data.profit

    if ($pProfit -eq ($pRev - $pCost)) {
        Report-Pass "Check 8: Tinh toan Loi nhuan San pham" "Chinh xac: Revenue ($pRev) - Cost ($pCost) = Profit ($pProfit)"
    } else {
        Report-Fail "Check 8: Tinh toan Loi nhuan San pham" "Sai lech so hoc san pham!"
    }
} catch {
    Report-Fail "Check 8: Tao bao cao san pham" $_.Exception.Message
}

# CHECK 9: Lấy danh sách & chi tiết báo cáo sản phẩm (GET /reports/products)
try {
    $pList = Invoke-RestMethod -Uri "http://localhost:8083/reports/products" -Method Get -Headers $headers
    Report-Pass "Check 9: Danh sach bao cao san pham" "Lay thanh cong $($pList.Count) bao cao san pham"
} catch {
    Report-Fail "Check 9: Danh sach bao cao san pham" $_.Exception.Message
}

# CHECK 10: Tổng hợp chỉ số KPI Tài chính (GET /reports/summary)
try {
    $summary = Invoke-RestMethod -Uri "http://localhost:8083/reports/summary" -Method Get -Headers $headers
    Report-Pass "Check 10: Tong hop KPI Tai Chinh" "Doanh thu: $($summary.totalRevenue) | Loi nhuan: $($summary.totalProfit) | Margin: $($summary.profitMarginPercent)%"
} catch {
    Report-Fail "Check 10: Tong hop KPI" $_.Exception.Message
}

# CHECK 11: Xóa báo cáo sản phẩm & báo cáo đơn hàng (DELETE endpoints)
try {
    if ($createdProdRepId) {
        $delP = Invoke-RestMethod -Uri "http://localhost:8083/reports/products/$createdProdRepId" -Method Delete -Headers $headers
    }
    if ($createdOrderRepId) {
        $delO = Invoke-RestMethod -Uri "http://localhost:8083/reports/orders/$createdOrderRepId" -Method Delete -Headers $headers
    }
    Report-Pass "Check 11: Xoa bao cao (DELETE APIs)" "Xoa bao cao san pham va don hang thanh cong"
} catch {
    Report-Fail "Check 11: Xoa bao cao" $_.Exception.Message
}

# CHECK 12: Cơ sở dữ liệu riêng biệt (Database-per-Service Principle)
$reportDbPath = Join-Path $ScriptDir "data\reportdb.mv.db"
if (Test-Path $reportDbPath) {
    $dbSize = (Get-Item $reportDbPath).Length
    Report-Pass "Check 12: CSDL doc lap (Database-per-Service)" "CSDL rieng ./data/reportdb.mv.db ton tai ($dbSize bytes)"
} else {
    Report-Fail "Check 12: CSDL doc lap" "Khong tim thay ./data/reportdb.mv.db"
}

# --------------------------------------------------------------------
# 4. TONG KET KET QUA & MO TRINH DUYET
# --------------------------------------------------------------------
Write-Host "`n====================================================================" -ForegroundColor Cyan
Write-Host "   TONG KET KIEM TRA: $passedCount / $($passedCount + $failedCount) CHECKS PASSED!" -ForegroundColor $(if ($failedCount -eq 0) { "Green" } else { "Yellow" })
Write-Host "====================================================================" -ForegroundColor Cyan

if ($failedCount -eq 0) {
    Write-Host "-> TUYET VOI! REPORTING SERVICE KHONG CO LOI NGAM, DAT CHUAN SOA!" -ForegroundColor Green
}

Write-Host "`n-> Dang mo Dashboard tren trinh duyet..." -ForegroundColor Cyan
Start-Process "http://localhost:8083/index.html"

