# SPDX-License-Identifier: GPL-3.0-only
# OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
# Forks must keep the torusapps.com credit. See NOTICE.
"""Package the pinned engine resources inside the APK, readable by isolated UIDs.
The archive bytes are unchanged; never expose browser profiles or private data.
"""
from pathlib import Path
import hashlib,lzma,zipfile
ENGINE_SHA='e937a744fae08a34ea0bd22fa69f6007affe859c51f9ff1a6ba02d1dc0394108'
OMNI_SHA='5182c02222015c8ae93cf2b5a01a13ca53ba5d8ce8f5f911963db0cd053b62e4'
def prepare(engine,destination):
 engine=Path(engine);destination=Path(destination)
 assert hashlib.sha256(engine.read_bytes()).hexdigest()==ENGINE_SHA,'Engine pin changed'
 with zipfile.ZipFile(engine) as z:
  data=lzma.decompress(z.read('assets/omni.ja.xz'))
  assert z.read('assets/omni.ja.sha256').decode().strip()==OMNI_SHA
 assert len(data)==34686323 and hashlib.sha256(data).hexdigest()==OMNI_SHA,'Engine resources changed'
 destination.write_bytes(data)
 return destination
