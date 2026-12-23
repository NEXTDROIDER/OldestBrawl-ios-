'use strict';

// Runs inside the embedded Boa engine. Rust supplies CSV contents as inputText.

function normalizeHeader(value, index) {
  const header = value.trim();
  return header || 'column_' + (index + 1);
}

function parseCsv(source) {
  source = source.replace(/^\uFEFF/, '');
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
  if (!rows.length) return [];

  const headers = rows.shift().map(normalizeHeader);
  const seen = new Set();
  for (const header of headers) {
    if (seen.has(header)) throw new Error('Duplicate CSV header: ' + header);
    seen.add(header);
  }

  return rows.map((cells, index) => {
    if (cells.length > headers.length)
      throw new Error('Row ' + (index + 2) + ' has more fields than the header');
    const record = {};
    headers.forEach((header, i) => { record[header] = cells[i] ?? ''; });
    return record;
  });
}

JSON.stringify(parseCsv(globalThis.inputText));
