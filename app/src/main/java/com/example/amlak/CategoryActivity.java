package com.example.amlak;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import android.net.Uri;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Locale;
import java.io.File;
import java.util.HashSet;
import java.util.Set;

public class CategoryActivity extends Activity {

    String category = "";
    LinearLayout list;
    EditText search;
    TextView selectedCount;

    Set<Integer> selectedProperties = new HashSet<>();

    int gold = 0xFFC7A35B;
    int navy = 0xFF080808;
    int ink = 0xFFE5BD67;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);

        category = getIntent().getStringExtra("type");
        if (category == null) category = "همه املاک";

        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        getWindow().setStatusBarColor(navy);
        getWindow().setNavigationBarColor(navy);

        buildPage();
    }

    void buildPage() {

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(1);
        root.setPadding(dp(14), dp(12), dp(14), dp(10));
        root.setBackgroundColor(0xFF0D0D0D);

        TextView title = txt("✦  " + category, 22, Color.WHITE, true);
        title.setGravity(Gravity.CENTER);
        title.setPadding(10, dp(18), 10, dp(18));
        title.setBackground(round(gold, dp(16)));
        root.addView(title);

        TextView back = txt("‹  بازگشت به صفحه اصلی", 14, navy, true);
        back.setPadding(5, dp(12), 5, dp(12));
        back.setOnClickListener(v -> finish());
        root.addView(back);

        LinearLayout searchRow = new LinearLayout(this);
        searchRow.setGravity(Gravity.CENTER_VERTICAL);

        search = new EditText(this);
        search.setSingleLine(true);
        search.setTextSize(14);
        search.setHint("جست‌وجو در " + category);
        search.setPadding(dp(12), dp(10), dp(12), dp(10));
        search.setBackground(round(0xFF1B1B1B, dp(12)));

        searchRow.addView(search,
                new LinearLayout.LayoutParams(0, dp(52), 1));

        Button add = button("＋ ثبت ملک", gold, Color.WHITE);

        LinearLayout.LayoutParams addParams =
                new LinearLayout.LayoutParams(dp(125), dp(52));

        addParams.setMargins(dp(6), 0, 0, 0);
        searchRow.addView(add, addParams);

        add.setOnClickListener(v -> {
            Intent in = new Intent(this, PropertyFormActivity.class);
            in.putExtra("type", category);
            startActivity(in);
        });

        root.addView(searchRow);

        LinearLayout transferRow = new LinearLayout(this);
        transferRow.setGravity(Gravity.CENTER_VERTICAL);
        transferRow.setPadding(0, dp(10), 0, dp(5));

        selectedCount = txt("۰ آگهی انتخاب شده", 14, ink, true);

        transferRow.addView(selectedCount,
                new LinearLayout.LayoutParams(0, -2, 1));

        Button selectAll = button("انتخاب همه", navy, Color.WHITE);
        transferRow.addView(selectAll);

        selectAll.setOnClickListener(v -> {

            JSONArray data = PropertyStorage.getProperties(this);

            String q = search.getText().toString()
                    .trim().toLowerCase(Locale.ROOT);

            selectedProperties.clear();

            for (int i = 0; i < data.length(); i++) {

                JSONObject o = data.optJSONObject(i);
                if (o == null) continue;

                String type = o.optString("type", "فروش مسکونی");

                if (!category.equals("همه املاک") &&
                        !type.equals(category)) continue;

                String hay = (
                        o.optString("title") + " " +
                        o.optString("address") + " " +
                        o.optString("price") + " " +
                        o.optString("area") + " " +
                        o.optString("phone") + " " +
                        o.optString("notes")
                ).toLowerCase(Locale.ROOT);

                if (hay.contains(q)) {
                    selectedProperties.add(i);
                }
            }

            render();
        });

        Button send = button(
                "📶 ارسال انتخاب‌شده‌ها",
                gold,
                Color.WHITE
        );

        send.setOnClickListener(v -> sendSelectedProperties());

        LinearLayout.LayoutParams sendParams =
                new LinearLayout.LayoutParams(-1, -2);

        sendParams.setMargins(0, dp(5), 0, dp(8));
        send.setLayoutParams(sendParams);

        Button shareIt = button("اشتراک‌گذاری با ShareIt", navy, Color.WHITE);
        shareIt.setOnClickListener(v -> shareSelectedProperties());
        root.addView(transferRow);
        root.addView(send);
        root.addView(shareIt);

        Button viewSelected = button("مشاهده تمام‌صفحه آگهی‌های انتخاب‌شده", gold, Color.WHITE);
        LinearLayout.LayoutParams viewSelectedParams = new LinearLayout.LayoutParams(-1, dp(50));
        viewSelectedParams.setMargins(0, dp(5), 0, dp(5));
        root.addView(viewSelected, viewSelectedParams);
        viewSelected.setOnClickListener(v -> viewSelectedProperties());

        LinearLayout qrRow = new LinearLayout(this);
        qrRow.setGravity(Gravity.CENTER_VERTICAL);
        Button makeQr = button("▦ تولید QR آگهی‌های انتخاب‌شده", gold, Color.WHITE);
        Button scanQr = button("⌗ اسکن QR و دریافت", navy, Color.WHITE);
        LinearLayout.LayoutParams half = new LinearLayout.LayoutParams(0, dp(50), 1f);
        half.setMargins(dp(3), dp(6), dp(3), dp(4));
        qrRow.addView(makeQr, new LinearLayout.LayoutParams(0, dp(50), 1f));
        qrRow.addView(scanQr, new LinearLayout.LayoutParams(0, dp(50), 1f));
        root.addView(qrRow);
        makeQr.setOnClickListener(v -> showQr());
        scanQr.setOnClickListener(v -> scanQr());

        TextView heading = txt("آگهی‌های " + category, 18, ink, true);
        heading.setPadding(2, dp(10), 2, dp(8));
        root.addView(heading);

        ScrollView scroll = new ScrollView(this);

        list = new LinearLayout(this);
        list.setOrientation(1);

        scroll.addView(list);

        root.addView(scroll,
                new LinearLayout.LayoutParams(-1, 0, 1));

        setContentView(root);

        search.addTextChangedListener(new android.text.TextWatcher() {

            public void beforeTextChanged(
                    CharSequence s, int st, int c, int a) {}

            public void onTextChanged(
                    CharSequence s, int st, int before, int count) {
                render();
            }

            public void afterTextChanged(android.text.Editable e) {}
        });

        render();
    }

    void sendSelectedProperties() {

        if (selectedProperties.isEmpty()) {
            Toast.makeText(this,
                    "ابتدا حداقل یک آگهی انتخاب کن.",
                    Toast.LENGTH_LONG).show();
            return;
        }

        JSONArray data = PropertyStorage.getProperties(this);
        JSONArray selectedData = new JSONArray();

        for (int i = 0; i < data.length(); i++) {

            if (selectedProperties.contains(i)) {

                JSONObject item = data.optJSONObject(i);

                if (item != null) {
                    selectedData.put(item);
                }
            }
        }

        if (selectedData.length() == 0) {
            Toast.makeText(this,
                    "آگهی انتخاب‌شده‌ای پیدا نشد.",
                    Toast.LENGTH_LONG).show();
            return;
        }

        Intent in = new Intent(
                CategoryActivity.this,
                BluetoothTransferActivity.class
        );

        in.putExtra("properties", selectedData.toString());

        startActivity(in);
    }

    void shareSelectedProperties() {
        if (selectedProperties.isEmpty()) {
            Toast.makeText(this, "ابتدا آگهی‌ها را انتخاب کن.", Toast.LENGTH_LONG).show();
            return;
        }

        JSONArray data = PropertyStorage.getProperties(this);
        JSONArray selectedData = new JSONArray();
        for (int i = 0; i < data.length(); i++) {
            if (selectedProperties.contains(i)) {
                JSONObject item = data.optJSONObject(i);
                if (item != null) selectedData.put(item);
            }
        }

        if (selectedData.length() == 0) {
            Toast.makeText(this, "آگهی انتخاب‌شده‌ای پیدا نشد.", Toast.LENGTH_LONG).show();
            return;
        }

        Toast.makeText(this, "در حال آماده‌سازی آگهی‌ها و تصاویر...", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            try {
                File packageFile = BluetoothTransferManager.createPackage(this, selectedData);
                android.net.Uri uri = androidx.core.content.FileProvider.getUriForFile(
                        this, getPackageName() + ".fileprovider", packageFile);

                Intent share = new Intent(Intent.ACTION_SEND);
                share.setType("application/zip");
                share.putExtra(Intent.EXTRA_STREAM, uri);
                share.putExtra(Intent.EXTRA_SUBJECT, "RAMSAR CITY - آگهی‌های ملک");
                share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

                runOnUiThread(() -> startActivity(
                        Intent.createChooser(share, "ارسال آگهی‌ها با ShareIt یا برنامه دیگر")));
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(
                        this, "آماده‌سازی فایل انتقال ناموفق بود: " + e.getMessage(),
                        Toast.LENGTH_LONG).show());
            }
        }).start();
    }

    JSONArray getSelectedData() {
        JSONArray all = PropertyStorage.getProperties(this);
        JSONArray chosen = new JSONArray();
        for (int i = 0; i < all.length(); i++) {
            if (selectedProperties.contains(i)) {
                JSONObject item = all.optJSONObject(i);
                if (item != null) chosen.put(item);
            }
        }
        return chosen;
    }

    void showQr() {
        JSONArray chosen = getSelectedData();
        if (chosen.length() == 0) {
            Toast.makeText(this, "ابتدا یک یا چند آگهی را انتخاب کنید.", Toast.LENGTH_LONG).show();
            return;
        }
        try {
            String payload = QrTransfer.encode(chosen);
            android.graphics.Bitmap bitmap = QrTransfer.createBitmap(payload);
            ImageView image = new ImageView(this);
            image.setImageBitmap(bitmap);
            image.setAdjustViewBounds(true);
            image.setPadding(dp(12), dp(12), dp(12), dp(12));
            TextView note = txt("این کد را با گزینه «اسکن QR و دریافت» در گوشی مقصد اسکن کنید. تصاویر آگهی در QR قرار نمی‌گیرند؛ برای انتقال عکس‌ها از بلوتوث یا ShareIt استفاده کنید.", 13, 0xFF333333, false);
            note.setPadding(dp(12), dp(4), dp(12), dp(10));
            LinearLayout box = new LinearLayout(this);
            box.setOrientation(1);
            box.addView(image, new LinearLayout.LayoutParams(-1, dp(310)));
            box.addView(note);
            new android.app.AlertDialog.Builder(this)
                    .setTitle("QR آگهی‌های انتخاب‌شده (" + chosen.length() + ")")
                    .setView(box)
                    .setPositiveButton("بستن", null)
                    .show();
        } catch (Exception e) {
            Toast.makeText(this, e.getMessage() == null ? "ساخت QR ناموفق بود." : e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    void scanQr() {
        com.google.zxing.integration.android.IntentIntegrator integrator =
                new com.google.zxing.integration.android.IntentIntegrator(this);
        integrator.setDesiredBarcodeFormats(com.google.zxing.integration.android.IntentIntegrator.QR_CODE);
        integrator.setPrompt("QR آگهی‌های RAMSAR CITY را اسکن کنید");
        integrator.setBeepEnabled(false);
        integrator.setOrientationLocked(false);
        integrator.setCaptureActivity(com.journeyapps.barcodescanner.CaptureActivity.class);
        integrator.initiateScan();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        com.google.zxing.integration.android.IntentResult result =
                com.google.zxing.integration.android.IntentIntegrator.parseActivityResult(requestCode, resultCode, data);
        if (result == null || result.getContents() == null) return;
        try {
            JSONArray received = QrTransfer.decode(result.getContents());
            new android.app.AlertDialog.Builder(this)
                    .setTitle("تأیید دریافت آگهی‌ها")
                    .setMessage(received.length() + " آگهی در QR وجود دارد. آگهی‌های معتبر و غیرتکراری به دسته‌بندی‌های خودشان اضافه می‌شوند. ادامه می‌دهید؟")
                    .setNegativeButton("انصراف", null)
                    .setPositiveButton("افزودن آگهی‌ها", (dialog, which) -> {
                        try {
                            int count = QrTransfer.importProperties(this, received);
                            Toast.makeText(this, count + " آگهی اضافه شد.", Toast.LENGTH_LONG).show();
                            selectedProperties.clear();
                            render();
                        } catch (Exception e) {
                            Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show();
                        }
                    }).show();
        } catch (Exception e) {
            Toast.makeText(this, e.getMessage() == null ? "QR نامعتبر است." : e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    void render() {

        if (list == null) return;

        list.removeAllViews();

        JSONArray data = PropertyStorage.getProperties(this);

        String q = search.getText().toString()
                .trim().toLowerCase(Locale.ROOT);

        int count = 0;

        for (int i = 0; i < data.length(); i++) {

            JSONObject o = data.optJSONObject(i);
            if (o == null) continue;

            String type = o.optString("type", "فروش مسکونی");

            if (!category.equals("همه املاک") &&
                    !type.equals(category)) {
                continue;
            }

            String hay = (
                    o.optString("title") + " " +
                    o.optString("address") + " " +
                    o.optString("price") + " " +
                    o.optString("area") + " " +
                    o.optString("phone") + " " +
                    o.optString("notes")
            ).toLowerCase(Locale.ROOT);

            if (!hay.contains(q)) continue;

            count++;

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(1);
            card.setPadding(dp(11), dp(11), dp(11), dp(11));
            card.setBackground(round(0xFF1B1B1B, dp(15)));

            LinearLayout.LayoutParams cp =
                    new LinearLayout.LayoutParams(-1, -2);

            cp.setMargins(0, dp(5), 0, dp(9));
            card.setLayoutParams(cp);

            CheckBox check = new CheckBox(this);
            check.setText("انتخاب برای انتقال به گوشی دیگر");
            check.setTextSize(13);
            check.setTextColor(ink);

            check.setButtonTintList(
                    android.content.res.ColorStateList.valueOf(gold));

            check.setChecked(selectedProperties.contains(i));

            final int ix = i;

            check.setOnCheckedChangeListener((buttonView, isChecked) -> {

                if (isChecked) {
                    selectedProperties.add(ix);
                } else {
                    selectedProperties.remove(ix);
                }

                updateSelectedCount();
            });

            card.addView(check);

            ImageView image = new ImageView(this);
            image.setScaleType(ImageView.ScaleType.CENTER_CROP);

            image.setLayoutParams(
                    new LinearLayout.LayoutParams(-1, dp(155)));

            String photo = o.optString("photo", "");

            if (photo.isEmpty() &&
                    o.optJSONArray("photos") != null &&
                    o.optJSONArray("photos").length() > 0) {

                photo = o.optJSONArray("photos").optString(0);
            }

            try {

                if (photo.startsWith("content://")) {

                    image.setImageURI(Uri.parse(photo));

                } else if (photo.startsWith("/")) {

                    image.setImageURI(Uri.fromFile(new File(photo)));

                } else {

                    image.setImageResource(
                            R.drawable.property_placeholder);
                }

            } catch (Exception e) {

                image.setImageResource(
                        R.drawable.property_placeholder);
            }

            image.setOnClickListener(v -> {
                JSONArray one = new JSONArray();
                one.put(o);
                openPropertyViewer(one);
            });
            card.addView(image);

            TextView info = txt(
                    o.optString("title") + "\n" +
                    type + "  |  " + o.optString("price") + "\n" +
                    "آدرس: " + o.optString("address") + "\n" +
                    "سند: " + o.optString("documentType","-") + "  |  کاربری: " + o.optString("usageType","-") + "\n" +
                    "خیابان: " + o.optString("streetStatus","-") + "\n" +
                    "آب: " + o.optString("waterStatus","-") + "  برق: " + o.optString("electricityStatus","-") + "  گاز: " + o.optString("gasStatus","-") + "\n" +
                    "متراژ: " + o.optString("area") +
                    " متر  |  اتاق: " + o.optString("rooms") + "\n" +
                    "تماس: " + o.optString("phone"),
                    14, ink, false
            );

            info.setPadding(0, dp(10), 0, dp(8));
            info.setOnClickListener(v -> {
                JSONArray one = new JSONArray();
                one.put(o);
                openPropertyViewer(one);
            });
            card.addView(info);

            LinearLayout actions = new LinearLayout(this);

            Button view = button("مشاهده کامل", gold, Color.WHITE);
            view.setOnClickListener(v -> {
                JSONArray one = new JSONArray();
                one.put(o);
                openPropertyViewer(one);
            });

            Button edit = button("ویرایش", navy, Color.WHITE);

            edit.setOnClickListener(v -> {

                Intent in = new Intent(
                        this,
                        PropertyFormActivity.class
                );

                in.putExtra("index", ix);
                startActivity(in);
            });

            Button call = button("تماس", gold, Color.WHITE);

            call.setOnClickListener(v -> {

                String p = o.optString("phone");

                if (!p.isEmpty()) {

                    startActivity(new Intent(
                            Intent.ACTION_DIAL,
                            Uri.parse("tel:" + Uri.encode(p))
                    ));
                }
            });

            Button del = button(
                    "حذف",
                    0xFFF2E9E5,
                    0xFF8A352A
            );

            del.setOnClickListener(v ->

                    new android.app.AlertDialog.Builder(this)

                            .setMessage("این آگهی حذف شود؟")

                            .setNegativeButton("انصراف", null)

                            .setPositiveButton("حذف", (d, w) -> {

                                selectedProperties.remove(ix);

                                PropertyStorage.deleteProperty(this, ix);

                                Set<Integer> updated = new HashSet<>();

                                for (Integer oldIndex : selectedProperties) {

                                    if (oldIndex > ix) {
                                        updated.add(oldIndex - 1);
                                    } else {
                                        updated.add(oldIndex);
                                    }
                                }

                                selectedProperties.clear();
                                selectedProperties.addAll(updated);

                                render();
                            })

                            .show()
            );

            actions.addView(view,
                    new LinearLayout.LayoutParams(0, -2, 1));

            actions.addView(edit,
                    new LinearLayout.LayoutParams(0, -2, 1));

            actions.addView(call,
                    new LinearLayout.LayoutParams(0, -2, 1));

            actions.addView(del,
                    new LinearLayout.LayoutParams(0, -2, 1));

            card.addView(actions);

            list.addView(card);
        }

        if (count == 0) {

            TextView empty = txt(
                    "هنوز آگهی‌ای در این دسته ثبت نشده است.",
                    15, ink, false
            );

            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, dp(35), 0, dp(35));

            list.addView(empty);
        }

        updateSelectedCount();
    }

    void viewSelectedProperties() {
        if (selectedProperties.isEmpty()) {
            Toast.makeText(this, "ابتدا آگهی یا آگهی‌هایی را انتخاب کن.", Toast.LENGTH_LONG).show();
            return;
        }
        JSONArray data = PropertyStorage.getProperties(this);
        JSONArray selected = new JSONArray();
        for (int i = 0; i < data.length(); i++) {
            if (selectedProperties.contains(i)) {
                JSONObject item = data.optJSONObject(i);
                if (item != null) selected.put(item);
            }
        }
        if (selected.length() == 0) {
            Toast.makeText(this, "آگهی انتخاب‌شده‌ای پیدا نشد.", Toast.LENGTH_LONG).show();
            return;
        }
        openPropertyViewer(selected);
    }

    void openPropertyViewer(JSONArray properties) {
        Intent in = new Intent(this, PropertyViewerActivity.class);
        in.putExtra("items", properties.toString());
        startActivity(in);
    }

    void updateSelectedCount() {

        if (selectedCount != null) {

            selectedCount.setText(
                    selectedProperties.size() +
                    " آگهی انتخاب شده"
            );
        }
    }

    int dp(int x) {
        return (int)(
                x * getResources().getDisplayMetrics().density + .5f
        );
    }

    TextView txt(String s, int size, int color, boolean bold) {

        TextView t = new TextView(this);

        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);

        if (bold) {
            t.setTypeface(null, Typeface.BOLD);
        }

        return t;
    }

    android.graphics.drawable.GradientDrawable round(
            int color, int radius) {

        android.graphics.drawable.GradientDrawable d =
                new android.graphics.drawable.GradientDrawable();

        d.setColor(color);
        d.setCornerRadius(radius);
        d.setStroke(dp(1), 0xFFE8E1D4);

        return d;
    }

    Button button(String text, int bg, int fg) {

        Button b = new Button(this);

        b.setText(text);
        b.setTextSize(12);
        b.setTextColor(fg);
        b.setAllCaps(false);
        b.setBackground(round(bg, dp(12)));

        return b;
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (list != null) {
            render();
        }
    }
}
