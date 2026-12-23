#!/usr/bin/env node
'use strict';

// Offline CSV adapter. It is deliberately not part of the live game-server path.
const fs = require('node:fs');

function parseCsv(source) {
  const rows = [];
  let row = [], field = '', quoted = false;
  for (let i = 0; i < source.length; i++) {
    const ch = source[i];
    if (quoted) {
      if (ch === '"') {
        if (source[i + 1] === '"') { field += '"'; i++; }
        else quoted = false;
      } else field += ch;
      continue;
    }
    if (ch === '"' && field.length === 0) quoted = true;
    else if (ch === ',') { row.push(field); field = ''; }
    else if (ch === '\n' || ch === '\r') {
      if (ch === '\r' && source[i + 1] === '\n') i++;
      row.push(field); field = '';
      if (!(row.length === 1 && row[0] === '' && rows.length === 0)) rows.push(row);
      row = [];
    } else field += ch;
  }
  if (quoted) throw new Error('CSV contains an unterminated quoted field');
  if (field.length || row.length) { row.push(field); rows.push(row); }
  return rows;
}

function main() {
  const file = process.argv[2];
  if (!file) throw new Error('Usage: node scripts/csv.js <input.csv>');
  const source = fs.readFileSync(file, 'utf8').replace(/^\uFEFF/, '');
  const rows = parseCsv(source);
  if (!rows.length) return process.stdout.write('[]');

  const headers = rows.shift().map((v, i) => v.trim() || 'column_' + (i + 1));
  const seen = new Set();
  for (const header of headers) {
    if (seen.has(header)) throw new Error('Duplicate CSV header: ' + header);
    seen.add(header);
  }
  const records = rows.map((cells, index) => {
    if (cells.length > headers.length)
      throw new Error('Row ' + (index + 2) + ' has more fields than the header');
    const record = {};
    headers.forEach((header, i) => { record[header] = cells[i] ?? ''; });
    return record;
  });
  process.stdout.write(JSON.stringify(records));
}
try { main(); }
catch (error) {
  process.stderr.write(String(error.message || error) + '\n');
  process.exitCode = 1;
}
