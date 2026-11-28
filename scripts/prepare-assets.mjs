import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const project = path.join(root, 'solar-system');
const notices = [
  'SOLAR SYSTEM AR — WORKSHOP EDITION',
  'Workshop edition designed by Parasmani Kushwaha',
  'Original project: Sanghel González — https://github.com/Sanghel/solar-system-3d',
  'Upstream revision: 3a0ff792dd7d874a67315467251eaae1fbde3693',
  'The original visualization and visual design are adapted under the MIT license.',
  fs.readFileSync(path.join(project, 'LICENSE'), 'utf8'),
  fs.readFileSync(path.join(project, 'public/textures/README.md'), 'utf8'),
  'Nebula images: distributed with the upstream project, depicting NASA/ESA/CSA astronomical imagery. Retained unchanged.',
  'Changes: workshop branding, offline Android container, mobile panel framing, Back navigation, bundled license files, removal of web analytics, corrected Mercury diameter, educational motion labels, and native ARCore camera placement.',
  'Scale and speeds are illustrative. The Android app includes camera AR and an offline 3D explorer. This is not an ephemeris.',
  'Mercury diameter reference: https://science.nasa.gov/mercury/facts/',
  'Android camera AR: Google ARCore SDK 1.53.0, governed by the ARCore Additional Terms of Service: https://developers.google.com/ar/develop/terms',
  'AR service privacy information: https://policies.google.com/privacy',
  'DEPENDENCY LICENSES',
];

const modules = path.join(project, 'node_modules');
const packages = [];
for (const entry of fs.readdirSync(modules, { withFileTypes: true })) {
  if (!entry.isDirectory() || entry.name.startsWith('.')) continue;
  if (entry.name.startsWith('@')) {
    for (const child of fs.readdirSync(path.join(modules, entry.name), { withFileTypes: true })) {
      if (child.isDirectory()) packages.push(path.join(modules, entry.name, child.name));
    }
  } else packages.push(path.join(modules, entry.name));
}
for (const directory of packages.sort()) {
  const metaPath = path.join(directory, 'package.json');
  if (!fs.existsSync(metaPath)) continue;
  const meta = JSON.parse(fs.readFileSync(metaPath, 'utf8'));
  for (const file of fs.readdirSync(directory).filter(name => /^(licen[cs]e|copying|notice)(\.|$)/i.test(name))) {
    if (!fs.statSync(path.join(directory, file)).isFile()) continue;
    notices.push(`\n--- ${meta.name} ${meta.version} / ${file} ---\n`, fs.readFileSync(path.join(directory, file), 'utf8'));
  }
}
fs.writeFileSync(path.join(project, 'public/THIRD_PARTY_NOTICES.txt'), notices.join('\n\n'));
fs.copyFileSync(path.join(project, 'LICENSE'), path.join(project, 'public/LICENSE.txt'));
console.log('Prepared offline license notices.');
