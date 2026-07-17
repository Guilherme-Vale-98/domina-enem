import { readFileSync, writeFileSync } from 'node:fs';
import { dirname, join, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';
import { PDFParse } from 'pdf-parse';

const ROOT = resolve(dirname(fileURLToPath(import.meta.url)), '..');
const PDF = process.env.MATRIZ_PDF ?? resolve(ROOT, '..', 'docs', 'matriz_referencia.pdf');
const OUT = process.env.MATRIZ_JSON ?? join(ROOT, 'data', 'matriz.json');

const AREA_SLUG = {
  'Linguagens, Códigos e suas Tecnologias': 'linguagens',
  'Ciências Humanas e suas Tecnologias': 'ciencias-humanas',
  'Ciências da Natureza e suas Tecnologias': 'ciencias-natureza',
  'Matemática e suas Tecnologias': 'matematica',
};

const buf = readFileSync(PDF);
const parser = new PDFParse({ data: new Uint8Array(buf) });
const { text } = await parser.getText();

const source = text.split(/\nANEXO\r?\n/)[0];

const flat = source
  .replace(/-- \d+ of \d+ --/g, '\n')
  .split('\n')
  .map((l) => l.trim())
  .filter(Boolean)
  .reduce((acc, line) => (/[\p{L}]-$/u.test(acc) ? acc + line : acc ? acc + ' ' + line : line), '')
  .replace(/\s+/g, ' ');

const areas = [];
const areaRe = /Matriz de Referência de ([^]+?)(?=Matriz de Referência de |$)/g;
for (const m of flat.matchAll(areaRe)) {
  const body = m[1];
  const label = Object.keys(AREA_SLUG).find((k) => body.startsWith(k));
  if (!label) continue;
  const value = AREA_SLUG[label];

  const competencias = [];
  const compRe = /Competência de área (\d+)\s*[-–]\s*([^]+?)(?=Competência de área \d+|Matriz de Referência de |$)/g;
  for (const c of body.matchAll(compRe)) {
    const number = Number(c[1]);
    const cbody = c[2];
    const habilidades = [];
    const habRe = /H(\d+)\s*[-–]\s*([^]+?)(?=H\d+\s*[-–]|Competência de área \d+|$)/g;
    for (const h of cbody.matchAll(habRe)) {
      habilidades.push({ number: Number(h[1]), description: h[2].trim().replace(/\s+/g, ' ') });
    }
    const description = cbody.split(/H\d+\s*[-–]/)[0].trim().replace(/\s+/g, ' ');
    competencias.push({ number, description, habilidades });
  }
  areas.push({ value, label, competencias });
}

writeFileSync(OUT, JSON.stringify({ areas }, null, 2) + '\n');

const comps = areas.reduce((n, a) => n + a.competencias.length, 0);
const habs = areas.reduce((n, a) => n + a.competencias.reduce((m, c) => m + c.habilidades.length, 0), 0);
console.log(`areas: ${areas.length}`);
for (const a of areas) {
  const h = a.competencias.reduce((n, c) => n + c.habilidades.length, 0);
  const nums = a.competencias.flatMap((c) => c.habilidades.map((x) => x.number)).sort((x, y) => x - y);
  const missing = [];
  for (let i = 1; i <= 30; i++) if (!nums.includes(i)) missing.push(i);
  console.log(`  ${a.value.padEnd(18)} competencias=${String(a.competencias.length).padStart(2)} habilidades=${String(h).padStart(3)} missing H: ${missing.length ? missing.join(',') : 'none'}`);
}
console.log(`total competencias: ${comps} (expected 30)`);
console.log(`total habilidades:  ${habs} (expected ~120)`);
console.log(`written: ${OUT}`);
