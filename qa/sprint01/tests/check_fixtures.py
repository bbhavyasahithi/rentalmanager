"""Verify independently stated expected values against documented math.
No application implementation imported, no product-test PASS implied.
"""
import unittest,json,calendar
from fractions import Fraction
from datetime import date,datetime
from zoneinfo import ZoneInfo
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
data=json.loads((ROOT/'contracts/rent-fixtures.json').read_text())
class FixtureChecks(unittest.TestCase):
    def test_rent(self):
        for v in data['rent']:
            with self.subTest(id=v['id'],month=v['month']):
                y,m=map(int,v['month'].split('-')); days=calendar.monthrange(y,m)[1]
                first,last=date(y,m,1),date(y,m,days); start=date.fromisoformat(v['start']); end=date.fromisoformat(v['end'])
                lo,hi=max(first,start),min(last,end); n=max(0,(hi-lo).days+1)
                self.assertEqual(n,v['eligible_days'])
                if not n:
                    self.assertIsNone(v['expected_paise']); self.assertIsNone(v['due']); continue
                amount=Fraction(v['monthly_paise']*n,days)
                whole,rest=divmod(amount.numerator,amount.denominator)
                self.assertNotEqual(2*rest,amount.denominator,'rounding tie requires owner decision')
                rounded=whole+int(2*rest>amount.denominator)
                self.assertEqual(rounded,v['expected_paise'])
                due=date(y,m,5)
                if lo>first: due=max(due,lo)
                if hi<last: due=max(due,hi)
                self.assertEqual(due.isoformat(),v['due'])
    def test_payments(self):
        for v in data['payments']:
            with self.subTest(id=v['id'],today=v['today']):
                collected=sum(v['valid_payments_paise'])
                balance=v['rent_paise']-collected
                self.assertGreaterEqual(balance,0)
                self.assertEqual(collected,v['expected_collected_paise'])
                self.assertEqual(balance,v['expected_outstanding_paise'])
                overdue=date.fromisoformat(v['today'])>date.fromisoformat(v['due'])
                status='PAID' if balance==0 else ('PARTIALLY_PAID_OVERDUE' if overdue else 'PARTIALLY_PAID') if collected else ('OVERDUE' if overdue else 'UNPAID')
                self.assertEqual(status,v['expected_status'])
                self.assertGreaterEqual(sum(v['reversed_payments_paise']),0)
    def test_dashboard(self):
        d=json.loads((ROOT/'contracts/dashboard-fixtures.json').read_text())
        props={p['id'] for p in d['properties'] if p['owner']==d['owner']}
        rooms={r['id'] for r in d['rooms'] if r['property'] in props}
        active={t['room'] for t in d['tenancies'] if t['room'] in rooms and t['start']<=d['today'] and (t['end'] is None or d['today']<=t['end'])}
        self.assertEqual(dict(properties=len(props),rooms=len(rooms),occupied=len(active),vacant=len(rooms-active)),d['expected_counts'])
        reversed_ids={r['payment'] for r in d['reversals']}
        self.assertEqual(len(reversed_ids),len(d['reversals']))
        self.assertTrue(reversed_ids <= {p['id'] for p in d['payments']})
        for v in d['expected']:
            with self.subTest(period=v['period'],property=v['property']):
                bills={r['id']:r['paise'] for r in d['rent'] if r['property'] in props and r['period']==v['period'] and (v['property'] is None or r['property']==v['property'])}
                by_bill={k:sum(p['paise'] for p in d['payments'] if p['rent']==k and p['id'] not in reversed_ids) for k in bills}
                expected=sum(bills.values()); collected=sum(by_bill.values())
                self.assertEqual((expected,collected,expected-collected),(v['expected'],v['collected'],v['outstanding']))
                self.assertEqual(sorted(k for k in bills if bills[k]>by_bill[k]),v['outstanding_record_ids'])
    def test_local_date(self):
        for v in data['timezone']:
            with self.subTest(v=v):
                self.assertEqual(datetime.fromisoformat(v['utc']).astimezone(ZoneInfo('Asia/Kolkata')).date().isoformat(),v['local_date'])
if __name__=='__main__': unittest.main(verbosity=2)
