package dev.parasmani.planets;

import android.app.Activity;
import android.content.Intent;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.*;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;

public class GalleryActivity extends Activity {
    static final String[] PLANETS = {"Mercury", "Venus", "Earth", "Mars", "Jupiter", "Saturn", "Uranus", "Neptune"};
    static boolean isPlanet(String name) { return Arrays.asList(PLANETS).contains(name); }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(0xff080f1d);
        getWindow().setNavigationBarColor(0xff080f1d);
        FrameLayout sky = new FrameLayout(this);
        sky.setBackgroundColor(0xff080f1d);
        ImageView stars = picture("Starfield.jpg");
        stars.setScaleType(ImageView.ScaleType.CENTER_CROP);
        sky.addView(stars, -1, -1);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(16), dp(12), dp(16), dp(4));
        sky.addView(page, -1, -1);

        ImageView title = picture("Title.png");
        title.setContentDescription("Planets AR");
        title.setScaleType(ImageView.ScaleType.FIT_START);
        page.addView(title, -1, dp(66));
        page.addView(text("Choose a planet to view in AR", 16), -1, dp(36));
        for (int row = 0; row < 4; row++) {
            LinearLayout pair = new LinearLayout(this);
            page.addView(pair, new LinearLayout.LayoutParams(-1, 0, 1));
            for (int col = 0; col < 2; col++) {
                String name = PLANETS[row * 2 + col];
                LinearLayout card = new LinearLayout(this);
                card.setOrientation(LinearLayout.VERTICAL);
                card.setPadding(dp(5), dp(3), dp(5), dp(4));
                GradientDrawable panel = new GradientDrawable();
                panel.setColor(0xff142235);
                panel.setCornerRadius(dp(12));
                card.setBackground(new android.graphics.drawable.RippleDrawable(
                    android.content.res.ColorStateList.valueOf(0x557bcac7), panel, null));
                LinearLayout.LayoutParams cell = new LinearLayout.LayoutParams(0, -1, 1);
                cell.setMargins(dp(3), dp(3), dp(3), dp(3));
                pair.addView(card, cell);
                card.addView(picture(name + ".png"), new LinearLayout.LayoutParams(-1, 0, 1));
                TextView label = text(name, 18);
                label.setGravity(Gravity.CENTER);
                label.setTypeface(Typeface.SERIF);
                card.addView(label, -1, -2);
                card.setContentDescription("View " + name + " in AR");
                card.setFocusable(true);
                card.setOnClickListener(v -> startActivity(new Intent(this, PlanetActivity.class).putExtra("planet", name)));
            }
        }
        TextView credits = text("Artwork and AR service details", 12);
        credits.setPadding(dp(4), 0, 0, 0);
        credits.setGravity(Gravity.CENTER_VERTICAL);
        credits.setOnClickListener(v -> showCredits());
        page.addView(credits, -1, dp(38));
        setContentView(sky);
    }

    private void showCredits() {
        TextView body = text("", 15);
        body.setPadding(dp(24), dp(12), dp(24), dp(12));
        body.setAutoLinkMask(android.text.util.Linkify.WEB_URLS);
        body.setText("Planet maps and adapted gallery portraits by Solar System Scope / INOVE.\nhttps://www.solarsystemscope.com/textures/\nhttps://creativecommons.org/licenses/by/4.0/\n\nThis application runs on Google Play Services for AR (ARCore), which is provided by Google and governed by the Google Privacy Policy.\nhttps://policies.google.com/privacy");
        body.setMovementMethod(android.text.method.LinkMovementMethod.getInstance());
        new android.app.AlertDialog.Builder(this).setTitle("Artwork and AR services").setView(body)
            .setPositiveButton("Close", null).show();
    }

    private int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }
    private TextView text(String value, float size) {
        TextView t = new TextView(this);
        t.setText(value); t.setTextSize(size); t.setTextColor(Color.rgb(244, 241, 232));
        return t;
    }
    private ImageView picture(String file) {
        ImageView img = new ImageView(this);
        try (InputStream stream = getAssets().open("Interface/" + file)) {
            img.setImageBitmap(BitmapFactory.decodeStream(stream));
        } catch (IOException e) { throw new IllegalStateException("Missing gallery art " + file, e); }
        return img;
    }
}
