// Weekly guideline watch: looks for a newer GOLD COPD report on goldcopd.org.
// If one is found it records it in version.json (the app then shows a banner) and tells the workflow to open a review issue.
// It never changes clinical rules: those are updated only after clinician review.
import { readFileSync, writeFileSync, appendFileSync } from 'node:fs';

const PAGES = ['https://goldcopd.org/', 'https://goldcopd.org/2027-gold-report/', 'https://goldcopd.org/2028-gold-report/', 'https://goldcopd.org/archived-reports/'];
const v = JSON.parse(readFileSync('version.json', 'utf8'));
const known = v.latestKnownGuideline || { year: v.guideline.year, version: v.guideline.version };

const found = [];
for (const url of PAGES) {
  try {
    const r = await fetch(url, { headers: { 'user-agent': 'copd-gold-app-guideline-watch (github actions)' }, redirect: 'follow' });
    if (!r.ok) { console.log(`${url}: HTTP ${r.status}`); continue; }
    const html = await r.text();
    // PDF links such as .../GOLD-Report-2027-FINAL-v1.1-20Nov2026_WMV.pdf
    for (const m of html.matchAll(/href="([^"]*GOLD[^"]*(?:Report|REPORT)[^"]*?\.pdf)"/g)) {
      const href = m[1];
      const file = decodeURIComponent(href.split('/').pop());
      const ym = file.match(/(?:report|gold)[-_ ]*(20\d\d)/i) || file.match(/(20\d\d)[-_ ]*(?:gold|report)/i);
      const year = ym ? Number(ym[1]) : null;
      const ver = file.match(/v(\d+\.\d+)/i)?.[1] || null;
      if (year) found.push({ year, version: ver ? `v${ver}` : null, url: href.startsWith('http') ? href : new URL(href, url).href });
    }
    // Page titles such as "2028 GOLD Report"
    for (const m of html.matchAll(/(20\d\d)\s+GOLD\s+(?:Report|REPORT)/g)) found.push({ year: Number(m[1]), version: null, url });
  } catch (e) { console.log(`${url}: ${e.message}`); }
}

const cmp = (a, b) => (a.year - b.year) || String(a.version || '').localeCompare(String(b.version || ''), 'en', { numeric: true });
found.sort(cmp);
const best = found[found.length - 1];
console.log('known', known, 'best found', best);
const out = process.env.GITHUB_OUTPUT;
const isNewer = best && (best.year > known.year || (best.year === known.year && best.version && (!known.version || cmp(best, known) > 0)));
if (isNewer) {
  v.latestKnownGuideline = { year: best.year, version: best.version, title: `GOLD ${best.year} Report${best.version ? ' ' + best.version : ''}`, url: best.url, detectedAt: new Date().toISOString() };
  v.guidelineCheckedAt = new Date().toISOString();
  writeFileSync('version.json', JSON.stringify(v, null, 2) + '\n');
  if (out) appendFileSync(out, `found=true\ntitle=${v.latestKnownGuideline.title}\nurl=${best.url}\n`);
  console.log('NEW GUIDELINE DETECTED:', v.latestKnownGuideline.title);
} else {
  if (out) appendFileSync(out, 'found=false\n');
  console.log('No newer GOLD report found.');
}
