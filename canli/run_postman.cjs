const fs = require('fs');
const path = require('path');
const newman = require(path.join(__dirname, '../../tools/newman/node_modules/newman'));
const configPath = process.argv[2];
if (!configPath) throw new Error('Kullanim: node canli/run_postman.cjs CONFIG_JSON');
const base = JSON.parse(fs.readFileSync(configPath, 'utf8')).baseUrl.replace(/\/$/, '');
const secret = base.split('/').pop();
const clean = value => JSON.stringify(value).split(base).join('<BASE_URL>').split(secret).join('<TOKEN>');
const requests = [];
const assertions = [];
const started = new Date().toISOString();
newman.run({
  collection: require('../docs/postman/bankaccount.postman_collection.json'),
  environment: {name: 'Gizli canli ortam', values: [{key: 'baseUrl', value: base, enabled: true}]},
  reporters: [], timeoutRequest: 25000, delayRequest: 100
}, (err, summary) => {
  const report = {
    started, error: err ? String(err) : null,
    stats: summary ? summary.run.stats : null,
    failures: summary ? summary.run.failures.map(f => ({
      item: f.source && f.source.name,
      assertion: f.error && f.error.test,
      message: f.error && f.error.message
    })) : [],
    requests, assertions
  };
  const folder = path.resolve(__dirname, '../docs/canli');
  fs.mkdirSync(folder, {recursive: true});
  fs.writeFileSync(path.join(folder, 'postman-sonuclar.json'), JSON.stringify(JSON.parse(clean(report)), null, 2));
  console.log('POSTMAN', JSON.stringify({requests: report.stats && report.stats.requests,
    assertions: report.stats && report.stats.assertions, failures: report.failures}));
  process.exitCode = err ? 2 : report.failures.length ? 1 : 0;
}).on('request', (err, args) => {
  if (err) return;
  let body;
  try { body = args.response.json(); } catch { body = args.response.text(); }
  requests.push({name: args.item && args.item.name,
    method: args.request.method, url: args.request.url.toString(),
    body: args.request.body && args.request.body.raw,
    status: args.response.code, elapsed_ms: args.response.responseTime, response: body});
}).on('assertion', (err, args) => {
  assertions.push({name: args.assertion, passed: !err, message: err ? err.message : null,
    item: args.item && args.item.name});
});
