# SPDX-License-Identifier: GPL-3.0-only
# OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
# Forks must keep the torusapps.com credit. See NOTICE.
from pathlib import Path
import tempfile,zipfile,sys,unittest
r=Path(__file__).resolve().parents[1];sys.path.insert(0,str(r))
from scripts.apk_packaging import check_resource_table

class ResourcePackaging(unittest.TestCase):
 def test_original_delivered_apk_is_rejected(self):
  old=r/'OnionzWeb_0_1_0_dev1_arm64.apk'
  if not old.exists():self.skipTest('Historical failing APK not bundled in corrected recovery')
  with self.assertRaisesRegex(ValueError,'uncompressed'):check_resource_table(old)
 def test_original_tor_input_passes(self):check_resource_table(r/'vendor/tor-browser-arm64.apk')
 def test_stored_aligned_resource_passes(self):
  with tempfile.TemporaryDirectory() as t:
   p=Path(t)/'ok.apk'
   with zipfile.ZipFile(p,'w') as z:z.writestr('resources.arsc',b'example',compress_type=zipfile.ZIP_STORED)
   self.assertEqual(check_resource_table(p)['data_offset']%4,0)
 def test_compressed_aligned_resource_is_rejected(self):
  with tempfile.TemporaryDirectory() as t:
   p=Path(t)/'compressed.apk'
   with zipfile.ZipFile(p,'w') as z:z.writestr('resources.arsc',b'example',compress_type=zipfile.ZIP_DEFLATED)
   with self.assertRaisesRegex(ValueError,'uncompressed'):check_resource_table(p)
 def test_uncompressed_misaligned_resource_is_rejected(self):
  with tempfile.TemporaryDirectory() as t:
   p=Path(t)/'misaligned.apk'
   with zipfile.ZipFile(p,'w') as z:
    z.writestr('pad',b'x',compress_type=zipfile.ZIP_STORED)
    z.writestr('resources.arsc',b'example',compress_type=zipfile.ZIP_STORED)
   with self.assertRaisesRegex(ValueError,'4-byte'):check_resource_table(p)
 def test_missing_resource_is_rejected(self):
  with tempfile.TemporaryDirectory() as t:
   p=Path(t)/'missing.apk'
   with zipfile.ZipFile(p,'w') as z:z.writestr('not-a-resource',b'x')
   with self.assertRaisesRegex(ValueError,'exactly one'):check_resource_table(p)
 def test_old_browser_dex_format_regression_is_detected(self):
  old=r/'OnionzWeb_0_1_0_dev1_arm64.apk'
  if not old.exists():self.skipTest('Historical failing APK not bundled in corrected recovery')
  with zipfile.ZipFile(old) as a,zipfile.ZipFile(r/'vendor/tor-browser-arm64.apk') as b:
   self.assertNotEqual(a.read('classes.dex')[:8],b.read('classes.dex')[:8])
 def test_new_browser_dex_formats_match_input(self):
  p=r/'OnionzWeb_0_1_0_dev11_arm64.apk'
  if not p.exists():self.skipTest('Build corrected APK first')
  with zipfile.ZipFile(p) as a,zipfile.ZipFile(r/'vendor/tor-browser-arm64.apk') as b:
   for name in ['classes.dex','classes2.dex','classes3.dex']:self.assertEqual(a.read(name)[:8],b.read(name)[:8])
 def test_new_signed_apk_passes(self):
  p=r/'OnionzWeb_0_1_0_dev11_arm64.apk'
  if not p.exists():self.skipTest('Build corrected APK first')
  check_resource_table(p)

unittest.main(verbosity=2)
