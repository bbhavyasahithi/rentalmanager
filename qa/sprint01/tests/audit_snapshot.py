"""Reproducible read-only checks on actual supplied archive; not runtime tests."""
import hashlib,zipfile,re,json,sys,xml.etree.ElementTree as ET,csv
from pathlib import Path,PurePosixPath
ROOT=Path(__file__).resolve().parents[1]
archive=ROOT/'baseline/rentalmanager-main.zip'
want='591f64ee39945f2cb53ea3072fa372ea378580c19f420a5d759c207f80b1622a'
assert hashlib.sha256(archive.read_bytes()).hexdigest()==want
with zipfile.ZipFile(archive) as z:
    assert z.testzip() is None
    assert z.comment.decode()=='d95685740434aeea0af8e4072a25f34756e18d22'
    files={str(PurePosixPath(n).relative_to('rentalmanager-main')):z.read(n) for n in z.namelist() if not n.endswith('/')}
assert len(files)==28
def get(p):return files[p].decode('utf-8')
ma=get('app/src/main/java/com/rental/app/MainActivity.kt')
ci=get('.github/workflows/ci.yml')
release=get('.github/workflows/android-release.yml')
gradle=get('app/build.gradle.kts')
manifest=ET.fromstring(files['app/src/main/AndroidManifest.xml'])
a='{http://schemas.android.com/apk/res/android}'
print('STATIC CHECK archive hash/CRC/commit/28 files verified')
print('STATIC CHECK manifest parses; declared permissions:',[p.get(a+'name') for p in manifest.findall('uses-permission')])
smoke=get('app/src/androidTest/java/com/rental/app/RentalManagerSmokeTest.kt')
print('STATIC CHECK unit source count',sum(p.startswith('app/src/test/') for p in files),'Compose annotated methods',len(re.findall(r'@Test\s+fun ',smoke)),'Maestro files',sum(p.startswith('.maestro/') for p in files))
checks={
'NL-QA-043 state local to conditional screen': ('1 -> PropertiesScreen(' in ma and 'val properties = remember { mutableStateListOf<PropertyUiModel>() }' in ma),
'NL-QA-044 dashboard fixed property count': 'SummaryCard("Properties", "0"' in ma,
'NL-QA-045/046 ordinary remember list': 'val properties = remember {' in ma,
'NL-QA-026/027 digit filtering/truncation': 'it.filter(Char::isDigit).take(3)' in ma,
'NL-QA-129 fixed occupancy': 'Text("Vacant"' in ma,
'NL-QA-136 no migration source': not any(p.endswith('.sql') for p in files),
'NL-QA-157 no unit source': not any(p.startswith('app/src/test/') for p in files),
'NL-QA-162 unsigned release': 'unsigned.apk' in release and 'signingConfig' not in gradle,
'NL-QA-167 release lacks test commands': 'connectedDebugAndroidTest' not in release and 'testDebugUnitTest' not in release,
'CI report upload can ignore missing reports': 'if-no-files-found: ignore' in ci,
'Release dispatch input interpolated into shell': re.search(r'VERSION="\$\{\{ inputs.version \}\}"',release) is not None,
}
for name,observed in checks.items(): print('STATIC FINDING' if observed else 'STATIC SIGNAL NOT OBSERVED',name)
assert all(checks.values()),'baseline static observations drifted; review manually'
# Limited pattern scan; no raw secret values printed. Not a comprehensive scanner.
patterns=[re.compile(rb'-----BEGIN (?:[A-Z]+ )?PRIVATE KEY-----'), re.compile(rb'\b(?:sb_secret_[A-Za-z0-9_-]{12,}|ghp_[A-Za-z0-9]{30,}|github_pat_[A-Za-z0-9_]{30,}|AKIA[A-Z0-9]{16})\b'),re.compile(rb'\beyJ[A-Za-z0-9_-]{10,}\.[A-Za-z0-9_-]{10,}\.[A-Za-z0-9_-]{15,}\b')]
hits=[p for p,b in files.items() if any(q.search(b) for q in patterns)]
print('LIMITED SECRET PATTERN SCAN:',len(files),'files;',len(hits),'matching paths (manual review):',hits)
assert not hits,'potential credential patterns require review'
print('STATIC checks completed; no Android or backend tests executed.')
