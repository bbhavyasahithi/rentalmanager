"""Reconcile inventory without claiming runtime outcomes."""
import csv, collections, pathlib
ROOT=pathlib.Path(__file__).resolve().parents[1]
SRC=ROOT/'baseline/NESTLEDGER_TEST_INVENTORY.csv'
with SRC.open(encoding='utf-8-sig') as f: rows=list(csv.DictReader(f))
assert [r['id'] for r in rows]==[f'NL-QA-{i:03}' for i in range(1,168)]
assert all(r['execution_status']=='NOT_RUN' for r in rows)
assert len({(r['area'],r['scenario']) for r in rows})==len(rows)
# Purely presentation-driven cases deferred; mixed cases retain independent business assertions.
design={1,2,3,4,5,6,8,48,49,50,53,54,56,57,135}
mixed={7,11,12,16,24,29,30,40,42,44,51,52,55,58,69,70,71,72,73,74,75,76,77,78,128,129,130,131,132,133,134,149,150,151,152,153,154}
decision={*range(59,69),81,93,122,149,150,154}
static={43:'MainActivity.kt:94,128–135,203–208 (state scoped to PropertiesScreen)',
44:'MainActivity.kt:140–164 (hardcoded dashboard counts)',
45:'MainActivity.kt:203–208 (non-saveable data list)',
46:'MainActivity.kt:203–208; no persistence dependency or repository',
55:'MainActivity.kt:203–208 (recreation loses data)',
146:'Limited source scan only; history/APK not available',
157:'No app/src/test source; CI green step cannot prove assertions',
162:'app/build.gradle.kts release has no signingConfig; workflow publishes unsigned APK',
167:'CI #46 failed; no verified test artifact or release approval'}
for r in rows:
 i=int(r['id'][-3:]); ready=r['readiness']
 r['scope']='DESIGN_DEPENDENT' if i in design else 'MIXED' if i in mixed else 'DESIGN_INDEPENDENT'
 r['prior_execution_status']=r['execution_status']
 tags=[]
 if i in design: tags.append('DESIGN_APPROVAL')
 elif i in mixed: tags.append('DESIGN_PORTION_DEFERRED')
 if i in decision: tags.append('PRODUCT_DECISION')
 if ready=='BLOCKED_FEATURE': tags.append('MISSING_FEATURE')
 if ready=='KNOWN_GAP': tags.append('KNOWN_STATIC_GAP')
 if ready=='INFRA_REQUIRED' or i<=58: tags.append('RUNTIME_INFRASTRUCTURE')
 if i==146: tags.append('PARTIAL_STATIC_SCAN')
 if i in design:
  r['execution_status']='NOT_RUN'; reason='Design-dependent baseline test deferred to approved UI; no device execution.'
 elif i in (155,157):
  r['execution_status']='FAIL'; reason=('Existing CI run #46: emulator log identifies unavailable hardware acceleration, software emulation unsupported, boot timeout (log lines 689,752,1664).' if i==155 else 'Existing CI run #46: :app:testDebugUnitTest NO-SOURCE (log line 524), no nonempty report; mandatory unit-suite gate fails.')
 elif ready=='DECISION_REQUIRED':
  r['execution_status']='BLOCKED'; reason='Owner must approve the unresolved rule; do not invent expected behavior.'
 elif ready=='BLOCKED_FEATURE':
  r['execution_status']='BLOCKED'; reason='Required implementation/API/schema missing in snapshot.'
 elif i<=58 or ready=='INFRA_REQUIRED':
  r['execution_status']='BLOCKED'; reason='No local Android build/device tooling; CI failed and no test artifacts.'
 else: raise AssertionError(r)
 r['blocker_tags']=';'.join(tags)
 if i in decision and ready!='DECISION_REQUIRED': reason+=' Product rule also requires approval.'
 if i in static: reason+=' STATIC: '+static[i]+'.'
 r['current_evidence']=reason
 r['next_owner']='Product designer' if i in design else 'Product owner' if ready=='DECISION_REQUIRED' else 'Backend/Android engineer' if ready=='BLOCKED_FEATURE' else 'QA/CI engineer'
 r['trace_asset']='contracts/backend.md' if 69<=i<=93 or 108<=i<=111 or 120<=i<=127 or 136<=i<=154 else 'contracts/rent-fixtures.json' if 94<=i<=107 or 112<=i<=119 or 128<=i<=134 else 'contracts/decisions.md' if i in decision else 'contracts/property-room.md' if 7<=i<=58 else 'contracts/release.md' if i>=155 else 'baseline/NESTLEDGER_TEST_INVENTORY.csv'
 if i==123: r['trace_asset']+=';contracts/rent-fixtures.json'
 if 128<=i<=134: r['trace_asset']='contracts/dashboard-fixtures.json;contracts/rent.md'
 if i in {9,17,21,22,25,41,43,45}: r['trace_asset']+=';tests/android/NestLedgerIntegrityRegressionTest.kt'
# preserve original evidence field and all original columns (apart from explicitly tracked status)
with (ROOT/'inventory-reconciled.csv').open('w',newline='',encoding='utf-8-sig') as f:
 w=csv.DictWriter(f,fieldnames=list(rows[0]));w.writeheader();w.writerows(rows)
for key in ['scope','readiness','execution_status','priority']:
 print(key,dict(collections.Counter(r[key] for r in rows)))
print('P0 status',dict(collections.Counter(r['execution_status'] for r in rows if r['priority']=='P0')))
