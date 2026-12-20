// SPDX-License-Identifier: GPL-3.0-only
// OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
// Forks must keep the torusapps.com credit. See NOTICE.
package com.onionzweb.app;
import android.app.Activity;
import org.mozilla.geckoview.*;
/** Text selection without Android "process text" actions (Translate, Search…), which hand page text to apps outside Tor. */
final class SafeSelection extends BasicSelectionActionDelegate {
 SafeSelection(Activity a){super(a);enableExternalActions(false);}
 static boolean permitted(String id){
  return GeckoSession.SelectionActionDelegate.ACTION_COPY.equals(id)||GeckoSession.SelectionActionDelegate.ACTION_SELECT_ALL.equals(id)
   ||GeckoSession.SelectionActionDelegate.ACTION_CUT.equals(id)||GeckoSession.SelectionActionDelegate.ACTION_PASTE.equals(id)
   ||GeckoSession.SelectionActionDelegate.ACTION_PASTE_AS_PLAIN_TEXT.equals(id)||GeckoSession.SelectionActionDelegate.ACTION_UNSELECT.equals(id)
   ||GeckoSession.SelectionActionDelegate.ACTION_COLLAPSE_TO_START.equals(id)||GeckoSession.SelectionActionDelegate.ACTION_COLLAPSE_TO_END.equals(id)
   ||GeckoSession.SelectionActionDelegate.ACTION_HIDE.equals(id);
 }
 @Override public boolean isActionAvailable(String id){return permitted(id)&&super.isActionAvailable(id);}
 @Override public boolean areExternalActionsEnabled(){return false;}
 /** Pages may not read the clipboard. */
 @Override public GeckoResult onShowClipboardPermissionRequest(GeckoSession session,GeckoSession.SelectionActionDelegate.ClipboardPermission permission){return GeckoResult.fromValue(AllowOrDeny.DENY);}
}
