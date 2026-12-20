// SPDX-License-Identifier: GPL-3.0-only
// OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
// Forks must keep the torusapps.com credit. See NOTICE.
package com.onionzweb.app;
import android.content.Context;
import android.view.inputmethod.*;
import android.webkit.WebView;
/** Local search UI. Tells the keyboard not to learn or sync what is typed (searches, onion addresses). */
final class PrivateWebView extends WebView {
 PrivateWebView(Context c){super(c);}
 @Override public InputConnection onCreateInputConnection(EditorInfo out){InputConnection c=super.onCreateInputConnection(out);if(out!=null)out.imeOptions|=EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING;return c;}
}
