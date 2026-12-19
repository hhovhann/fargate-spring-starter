// Sends many payments at once, every fifth one twice at the same moment, as after a lost answer.
import http from 'k6/http';
import { check } from 'k6';
import exec from 'k6/execution';

export const options = {
  scenarios: {
    payments: { executor: 'shared-iterations', vus: 20, iterations: Number(__ENV.PAYMENTS), maxDuration: '10m' },
  },
  dns: { ttl: '0', select: 'roundRobin' }, // both copies have the same name
  thresholds: { checks: ['rate==1'] },
};

export default function () {
  const n = exec.scenario.iterationInTest;
  const payment = ['POST', 'http://app:8080/api/payments', JSON.stringify({
    transactionId: `L-${n}`, hotel: n % 2 ? 'DEMO1' : 'DEMO2', reservation: `R-${n}`, amount: 10, currency: 'EUR',
  }), { headers: { 'Content-Type': 'application/json', 'X-Api-Key': 'demo-key-payments' } }];
  const answers = http.batch(n % 5 ? [payment] : [payment, payment]);
  check(answers, { accepted: (all) => all.every((one) => one.status === 202) });
}

export function handleSummary({ metrics }) {
  const calls = metrics.http_reqs.values;
  const time = metrics.http_req_duration.values;
  return { stdout: `calls ${calls.count} persecond ${Math.round(calls.rate)} p95 ${Math.round(time['p(95)'])}\n` };
}
