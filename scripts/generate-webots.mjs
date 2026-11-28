import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { planets } from '../solar-system/src/data/planets.ts';

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const output = path.join(root, 'webots');
const radii = [6, 9.5, 13, 16.5, 22.5, 32.5, 41.5, 49];
const bodies = planets.filter(p => p.type !== 'star').map((p, index) => ({
  ...p, radius: p.relativeSize / 10, orbitRadius: radii[index],
  angle: index * Math.PI / 4, texture: p.texture.replace('/textures/', ''),
}));
fs.mkdirSync(path.join(output, 'controllers/solar_system'), { recursive: true });
fs.writeFileSync(path.join(output, 'controllers/solar_system/planets.json'), JSON.stringify(bodies, null, 2));

function rgb(hex) { return [1, 3, 5].map(i => parseInt(hex.slice(i, i + 2), 16) / 255).join(' '); }
function sphere(texture, radius, emissive = false) {
  return `Shape { appearance PBRAppearance {
    baseColorMap ImageTexture { url [ "../../solar-system/public/textures/${texture}" ] }
    roughness 0.85 metalness 0 ${emissive ? 'emissiveColor 1 0.65 0.15 emissiveIntensity 2' : ''}
  } geometry Sphere { radius ${radius} subdivision 32 ico FALSE } }`;
}
function ring(radius) {
  const points = [], faces = [], uv = [];
  for (let i = 0; i <= 128; i++) {
    const a = i * Math.PI / 64;
    for (const r of [radius * 1.15, radius * 2.2]) points.push(`${r * Math.cos(a)} ${r * Math.sin(a)} 0`);
    uv.push('0 0.5', '1 0.5');
    if (i < 128) {
      const n = i * 2;
      faces.push(`${n} ${n + 1} ${n + 3} ${n + 2} -1`, `${n + 2} ${n + 3} ${n + 1} ${n} -1`);
    }
  }
  return `Shape { appearance PBRAppearance { baseColorMap ImageTexture {
    url [ "../../Assets/Resources/Maps/Rings.png" ] } roughness 1 metalness 0 }
    geometry IndexedFaceSet { coord Coordinate { point [ ${points.join(',')} ] }
      texCoord TextureCoordinate { point [ ${uv.join(',')} ] } coordIndex [ ${faces.join(',')} ] } }`;
}
const chunks = [`#VRML_SIM R2025a utf8
WorldInfo { title "Solar System 3D - Workshop" basicTimeStep 32 coordinateSystem "ENU" }
DEF SOLAR_VIEW Viewpoint { position -90 -90 72 orientation 0.239 0.099 0.966 0.83 fieldOfView 0.85 }
Background { skyColor [ 0.001 0.002 0.008 ] }
PointLight { location 0 0 0 color 1 0.94 0.85 intensity 3 ambientIntensity 0.18 radius 200 attenuation 1 0 0 castShadows TRUE }
DirectionalLight { direction -1 -1 -1 color 0.45 0.6 1 intensity 0.5 ambientIntensity 0.12 }
DEF SUN_SPIN Pose { children [ ${sphere('sun.jpg', 3.5, true)} ] }
`];
for (const p of bodies) {
  const orbit = Array.from({ length: 193 }, (_, i) => {
    const a = i * Math.PI / 96; return `${p.orbitRadius * Math.cos(a)} ${p.orbitRadius * Math.sin(a)} 0`;
  });
  chunks.push(`Shape { appearance Appearance { material Material { emissiveColor ${rgb(p.baseColor)} transparency 0.72 } }
    geometry IndexedLineSet { coord Coordinate { point [ ${orbit.join(',')} ] } coordIndex [ ${orbit.map((_, i) => i).join(' ')} -1 ] } }
  DEF BODY_${p.id.toUpperCase()} Pose { translation ${p.orbitRadius * Math.cos(p.angle)} ${p.orbitRadius * Math.sin(p.angle)} 0
    children [ Pose { rotation 1 0 0 ${p.axialTilt * Math.PI / 180} children [
      DEF SPIN_${p.id.toUpperCase()} Pose { children [ Pose { rotation 1 0 0 1.57079632679 children [ ${sphere(p.texture, p.radius)} ] } ] }
      ${p.id === 'saturn' ? ring(p.radius) : ''}
    ] } ] }
  `);
}
// Deterministic points: same sky on every workshop machine.
let seed = 629;
const random = () => { seed = (Math.imul(seed, 1664525) + 1013904223) >>> 0; return seed / 4294967296; };
const stars = Array.from({ length: 1500 }, () => {
  const z = random() * 2 - 1, a = random() * Math.PI * 2, h = Math.sqrt(1 - z * z), r = 500;
  return `${r * h * Math.cos(a)} ${r * h * Math.sin(a)} ${r * z}`;
});
chunks.push(`Shape { appearance Appearance { material Material { emissiveColor 0.7 0.8 1 } }
  geometry PointSet { coord Coordinate { point [ ${stars.join(',')} ] } } }
Robot { name "Solar System Explorer" controller "solar_system" supervisor TRUE }
`);
const world = chunks.join('\n').split('\n').map(line => line.trimEnd()).join('\n').trimEnd() + '\n';
fs.writeFileSync(path.join(output, 'worlds/SolarSystem.wbt'), world);
console.log('Generated Webots solar system from the Android app planet catalog.');
