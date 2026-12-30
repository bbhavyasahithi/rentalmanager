import tempfile,unittest
from pathlib import Path
from report_gate import validate

class GateTests(unittest.TestCase):
    def setUp(self):
        self.tmp=tempfile.TemporaryDirectory(); self.p=Path(self.tmp.name)/'report.xml'
    def tearDown(self): self.tmp.cleanup()
    def v(self,txt,required=('fixture.Class#works',)):
        self.p.write_text(txt)
        return validate([self.p],required)
    def test_nonempty(self):
        self.assertEqual(self.v('<testsuite tests="1"><testcase classname="fixture.Class" name="works"/></testsuite>'),1)
    def test_zero(self):
        with self.assertRaises(ValueError): self.v('<testsuite tests="0"/>')
    def test_failure(self):
        with self.assertRaises(ValueError): self.v('<testsuite tests="1"><testcase classname="fixture.Class" name="works"><failure/></testcase></testsuite>')
    def test_skipped(self):
        with self.assertRaises(ValueError): self.v('<testsuite tests="1"><testcase classname="fixture.Class" name="works"><skipped/></testcase></testsuite>')
    def test_error(self):
        with self.assertRaises(ValueError): self.v('<testsuite tests="1"><testcase classname="fixture.Class" name="works"><error/></testcase></testsuite>')
    def test_missing_identity(self):
        with self.assertRaises(ValueError): self.v('<testsuite tests="1"><testcase classname="fixture.Class" name="other"/></testsuite>')
    def test_missing_class(self):
        with self.assertRaises(ValueError): self.v('<testsuite tests="1"><testcase name="works"/></testsuite>')
    def test_duplicate(self):
        with self.assertRaises(ValueError): self.v('<testsuite tests="2"><testcase classname="fixture.Class" name="works"/><testcase classname="fixture.Class" name="works"/></testsuite>')
    def test_count_mismatch(self):
        with self.assertRaises(ValueError): self.v('<testsuite tests="2"><testcase classname="fixture.Class" name="works"/></testsuite>')
    def test_missing_required(self):
        with self.assertRaises(ValueError): self.v('<testsuite tests="1"><testcase classname="fixture.Class" name="works"/></testsuite>',())
    def test_missing_file(self):
        with self.assertRaises(FileNotFoundError): validate([self.p],['fixture.Class#works'])
    def test_malformed(self):
        import xml.etree.ElementTree as ET
        with self.assertRaises(ET.ParseError): self.v('<testsuite>')
    def test_wrong_root(self):
        with self.assertRaises(ValueError): self.v('<other><testcase classname="fixture.Class" name="works"/></other>')
    def test_root_aggregate_mismatch(self):
        with self.assertRaises(ValueError): self.v('<testsuites tests="2"><testsuite tests="1"><testcase classname="fixture.Class" name="works"/></testsuite></testsuites>')
    def test_aggregate_failure(self):
        with self.assertRaises(ValueError): self.v('<testsuites failures="1"><testsuite tests="1"><testcase classname="fixture.Class" name="works"/></testsuite></testsuites>')
    def test_notrun_status(self):
        with self.assertRaises(ValueError): self.v('<testsuite tests="1"><testcase classname="fixture.Class" name="works" status="notrun"/></testsuite>')
    def test_disabled_count(self):
        with self.assertRaises(ValueError): self.v('<testsuite tests="1" disabled="1"><testcase classname="fixture.Class" name="works"/></testsuite>')
