"""Copy the reviewed workshop source and APK into the requested GitHub checkout."""
from pathlib import Path
import shutil

root = Path(__file__).resolve().parent.parent
target = root / 'publish' / 'Advancced-XR-Workshop'
assert (target / '.git').is_dir(), 'Clone the destination repository first'
excluded = {
    'node_modules', '.git', '.gradle', 'build', 'dist', '__pycache__', '.idea',
    '.agents', '.github', '.vscode', 'docs', 'plan', 'LEARNINGS.md', 'CHANGELOG.md', 'skills-lock.json',
}
files = [root / 'README.md', root / '.gitignore']
for name in ('Assets', 'android', 'solar-system', 'webots', 'scripts', 'delivery', 'media'):
    stack = [root / name]
    while stack:
        current = stack.pop()
        for item in current.iterdir():
            if item.name in excluded or item.name.startswith('.env'):
                continue
            if item.is_dir():
                stack.append(item)
            elif item.is_file() and not (
                item.name.endswith(('.log', '.keystore', '.jks', '.tsbuildinfo', '.wbproj', '.zip'))
                or item.name in {'local.properties', '.solar-smoke.wbt'}
            ):
                files.append(item)
for source in files:
    destination = target / source.relative_to(root)
    destination.parent.mkdir(parents=True, exist_ok=True)
    shutil.copy2(source, destination)
print(f'Prepared {len(files)} files for {target.name}.')
