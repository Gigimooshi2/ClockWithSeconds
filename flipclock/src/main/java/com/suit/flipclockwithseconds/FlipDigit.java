package com.suit.flipclockwithseconds;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

/** One flip-clock card: a dark rounded card with a big digit, a split line, and a flip animation on change. */
public class FlipDigit extends FrameLayout {

    private final TextView text;
    private String value = "";

    public FlipDigit(Context context) {
        super(context);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.rgb(40, 40, 40));
        bg.setCornerRadius(18 * getResources().getDisplayMetrics().density);
        setBackground(bg);

        text = new TextView(context);
        text.setTextColor(Color.rgb(240, 240, 240));
        text.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        text.setGravity(Gravity.CENTER);
        text.setIncludeFontPadding(false);
        addView(text, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        View split = new View(context);
        split.setBackgroundColor(Color.rgb(17, 17, 17));
        LayoutParams lp = new LayoutParams(LayoutParams.MATCH_PARENT,
                (int) Math.max(2, 3 * getResources().getDisplayMetrics().density));
        lp.gravity = Gravity.CENTER_VERTICAL;
        addView(split, lp);

        setCameraDistance(8000 * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        // Digit fills most of the card.
        text.setTextSize(TypedValue.COMPLEX_UNIT_PX, Math.min(w * 1.25f, h * 0.8f));
    }

    public void setValue(String v, boolean animate) {
        if (v.equals(value)) return;
        value = v;
        if (!animate || getWidth() == 0) {
            text.setText(v);
            return;
        }
        animate().cancel();
        animate().rotationX(90).setDuration(110).withEndAction(() -> {
            text.setText(value);
            setRotationX(-90);
            animate().rotationX(0).setDuration(110).start();
        }).start();
    }
}
