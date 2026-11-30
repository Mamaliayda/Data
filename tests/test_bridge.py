import json
import shutil
import sys
import tempfile
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / 'app/src/main/assets/python'))
import bridge

class BridgeTests(unittest.TestCase):
    def test_real_samples(self):
        for name in ('question', 'tutorial'):
            with self.subTest(name=name), tempfile.TemporaryDirectory() as tmp:
                path = Path(tmp) / (name + '.rpyc')
                shutil.copy(ROOT / 'tests/fixtures' / path.name, path)
                result = json.loads(bridge.convert(str(path)))
                self.assertTrue(result['ok'], result)
                text = Path(result['output']).read_text()
                self.assertIn('label ', text)
                self.assertGreater(len(text), 100)

    def test_corrupt_and_missing(self):
        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp) / 'corrupt.rpyc'
            path.write_bytes(b'not a pickle')
            result = json.loads(bridge.convert(str(path)))
            self.assertFalse(result['ok'])
            self.assertTrue(result['error'])
            self.assertFalse(path.with_suffix('.rpy').exists())
            path.unlink()
            self.assertFalse(json.loads(bridge.convert(str(path)))['ok'])

    def test_android_missing_semaphores_falls_back(self):
        import subprocess
        code = """
import sys, json
from unittest.mock import patch
sys.path.insert(0, sys.argv[1])
with patch('multiprocessing.Lock', side_effect=OSError('sem_open unavailable')):
    import bridge
    result = json.loads(bridge.convert(sys.argv[2]))
    assert not result['ok']
    assert 'FileNotFoundError' in result['error']
"""
        subprocess.run([sys.executable, '-c', code,
                        str(ROOT / 'app/src/main/assets/python'),
                        '/nonexistent/broken.rpyc'], check=True, capture_output=True)

    def test_harder_corrupt(self):
        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp) / 'bad.rpyc'
            path.write_bytes(b'RENPY RPC2' + bytes(50))
            self.assertFalse(json.loads(bridge.convert(str(path), True))['ok'])

if __name__ == '__main__': unittest.main()
