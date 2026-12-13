package com.gathin.tvhome;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

/** Draws the tvOS style lighter band behind the first (dock) row and adds a gap below it. */
public class DockDecoration extends RecyclerView.ItemDecoration {

    private final int dockSize;
    private final float density;
    private final Paint band = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint edge = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();

    /** Extra band below the tiles for their names (always_show_names), in px. */
    private final float namesRoom;
    /** Light glass like the top bar's pills (config.xml dock_glass): a white tint that fades downwards. */
    private final boolean lightGlass;
    /** Padding all round the tiles equal to the gap between them (config.xml dock_even_padding). */
    private final boolean evenPadding;
    /** The band's top and bottom the glass gradient was made for; it is remade when they move. */
    private float shaderTop = Float.NaN, shaderBottom = Float.NaN;
    /** Draw the band and its edge (config.xml dock_band); false leaves the tiles floating on the wallpaper. */
    private final boolean bandVisible;
    /** single_row: the tiles after the dock share its row, so they take the same offsets to stay level with it. */
    private final boolean singleRow;
    /** single_row with fewer tiles than columns: the first tile's offset that centres the row, in px (see setCenterShift). */
    private int centerShift;
    private boolean centerRtl;
    /** Leading room the first tile still needs so the band's left padding equals its top padding (px); set while drawing. */
    private int neededLeading;
    /** The padding the band used on its last draw (dock_even_padding), px. */
    private float lastEven;
    private float lastRadius;
    float bandRadius() { return lastRadius; }
    /** Told where the band is (grid coordinates) when it moves, so the caption and buttons above it can follow. */
    interface BandListener { void onBand(float left, float top, float right, float bottom, float padding); }
    private BandListener bandListener;
    private float bandL, bandT, bandR, bandB;
    void setBandListener(BandListener l) { bandListener = l; }
    private float paddingCap = Float.MAX_VALUE;
    void setPaddingCapPx(float px) { paddingCap = px > 0 ? px : Float.MAX_VALUE; }
    /** dock_visible: the row sits in a window; the band stops at its edges and its padding sizes from the full width. */
    private int windowPad;
    void setWindowPad(int px) { windowPad = px; }
    private Runnable onLeadingChanged;
    void setOnLeadingChanged(Runnable r) { onLeadingChanged = r; }
    /** The leading offset the row needs beyond the centring, for the band's left padding to match its top padding. */
    int neededLeading() { return neededLeading; }
    /** dock_band_all: in a single row, the band runs behind every app instead of the dock apps only. */
    private final boolean bandAll;

    /**
     * @param translucent the cinematic shelf's band: the artwork and the glow show through it.
     * @param names       the dock tiles show their names, so the band reaches down over them.
     * @param opacity     the plain band's opacity in percent (dock_opacity), so a wallpaper can show through it.
     * @param lightGlass  a light frosted band like the pills, for a sky or wallpaper behind it.
     * @param evenPadding the band's padding is the gap between the tiles on all four sides (dock_even_padding).
     * @param bandVisible false skips the band and its edge, so the tiles float on the wallpaper (dock_band).
     * @param singleRow   every app sits in the dock's row (single_row); the band covers the dock apps only, unless bandAll.
     * @param bandAll     with singleRow, the band runs behind every app in the row (dock_band_all).
     */
    DockDecoration(int dockSize, float density, boolean translucent, boolean names, int opacity, boolean lightGlass,
                   boolean evenPadding, boolean bandVisible, boolean singleRow, boolean bandAll) {
        this.dockSize = dockSize;
        this.singleRow = singleRow;
        this.bandAll = singleRow && bandAll;
        this.density = density;
        this.namesRoom = names ? 22 * density : 0;
        this.lightGlass = lightGlass;
        this.evenPadding = evenPadding;
        this.bandVisible = bandVisible;
        band.setColor(translucent ? 0x8C121014 : (Math.round(opacity * 2.55f) << 24) | 0x141416);
        edge.setStyle(Paint.Style.STROKE);
        edge.setStrokeWidth(density);
        edge.setColor(lightGlass ? 0x38FFFFFF : translucent ? 0x26FFFFFF : 0x1FFFFFFF);
    }

    /** Sets the offset that centres a short single row; true when it changed, so the caller re-lays the row out. */
    boolean setCenterShift(int px, boolean rtl) {
        if (px == centerShift && rtl == centerRtl) return false;
        centerShift = px;
        centerRtl = rtl;
        return true;
    }

    /** Concentric corners: the band's radius is the tiles' radius plus the band's padding around them. */
    static float radiusPx(float tileRadiusPx, float paddingPx) {
        return tileRadiusPx + paddingPx;
    }

    /**
     * The band's padding on every side for dock_even_padding: the gap between two dock tiles (a cell minus its tile, as
     * AppAdapter.tileWidthPx lays them out), capped by the room the grid leaves at its edges.
     */
    static float evenPaddingPx(int innerWidthPx, int columns, int tileWidthPx, float roomPx) {
        float gap = columns > 0 ? innerWidthPx / (float) columns - tileWidthPx : 0f;
        return Math.max(0f, Math.min(gap, roomPx));
    }

    @Override
    public void getItemOffsets(@NonNull Rect outRect, @NonNull View view, @NonNull RecyclerView parent,
                               @NonNull RecyclerView.State state) {
        int pos = parent.getChildAdapterPosition(view);
        if (pos >= 0 && (singleRow || pos < dockSize)) {
            outRect.top = (int) (6 * density);
            outRect.bottom = (int) (12 * density);
            if (singleRow && pos == 0) {
                if (centerRtl) outRect.right = centerShift;
                else outRect.left = centerShift;
            }
        }
    }

    @Override
    public void onDraw(@NonNull Canvas c, @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
        if (!bandVisible) return;
        boolean any = false;
        int cardWidth = 0;
        for (int i = 0; i < parent.getChildCount(); i++) {
            View child = parent.getChildAt(i);
            int pos = parent.getChildAdapterPosition(child);
            if (pos < 0 || (!bandAll && pos >= dockSize)) continue;
            RecyclerView.ViewHolder vh = parent.getChildViewHolder(child);
            View card = vh instanceof AppAdapter.Holder ? ((AppAdapter.Holder) vh).card : child.findViewById(R.id.card);
            if (card == null) continue;
            float l = child.getLeft() + card.getLeft();
            float t = child.getTop() + card.getTop() + child.getTranslationY();
            float r = l + card.getWidth();
            float b = t + card.getHeight();
            cardWidth = card.getWidth();
            if (!any) {
                rect.set(l, t, r, b);
                any = true;
            } else {
                rect.union(l, t, r, b);
            }
        }
        if (!any) return;
        float pad = 14 * density;
        // The band can only draw inside the grid, and the first and last dock tiles sit 12dp in from its
        // edges: a full 14dp at the sides sliced the rounded ends flat (#454). Keep the sides, with the
        // 1dp edge line, inside the grid; the top and bottom have room.
        // 22dp at the sides (the grid's 10dp padding makes room): a focused first or last tile grows about 7dp
        // outwards and still keeps about the band's top margin from its rounded end.
        float sidePad = 22 * density;
        float side = Math.max(0f, Math.min(sidePad, Math.min(rect.left, parent.getWidth() - rect.right) - density));
        float radius = AppAdapter.cornerRadius(cardWidth, density);
        if (evenPadding) {
            // The same padding on all four sides, so the band's corners are concentric with the tiles' everywhere.
            int inner = parent.getWidth() - parent.getPaddingLeft() - parent.getPaddingRight() + 2 * windowPad;
            // A single row's tiles can run off the screen, so only its top limits the padding; its ends are clamped below.
            float room = (singleRow ? rect.top : Math.min(rect.top, Math.min(rect.left, parent.getWidth() - rect.right))) - density;
            float even = Math.min(paddingCap, evenPaddingPx(inner, dockSize, cardWidth, room));
            if (singleRow && windowPad == 0 && !centerRtl && parent.getChildCount() > 0 && parent.getChildAdapterPosition(parent.getChildAt(0)) == 0) {
                // The first tile is on screen: keep as much room left of it as there is above it, so the band's
                // rounded end is not squeezed against the grid's edge.
                int want = Math.max(0, Math.round(even + density - (rect.left - centerShift)));
                if (want != neededLeading) {
                    neededLeading = want;
                    if (onLeadingChanged != null) parent.post(onLeadingChanged);
                }
            }
            lastEven = even;
            rect.inset(-even, -even);
            radius = radiusPx(radius, even);
        } else {
            // dock_even_padding off: the band as before, with its fixed 26 dp corners.
            rect.inset(singleRow ? -sidePad : -side, -pad);
            radius = 26 * density;
        }
        float cellPx = parent.getChildCount() > 0 ? parent.getChildAt(0).getWidth()
                : (parent.getWidth() - parent.getPaddingLeft() - parent.getPaddingRight() + 2 * windowPad) / dockSize;
        float region = parent.getWidth() - parent.getPaddingLeft() - parent.getPaddingRight();
        boolean fullWindow = singleRow && windowPad > 0 && evenPadding && parent.getAdapter() != null
                && parent.getAdapter().getItemCount() * cellPx >= region - 1f;
        if (fullWindow) {
            // dock_visible with more apps than fit: the band is the window itself, with the same padding left and right
            // as above and below the tiles however far the row has scrolled.
            float half = (cellPx - cardWidth) / 2f;
            rect.left = parent.getPaddingLeft() + half - lastEven;
            rect.right = parent.getWidth() - parent.getPaddingRight() - half + lastEven;
        } else if (singleRow) {
            // Tiles past the screen's edge: the band stops at the grid's edge with its rounded end instead of being
            // sliced square there.
            float margin = windowPad > 0 ? 4 * density : density;
            rect.left = Math.max(rect.left, windowPad > 0 ? parent.getPaddingLeft() - margin : density);
            rect.right = Math.min(rect.right, windowPad > 0 ? parent.getWidth() - parent.getPaddingRight() + margin : parent.getWidth() - density);
        }
        rect.bottom += namesRoom;
        lastRadius = radius;
        if (lightGlass && (rect.top != shaderTop || rect.bottom != shaderBottom)) {
            // The pills' glass (pill_bg: white, 18% fading to 8%), a little fainter over this much larger area.
            band.setShader(new LinearGradient(0, rect.top, 0, rect.bottom, 0x24FFFFFF, 0x0DFFFFFF,
                    Shader.TileMode.CLAMP));
            shaderTop = rect.top;
            shaderBottom = rect.bottom;
        }
        if (bandListener != null && (rect.left != bandL || rect.top != bandT || rect.right != bandR || rect.bottom != bandB)) {
            bandL = rect.left; bandT = rect.top; bandR = rect.right; bandB = rect.bottom;
            final float l = bandL, t = bandT, r = bandR, b = bandB, e = lastEven;
            parent.post(() -> bandListener.onBand(l, t, r, b, e));
        }
        c.drawRoundRect(rect, radius, radius, band);
        c.drawRoundRect(rect, radius, radius, edge);
    }
}
