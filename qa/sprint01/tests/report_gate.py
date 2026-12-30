"""Validate fresh JUnit reports against a reviewed required testcase identity list.
Exit nonzero for malformed, zero, failed, skipped, missing or duplicate tests.
Does NOT verify provenance, signing, or API device coverage.
"""
import argparse, sys, xml.etree.ElementTree as ET
from pathlib import Path

def validate(files, required):
    if not files or not required: raise ValueError("missing reports or required identities")
    observed=set()
    for file in files:
        root=ET.parse(file).getroot()
        if root.tag not in ('testsuites','testsuite'): raise ValueError(f'not JUnit: {file}')
        cases=list(root.iter('testcase'))
        if not cases: raise ValueError(f'zero testcases: {file}')
        for suite in [e for e in root.iter() if e.tag in ('testsuite','testsuites')]:
            # A suite containing nested suites must count descendant cases.
            nested=list(suite.iter('testcase'))
            for attr in ('failures','errors','skipped','disabled'):
                if int(suite.get(attr,'0'))!=0: raise ValueError(f'{attr}: {file}')
            if 'tests' in suite.attrib and int(suite.get('tests'))!=len(nested):
                raise ValueError(f'inconsistent test count: {file}')
        for tc in cases:
            if not tc.get('classname') or not tc.get('name'): raise ValueError('missing identity')
            identity=tc.get('classname')+'#'+tc.get('name')
            if identity in observed: raise ValueError('duplicate testcase: '+identity)
            if tc.get('status','').lower() in ('notrun','not_run','skipped','disabled','ignored','failed','error'): raise ValueError('nonexecuted or nonpassing status: '+identity)
            if any(tc.find(t) is not None for t in ('failure','error','skipped')): raise ValueError('nonpassing testcase: '+identity)
            observed.add(identity)
    missing=set(required)-observed
    if missing: raise ValueError('required tests absent: '+str(sorted(missing)))
    return len(observed)

def main():
    p=argparse.ArgumentParser()
    p.add_argument('--required',required=True,type=Path,help='newline-delimited classname#method manifest')
    p.add_argument('reports',nargs='+',type=Path)
    a=p.parse_args()
    try:
        required=[s.strip() for s in a.required.read_text().splitlines() if s.strip()]
        if len(required)!=len(set(required)): raise ValueError('duplicate required test')
        n=validate(a.reports,required)
        print(f'REPORT STRUCTURE GATE: {n} executed non-skipped identities; provenance not checked')
    except (ValueError,ET.ParseError,OSError) as e:
        print('REJECT:',e,file=sys.stderr); return 1
    return 0

if __name__=='__main__': sys.exit(main())
