package com.example.amlak;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.*;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Property viewer with an image-only fullscreen swipe gallery and async image loading. */
public class PropertyViewerActivity extends Activity {
    private final int background = 0xFF0D0D0D, panel = 0xFF1B1B1B, accent = 0xFFE5BD67;
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    // Two workers keep decoding off the UI thread without creating an unbounded thread per swipe.
    private static final ExecutorService IMAGE_EXECUTOR = Executors.newFixedThreadPool(2);
    private static final int CACHE_LIMIT = (int)Math.max(2L * 1024 * 1024, Runtime.getRuntime().maxMemory() / 16);
    private static final LruCache<String, Bitmap> IMAGE_CACHE = new LruCache<String, Bitmap>(CACHE_LIMIT) {
        @Override protected int sizeOf(String key, Bitmap bitmap) { return bitmap == null ? 0 : bitmap.getByteCount(); }
    };

    private int dp(float value) { return (int)(value * getResources().getDisplayMetrics().density + 0.5f); }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        getWindow().setStatusBarColor(background);
        getWindow().setNavigationBarColor(background);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(background);
        TextView header = label("مشاهده آگهی‌ها", 19, Color.WHITE, true);
        header.setGravity(Gravity.CENTER);
        header.setPadding(dp(12), dp(15), dp(12), dp(15));
        root.addView(header, new LinearLayout.LayoutParams(-1, -2));
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(12), dp(4), dp(12), dp(24));
        scroll.addView(content);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        try {
            JSONArray items = new JSONArray(getIntent().getStringExtra("items"));
            for (int i = 0; i < items.length(); i++) {
                JSONObject property = items.optJSONObject(i);
                if (property != null) addProperty(content, property, i, items.length());
            }
        } catch (Exception ignored) { }
        Button close = new Button(this);
        close.setText("بازگشت به آگهی‌ها");
        close.setTextColor(Color.WHITE);
        close.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF8A6B35));
        root.addView(close, new LinearLayout.LayoutParams(-1, dp(52)));
        close.setOnClickListener(v -> finish());
        setContentView(root);
    }

    private void addProperty(LinearLayout parent, JSONObject p, int index, int total) {
        LinearLayout section = new LinearLayout(this);
        section.setOrientation(LinearLayout.VERTICAL);
        section.setPadding(dp(10), dp(10), dp(10), dp(14));
        section.setBackgroundColor(panel);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2);
        sp.setMargins(0, 0, 0, dp(16));
        parent.addView(section, sp);
        TextView number = label("آگهی " + (index + 1) + " از " + total, 15, accent, true);
        number.setPadding(dp(3), dp(5), dp(3), dp(10));
        section.addView(number);

        JSONArray raw = p.optJSONArray("photos");
        ArrayList<String> photos = new ArrayList<>();
        if (raw != null) for (int i = 0; i < raw.length(); i++) photos.add(raw.optString(i, ""));
        String single = p.optString("photo", "");
        if (photos.isEmpty() && !single.isEmpty()) photos.add(single);
        if (photos.isEmpty()) photos.add("");

        FrameLayout gallery = new FrameLayout(this);
        ImageView image = new ImageView(this);
        image.setBackgroundColor(0xFF080808);
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        gallery.addView(image, new FrameLayout.LayoutParams(-1, dp(300)));
        TextView counter = label("", 13, Color.WHITE, true);
        counter.setGravity(Gravity.CENTER);
        counter.setPadding(dp(12), dp(6), dp(12), dp(6));
        counter.setBackgroundColor(0x99000000);
        FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        cp.bottomMargin = dp(9);
        gallery.addView(counter, cp);
        section.addView(gallery);
        final int[] photoIndex = {0};
        Runnable showThumb = () -> {
            String path = photos.get(photoIndex[0]);
            loadImage(path, image, dp(900), dp(650));
            counter.setText((photoIndex[0] + 1) + " / " + photos.size() + (photos.size() > 1 ? "   ‹   برای ورق زدن بکشید   ›" : ""));
            if (photos.size() > 1) prefetch(photos.get((photoIndex[0] + 1) % photos.size()), dp(900), dp(650));
        };
        showThumb.run();
        gallery.setOnClickListener(v -> showFullscreenGallery(photos, photoIndex[0]));
        final float[] downX = {0}, downY = {0};
        gallery.setOnTouchListener((v, e) -> {
            if (e.getAction() == MotionEvent.ACTION_DOWN) { downX[0] = e.getX(); downY[0] = e.getY(); return true; }
            if (e.getAction() == MotionEvent.ACTION_UP) {
                float dx = e.getX() - downX[0], dy = e.getY() - downY[0];
                if (Math.abs(dx) > dp(45) && Math.abs(dx) > Math.abs(dy) && photos.size() > 1) {
                    photoIndex[0] = dx < 0 ? (photoIndex[0] + 1) % photos.size() : (photoIndex[0] - 1 + photos.size()) % photos.size();
                    showThumb.run();
                } else if (Math.abs(dx) < dp(12) && Math.abs(dy) < dp(12)) showFullscreenGallery(photos, photoIndex[0]);
                return true;
            }
            return true;
        });

        addField(section, "عنوان", p.optString("title"));
        addField(section, "نوع آگهی", p.optString("type"));
        addField(section, "قیمت", p.optString("price"));
        addField(section, "آدرس", p.optString("address"));
        addField(section, "متراژ", p.optString("area").isEmpty() ? "-" : p.optString("area") + " متر");
        addField(section, "تعداد اتاق", p.optString("rooms", "-"));
        addField(section, "نوع سند", p.optString("documentType", "-"));
        addField(section, "کاربری", p.optString("usageType", "-"));
        addField(section, "وضعیت خیابان", p.optString("streetStatus", "-"));
        addField(section, "آب", p.optString("waterStatus", "-"));
        addField(section, "برق", p.optString("electricityStatus", "-"));
        addField(section, "گاز", p.optString("gasStatus", "-"));
        String phone = p.optString("phone", "").trim();
        addField(section, "شماره تماس مالک", phone.isEmpty() ? "ثبت نشده" : phone);
        Button call = new Button(this);
        call.setText("تماس با مالک");
        call.setTextColor(Color.WHITE);
        call.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF8A6B35));
        call.setEnabled(!phone.isEmpty());
        call.setAlpha(phone.isEmpty() ? 0.5f : 1f);
        LinearLayout.LayoutParams callParams = new LinearLayout.LayoutParams(-1, dp(50));
        callParams.setMargins(dp(4), dp(8), dp(4), dp(12));
        section.addView(call, callParams);
        call.setOnClickListener(v -> {
            try { startActivity(new android.content.Intent(android.content.Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(phone)))); }
            catch (Exception e) { Toast.makeText(this, "امکان باز کردن شماره‌گیر وجود ندارد", Toast.LENGTH_SHORT).show(); }
        });
        addField(section, "توضیحات و امکانات", p.optString("notes", "-"));
    }

    /** Fullscreen view contains only the photo. Swipe horizontally to change; tap/back to close. */
    private void showFullscreenGallery(ArrayList<String> photos, int start) {
        if (photos == null || photos.isEmpty()) return;
        final Dialog dialog = new Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        ImageView photo = new ImageView(this);
        photo.setBackgroundColor(Color.BLACK);
        photo.setScaleType(ImageView.ScaleType.FIT_CENTER);
        root.addView(photo, new FrameLayout.LayoutParams(-1, -1));
        final int[] index = {Math.max(0, Math.min(start, photos.size() - 1))};
        final float[] x0 = {0}, y0 = {0};
        final int width = getResources().getDisplayMetrics().widthPixels;
        final int height = getResources().getDisplayMetrics().heightPixels;
        Runnable show = () -> {
            loadImage(photos.get(index[0]), photo, width, height);
            if (photos.size() > 1) {
                prefetch(photos.get((index[0] + 1) % photos.size()), width, height);
                prefetch(photos.get((index[0] - 1 + photos.size()) % photos.size()), width, height);
            }
        };
        show.run();
        photo.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) { x0[0] = event.getX(); y0[0] = event.getY(); return true; }
            if (event.getAction() == MotionEvent.ACTION_UP) {
                float dx = event.getX() - x0[0], dy = event.getY() - y0[0];
                if (Math.abs(dx) > dp(40) && Math.abs(dx) > Math.abs(dy)) {
                    if (dx < 0) index[0] = (index[0] + 1) % photos.size();
                    else index[0] = (index[0] - 1 + photos.size()) % photos.size();
                    show.run();
                } else if (Math.abs(dx) < dp(12) && Math.abs(dy) < dp(12)) dialog.dismiss();
                return true;
            }
            return true;
        });
        dialog.setContentView(root);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT);
            w.setBackgroundDrawableResource(android.R.color.black);
            w.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        }
        dialog.show();
        if (w != null) w.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT);
    }

    private String cacheKey(String path, int width, int height) {
        return path + "#" + Math.max(1, width) + "x" + Math.max(1, height);
    }

    private void loadImage(String path, ImageView target, int reqW, int reqH) {
        if (path == null || path.trim().isEmpty()) { target.setImageResource(R.drawable.property_placeholder); return; }
        final String key = cacheKey(path, reqW, reqH);
        target.setTag(key);
        Bitmap cached = IMAGE_CACHE.get(key);
        if (cached != null && !cached.isRecycled()) { target.setImageBitmap(cached); return; }
        target.setImageResource(R.drawable.property_placeholder);
        try { IMAGE_EXECUTOR.execute(() -> {
            Bitmap decoded = null;
            try { decoded = decode(path, reqW, reqH); } catch (OutOfMemoryError ignored) { }
            if (decoded != null) IMAGE_CACHE.put(key, decoded);
            MAIN.post(() -> {
                if (key.equals(target.getTag())) {
                    Bitmap ready = IMAGE_CACHE.get(key);
                    if (ready != null && !ready.isRecycled()) target.setImageBitmap(ready);
                    else target.setImageResource(R.drawable.property_placeholder);
                }
            });
        }); } catch (java.util.concurrent.RejectedExecutionException ignored) { }
    }

    private void prefetch(String path, int reqW, int reqH) {
        if (path == null || path.trim().isEmpty()) return;
        String key = cacheKey(path, reqW, reqH);
        if (IMAGE_CACHE.get(key) != null) return;
        try { IMAGE_EXECUTOR.execute(() -> {
            if (IMAGE_CACHE.get(key) == null) {
                try {
                    Bitmap bitmap = decode(path, reqW, reqH);
                    if (bitmap != null) IMAGE_CACHE.put(key, bitmap);
                } catch (OutOfMemoryError ignored) { }
            }
        }); } catch (java.util.concurrent.RejectedExecutionException ignored) { }
    }

    private Bitmap decode(String path, int reqW, int reqH) {
        try {
            Uri uri;
            if (path.startsWith("content://") || path.startsWith("file://")) uri = Uri.parse(path);
            else if (path.startsWith("/")) uri = Uri.fromFile(new File(path));
            else return null;
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            try (InputStream in = getContentResolver().openInputStream(uri)) {
                if (in == null) return null;
                BitmapFactory.decodeStream(in, null, bounds);
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, Math.max(1, reqW), Math.max(1, reqH));
            opts.inPreferredConfig = Bitmap.Config.RGB_565;
            opts.inDither = true;
            try (InputStream in = getContentResolver().openInputStream(uri)) {
                return in == null ? null : BitmapFactory.decodeStream(in, null, opts);
            }
        } catch (Exception ignored) { return null; }
    }

    private int sampleSize(int width, int height, int reqW, int reqH) {
        int sample = 1;
        while (width / (sample * 2) >= reqW && height / (sample * 2) >= reqH) sample *= 2;
        return sample;
    }

    private TextView label(String text, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(text); view.setTextSize(size); view.setTextColor(color);
        if (bold) view.setTypeface(null, 1);
        return view;
    }
    private void addField(LinearLayout parent, String title, String value) {
        if (value == null || value.trim().isEmpty()) value = "-";
        TextView view = label(title + "\n" + value, 15, Color.WHITE, false);
        view.setPadding(dp(8), dp(11), dp(8), dp(11));
        parent.addView(view, new LinearLayout.LayoutParams(-1, -2));
        View line = new View(this); line.setBackgroundColor(0xFF353535);
        parent.addView(line, new LinearLayout.LayoutParams(-1, dp(1)));
    }
}
