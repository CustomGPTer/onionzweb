// SPDX-License-Identifier: GPL-3.0-only
// OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
// Forks must keep the torusapps.com credit. See NOTICE.
package com.onionzweb.app;
import android.content.Context;import android.graphics.*;import android.graphics.drawable.Icon;
/** Status-bar icon: the onion outline in white on a clear background, so Android can tint it (the app icon is a solid square). */
final class NotifyIcon {
 private static Icon icon;
 static synchronized Icon get(Context c){if(icon!=null)return icon;int px=Math.max(48,Math.round(24*c.getResources().getDisplayMetrics().density));
  Bitmap b=Bitmap.createBitmap(px,px,Bitmap.Config.ARGB_8888);Canvas k=new Canvas(b);float s=px/62f;k.translate((px-48*s)/2f,(px-56*s)/2f);k.scale(s,s);
  Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setColor(Color.WHITE);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3.4f);p.setStrokeJoin(Paint.Join.ROUND);p.setStrokeCap(Paint.Cap.ROUND);
  Path a=new Path();a.moveTo(24,3);a.cubicTo(23,15,4,19,4,35);a.arcTo(new RectF(4,15,44,55),180,-180,false);a.cubicTo(44,19,25,15,24,3);a.close();
  Path m=new Path();m.moveTo(24,17);m.cubicTo(21,25,13,27,13,36);m.arcTo(new RectF(13,25,35,47),180,-180,false);m.cubicTo(35,27,27,25,24,17);m.close();
  Path i=new Path();i.moveTo(24,29);i.cubicTo(22,33,20,34,20,38);i.arcTo(new RectF(20,34,28,42),180,-180,false);i.cubicTo(28,34,26,33,24,29);i.close();
  k.drawPath(a,p);k.drawPath(m,p);k.drawPath(i,p);icon=Icon.createWithBitmap(b);return icon;}
}
