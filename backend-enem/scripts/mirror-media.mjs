import { readFileSync, existsSync, mkdirSync, writeFileSync, statSync } from 'node:fs';
import { dirname, join, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const PROJECT_ROOT = resolve(dirname(fileURLToPath(import.meta.url)), '..');
const SNAPSHOT_DIR = process.env.SNAPSHOT_DIR ?? join(PROJECT_ROOT, 'data', 'snapshots');
const OUT_DIR = process.env.MEDIA_DIR ?? join(PROJECT_ROOT, 'data', 'media');
const MIN_INTERVAL_MS = Number(process.env.INTERVAL_MS ?? 250);
const MAX_RETRIES = 3;

const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

function collectUrls() {
  const seen = new Map();
  for (let year = 2009; year <= 2023; year++) {
    const path = join(SNAPSHOT_DIR, `enem-${year}.json`);
    if (!existsSync(path)) continue;
    const snap = JSON.parse(readFileSync(path, 'utf8'));
    for (const q of snap.questions) {
      for (const url of q.files ?? []) seen.set(url, { year, index: q.index });
      for (const alt of q.alternatives ?? []) {
        if (alt.file) seen.set(alt.file, { year, index: q.index });
      }
    }
  }
  return seen;
}

function keyFor(url) {
  const path = new URL(url).pathname.replace(/^\/+/, '');
  return path;
}

async function download(url, dest) {
  for (let attempt = 1; attempt <= MAX_RETRIES; attempt++) {
    try {
      const res = await fetch(url);
      if (!res.ok) {
        if (res.status === 404) return { status: 'missing', bytes: 0 };
        throw new Error(`HTTP ${res.status}`);
      }
      const buf = Buffer.from(await res.arrayBuffer());
      if (buf.length === 0) throw new Error('empty body');
      mkdirSync(dirname(dest), { recursive: true });
      writeFileSync(dest, buf);
      return { status: 'ok', bytes: buf.length };
    } catch (err) {
      if (attempt === MAX_RETRIES) return { status: 'failed', bytes: 0, error: err.message };
      await sleep(1000 * attempt);
    }
  }
  return { status: 'failed', bytes: 0 };
}

const urls = collectUrls();
console.log(`found ${urls.size} distinct image URLs across snapshots`);
console.log(`output: ${OUT_DIR}\n`);

let ok = 0, skipped = 0, missing = 0, failed = 0, bytes = 0;
let n = 0;

for (const [url] of urls) {
  n++;
  const dest = join(OUT_DIR, keyFor(url));

  if (existsSync(dest) && statSync(dest).size > 0) {
    skipped++;
    bytes += statSync(dest).size;
    continue;
  }

  const r = await download(url, dest);
  if (r.status === 'ok') { ok++; bytes += r.bytes; }
  else if (r.status === 'missing') { missing++; console.log(`  404  ${url}`); }
  else { failed++; console.log(`  FAIL ${url}  (${r.error})`); }

  if (n % 100 === 0 || n === urls.size) {
    console.log(`  ${n}/${urls.size}  ok=${ok} skipped=${skipped} missing=${missing} failed=${failed}  ${(bytes / 1048576).toFixed(0)} MB`);
  }
  await sleep(MIN_INTERVAL_MS);
}

console.log('\n==== summary ====');
console.log(`downloaded : ${ok}`);
console.log(`already had: ${skipped}`);
console.log(`404 missing: ${missing}`);
console.log(`failed     : ${failed}`);
console.log(`total size : ${(bytes / 1048576).toFixed(1)} MB`);
if (failed > 0) {
  console.log('\nre-run to retry failures (already-downloaded files are skipped)');
  process.exitCode = 1;
}
