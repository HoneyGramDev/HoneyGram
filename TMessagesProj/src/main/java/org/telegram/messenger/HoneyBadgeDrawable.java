package org.telegram.messenger;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.view.View;

import java.lang.ref.WeakReference;

/** Small glowing badge with a bee flying around it; the owner badge is circled by the other badges. */
public class HoneyBadgeDrawable extends Drawable {
    private final int index;
    private final int size = AndroidUtilities.dp(16);
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Drawable icon;
    private final Drawable[] orbit;
    private final WeakReference<View> host;

    public HoneyBadgeDrawable(int index, View view) {
        this.index = index;
        host = new WeakReference<>(view);
        icon = load(index);
        orbit = new Drawable[HoneyBadges.KEYS.length - 1];
        for (int i = 0; i < orbit.length; i++) {
            orbit[i] = load(i + 1);
        }
        setBounds(0, 0, size, size);
    }

    private static Drawable load(int i) {
        return ApplicationLoader.applicationContext.getDrawable(HoneyBadges.ICONS[i]).mutate();
    }

    @Override
    public void draw(Canvas canvas) {
        final float cx = getBounds().exactCenterX(), cy = getBounds().exactCenterY();
        final int color = HoneyBadges.COLORS[index];
        glow.setShader(new RadialGradient(cx, cy, size * 0.75f, (color & 0x00ffffff) | 0x99000000, color & 0x00ffffff, Shader.TileMode.CLAMP));
        canvas.drawCircle(cx, cy, size * 0.75f, glow);
        icon.setBounds(getBounds());
        icon.draw(canvas);

        final double angle = (SystemClock.elapsedRealtime() % 2400) / 2400.0 * Math.PI * 2;
        final float radius = size * 0.62f;
        if (index == 0) {
            final int s = size / 3;
            for (int i = 0; i < orbit.length; i++) {
                final double a = angle + i * Math.PI * 2 / orbit.length;
                final int x = (int) (cx + radius * Math.cos(a)), y = (int) (cy + radius * Math.sin(a));
                orbit[i].setBounds(x - s / 2, y - s / 2, x + s / 2, y + s / 2);
                orbit[i].draw(canvas);
            }
        } else {
            final float x = (float) (cx + radius * Math.cos(angle)), y = (float) (cy + radius * Math.sin(angle));
            final float u = size / 16f;
            paint.setColor(0xccffffff);
            canvas.drawCircle(x - u, y - 2 * u, 1.5f * u, paint);
            canvas.drawCircle(x + u, y - 2 * u, 1.5f * u, paint);
            paint.setColor(color);
            canvas.drawOval(x - 3 * u, y - 2 * u, x + 3 * u, y + 2 * u, paint);
            paint.setColor(0xff222222);
            canvas.drawRect(x - 0.5f * u, y - 1.8f * u, x + 0.5f * u, y + 1.8f * u, paint);
        }
        final View view = host.get();
        if (view != null) {
            view.postInvalidateDelayed(32);
        }
    }

    @Override
    public void setAlpha(int alpha) {
        icon.setAlpha(alpha);
    }

    @Override
    public void setColorFilter(ColorFilter filter) {
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
