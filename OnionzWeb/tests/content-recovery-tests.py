# SPDX-License-Identifier: GPL-3.0-only
# OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
# Forks must keep the torusapps.com credit. See NOTICE.
from pathlib import Path
import subprocess
r=Path(__file__).resolve().parents[1];out=r/'build/content-recovery-tests';out.mkdir(parents=True,exist_ok=True)
subprocess.run([str(r/'toolchain/jdk/bin/javac'),'-d',str(out),str(r/'src/com/onionzweb/app/BrowserTabRecovery.java'),str(r/'tests/BrowserTabRecoveryTest.java')],check=True)
subprocess.run([str(r/'toolchain/jdk/bin/java'),'-cp',str(out),'com.onionzweb.app.BrowserTabRecoveryTest'],check=True)
s=(r/'src/com/onionzweb/app/BrowserPanel.java').read_text()
assert 'public void onCrash(GeckoSession s){stopped(t,false);}' in s
assert 'public void onKill(GeckoSession s){stopped(t,true);}' in s
assert 'else if(selected!=null&&selected.recovery.usable(selected.session.isOpen()))' in s
retry=s[s.index(' void retry(Tab t,'):s.index(' void wire(Tab t)')]
assert 'BrowserPolicy.url(url)' in retry and '!engine.ready()||!showing||!foreground||!drained||!activity.unlocked' in retry
assert retry.index('t.session.open(engine.runtime)')<retry.index('load(t,target)') and 'newTab(' not in retry
assert 'Retry this tab' in s and 'Connection details' in s
d=(r/'src/com/onionzweb/app/BrowserExitDiagnostics.java').read_text()
assert 'SDK_INT<30' in d and 'Api30.read(ctx,since)' in d
assert not any(x in d for x in ['getTraceInputStream','getDescription','getProcessStateSummary','getPid','getRealUid'])
assert 'name.startsWith(prefix)' in d and 'item.getTimestamp()<since' in d and 'count==3' in d
engine=(r/'src/com/onionzweb/app/BrowserEngine.java').read_text()
assert '.isolatedProcessEnabled(true)' in engine and '.appZygoteProcessEnabled(false)' in engine
print('PASS crash/kill handlers, closed-session readiness gate, guarded explicit reopen-before-load, same-tab recovery, API-30 boundary and address-free diagnostics source contracts.')
print('PASS renderer process isolation remains enabled; no crash-loop fallback or direct browsing fallback added.')
