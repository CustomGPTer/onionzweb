# SPDX-License-Identifier: GPL-3.0-only
# OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
# Forks must keep the torusapps.com credit. See NOTICE.
from pathlib import Path
import subprocess
r=Path(__file__).resolve().parents[1];out=r/'build/guard-startup-tests';out.mkdir(parents=True,exist_ok=True)
subprocess.run([str(r/'toolchain/jdk/bin/javac'),'-d',str(out),str(r/'src/com/onionzweb/app/GuardIdentity.java'),str(r/'tests/GuardIdentityTest.java')],check=True)
subprocess.run([str(r/'toolchain/jdk/bin/java'),'-cp',str(out),'com.onionzweb.app.GuardIdentityTest'],check=True)
subprocess.run(['node',str(r/'tests/guard-startup-test.cjs')],check=True)
