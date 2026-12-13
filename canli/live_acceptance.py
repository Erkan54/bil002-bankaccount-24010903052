"""PDF gereksinimlerine dayali, her vakada yeni hesap acan canli API testleri.

Python 3.10+, harici bagimlilik yok. Token yalnizca --config ile repo disindan okunur.
HTTP kayitlari ve assertion sonuclari token temizlenerek kaydedilir.
"""
import argparse
import datetime as dt
import json
import re
import time
import urllib.error
import urllib.request
from pathlib import Path

MISSING = object()
TESTS = []


def case(id_, rule, description, technique='EP'):
    def decorate(function):
        TESTS.append((id_, rule, description, technique, function))
        return function
    return decorate


class Context:
    def __init__(self, base, id_):
        self.base = base.rstrip('/')
        self.id = id_
        self.requests = []
        self.checks = []

    def expect(self, condition, description, expected=None, actual=None):
        self.checks.append(dict(passed=bool(condition), description=description,
                                expected=expected, actual=actual))

    def equal(self, actual, expected, description):
        self.expect(actual == expected, description, expected, actual)

    def money(self, actual, expected, description):
        self.expect(isinstance(actual, (int, float)) and abs(actual - expected) < .001,
                    description, expected, actual)

    def request(self, method, path, body=MISSING, raw=None):
        data = raw if raw is not None else None if body is MISSING else json.dumps(body).encode()
        req = urllib.request.Request(self.base + path, data=data, method=method,
                                     headers={'User-Agent': 'Mozilla/5.0', 'Content-Type': 'application/json'})
        start = time.perf_counter()
        try:
            r = urllib.request.urlopen(req, timeout=25)
        except urllib.error.HTTPError as error:
            r = error
        text = r.read().decode(errors='replace')
        try:
            result = json.loads(text)
        except json.JSONDecodeError:
            result = text
        self.requests.append(dict(method=method, path=path,
                                  body=None if body is MISSING else body,
                                  raw=raw.decode() if raw is not None else None,
                                  status=r.status, response=result,
                                  elapsed_ms=round((time.perf_counter()-start)*1000, 2)))
        self.expect('application/json' in r.headers.get('Content-Type', ''), 'G-3 JSON yanit')
        return r.status, result

    def account(self, balance=100, kind='STANDARD', state='ACTIVE'):
        code, result = self.request('POST', '/api/accounts',
                                    {'ownerName': 'BIL002 '+self.id, 'accountType': kind, 'initialBalance': balance})
        if code != 201 or not isinstance(result, dict) or 'accountNumber' not in result:
            raise RuntimeError('Baslangic hesabi acilamadi: HTTP '+str(code))
        number = result['accountNumber']
        if state != 'ACTIVE':
            action = 'freeze' if state == 'FROZEN' else 'close'
            code, result = self.action(number, action)
            if code != 200 or result.get('status') != state:
                raise RuntimeError('Baslangic durumu kurulamadı: '+state)
        return number

    def action(self, number, action, amount=MISSING):
        body = MISSING if amount is MISSING else {'amount': amount}
        return self.request('POST', '/api/accounts/'+number+'/'+action, body)

    def get(self, number):
        code, result = self.request('GET', '/api/accounts/'+number)
        self.equal(code, 200, 'Hesap tekrar okunabilir')
        return result

    def history(self, number):
        code, result = self.request('GET', '/api/accounts/'+number+'/transactions')
        self.equal(code, 200, 'Gecmis okunabilir')
        return result

    def transfer(self, source, target, amount):
        return self.request('POST', '/api/transactions/transfer',
                            {'fromAccount': source, 'toAccount': target, 'amount': amount})

    def error(self, code, result, expected):
        self.equal(code, expected, 'Beklenen HTTP hata kodu')
        self.expect(isinstance(result, dict) and all(k in result for k in ['timestamp','status','error','message','path']),
                    'Gereksinimler §7 hata govdesi alanlari')
        if isinstance(result, dict):
            self.equal(result.get('status'), expected, 'Hata govdesindeki status')


for i, (field, value) in enumerate([('ownerName', None), ('ownerName',''), ('ownerName','   '),
                                   ('accountType',None),('accountType','standard'),('accountType','GOLD'),
                                   ('initialBalance',-.01)],1):
    @case(f'CREATE-INVALID-{i:02}', 'R-1.1' if field=='ownerName' else 'R-1.2' if field=='accountType' else 'R-1.4',
          f'Hesap acma: {field}={value!r}')
    def invalid_create(c, field=field, value=value):
        body=dict(ownerName='BIL002 Test',accountType='STANDARD',initialBalance=0)
        body[field]=value
        code,result=c.request('POST','/api/accounts',body)
        c.error(code,result,400)

for i, initial in enumerate([None, MISSING, 0, .01, 15000],1):
    @case(f'CREATE-VALID-{i:02}', 'R-1.3, R-1.4, R-1.5, R-1.6, R-1.7', 'Gecerli hesap ve numara/baslangic gecmisi', 'BVA')
    def valid_create(c, initial=initial):
        body=dict(ownerName='BIL002 Test',accountType='STANDARD')
        if initial is not MISSING: body['initialBalance']=initial
        code,result=c.request('POST','/api/accounts',body)
        c.equal(code,201,'Hesap acildi')
        number=result.get('accountNumber','')
        c.expect(re.fullmatch(r'[1-9][0-9]{9}',number) is not None,'10 haneli hesap numarasi', '[1-9][0-9]{9}',number)
        c.money(result.get('balance'),0 if initial is MISSING or initial is None else initial,'Baslangic bakiyesi')
        c.equal(result.get('status'),'ACTIVE','Yeni hesap ACTIVE')
        c.equal(c.history(number),[],'Hesap acilisinda islem kaydi yok')


@case('CREATE-UNIQUE','R-1.5','Ardisik hesap numaralari benzersiz')
def unique(c):
    numbers=[c.account() for _ in range(3)]
    c.equal(len(set(numbers)),3,'Numaralar farkli')


for kind, limit in [('STANDARD',10000),('PREMIUM',50000)]:
    for i, amount in enumerate([-.01,0,.01,limit-.01,limit,limit+.01],1):
        @case(f'DEPOSIT-{kind}-{i:02}','R-2.2, R-2.4, R-2.5, R-2.6, R-2.7, G-4',
              f'{kind} yatirma {amount}', 'BVA')
        def deposit(c,kind=kind,limit=limit,amount=amount):
            number=c.account(100,kind)
            code,result=c.action(number,'deposit',amount)
            expected=400 if amount<=0 else 422 if amount>limit else 200
            c.equal(code,expected,'Yatirma HTTP')
            balance=100+amount if expected==200 else 100
            c.money(c.get(number).get('balance'),balance,'Yatirma sonrasi bakiye')
            history=c.history(number)
            c.equal(len(history),1,'Yatirma denemesi icin tek islem kaydi')
            if history:
                tx=history[0]
                c.equal(tx.get('type'),'DEPOSIT','Islem tipi')
                c.equal(tx.get('status'),'SUCCESS' if expected==200 else 'FAILED','Islem durumu')
                c.money(tx.get('balanceAfter'),balance,'Islem sonrasi bakiye kaydi')

for i,amount in enumerate([-.01,0,.01,99.99,100,100.01],1):
    @case(f'WITHDRAW-AMOUNT-{i:02}','R-3.2, R-3.4, R-3.6, R-3.7, R-3.8, G-4',f'100 TL bakiyeden {amount} cekim','BVA')
    def withdraw(c,amount=amount):
        number=c.account(100)
        code,result=c.action(number,'withdraw',amount)
        expected=400 if amount<=0 else 422 if amount>100 else 200
        c.equal(code,expected,'Cekim HTTP')
        balance=100-amount if expected==200 else 100
        c.money(c.get(number).get('balance'),balance,'Cekim sonrasi bakiye')
        h=c.history(number)
        c.equal(len(h),1,'Cekim denemesi icin tek islem kaydi')
        if h:
            c.equal(h[0].get('type'),'WITHDRAWAL','Islem tipi')
            c.equal(h[0].get('status'),'SUCCESS' if expected==200 else 'FAILED','Islem durumu')
            c.money(h[0].get('balanceAfter'),balance,'Kayit bakiyesi')

for kind,limit in [('STANDARD',5000),('PREMIUM',20000)]:
    for i,amount in enumerate([limit-.01,limit,limit+.01],1):
        @case(f'DAILY-{kind}-{i:02}','R-3.5, §3',f'{kind} gunluk limit tek cekim: {amount}','BVA')
        def daily(c,kind=kind,limit=limit,amount=amount):
            number=c.account(100000,kind)
            code,result=c.action(number,'withdraw',amount)
            c.equal(code,200 if amount<=limit else 422,'Gunluk limit kapsayici')
            c.money(c.get(number).get('balance'),100000-amount if amount<=limit else 100000,'Gunluk limit bakiyesi')

    @case(f'DAILY-{kind}-ACCUMULATED','R-3.5, §3',f'{kind} gunluk limit cok islemde toplamla denetlenir','BVA')
    def accumulated(c,kind=kind,limit=limit):
        number=c.account(100000,kind)
        code,_=c.action(number,'withdraw',limit-1)
        c.equal(code,200,'Ilk cekim')
        code,_=c.action(number,'withdraw',1)
        c.equal(code,200,'Tam limite tamamlayan cekim')
        code,_=c.action(number,'withdraw',.01)
        c.equal(code,422,'Toplami bir kurus asan cekim reddedilir')
        c.money(c.get(number).get('balance'),100000-limit,'Red sonrasi bakiye')

transitions=[('ACTIVE','freeze',0,'FROZEN',200),('ACTIVE','unfreeze',0,'ACTIVE',409),
             ('ACTIVE','close',0,'CLOSED',200),('ACTIVE','close',1,'ACTIVE',409),
             ('FROZEN','freeze',0,'FROZEN',409),('FROZEN','unfreeze',0,'ACTIVE',200),
             ('FROZEN','close',0,'CLOSED',200),('FROZEN','close',1,'FROZEN',409),
             ('CLOSED','freeze',0,'CLOSED',409),('CLOSED','unfreeze',0,'CLOSED',409),
             ('CLOSED','close',0,'CLOSED',409)]
for i,(state,action,balance,expected_state,expected_code) in enumerate(transitions,1):
    @case(f'ST-{i:02}','§4.2, R-5.1, R-6.1, R-7.1, R-7.2, R-7.4',f'{state} + {action}, bakiye {balance}','Durum gecisi')
    def transition(c,state=state,action=action,balance=balance,expected_state=expected_state,expected_code=expected_code):
        number=c.account(balance,state=state)
        code,result=c.action(number,action)
        c.equal(code,expected_code,'Gecis HTTP')
        current=c.get(number)
        c.equal(current.get('status'),expected_state,'Gecis sonrasi durum')
        c.money(current.get('balance'),balance,'Gecis bakiyeyi korur')
        c.equal(c.history(number),[],'Durum degisikligi islem kaydi olusturmaz')

for state in ['FROZEN','CLOSED']:
    for action,rule in [('deposit','R-2.3'),('withdraw','R-3.3'),('interest','R-8.1')]:
        @case(f'STATE-{state}-{action}',rule+', §6, G-4',f'{state} hesapta {action} reddedilir','Karar tablosu')
        def forbidden(c,state=state,action=action):
            balance=100 if state=='FROZEN' else 0
            number=c.account(balance,state=state)
            code,result=c.action(number,action,1 if action!='interest' else MISSING)
            c.error(code,result,409)
            current=c.get(number)
            c.equal(current.get('status'),state,'Red durumu korur')
            c.money(current.get('balance'),balance,'Red bakiyeyi korur')
            if action!='interest':
                h=c.history(number)
                c.equal(len(h),1,'Red icin FAILED kayit')
                if h: c.equal(h[0].get('status'),'FAILED','Kayit FAILED')

for i,(source_state,target_state,amount,balance,expected) in enumerate([
    ('ACTIVE','ACTIVE',25,100,200),('ACTIVE','ACTIVE',100,100,200),
    ('ACTIVE','ACTIVE',100.01,100,422),('ACTIVE','ACTIVE',0,100,400),
    ('ACTIVE','ACTIVE',-.01,100,400),('FROZEN','ACTIVE',1,100,409),
    ('ACTIVE','FROZEN',1,100,409),('CLOSED','ACTIVE',1,0,409),
    ('ACTIVE','CLOSED',1,100,409)],1):
    @case(f'TRANSFER-{i:02}','R-4.1, R-4.3, R-4.5, R-4.6, R-4.7, G-4, G-5',
          f'{source_state} → {target_state}, tutar {amount}, kaynak bakiye {balance}','Karar tablosu')
    def transfer(c,source_state=source_state,target_state=target_state,amount=amount,balance=balance,expected=expected):
        source=c.account(balance,state=source_state)
        target=c.account(0,state=target_state)
        code,result=c.transfer(source,target,amount)
        c.equal(code,expected,'Transfer HTTP')
        after1=c.get(source);after2=c.get(target)
        c.money(after1.get('balance'),balance-amount if expected==200 else balance,'Kaynak bakiye')
        c.money(after2.get('balance'),amount if expected==200 else 0,'Hedef bakiye')
        c.money(after1.get('balance',0)+after2.get('balance',0),balance,'Toplam para korunur')
        if expected==200:
            for number in [source,target]:
                h=c.history(number)
                c.equal(len(h),1,'Her iki hesapta transfer kaydi')
                if h:
                    c.equal(h[0].get('type'),'TRANSFER','Islem TRANSFER')
                    c.equal(h[0].get('status'),'SUCCESS','Islem SUCCESS')


@case('TRANSFER-SELF','R-4.4, G-4','Ayni hesaba transfer reddedilir','Karar tablosu')
def self_transfer(c):
    number=c.account(100)
    code,result=c.transfer(number,number,10)
    c.error(code,result,400)
    c.money(c.get(number).get('balance'),100,'Ayni hesaba red bakiyeyi korur')


@case('TRANSFER-LIMIT','R-4.8, §3','Transfer cekim limitine dahil edilmez')
def transfer_limit(c):
    source=c.account(20000);target=c.account(0)
    code,_=c.action(source,'withdraw',4999)
    c.equal(code,200,'Limit alti cekim')
    code,_=c.transfer(source,target,6000)
    c.equal(code,200,'Transfer cekim limitinden bagimsiz')
    code,_=c.action(source,'withdraw',1)
    c.equal(code,200,'Transfer gunluk toplama katilmadi')

for i,(kind,balance,interest) in enumerate([('STANDARD',1000,2.5),('PREMIUM',1000,4.17),
                                        ('STANDARD',12000,30),('PREMIUM',2500.50,10.42),
                                        ('STANDARD',0,0),('STANDARD',2,.01)],1):
    @case(f'INTEREST-{i:02}','R-8.2, R-8.3, R-8.4, R-8.5',f'{kind} {balance} TL aylik faiz {interest}','BVA')
    def interest_case(c,kind=kind,balance=balance,interest=interest):
        number=c.account(balance,kind)
        code,result=c.action(number,'interest')
        c.equal(code,200,'Faiz HTTP')
        c.money(c.get(number).get('balance'),balance+interest,'Yuvarlanmis faiz bakiyeye eklenir')
        h=c.history(number)
        c.equal(len(h),1,'Faiz kaydi olusur')
        if h:
            c.equal(h[0].get('type'),'INTEREST','Faiz islem tipi')
            c.equal(h[0].get('status'),'SUCCESS','Faiz islem durumu')
            c.money(h[0].get('amount'),interest,'Faiz tutari')


@case('HISTORY-ORDER','R-9.2, R-9.3','Gecmiste basarili/basarisiz tum kayitlar, en yeni once')
def history_order(c):
    number=c.account(100)
    c.action(number,'deposit',1);c.action(number,'withdraw',2);c.action(number,'withdraw',1000)
    h=c.history(number)
    c.equal(len(h),3,'Uc deneme gecmiste')
    if len(h)>=3:
        c.equal([x.get('amount') for x in h],[1000,2,1],'En yeni islem once')
        times=[x.get('timestamp') for x in h]
        c.equal(times,sorted(times,reverse=True),'Tarihe gore azalan')
        c.expect(any(x.get('status')=='FAILED' for x in h),'FAILED gecmiste gorunur')

for state in ['ACTIVE','FROZEN','CLOSED']:
    @case('HISTORY-'+state,'R-9.4',f'{state} hesapta bos gecmis sorgulanir')
    def state_history(c,state=state):
        number=c.account(0,state=state)
        c.equal(c.history(number),[],'Gecmis bos liste')
        code,result=c.request('GET','/api/transactions/'+number)
        c.equal(code,200,'Alternatif gecmis HTTP')
        c.equal(result,[],'Alternatif gecmis bos liste')

for missing_index,(method,path,body) in enumerate([('GET','/api/accounts/0000000000',MISSING),
                         ('GET','/api/accounts/0000000000/transactions',MISSING),
                         ('GET','/api/transactions/0000000000',MISSING)]+[
                         ('POST','/api/accounts/0000000000/'+a,{'amount':1} if a in ['deposit','withdraw'] else MISSING)
                         for a in ['deposit','withdraw','freeze','unfreeze','close','interest']],1):
    @case(f'MISSING-{missing_index:02}','R-2.1, R-3.1, R-9.1, R-10.2, §7','Olmayan hesap: '+path,'API')
    def missing(c,method=method,path=path,body=body):
        code,result=c.request(method,path,body)
        c.error(code,result,404)


@case('MISSING-TRANSFER','R-4.2, G-5','Olmayan transfer hedefi bakiyeyi degistirmez','API')
def missing_transfer(c):
    number=c.account(100)
    code,result=c.transfer(number,'0000000000',25)
    c.error(code,result,404)
    c.money(c.get(number).get('balance'),100,'Hedef yoksa kaynak bakiyesi korunur')


@case('API-MALFORMED','§7','Bozuk JSON reddedilir','API')
def malformed(c):
    code,result=c.request('POST','/api/accounts',raw=b'{broken')
    c.error(code,result,400)


@case('API-MISSING-AMOUNT','§7, G-4','Eksik amount alani','API')
def missing_amount(c):
    number=c.account(100)
    code,result=c.request('POST','/api/accounts/'+number+'/deposit',{})
    c.error(code,result,400)
    c.money(c.get(number).get('balance'),100,'Eksik veri bakiyeyi korur')


def main():
    parser=argparse.ArgumentParser()
    parser.add_argument('--config',required=True)
    parser.add_argument('--out',default='docs/canli/sonuclar.json')
    args=parser.parse_args()
    base=json.loads(Path(args.config).read_text(encoding='utf-8'))['baseUrl']
    secret=base.rstrip('/').split('/')[-1]
    results=[]
    started=dt.datetime.now(dt.timezone(dt.timedelta(hours=3))).isoformat()
    for id_,rule,description,technique,function in TESTS:
        ctx=Context(base,id_)
        error=None
        try:
            function(ctx)
        except Exception as exc:
            error=str(exc).replace(base,'<BASE_URL>').replace(secret,'<TOKEN>')
        failed=[check for check in ctx.checks if not check['passed']]
        status='ERROR' if error else 'FAIL' if failed else 'PASS'
        result=dict(id=id_,rule=rule,description=description,technique=technique,status=status,
                    checks=ctx.checks,requests=ctx.requests,error=error)
        results.append(result)
        if status!='PASS':
            print(id_,status, error or '; '.join(x['description']+': '+str(x['actual'])+' != '+str(x['expected']) for x in failed),flush=True)
    counts={status:sum(r['status']==status for r in results) for status in ['PASS','FAIL','ERROR']}
    content=json.dumps(dict(started=started,environment='Ogrenciye ait canli servis; base URL gizlendi',
                            counts=counts,total=len(results),results=results),ensure_ascii=False,indent=2)
    content=content.replace(base,'<BASE_URL>').replace(secret,'<TOKEN>')
    out=Path(args.out);out.parent.mkdir(parents=True,exist_ok=True);out.write_text(content,encoding='utf-8')
    print('SUMMARY',len(results),counts,flush=True)
    return 2 if counts['ERROR'] else 1 if counts['FAIL'] else 0


if __name__=='__main__':
    raise SystemExit(main())
