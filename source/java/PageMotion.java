// SPDX-License-Identifier: GPL-3.0-only
package com.wrakeeb.notch;

import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.transition.ChangeBounds;
import android.transition.TransitionManager;
import android.view.*;
import android.view.animation.*;
import android.widget.*;

// One timing scale for navigation, sheets, filters and segmented controls.
// A departing page is display-only. No copied screenshots of private content.
final class PageMotion {
  private final FrameLayout root;
  private final Interpolator curve;
  private final int pageMs, indicatorMs, fadeMs;
  private final float density;
  private View active, exiting;
  Strip navigation, filters, timer;

  PageMotion(FrameLayout host) {
    root = host;
    density = host.getResources().getDisplayMetrics().density;
    curve = AnimationUtils.loadInterpolator(host.getContext(), R.interpolator.notch_ease);
    pageMs = host.getResources().getInteger(R.integer.notch_page);
    indicatorMs = host.getResources().getInteger(R.integer.notch_indicator);
    fadeMs = host.getResources().getInteger(R.integer.notch_fade);
  }

  static boolean enabled() {
    return ValueAnimator.areAnimatorsEnabled();
  }

  void replace(View body, boolean animate, int bg) {
    if (exiting != null) {
      exiting.animate().cancel();
      root.endViewTransition(exiting);
      exiting = null;
    }
    View old = active;
    boolean move =
        animate
            && old != body
            && enabled()
            && root.getWidth() > 0
            && old != null
            && old.isLaidOut();
    if (old != null) old.animate().cancel();
    if (move) {
      old.clearFocus();
      old.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
      // Keep the departing display list attached until its fade finishes. Reparenting
      // the entire page into an overlay used to invalidate every child on each tap.
      root.startViewTransition(old);
      exiting = old;
    }
    if (old != null && old != body) root.removeView(old);
    body.setAlpha(1);
    body.setTranslationY(0);
    body.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
    if (body.getParent() == null) root.addView(body, new FrameLayout.LayoutParams(-1, -1));
    active = body;
    if (body.getBackground() == null) body.setBackgroundColor(bg);
    if (!move) return;
    old.animate()
        .alpha(0)
        .setDuration(fadeMs)
        .setInterpolator(curve)
        .withEndAction(
            () -> {
              if (exiting == old) {
                root.endViewTransition(old);
                exiting = null;
              }
            })
        .start();
    // The outgoing page already supplies the cross-fade. Keep the incoming
    // surface opaque so the renderer need not blend two full-screen layers.
    body.setTranslationY(density * 12);
    body.animate().translationY(0).setDuration(pageMs).setInterpolator(curve).start();
  }

  private void enter(View v, int dp, int duration) {
    v.animate().cancel();
    if (!enabled()) {
      v.setAlpha(1);
      v.setTranslationY(0);
      return;
    }
    v.setAlpha(.56f);
    v.setTranslationY(density * dp);
    v.animate().alpha(1).translationY(0).setDuration(duration).setInterpolator(curve).start();
  }

  void reveal(View v) {
    enter(v, 6, indicatorMs);
  }

  void pick(View v) {
    enter(v, 0, fadeMs);
  }

  void fold(ViewGroup v) {
    if (!enabled()) return;
    TransitionManager.endTransitions(v);
    TransitionManager.beginDelayedTransition(
        v, new ChangeBounds().setDuration(pageMs).setInterpolator(curve));
  }

  // Move only the selected background. Text, touch targets and layout stay fixed.
  final class Strip extends LinearLayout {
    final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    final RectF marker = new RectF();
    final RectF target = new RectF();
    final float radius;
    final boolean underline;
    ValueAnimator travel;
    int selectedText, idleText;

    Strip(Strip previous, int tint, int corner, boolean line) {
      super(root.getContext());
      setOrientation(HORIZONTAL);
      setGravity(Gravity.CENTER_VERTICAL);
      paint.setColor(tint);
      radius = corner * density;
      underline = line;
      if (previous != null && previous.isAttachedToWindow()) marker.set(previous.marker);
    }

    protected void onLayout(boolean changed, int l, int t, int r, int b) {
      super.onLayout(changed, l, t, r, b);
      for (int i = 0; i < getChildCount(); i++) {
        View v = getChildAt(i);
        if (!v.isSelected()) continue;
        float top = underline ? v.getBottom() - Math.round(3 * density) : v.getTop();
        if (target.left == v.getLeft()
            && target.right == v.getRight()
            && target.top == top
            && target.bottom == v.getBottom()) return;
        boolean slide =
            !marker.isEmpty()
                && enabled()
                && (marker.left != v.getLeft() || marker.right != v.getRight());
        if (travel != null) travel.cancel();
        target.set(v.getLeft(), top, v.getRight(), v.getBottom());
        if (!slide) {
          marker.set(target);
          invalidate();
          return;
        }
        float start = marker.left, end = marker.right;
        marker.top = target.top;
        marker.bottom = target.bottom;
        syncText();
        travel = ValueAnimator.ofFloat(0, 1);
        travel.setDuration(indicatorMs);
        travel.setInterpolator(curve);
        travel.addUpdateListener(
            anim -> {
              float f = (float) anim.getAnimatedValue();
              marker.left = start + (target.left - start) * f;
              marker.right = end + (target.right - end) * f;
              syncText();
              invalidate();
            });
        travel.start();
        return;
      }
    }

    // Match the label to the highlight that actually covers it during the slide.
    private void syncText() {
      if (selectedText == 0) return;
      for (int i = 0; i < getChildCount(); i++) {
        TextView label = (TextView) getChildAt(i);
        float center = (label.getLeft() + label.getRight()) * .5f;
        int color = center >= marker.left && center < marker.right ? selectedText : idleText;
        if (label.getCurrentTextColor() != color) label.setTextColor(color);
      }
    }

    protected void dispatchDraw(Canvas canvas) {
      canvas.drawRoundRect(marker, radius, radius, paint);
      super.dispatchDraw(canvas);
    }

    protected void onAttachedToWindow() {
      super.onAttachedToWindow();
      if (underline) filters = this;
      if (selectedText != 0) timer = this;
    }

    protected void onDetachedFromWindow() {
      if (travel != null) {
        travel.cancel();
        travel = null;
        marker.set(target);
        syncText();
      }
      if (filters == this) filters = null;
      if (timer == this) timer = null;
      super.onDetachedFromWindow();
    }
  }

  void destination(int color, boolean returning) {
    if (returning) {
      navigation.marker.setEmpty();
      navigation.target.setEmpty();
    }
    navigation.paint.setColor(color);
    navigation.requestLayout();
    navigation.invalidate();
  }

  LinearLayout navigation(int color, int radius) {
    return navigation = new Strip(navigation, color, radius, false);
  }

  LinearLayout filters(int color) {
    return filters = new Strip(filters, color, 2, true);
  }

  LinearLayout timer(int color, int radius, int selected, int idle) {
    timer = new Strip(timer, color, radius, false);
    timer.selectedText = selected;
    timer.idleText = idle;
    return timer;
  }
}
