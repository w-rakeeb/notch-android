// SPDX-License-Identifier: GPL-3.0-only
package com.wrakeeb.notch;

import android.animation.ValueAnimator;
import android.view.*;
import android.view.animation.PathInterpolator;
import android.widget.FrameLayout;

// The full destination, including its title, moves as one opaque surface.
// Only the newest page is interactive. Never cache a bitmap of a user's notes.
final class PageMotion {
  private final FrameLayout root;
  private View active, exiting;
  private int last = -1;
  private boolean nested;
  private static final PathInterpolator ENTER = new PathInterpolator(.30f, .04f, .12f, 1f);
  private static final PathInterpolator EXIT = new PathInterpolator(.34f, .02f, .24f, 1f);

  PageMotion(FrameLayout host) {
    root = host;
  }

  void replace(View next, View content, int tab, boolean folder, boolean animate, int bg) {
    if (exiting != null) {
      exiting.animate().cancel();
      root.getOverlay().remove(exiting);
      exiting = null;
    }
    boolean entering = (tab == 3 || tab == 4 || folder) && ((last != tab) || folder != nested);
    boolean leaving = (last == 3 || last == 4 || nested) && ((last != tab) || folder != nested);
    boolean motion =
        animate && ValueAnimator.areAnimatorsEnabled() && root.getWidth() > 0 && active != null;
    View old = active;
    active = next;
    last = tab;
    nested = folder;
    for (int i = root.getChildCount() - 1; i >= 0; i--) {
      View v = root.getChildAt(i);
      v.animate().cancel();
      if (v != old || !motion || !(entering || leaving)) root.removeView(v);
    }
    next.setBackgroundColor(bg);
    root.addView(next, new FrameLayout.LayoutParams(-1, -1));
    if (!motion) return;
    if (!(entering || leaving)) {
      content.setTranslationY(next.getResources().getDisplayMetrics().density * 16);
      content.setAlpha(.71f);
      content.animate().translationY(0).alpha(1).setDuration(390).setInterpolator(ENTER).start();
      return;
    }
    old.clearFocus();
    old.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
    float distance =
        (root.getWidth() - root.getPaddingLeft() - root.getPaddingRight())
            * (root.getLayoutDirection() == View.LAYOUT_DIRECTION_RTL ? -1 : 1);
    long duration = entering ? 495 : 405;
    PathInterpolator curve = entering ? ENTER : EXIT;
    if (entering) {
      View guard = new View(root.getContext());
      guard.setClickable(true);
      guard.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
      root.addView(guard, root.indexOfChild(next), new FrameLayout.LayoutParams(-1, -1));
      next.setTranslationX(distance);
      old.animate()
          .translationX(-distance * .23f)
          .alpha(.54f)
          .setDuration(duration)
          .setInterpolator(curve)
          .withLayer()
          .withEndAction(
              () -> {
                root.removeView(old);
                root.removeView(guard);
              })
          .start();
    } else {
      exiting = old;
      root.getOverlay().add(old);
      next.setTranslationX(-distance * .23f);
      next.setAlpha(.54f);
      old.animate()
          .translationX(distance)
          .alpha(1f)
          .setDuration(duration)
          .setInterpolator(curve)
          .withLayer()
          .withEndAction(
              () -> {
                root.getOverlay().remove(old);
                if (exiting == old) exiting = null;
              })
          .start();
    }
    next.animate()
        .translationX(0)
        .alpha(1f)
        .setDuration(duration)
        .setInterpolator(curve)
        .withLayer()
        .start();
  }
}
