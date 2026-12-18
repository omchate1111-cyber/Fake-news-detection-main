// Synthetic Bluetooth packets only: exercises the parser actually used by app.js.
const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');
const assert = require('node:assert/strict');
const app = fs.readFileSync(path.join(__dirname, '../healthai-frontend/app.js'), 'utf8');
const source = app.match(/function decodeHeartRate\(view\)\{[\s\S]*?\n  \}/);
assert.ok(source, 'Heart rate decoder exists');
const decode = vm.runInNewContext('(' + source[0] + ')');
const view = (...bytes) => new DataView(Uint8Array.from(bytes).buffer);
assert.equal(decode(view(0, 72)), 72);
assert.equal(decode(view(1, 44, 1)), 300);
assert.equal(decode(view(6, 80)), 80);
assert.equal(decode(view(4, 80)), null);
assert.equal(decode(view(1, 44)), null);
assert.equal(decode(view(0, 0)), null);
assert.equal(decode(view(0)), null);
assert.equal(decode(null), null);
console.log('PASS: 8 synthetic heart-rate packet parser cases.');
