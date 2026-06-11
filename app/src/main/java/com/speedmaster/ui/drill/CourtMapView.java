package com.speedmaster.ui.drill;

import android.content.Context;
import android.graphics.*;
import android.util.AttributeSet;
import android.view.View;
import com.speedmaster.data.model.CiuStatus;
import java.util.Map;

/**
 * CourtMapView — custom View drawing a top-down badminton half-court.
 *
 * PLAYER PERSPECTIVE (standing at centre):
 *   Net is at TOP of the view.
 *   Right side (R1/R2/R3) is on the RIGHT of the view.
 *   Left side  (L1/L2/L3) is on the LEFT of the view.
 *
 * Layout:
 *   ┌─────────────────────────┐  ← Net
 *   │  L1              R1    │   row 1 (front)
 *   │  L2              R2    │   row 2 (mid)
 *   │  L3              R3    │   row 3 (back)
 *   │          ●             │   player dot
 *   └─────────────────────────┘
 *
 * Each corner node shows:
 *   - Colour: active=green, idle=purple, offline=red, paused=orange
 *   - Glow ring when active
 *   - Battery dot below the label
 */
public class CourtMapView extends View {

    private String                  activeCorner;
    private Map<String, CiuStatus>  ciuStatuses;
    private boolean                 isPaused;

    // Paints
    private final Paint courtLinePaint  = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint netPaint        = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint idlePaint       = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint activePaint     = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint offlinePaint    = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pausedPaint     = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glowPaint       = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint       = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint playerDotPaint  = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint battGreen       = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint battYellow      = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint battRed         = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint      = new Paint(Paint.ANTI_ALIAS_FLAG);

    // Corner IDs and their relative positions (x%, y%)
    private static final String[] CORNER_IDS = {"L1","R1","L2","R2","L3","R3"};
    private static final float[]  CORNER_X   = {0.20f, 0.80f, 0.20f, 0.80f, 0.20f, 0.80f};
    private static final float[]  CORNER_Y   = {0.15f, 0.15f, 0.45f, 0.45f, 0.75f, 0.75f};

    public CourtMapView(Context context) { super(context); init(); }
    public CourtMapView(Context context, AttributeSet attrs) { super(context, attrs); init(); }
    public CourtMapView(Context context, AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle); init();
    }

    private void init() {
        courtLinePaint.setColor(Color.parseColor("#4A5568"));
        courtLinePaint.setStrokeWidth(3f);
        courtLinePaint.setStyle(Paint.Style.STROKE);

        netPaint.setColor(Color.parseColor("#CBD5E0"));
        netPaint.setStrokeWidth(6f);
        netPaint.setStyle(Paint.Style.STROKE);

        idlePaint.setColor(Color.parseColor("#6B46C1"));
        idlePaint.setStyle(Paint.Style.FILL);

        activePaint.setColor(Color.parseColor("#48BB78"));
        activePaint.setStyle(Paint.Style.FILL);

        offlinePaint.setColor(Color.parseColor("#FC8181"));
        offlinePaint.setStyle(Paint.Style.FILL);

        pausedPaint.setColor(Color.parseColor("#ED8936"));
        pausedPaint.setStyle(Paint.Style.FILL);

        glowPaint.setColor(Color.parseColor("#48BB78"));
        glowPaint.setAlpha(70);
        glowPaint.setStyle(Paint.Style.FILL);

        textPaint.setColor(Color.WHITE);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTypeface(Typeface.DEFAULT_BOLD);

        playerDotPaint.setColor(Color.parseColor("#FC8181"));
        playerDotPaint.setStyle(Paint.Style.FILL);

        battGreen.setColor(Color.parseColor("#68D391"));
        battGreen.setStyle(Paint.Style.FILL);
        battYellow.setColor(Color.parseColor("#F6E05E"));
        battYellow.setStyle(Paint.Style.FILL);
        battRed.setColor(Color.parseColor("#FC8181"));
        battRed.setStyle(Paint.Style.FILL);

        labelPaint.setColor(Color.parseColor("#A0AEC0"));
        labelPaint.setTextAlign(Paint.Align.CENTER);
    }

    // ── Public API ────────────────────────────────────────────────────────────

    public void setActiveCorner(String cornerId, Map<String, CiuStatus> statuses) {
        this.activeCorner = cornerId;
        this.ciuStatuses  = statuses;
        this.isPaused     = false;
        invalidate();
    }

    public void setAllIdle() {
        this.activeCorner = null;
        this.isPaused     = false;
        invalidate();
    }

    public void setPaused() {
        this.isPaused = true;
        invalidate();
    }

    // ── Draw ──────────────────────────────────────────────────────────────────

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        float r = w * 0.08f;  // corner node radius

        textPaint.setTextSize(r * 0.65f);
        labelPaint.setTextSize(16f);

        // Net label
        canvas.drawLine(w * 0.05f, h * 0.04f, w * 0.95f, h * 0.04f, netPaint);
        Paint netLabel = new Paint(textPaint);
        netLabel.setTextSize(18f);
        netLabel.setColor(Color.parseColor("#CBD5E0"));
        canvas.drawText("NET", w * 0.5f, h * 0.03f, netLabel);

        // Court boundary
        canvas.drawRect(w*0.05f, h*0.05f, w*0.95f, h*0.87f, courtLinePaint);
        canvas.drawLine(w*0.5f, h*0.05f, w*0.5f, h*0.87f, courtLinePaint); // centre line

        // Player dot
        float px = w * 0.5f, py = h * 0.92f;
        canvas.drawCircle(px, py, r * 0.3f, playerDotPaint);
        canvas.drawText("PLAYER", px, py + r * 0.65f, labelPaint);

        // Corner nodes
        for (int i = 0; i < CORNER_IDS.length; i++) {
            String cid = CORNER_IDS[i];
            float  cx  = w * CORNER_X[i];
            float  cy  = h * CORNER_Y[i];

            boolean isActive  = cid.equals(activeCorner);
            CiuStatus status  = ciuStatuses != null ? ciuStatuses.get(cid) : null;
            boolean isOffline = status != null && !status.online && ciuStatuses != null;

            Paint nodePaint;
            if      (isPaused && isActive) nodePaint = pausedPaint;
            else if (isActive)             nodePaint = activePaint;
            else if (isOffline)            nodePaint = offlinePaint;
            else                           nodePaint = idlePaint;

            // Glow ring for active corner
            if (isActive && !isPaused)
                canvas.drawCircle(cx, cy, r * 1.6f, glowPaint);

            // Node circle
            canvas.drawCircle(cx, cy, r, nodePaint);

            // Corner label
            canvas.drawText(cid, cx, cy + textPaint.getTextSize() * 0.35f, textPaint);

            // Battery indicator dot
            if (status != null) {
                Paint bPaint = status.batteryPct > 50 ? battGreen
                             : status.batteryPct > 20 ? battYellow : battRed;
                canvas.drawCircle(cx, cy + r + 14f, 8f, bPaint);
                canvas.drawText(status.batteryPct + "%",
                    cx, cy + r + 32f, labelPaint);
            }
        }
    }
}
