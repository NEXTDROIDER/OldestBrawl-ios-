'use strict';

// Small pure-JavaScript protocol utility. Input is supplied by Rust.
const hex = globalThis.inputText.trim();
if ((hex.length & 1) !== 0) throw new Error('odd-length hex payload');
if (!/^[0-9a-fA-F]*$/.test(hex)) throw new Error('invalid hexadecimal payload');
JSON.stringify(Array.from({ length: hex.length / 2 }, (_, i) =>
  Number.parseInt(hex.slice(i * 2, i * 2 + 2), 16)
));
