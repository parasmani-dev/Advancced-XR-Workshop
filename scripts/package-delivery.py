"""Create a portable source + APK handoff without caches, keys, or Git internals."""
from pathlib import Path
import hashlib
import zipfile

root = Path(__file__).resolve().parent.parent
delivery = root / 'delivery'
apk = delivery / 'Solar-System-AR.apk'
assert apk.is_file(), 'Build the APK first'
digest = hashlib.sha256(apk.read_bytes()).hexdigest()
(delivery / 'SHA256.txt').write_text(f'{digest}  Solar-System-AR.apk\n', encoding='utf8')

excluded = {'node_modules', '.git', '.gradle', 'build', 'dist', '__pycache__', '.idea', '.agents', '.github', '.vscode', 'docs', 'plan', 'LEARNINGS.md', 'CHANGELOG.md', 'skills-lock.json'}
files = [root / 'README.md', root / '.gitignore']
files.extend(item for item in (root / 'docs' / 'images').glob('*') if item.is_file())
for directory in ('android', 'solar-system', 'webots', 'Assets', 'scripts'):
    # Walk explicitly so the dependency junction is never followed.
    stack = [root / directory]
    while stack:
        current = stack.pop()
        for item in current.iterdir():
            if item.name in excluded or item.name.startswith('.env'):
                continue
            if item.is_dir():
                stack.append(item)
            elif item.is_file() and not (
                item.name.endswith(('.log', '.keystore', '.jks', '.tsbuildinfo', '.wbproj'))
                or item.name in {'local.properties', '.solar-smoke.wbt'}
            ):
                files.append(item)
files.extend(item for item in delivery.iterdir() if item.is_file() and item.suffix.lower() != '.zip')
archive = delivery / 'Solar-System-Workshop.zip'
with zipfile.ZipFile(archive, 'w', zipfile.ZIP_DEFLATED, compresslevel=6) as zipped:
    for item in sorted(set(files)):
        zipped.write(item, 'Solar-System-Workshop/' + item.relative_to(root).as_posix())
with zipfile.ZipFile(archive) as zipped:
    assert zipped.testzip() is None
    assert hashlib.sha256(zipped.read('Solar-System-Workshop/delivery/Solar-System-AR.apk')).hexdigest() == digest
print(f'Created {archive.name} ({archive.stat().st_size / 1048576:.1f} MB) with {len(files)} files.')
print(f'APK SHA-256: {digest}')
