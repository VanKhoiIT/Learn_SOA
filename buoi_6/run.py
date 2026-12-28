"""Chạy bài 6 trên các dịch vụ thật, H2 tách biệt. python run.py [--test]."""
import argparse
import json
import os
from pathlib import Path
import shutil
import socket
import subprocess
import time
import urllib.request
import urllib.error
from datetime import datetime

HERE = Path(__file__).resolve().parent
ROOT = HERE.parent
JARS = [
    HERE / 'runtime/build/buoi_2/demo/target/demo-0.0.1-SNAPSHOT.jar',
    HERE / 'runtime/build/buoi_3/demo/target/product-service-0.0.1-SNAPSHOT.jar',
    HERE / 'runtime/build/buoi_4/demo/target/order-service-0.0.1-SNAPSHOT.jar',
    HERE / 'runtime/build/buoi_5/demo/target/reporting-service-0.0.1-SNAPSHOT.jar',
    HERE / 'demo/target/soa-workflow-client-0.0.1-SNAPSHOT.jar',
]
PORTS = list(range(8080, 8085))
def request(port, path, method='GET', payload=None, token=None, expected=200):
    data = None if payload is None else json.dumps(payload).encode()
    headers = {'Content-Type': 'application/json', 'Accept': 'application/json'}
    if token:
        headers['Authorization'] = 'Bearer ' + token
    req = urllib.request.Request(f'http://127.0.0.1:{port}{path}', data=data, headers=headers, method=method)
    try:
        response = urllib.request.urlopen(req, timeout=15)
    except urllib.error.HTTPError as error:
        response = error
    with response:
        raw = response.read().decode()
        if response.status != expected:
            raise RuntimeError(f'{method} :{port}{path}: {response.status}, expected {expected}: {raw[:350]}')
        try:
            return json.loads(raw)
        except ValueError:
            return raw

def listening(port):
    with socket.socket() as s:
        s.settimeout(.25)
        return s.connect_ex(('127.0.0.1', port)) == 0

def wait_port(port, process):
    for _ in range(90):
        if process.poll() is not None:
            raise RuntimeError(f'Service :{port} exited {process.returncode}; check its log.')
        if listening(port):
            return
        time.sleep(1)
    raise RuntimeError(f'Startup timeout :{port}.')

def java():
    home = os.environ.get('JAVA_HOME')
    candidates = ([Path(home)/'bin/java.exe'] if home else []) + list(Path('C:/Program Files/Java').glob('jdk-*/bin/java.exe'))
    return str(candidates[-1]) if candidates else (shutil.which('java') or 'java')

def browser_test(folder, token):
    from selenium import webdriver
    from selenium.webdriver.chrome.service import Service
    from selenium.webdriver.common.by import By
    from selenium.webdriver.support.ui import WebDriverWait
    from selenium.webdriver.support import expected_conditions as EC
    import re
    chrome = Path('C:/Program Files/Google/Chrome/Application/chrome.exe')
    options = webdriver.ChromeOptions()
    if chrome.exists():
        options.binary_location = str(chrome)
    options.add_argument('--headless=new')
    options.add_argument('--window-size=1366,1000')
    options.add_argument('--disable-background-networking')
    options.add_argument('--disable-sync')
    options.add_argument('--no-first-run')
    options.add_argument('--user-data-dir=' + str(folder/'chrome-profile'))
    driver_path = os.environ.get('CHROMEDRIVER')
    if not driver_path:
        # Chỉ dùng driver đã có phù hợp phiên bản Chrome; không tự tải dependency.
        version = subprocess.check_output(['powershell.exe','-NoProfile','-Command',
            "(Get-Item -LiteralPath 'C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe').VersionInfo.ProductVersion"], text=True).strip()
        major = version.split('.')[0]
        choices = sorted((Path.home()/'.cache/selenium/chromedriver/win64').glob(major+'.*/chromedriver.exe'))
        if not choices:
            raise RuntimeError('Không có ChromeDriver cache cùng major; đặt CHROMEDRIVER tới driver đã cài.')
        driver_path = str(choices[-1])
    driver = webdriver.Chrome(service=Service(driver_path), options=options)
    wait = WebDriverWait(driver, 45)
    def field(id, value):
        e = driver.find_element(By.ID,id)
        e.clear()
        e.send_keys(str(value))
    def click(id):
        wait.until(EC.element_to_be_clickable((By.ID,id))).click()
    def wait_notice(part):
        wait.until(lambda d: part in d.find_element(By.ID,'notice').text or 'bad' in d.find_element(By.ID,'notice').get_attribute('class'))
        message = driver.find_element(By.ID,'notice').text
        assert part in message, message
    try:
        before = request(8081,'/products', token=token)
        selected = [x for x in before if x['quantity'] >= 2 and x['price'] > 0][:2]
        assert len(selected)==2, 'need at least two in-stock products'
        # Cố tình dùng số lượng khác nhau, kiểm chứng dữ liệu thật thay vì fallback.
        quantities = {selected[0]['id']: 1, selected[1]['id']: 2}
        driver.get('http://127.0.0.1:8084/')
        field('password','123456')
        driver.find_element(By.CSS_SELECTOR,'#login-form button').click()
        wait_notice('Đăng nhập thành công')
        driver.save_screenshot(str(folder/'01-catalog.png'))
        for p in selected:
            el=driver.find_element(By.CSS_SELECTOR,f'#products input[data-product-id="{p["id"]}"]')
            el.clear(); el.send_keys(str(quantities[p['id']]))
        field('customer-name','SOA QA Customer')
        field('customer-email','soa-qa@example.test')
        click('create-order')
        wait_notice('Đã lưu đơn')
        order_id=int(re.search(r'Đơn #(\d+)', driver.find_element(By.ID,'order-state').text)[1])
        order=request(8082,f'/orders/{order_id}', token=token)
        items=request(8082,f'/order_items?order_id={order_id}',token=token)
        assert len(items)==2 and order['status']=='pending'
        revenue=sum(round(x['price']*100)*quantities[x['id']] for x in selected)
        assert round(order['totalAmount']*100)==revenue
        for p in selected:
            after=request(8081,f'/products/{p["id"]}',token=token)
            assert after['quantity']==p['quantity']-quantities[p['id']]
            assert any(i['productId']==p['id'] and i['quantity']==quantities[p['id']] and round(i['unitPrice']*100)==round(p['price']*100) for i in items)
        driver.save_screenshot(str(folder/'02-order.png'))
        click('complete-order'); wait_notice('Đơn đã hoàn thành')
        assert request(8082,f'/orders/{order_id}',token=token)['status']=='completed'
        # Giá vốn nhập độc lập, không giả định đây là giá vốn thật của trường.
        cost_total=0
        for p in selected:
            unit_cost=round(p['price']*.60,2)
            el=driver.find_element(By.CSS_SELECTOR,f'#costs input[data-product-id="{p["id"]}"]')
            el.clear(); el.send_keys(str(unit_cost))
            cost_total+=round(unit_cost*100)*quantities[p['id']]
        first=driver.find_element(By.CSS_SELECTOR,'#costs input'); old_cost=first.get_attribute('value'); first.clear(); first.send_keys('-1'); click('create-reports'); wait_notice('Giá vốn không hợp lệ'); first.clear(); first.send_keys(old_cost)
        click('create-reports'); wait_notice('Đã tạo và đọc lại báo cáo')
        reports=[r for r in request(8083,'/reports/orders',token=token) if r['orderId']==order_id]
        assert len(reports)==1
        report=request(8083,f'/reports/orders/{reports[0]["id"]}',token=token)
        rows=[r for r in request(8083,'/reports/products',token=token) if r['orderReportId']==report['id']]
        assert len(rows)==2 and {r['productId'] for r in rows}==set(quantities)
        assert round(report['totalRevenue']*100)==revenue and round(report['totalCost']*100)==cost_total
        assert round(report['totalProfit']*100)==revenue-cost_total
        assert sum(round(r['revenue']*100) for r in rows)==revenue
        assert sum(round(r['cost']*100) for r in rows)==cost_total
        assert sum(r['totalSold'] for r in rows)==sum(quantities.values())
        for r in rows:
            assert request(8083,f'/reports/products/{r["id"]}',token=token)==r
        driver.find_element(By.CSS_SELECTOR,'#order-reports button').click()
        wait_notice('Đã tải chi tiết báo cáo')
        driver.save_screenshot(str(folder/'03-reports.png'))
        driver.set_window_size(390, 844)
        driver.save_screenshot(str(folder/'04-mobile.png'))
        trace=driver.find_element(By.ID,'trace').text
        assert 'POST localhost:8082/order_items' in trace and 'POST localhost:8083/reports/products' in trace
        assert not driver.find_element(By.ID,'create-reports').is_enabled()
        click('logout');wait_notice('Đã đăng xuất'); assert not driver.find_element(By.ID,'create-order').is_enabled()
        driver.refresh(); assert not driver.find_element(By.ID,'create-order').is_enabled()
        # UI-only recovery state fixture: marker persists across logout/reload,
        # with no token storage and no network write from this fixture.
        driver.execute_script("localStorage.setItem('soa6-reconcile-order', JSON.stringify({orderId:arguments[0]}))",order_id)
        driver.refresh();field('password','123456');driver.find_element(By.CSS_SELECTOR,'#login-form button').click()
        wait_notice('Đăng nhập thành công')
        assert not driver.find_element(By.ID,'create-order').is_enabled()
        click('check-order');wait_notice('Đã đọc dữ liệu')
        click('reconcile-done');driver.switch_to.alert.accept()
        wait_notice('Đã ghi nhận xác nhận đối soát')
        assert driver.find_element(By.ID,'create-order').is_enabled()
        click('logout');wait_notice('Đã đăng xuất')
        return {'browser':'Chrome','negative_cost_rejected':True,'duplicate_button_disabled':True,'logout_reload_verified':True,'reconciliation_marker_reload_ui_fixture':True,'orderId':order_id,'reportId':report['id'],'products':quantities,
                'stock_verified':True,'order_status':'completed','revenue':revenue/100,'cost':cost_total/100,
                'profit':(revenue-cost_total)/100,'product_report_count':len(rows),'report_details_verified':True,
                'api_trace':trace,'screenshots':['01-catalog.png','02-order.png','03-reports.png','04-mobile.png']}
    finally:
        driver.quit()

def main():
    parser=argparse.ArgumentParser(); parser.add_argument('--test',action='store_true'); args=parser.parse_args()
    if any(listening(p) for p in PORTS):
        raise SystemExit('Có cổng 8080–8084 đang sử dụng. Không tự tắt tiến trình khác.')
    for jar in JARS:
        if not jar.is_file(): raise SystemExit(f'Build module trước: {jar.parent.parent}')
    folder=HERE/'runtime'/datetime.now().strftime('%Y%m%d-%H%M%S-%f')
    folder.mkdir(parents=True)
    processes=[]; logs=[]
    try:
        for idx, (jar, port) in enumerate(zip(JARS,PORTS)):
            cmd=[java(),'-Xms64m','-Xmx320m','-jar',str(jar),f'--server.port={port}','--server.address=127.0.0.1']
            if idx in (1,2,3):
                db=(folder/('productdb' if idx==1 else 'orderdb' if idx==2 else 'reportdb')).as_posix()
                cmd += [f'--spring.datasource.url=jdbc:h2:file:{db};DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE',
                        '--auth.service.fallback-local=false','--spring.h2.console.enabled=false','--spring.jpa.show-sql=false']
            if idx==2: cmd+=['--product.service.strict-mode=true']
            if idx==3: cmd+=['--reporting.strict-mode=true']
            log=open(folder/f'service-{port}.log','wb'); logs.append(log)
            process=subprocess.Popen(cmd,cwd=folder,stdout=log,stderr=subprocess.STDOUT,creationflags=getattr(subprocess,'CREATE_NO_WINDOW',0))
            processes.append(process);wait_port(port,process); print(f'SERVICE {port} READY',flush=True)
        auth=request(8080,'/login','POST',{'userName':'admin','password':'123456'})
        token=auth['token']
        request(8080,'/login','POST',{'userName':'admin','password':'wrong'},expected=401)
        request(8080,'/auth',token=token)
        request(8080,'/auth',token='invalid',expected=401)
        request(8084,'/api/products',token='invalid',expected=401)
        for port,path in [(8081,'/products'),(8082,'/orders'),(8083,'/reports/orders')]:
            request(port,path,token=token)
        request(8084,'/api/products',expected=401)
        request(8084,'/api/h2-console',expected=404)
        if args.test:
            # Kiểm tra lỗi vượt kho trên dịch vụ thật, xác nhận không có đơn mới.
            p=request(8081,'/products',token=token)[0]
            initial=request(8082,'/orders',token=token)
            request(8082,'/orders','POST',{'customerName':'QA invalid','customerEmail':'qa@example.test','items':[{'productId':p['id'],'quantity':p['quantity']+1}]},token,400)
            assert len(request(8082,'/orders',token=token))==len(initial)
            assert request(8081,f'/products/{p["id"]}',token=token)['quantity']==p['quantity']
            result=browser_test(folder,token); result['oversell_rejected']=True; result['unauthorized_rejected']=True
            result['invalid_password_and_token_rejected']=True
            saved_orders=request(8082,'/orders',token=token)
            report_count=len(request(8083,'/reports/orders',token=token))
            # Existing contract: delete a pending, test-owned order and verify stock restored.
            p2=request(8081,'/products',token=token)[0]
            temp=request(8082,'/orders','POST',{'customerName':'QA restore','customerEmail':'qa@example.test','items':[{'productId':p2['id'],'quantity':1}]},token,201)['data']
            assert request(8081,f'/products/{p2["id"]}',token=token)['quantity']==p2['quantity']-1
            request(8082,f'/orders/{temp["id"]}','DELETE',token=token)
            assert request(8081,f'/products/{p2["id"]}',token=token)['quantity']==p2['quantity']
            result['legacy_pending_delete_restores_stock']=True
            from concurrent.futures import ThreadPoolExecutor
            # Two real concurrent buyers compete for ONE unit in isolated DB.
            third=request(8081,'/products',token=token)[-1]; pid=third['id']
            request(8081,f'/products/{pid}','PUT',{'expectedQuantity':third['quantity'],'quantity':1},token)
            order_ids=[request(8082,'/orders','POST',{'customerName':'QA race','customerEmail':'qa@example.test'},token,201)['data']['id'] for _ in range(2)]
            def compete(oid):
                try:
                    request(8082,'/order_items','POST',{'orderId':oid,'productId':pid,'quantity':1},token,201)
                    return (oid,True)
                except RuntimeError as ex:
                    if '400, expected 201' not in str(ex):raise
                    return (oid,False)
            with ThreadPoolExecutor(max_workers=2) as pool: contenders=list(pool.map(compete,order_ids))
            assert sum(ok for _,ok in contenders)==1, contenders
            assert request(8081,f'/products/{pid}',token=token)['quantity']==0
            assert sum(len(request(8082,f'/order_items?order_id={oid}',token=token)) for oid in order_ids)==1
            winner=next(oid for oid,ok in contenders if ok)
            # A fresh report: two real concurrent POSTs must return the same row.
            request(8082,f'/orders/{winner}','PUT',{'status':'completed'},token)
            sale=request(8082,f'/orders/{winner}',token=token)
            rv=sale['totalAmount'];cv=round(rv*.6,2)
            order_payload={'orderId':winner,'totalRevenue':rv,'totalCost':cv,'createProductReports':False}
            def order_report(_):
                return request(8083,'/reports/orders','POST',order_payload,token,201)['data']['id']
            with ThreadPoolExecutor(max_workers=2) as pool: report_ids=list(pool.map(order_report,range(2)))
            assert report_ids[0]==report_ids[1]
            product_payload={'orderReportId':report_ids[0],'productId':pid,'totalSold':1,'revenue':rv,'cost':cv}
            def product_report(_):
                return request(8083,'/reports/products','POST',product_payload,token,201)['data']['id']
            with ThreadPoolExecutor(max_workers=2) as pool: product_ids=list(pool.map(product_report,range(2)))
            assert product_ids[0]==product_ids[1]
            assert len([r for r in request(8083,'/reports/orders',token=token) if r['orderId']==winner])==1
            assert len([r for r in request(8083,'/reports/products',token=token) if r['orderReportId']==report_ids[0]])==1
            request(8083,'/reports/products','POST',dict(product_payload,cost=-1),token,400)
            result['concurrent_last_stock_unit_single_winner']=True
            result['concurrent_reports_no_duplicates']=True
            result['negative_cost_api_rejected']=True
            report_count=len(request(8083,'/reports/orders',token=token))
            old=processes[2]; old.terminate(); old.wait(timeout=20)
            request(8084,'/api/orders',token=token,expected=502)
            request(8083,'/reports/orders','POST',{'orderId':result['orderId'],'totalRevenue':1,'totalCost':0,'createProductReports':False},token,500)
            assert len(request(8083,'/reports/orders',token=token))==report_count
            result['upstream_outage_no_fallback_write']=True
            # Restart only the service just stopped, on its same QA database.
            jar=JARS[2]; db=(folder/'orderdb').as_posix()
            cmd=[java(),'-Xms64m','-Xmx320m','-jar',str(jar),'--server.port=8082','--server.address=127.0.0.1',
                 f'--spring.datasource.url=jdbc:h2:file:{db};DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE','--auth.service.fallback-local=false',
                 '--spring.h2.console.enabled=false','--spring.jpa.show-sql=false','--product.service.strict-mode=true']
            log=open(folder/'service-8082-restart.log','wb');logs.append(log)
            proc=subprocess.Popen(cmd,cwd=folder,stdout=log,stderr=subprocess.STDOUT,creationflags=getattr(subprocess,'CREATE_NO_WINDOW',0))
            processes[2]=proc;wait_port(8082,proc)
            assert request(8082,f'/orders/{result["orderId"]}',token=token)['status']=='completed'
            assert len(request(8082,f'/order_items?order_id={result["orderId"]}',token=token))==2
            result['order_restart_persistence']=True
            upstream_log=(folder/'service-8083.log').read_text(encoding='utf-8',errors='replace')
            assert 'SOA upstream Order Service GET id=' in upstream_log and 'SOA upstream Order Service GET order_items HTTP 200' in upstream_log and 'SOA upstream Product Service GET id=' in upstream_log
            assert 'su dung du lieu du phong' not in upstream_log and 'su dung danh sach mau' not in upstream_log
            result['reporting_upstream_decode_verified']=True
            (folder/'receipt.json').write_text(json.dumps(result,ensure_ascii=False,indent=2),encoding='utf-8')
            print('PASS '+str(folder/'receipt.json'),flush=True)
        else:
            print('Mở http://127.0.0.1:8084/ (admin / 123456), dữ liệu riêng:',folder,flush=True)
            print('Giữ cửa sổ mở. Ctrl+C để dừng đúng 5 service đã khởi chạy.',flush=True)
            while all(p.poll() is None for p in processes): time.sleep(1)
    finally:
        for p in reversed(processes):
            if p.poll() is None: p.terminate()
        for p in reversed(processes):
            try: p.wait(timeout=15)
            except subprocess.TimeoutExpired:
                p.kill();p.wait()
        for log in logs: log.close()
        print('Stopped owned service PIDs; listeners:',[p for p in PORTS if listening(p)],flush=True)

if __name__=='__main__': main()
