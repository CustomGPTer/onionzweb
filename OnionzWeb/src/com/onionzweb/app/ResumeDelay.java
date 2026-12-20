// SPDX-License-Identifier: GPL-3.0-only
// OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
// Forks must keep the torusapps.com credit. See NOTICE.
package com.onionzweb.app;
import java.util.Random;
/** Random 10–30 minute wait before the crawler resumes after browsing. */
final class ResumeDelay {
 static final long MIN_MS=10*60_000L,MAX_MS=30*60_000L;
 private ResumeDelay(){}
 static long pick(Random r){return MIN_MS+(long)(r.nextDouble()*(MAX_MS-MIN_MS+1));}
}
