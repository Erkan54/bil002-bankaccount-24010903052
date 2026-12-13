"""JMeter CLI'yi gizli ayar dosyasiyla calistirir; paylasilan ciktilari temizler."""
import argparse
import csv
import datetime
import json
import math
import re
import subprocess
import time
from pathlib import Path
from urllib.parse import urlsplit

parser = argparse.ArgumentParser()
parser.add_argument('--config', required=True)
parser.add_argument('--users', type=int, default=50)
parser.add_argument('--duration', type=int, default=60)
parser.add_argument('--name', default='canli-50-kullanici')
args = parser.parse_args()
root = Path(__file__).resolve().parents[1]
tools = root.parent / 'tools'
private = Path(args.config).parent / args.name
private.mkdir(parents=True, exist_ok=False)
base = json.loads(Path(args.config).read_text(encoding='utf-8'))['baseUrl'].rstrip('/')
url = urlsplit(base)
secret = url.path.split('/')[-1]
properties = private/'live.properties'
properties.write_text('\n'.join([
    'host='+url.hostname, 'port='+str(url.port or (443 if url.scheme=='https' else 80)),
    'protocol='+url.scheme, 'prefix='+url.path.rstrip('/'),
    'users='+str(args.users), 'duration='+str(args.duration),
    'jmeter.save.saveservice.assertion_results_failure_message=true',
    'jmeter.save.saveservice.url=false',
    'jmeter.reportgenerator.overall_granularity=1000',
    'jmeter.reportgenerator.graph.responseTimeDistribution.property.set_granularity=20',
]), encoding='utf-8')
cmd = [str(tools/'jdk-17.0.21.1+2/bin/java.exe'), '-Xms256m', '-Xmx1024m',
       '-jar',str(tools/'apache-jmeter-5.6.3/bin/ApacheJMeter.jar'),
       '-n','-t',str(root/'performans/bankaccount-yuk-testi.jmx'),
       '-q',str(properties),'-l',str(private/'results.csv'),'-j',str(private/'jmeter.log'),
       '-e','-o',str(private/'html')]
started=datetime.datetime.now(datetime.timezone(datetime.timedelta(hours=3))).isoformat()
start=time.perf_counter()
run=subprocess.run(cmd, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, encoding='utf-8', errors='replace')
wall=time.perf_counter()-start
raw=run.stdout
(private/'console.log').write_text(raw,encoding='utf-8')
out=root/'performans/sonuclar'/args.name
out.mkdir(parents=True,exist_ok=True)
def clean(text):
    return text.replace(base,'<BASE_URL>').replace(secret,'<TOKEN>')
for source in private.rglob('*'):
    if source.is_file() and source!=properties:
        target=out/source.relative_to(private)
        target.parent.mkdir(parents=True,exist_ok=True)
        if source.suffix.lower() in ['.csv','.json','.js','.html','.log','.css','.map','.txt']:
            target.write_text(clean(source.read_text(encoding='utf-8',errors='replace')),encoding='utf-8')
        else:
            target.write_bytes(source.read_bytes())
result={'started':started,'users':args.users,'duration_seconds':args.duration,
        'process_exit':run.returncode,'wall_seconds':round(wall,3),'percentile_method':'nearest rank ceil(0.90*N)'}
csvfile=out/'results.csv'
if csvfile.exists():
    rows=list(csv.DictReader(csvfile.open(encoding='utf-8')))
    def stats(selected):
        if not selected:return {}
        elapsed=sorted(float(r['elapsed']) for r in selected)
        seconds=(max(int(r['timeStamp'])+int(r['elapsed']) for r in selected)-min(int(r['timeStamp']) for r in selected))/1000
        return dict(samples=len(selected),mean_ms=round(sum(elapsed)/len(elapsed),3),
                    p90_ms=elapsed[math.ceil(.9*len(elapsed))-1],
                    throughput_per_second=round(len(selected)/seconds,3) if seconds else 0,
                    errors=sum(r['success'].lower()!='true' for r in selected),
                    error_percent=round(100*sum(r['success'].lower()!='true' for r in selected)/len(selected),4),
                    observed_seconds=round(seconds,3))
    result['load']=stats([r for r in rows if r['label'] in ['Yatirma','Bakiye sorgu']])
    result['labels']={label:stats([r for r in rows if r['label']==label]) for label in sorted({r['label'] for r in rows})}
    result['http_response_codes']={code:sum(r['responseCode']==code for r in rows) for code in sorted({r['responseCode'] for r in rows})}
    result['failures']=[{'label':r['label'],'code':r['responseCode'],'message':r.get('failureMessage','')} for r in rows if r['success'].lower()!='true'][:20]
log=(out/'jmeter.log').read_text(encoding='utf-8') if (out/'jmeter.log').exists() else ''
match=re.search(r'CONSISTENCY successfulDeposits=(\d+) expected=([\d.]+) actual=([\d.]+)',log)
if match:
    count,expected,actual=match.groups()
    result['consistency']={'successful_deposits':int(count),'expected_balance':float(expected),
                           'actual_balance':float(actual),'difference':round(float(actual)-float(expected),3)}
result['jmeter_errors']=[line for line in log.splitlines() if ' ERROR ' in line][:20]
(out/'summary.json').write_text(json.dumps(result,ensure_ascii=False,indent=2),encoding='utf-8')
print(json.dumps(result,ensure_ascii=False,indent=2),flush=True)
raise SystemExit(run.returncode)
