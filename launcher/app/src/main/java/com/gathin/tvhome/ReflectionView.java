package com.gathin.tvhome;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;

import androidx.recyclerview.widget.RecyclerView;

/**
 * dock_reflection: the dock tiles mirrored just below their bottom edge and faded out, like a glossy shelf.
 * It re-draws the tiles' own views flipped (no copies), and only for a short while after something moves
 * (touch()), so it costs nothing while Home is still.
 */
final class ReflectionView extends View {
    private final RecyclerView grid;
    private final ViewGroup root;
    private final float density;
    private final Paint mask = new Paint();
    private final Rect cr = new Rect(), win = new Rect();
    private long until;
    private float shaderTop = Float.NaN, shaderHeight = Float.NaN;

    ReflectionView(Context context, ViewGroup root, RecyclerView grid, float density) {
        super(context);
        this.root = root;
        this.grid = grid;
        this.density = density;
        mask.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
        setClickable(false);
        setFocusable(false);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    /** Something on the dock moved or changed: redraw for the next 700 ms (the focus and scroll animations). */
    void touch() {
        until = SystemClock.uptimeMillis() + 700;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas c) {
        float h = Math.min(30 * density, getHeight());
        Rect clip = grid.getClipBounds();
        win.set(clip != null ? clip : new Rect(0, 0, grid.getWidth(), grid.getHeight()));
        root.offsetDescendantRectToMyCoords(grid, win);
        int layer = -1;
        for (int i = 0; i < grid.getChildCount(); i++) {
            View child = grid.getChildAt(i);
            RecyclerView.ViewHolder vh = grid.getChildViewHolder(child);
            View card = vh instanceof AppAdapter.Holder ? ((AppAdapter.Holder) vh).card : null;
            if (card == null || card.getWidth() == 0 || card.getVisibility() != VISIBLE) continue;
            cr.set(0, 0, card.getWidth(), card.getHeight());
            root.offsetDescendantRectToMyCoords(card, cr);   // includes the focus scale and the row's offsets
            if (cr.right <= win.left || cr.left >= win.right) continue;
            float top = cr.bottom, room = Math.min(h, getHeight() - top);
            if (room <= 0) continue;
            if (layer < 0) {
                layer = c.saveLayer(0, top, getWidth(), top + room, null);
                if (top != shaderTop || room != shaderHeight) {
                    mask.setShader(new LinearGradient(0, top, 0, top + room, 0x4D000000, 0x00000000, Shader.TileMode.CLAMP));
                    shaderTop = top;
                    shaderHeight = room;
                }
            }
            c.save();
            c.clipRect(Math.max(cr.left, win.left), top, Math.min(cr.right, win.right), top + room);
            c.translate(cr.left, cr.bottom + cr.height());
            c.scale(cr.width() / (float) card.getWidth(), -cr.height() / (float) card.getHeight());
            card.draw(c);
            c.restore();
        }
        if (layer >= 0) {
            c.drawRect(0, shaderTop, getWidth(), shaderTop + shaderHeight, mask);
            c.restoreToCount(layer);
        }
        if (SystemClock.uptimeMillis() < until) postInvalidateOnAnimation();
    }
}
