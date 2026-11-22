[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
$OutputEncoding = [System.Text.Encoding]::UTF8

Write-Host "==========================================================" -ForegroundColor Cyan
Write-Host "    KIEM TRA TOAN DIEN REPORTING SERVICE (BUOI 5)        " -ForegroundColor Cyan
Write-Host "==========================================================" -ForegroundColor Cyan

# -------------------------------------------------------------
# TEST 1: Kiểm tra bảo vệ API (Chưa truyền Token)
# -------------------------------------------------------------
Write-Host "`n[TEST 1] Goi API GET http://localhost:8083/reports/orders KHI CHUA CO TOKEN:" -ForegroundColor Yellow
try {
    $res1 = Invoke-RestMethod -Uri "http://localhost:8083/reports/orders" -Method Get -ErrorAction Stop
    Write-Host "LOI: API khong chan request chua co token!" -ForegroundColor Red
} catch {
    $statusCode = $_.Exception.Response.StatusCode.value__
    $errorBody = $_.ErrorDetails.Message
    Write-Host "-> Ket qua: BI CHAN THANH CONG!" -ForegroundColor Green
    Write-Host "-> HTTP Status Code: $statusCode (Unauthorized)" -ForegroundColor Green
    Write-Host "-> Phan hoi: $errorBody"
}

# -------------------------------------------------------------
# TEST 2: Đăng nhập qua Auth Service (Buổi 2 - Cổng 8080 hoặc Proxy)
# -------------------------------------------------------------
Write-Host "`n[TEST 2] Dang nhap lay JWT Token:" -ForegroundColor Yellow
$loginPayload = @{
    userName = "admin"
    password = "123456"
} | ConvertTo-Json

$token = $null
try {
    $loginRes = Invoke-RestMethod -Uri "http://localhost:8080/login" -Method Post -ContentType "application/json" -Body $loginPayload -ErrorAction Stop
    $token = $loginRes.token
    Write-Host "-> Dang nhap truc tiep qua Auth Service 8080 thanh cong!" -ForegroundColor Green
} catch {
    Write-Host "-> Auth Service 8080 chua bat, thu lay qua Proxy Reporting Service (8083)..." -ForegroundColor Magenta
    $loginRes = Invoke-RestMethod -Uri "http://localhost:8083/api/auth/login" -Method Post -ContentType "application/json" -Body $loginPayload
    $token = $loginRes.token
    Write-Host "-> Lay Token qua Proxy thanh cong!" -ForegroundColor Green
}

Write-Host "-> Token: $token"
$headers = @{ "Authorization" = "Bearer $token" }

# -------------------------------------------------------------
# TEST 3: Lấy danh sách báo cáo đơn hàng (GET /reports/orders)
# -------------------------------------------------------------
Write-Host "`n[TEST 3] Lay danh sach tat ca bao cao don hang (GET /reports/orders):" -ForegroundColor Yellow
$orderReports = Invoke-RestMethod -Uri "http://localhost:8083/reports/orders" -Method Get -Headers $headers
Write-Host "-> So luong bao cao don hang hien tai: $($orderReports.Count)" -ForegroundColor Green
foreach ($rep in $orderReports) {
    Write-Host "   - BC #$($rep.id): Don #$($rep.orderId) | Doanh thu: $($rep.totalRevenue) | Chi phi: $($rep.totalCost) | Loi nhuan: $($rep.totalProfit)"
}

# -------------------------------------------------------------
# TEST 4: Tạo báo cáo đơn hàng mới (POST /reports/orders)
# -------------------------------------------------------------
Write-Host "`n[TEST 4] Tao bao cao cho don hang #1 (POST /reports/orders):" -ForegroundColor Yellow
$newOrderReportPayload = @{
    orderId = 1
    costRate = 0.70
} | ConvertTo-Json

$newOrderRepRes = Invoke-RestMethod -Uri "http://localhost:8083/reports/orders" -Method Post -ContentType "application/json" -Headers $headers -Body $newOrderReportPayload
Write-Host "-> $($newOrderRepRes.message)" -ForegroundColor Green
$newOrderRepId = $newOrderRepRes.data.id
Write-Host "-> Ma bao cao don hang moi: #$newOrderRepId" -ForegroundColor Green
Write-Host "-> Doanh thu: $($newOrderRepRes.data.totalRevenue) | Chi phi: $($newOrderRepRes.data.totalCost) | Loi nhuan: $($newOrderRepRes.data.totalProfit)" -ForegroundColor Green

# -------------------------------------------------------------
# TEST 5: Xem chi tiết báo cáo một đơn hàng (GET /reports/orders/{id})
# -------------------------------------------------------------
Write-Host "`n[TEST 5] Xem chi tiet bao cao don hang #$newOrderRepId (GET /reports/orders/$newOrderRepId):" -ForegroundColor Yellow
$repDetail = Invoke-RestMethod -Uri "http://localhost:8083/reports/orders/$newOrderRepId" -Method Get -Headers $headers
Write-Host "-> Chi tiet: Don #$($repDetail.orderId) | Doanh thu: $($repDetail.totalRevenue) | Loi nhuan: $($repDetail.totalProfit)" -ForegroundColor Green

# -------------------------------------------------------------
# TEST 6: Lấy danh sách báo cáo sản phẩm (GET /reports/products)
# -------------------------------------------------------------
Write-Host "`n[TEST 6] Lay danh sach tat ca bao cao theo san pham (GET /reports/products):" -ForegroundColor Yellow
$prodReports = Invoke-RestMethod -Uri "http://localhost:8083/reports/products" -Method Get -Headers $headers
Write-Host "-> So luong bao cao san pham: $($prodReports.Count)" -ForegroundColor Green
foreach ($pr in $prodReports) {
    Write-Host "   - BC SP #$($pr.id): SP #$($pr.productId) | Da ban: $($pr.totalSold) | Doanh thu: $($pr.revenue) | Chi phi: $($pr.cost) | Loi nhuan: $($pr.profit)"
}

# -------------------------------------------------------------
# TEST 7: Tạo báo cáo sản phẩm mới (POST /reports/products)
# -------------------------------------------------------------
Write-Host "`n[TEST 7] Tao bao cao san pham moi cho San pham #1 (POST /reports/products):" -ForegroundColor Yellow
$newProdRepPayload = @{
    productId = 1
    totalSold = 2
} | ConvertTo-Json

$newProdRepRes = Invoke-RestMethod -Uri "http://localhost:8083/reports/products" -Method Post -ContentType "application/json" -Headers $headers -Body $newProdRepPayload
Write-Host "-> $($newProdRepRes.message)" -ForegroundColor Green
$newProdRepId = $newProdRepRes.data.id
Write-Host "-> Ma bao cao san pham: #$newProdRepId" -ForegroundColor Green
Write-Host "-> Doanh thu: $($newProdRepRes.data.revenue) | Chi phi: $($newProdRepRes.data.cost) | Loi nhuan: $($newProdRepRes.data.profit)" -ForegroundColor Green

# -------------------------------------------------------------
# TEST 8: Xem chi tiết báo cáo một sản phẩm (GET /reports/products/{id})
# -------------------------------------------------------------
Write-Host "`n[TEST 8] Xem chi tiet bao cao san pham #$newProdRepId (GET /reports/products/$newProdRepId):" -ForegroundColor Yellow
$pDetail = Invoke-RestMethod -Uri "http://localhost:8083/reports/products/$newProdRepId" -Method Get -Headers $headers
Write-Host "-> San pham #$($pDetail.productId) | So luong ban: $($pDetail.totalSold) | Loi nhuan: $($pDetail.profit)" -ForegroundColor Green

# -------------------------------------------------------------
# TEST 9: Lấy Tổng hợp KPI tài chính (GET /reports/summary)
# -------------------------------------------------------------
Write-Host "`n[TEST 9] Lay tong hop chi so KPI tai chinh (GET /reports/summary):" -ForegroundColor Yellow
$kpi = Invoke-RestMethod -Uri "http://localhost:8083/reports/summary" -Method Get -Headers $headers
Write-Host "-> Tong doanh thu: $($kpi.totalRevenue) VND" -ForegroundColor Green
Write-Host "-> Tong chi phi:   $($kpi.totalCost) VND" -ForegroundColor Green
Write-Host "-> Tong loi nhuan: $($kpi.totalProfit) VND" -ForegroundColor Green
Write-Host "-> Bien loi nhuan: $($kpi.profitMarginPercent)%" -ForegroundColor Green

# -------------------------------------------------------------
# TEST 10: Xóa báo cáo sản phẩm (DELETE /reports/products/{id})
# -------------------------------------------------------------
Write-Host "`n[TEST 10] Xoa bao cao san pham #$newProdRepId (DELETE /reports/products/$newProdRepId):" -ForegroundColor Yellow
$delP = Invoke-RestMethod -Uri "http://localhost:8083/reports/products/$newProdRepId" -Method Delete -Headers $headers
Write-Host "-> $($delP.message)" -ForegroundColor Green

# -------------------------------------------------------------
# TEST 11: Xóa báo cáo đơn hàng (DELETE /reports/orders/{id})
# -------------------------------------------------------------
Write-Host "`n[TEST 11] Xoa bao cao don hang #$newOrderRepId (DELETE /reports/orders/$newOrderRepId):" -ForegroundColor Yellow
$delO = Invoke-RestMethod -Uri "http://localhost:8083/reports/orders/$newOrderRepId" -Method Delete -Headers $headers
Write-Host "-> $($delO.message)" -ForegroundColor Green

Write-Host "`n==========================================================" -ForegroundColor Cyan
Write-Host "  TAT CA KICH BAN TEST REPORTING SERVICE HOAN TAT XUAT SAC! " -ForegroundColor Cyan
Write-Host "==========================================================" -ForegroundColor Cyan

