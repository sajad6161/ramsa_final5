
package com.example.amlak;

import android.app.Activity;
import android.content.Intent;
import android.content.ClipData;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.view.View;
import android.widget.*;

import androidx.core.content.FileProvider;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;

public class PropertyFormActivity extends Activity {

    EditText title, address, price, area, rooms, phone, notes;

    Spinner type, documentType, usageType;
    Spinner streetStatus, waterStatus, electricityStatus, gasStatus;

    TextView photoLabel;
    LinearLayout photoContainer;

    ArrayList<String> photos = new ArrayList<>();

    int index = -1;

    private Uri pendingCameraUri;
    private File pendingCameraFile;

    static final int PICK_IMAGES = 44;
    static final int TAKE_PHOTO = 45;

    @Override
    public void onCreate(Bundle b) {
        super.onCreate(b);

        getWindow().getDecorView().setLayoutDirection(
                View.LAYOUT_DIRECTION_RTL
        );

        index = getIntent().getIntExtra("index", -1);

        if (b != null) {
            ArrayList<String> old = b.getStringArrayList("photos");

            if (old != null) {
                photos = old;
            }

            String path = b.getString("pending_camera_path");

            if (path != null) {
                pendingCameraFile = new File(path);

                if (pendingCameraFile.exists()) {
                    pendingCameraUri = FileProvider.getUriForFile(
                            this,
                            getPackageName() + ".fileprovider",
                            pendingCameraFile
                    );
                }
            }
        }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(1);
        root.setPadding(18, 18, 18, 18);
        root.setBackgroundColor(0xFF0D0D0D);

        ScrollView sc = new ScrollView(this);
        sc.addView(root);

        TextView heading = new TextView(this);
        heading.setText(index < 0
                ? "ثبت آگهی جدید"
                : "ویرایش آگهی");
        heading.setTextSize(23);
        heading.setTextColor(0xFFF0D18D);
        heading.setTypeface(null, android.graphics.Typeface.BOLD);
        heading.setGravity(android.view.Gravity.CENTER);
        heading.setPadding(0, dp(10), 0, dp(18));

        root.addView(heading);

        title = field(root, "عنوان ملک *");
        address = field(root, "آدرس و محله *");
        price = field(root, "قیمت به تومان *");
        area = field(root, "متراژ (متر)");
        rooms = field(root, "تعداد اتاق");
        phone = field(root, "شماره تماس مالک");

        type = new Spinner(this);

        ArrayList<String> propertyTypes = new ArrayList<>();

        for (String category : CategoryConfig.names(this)) {
            if (!"همه املاک".equals(category)) {
                propertyTypes.add(category);
            }
        }

        if (propertyTypes.isEmpty()) {
            propertyTypes.add("اجاره مسکونی");
            propertyTypes.add("فروش مسکونی");
            propertyTypes.add("فروش تجاری");
            propertyTypes.add("اجاره تجاری");
            propertyTypes.add("زمین و کلنگی");
            propertyTypes.add("مشارکت");
        }

        type.setAdapter(
                spinnerAdapter(propertyTypes.toArray(new String[0]))
        );

        styleSpinner(type);

        String initialType = getIntent().getStringExtra("type");

        if (initialType != null) {
            setChoice(type, initialType);
        }

        root.addView(type);

        documentType = choice(root, "نوع سند",
                new String[]{
                        "-", "تک‌برگ", "شش‌دانگ",
                        "منگوله‌دار", "قولنامه‌ای",
                        "مشاع", "اوقافی", "سایر"
                });

        usageType = choice(root, "کاربری",
                new String[]{
                        "-", "مسکونی", "تجاری",
                        "اداری", "کشاورزی",
                        "باغی", "صنعتی", "مختلط"
                });

        streetStatus = choice(root, "وضعیت خیابان",
                new String[]{
                        "-", "آسفالت", "بتنی",
                        "خاکی", "سنگ‌فرش",
                        "بن‌بست", "اصلی"
                });

        waterStatus = choice(root, "وضعیت آب",
                new String[]{"-", "دارد", "ندارد", "اشتراکی"});

        electricityStatus = choice(root, "وضعیت برق",
                new String[]{"-", "دارد", "ندارد", "اشتراکی"});

        gasStatus = choice(root, "وضعیت گاز",
                new String[]{"-", "دارد", "ندارد", "اشتراکی"});

        notes = field(root, "توضیحات و امکانات ملک");

        TextView photoHeading = new TextView(this);
        photoHeading.setText("تصاویر آگهی");
        photoHeading.setTextColor(0xFFF0D18D);
        photoHeading.setTextSize(18);
        photoHeading.setPadding(0, dp(20), 0, dp(8));

        root.addView(photoHeading);

        Button camera = button("📷 عکس‌برداری با دوربین");
        root.addView(camera);
        camera.setOnClickListener(v -> openCamera());

        Button gallery = button("▧ انتخاب چند عکس از گالری");
        root.addView(gallery);
        gallery.setOnClickListener(v -> openGallery());

        photoLabel = new TextView(this);
        photoLabel.setTextColor(0xFFFFFFFF);
        photoLabel.setPadding(0, 12, 0, 8);

        root.addView(photoLabel);

        HorizontalScrollView horizontal =
                new HorizontalScrollView(this);

        horizontal.setHorizontalScrollBarEnabled(true);

        photoContainer = new LinearLayout(this);
        photoContainer.setOrientation(LinearLayout.HORIZONTAL);
        photoContainer.setPadding(4, 4, 4, 12);

        horizontal.addView(photoContainer);
        root.addView(horizontal);

        Button save = button(
                index < 0
                        ? "ذخیره آگهی"
                        : "ذخیره تغییرات"
        );

        root.addView(save);
        save.setOnClickListener(v -> save());

        if (index >= 0) {
            load();
        }

        setContentView(sc);
        renderPhotos();
    }

    // اجرای دوربین بدون queryIntentActivities
    private void openCamera() {

        try {

            File directory = getExternalFilesDir(
                    Environment.DIRECTORY_PICTURES
            );

            if (directory == null) {
                directory = new File(getFilesDir(), "pictures");
            }

            if (!directory.exists() && !directory.mkdirs()) {
                throw new Exception(
                        "ساخت پوشه تصاویر ناموفق بود"
                );
            }

            pendingCameraFile = new File(
                    directory,
                    "property_" +
                            System.currentTimeMillis() +
                            ".jpg"
            );

            pendingCameraUri = FileProvider.getUriForFile(
                    this,
                    getPackageName() + ".fileprovider",
                    pendingCameraFile
            );

            Intent intent = new Intent(
                    MediaStore.ACTION_IMAGE_CAPTURE
            );

            intent.putExtra(
                    MediaStore.EXTRA_OUTPUT,
                    pendingCameraUri
            );

            intent.setClipData(
                    ClipData.newRawUri(
                            "property_photo",
                            pendingCameraUri
                    )
            );

            intent.addFlags(
                    Intent.FLAG_GRANT_READ_URI_PERMISSION |
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            );

            startActivityForResult(
                    intent,
                    TAKE_PHOTO
            );

        } catch (android.content.ActivityNotFoundException e) {

            cleanupPendingCamera(true);

            Toast.makeText(
                    this,
                    "برنامه دوربین در گوشی پیدا نشد",
                    Toast.LENGTH_LONG
            ).show();

        } catch (Exception e) {

            cleanupPendingCamera(true);

            Toast.makeText(
                    this,
                    "خطای دوربین: " + e.getMessage(),
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    private void openGallery() {

        try {

            Intent intent = new Intent(
                    Intent.ACTION_OPEN_DOCUMENT
            );

            intent.addCategory(
                    Intent.CATEGORY_OPENABLE
            );

            intent.setType("image/*");

            intent.putExtra(
                    Intent.EXTRA_ALLOW_MULTIPLE,
                    true
            );

            intent.addFlags(
                    Intent.FLAG_GRANT_READ_URI_PERMISSION |
                    Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
            );

            startActivityForResult(
                    intent,
                    PICK_IMAGES
            );

        } catch (Exception e) {

            Toast.makeText(
                    this,
                    "باز کردن گالری ناموفق بود: " +
                            e.getMessage(),
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {

        super.onSaveInstanceState(out);

        out.putStringArrayList("photos", photos);

        if (pendingCameraFile != null) {
            out.putString(
                    "pending_camera_path",
                    pendingCameraFile.getAbsolutePath()
            );
        }
    }

    @Override
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data
    ) {

        super.onActivityResult(
                requestCode,
                resultCode,
                data
        );

        if (requestCode == TAKE_PHOTO) {

            if (resultCode == RESULT_OK) {

                boolean saved = false;

                // بررسی فایل اصلی دوربین
                if (pendingCameraFile != null &&
                        pendingCameraFile.exists() &&
                        isValidImageFile(pendingCameraFile)) {

                    addPhoto(
                            pendingCameraFile.getAbsolutePath()
                    );

                    saved = true;
                }

                // دریافت تصویر کوچک در صورت نبود فایل اصلی
                if (!saved &&
                        data != null &&
                        data.getExtras() != null) {

                    Object obj = data.getExtras().get("data");

                    if (obj instanceof Bitmap) {

                        try {

                            File target = pendingCameraFile;

                            if (target == null) {

                                File dir = new File(
                                        getFilesDir(),
                                        "pictures"
                                );

                                if (!dir.exists()) {
                                    dir.mkdirs();
                                }

                                target = new File(
                                        dir,
                                        "property_" +
                                                System.currentTimeMillis() +
                                                ".jpg"
                                );
                            }

                            try (FileOutputStream out =
                                         new FileOutputStream(target)) {

                                ((Bitmap) obj).compress(
                                        Bitmap.CompressFormat.JPEG,
                                        95,
                                        out
                                );

                                out.flush();
                            }

                            if (isValidImageFile(target)) {

                                addPhoto(
                                        target.getAbsolutePath()
                                );

                                saved = true;
                            }

                        } catch (Exception e) {

                            Toast.makeText(
                                    this,
                                    "ذخیره عکس ناموفق بود: " +
                                            e.getMessage(),
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                    }
                }

                cleanupPendingCamera(!saved);

                if (saved) {

                    renderPhotos();

                    Toast.makeText(
                            this,
                            "عکس با موفقیت اضافه شد",
                            Toast.LENGTH_SHORT
                    ).show();

                } else {

                    Toast.makeText(
                            this,
                            "دوربین عکس معتبری تحویل نداد. دوباره امتحان کنید.",
                            Toast.LENGTH_LONG
                    ).show();
                }

            } else {

                cleanupPendingCamera(true);

                Toast.makeText(
                        this,
                        "عکس‌برداری لغو شد",
                        Toast.LENGTH_SHORT
                ).show();
            }

            return;
        }

        if (requestCode == PICK_IMAGES &&
                resultCode == RESULT_OK &&
                data != null) {

            try {

                if (data.getClipData() != null) {

                    ClipData clip = data.getClipData();

                    for (int i = 0;
                         i < clip.getItemCount();
                         i++) {

                        Uri uri = clip.getItemAt(i).getUri();

                        persist(uri);
                        addPhoto(uri.toString());
                    }

                } else if (data.getData() != null) {

                    Uri uri = data.getData();

                    persist(uri);
                    addPhoto(uri.toString());
                }

                renderPhotos();

            } catch (Exception e) {

                Toast.makeText(
                        this,
                        "خواندن عکس ناموفق بود: " +
                                e.getMessage(),
                        Toast.LENGTH_LONG
                ).show();
            }
        }
    }

    private boolean isValidImageFile(File file) {

        if (file == null ||
                !file.exists() ||
                file.length() <= 0) {
            return false;
        }

        BitmapFactory.Options options =
                new BitmapFactory.Options();

        options.inJustDecodeBounds = true;

        BitmapFactory.decodeFile(
                file.getAbsolutePath(),
                options
        );

        return options.outWidth > 0 &&
                options.outHeight > 0;
    }

    private void addPhoto(String photo) {

        if (photo != null &&
                !photo.trim().isEmpty() &&
                !photos.contains(photo)) {

            photos.add(photo);
        }
    }

    private void cleanupPendingCamera(boolean deleteFile) {

        if (pendingCameraUri != null) {

            try {

                revokeUriPermission(
                        pendingCameraUri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION |
                                Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                );

            } catch (Exception ignored) {
            }
        }

        if (deleteFile &&
                pendingCameraFile != null) {

            try {

                if (pendingCameraFile.exists()) {
                    pendingCameraFile.delete();
                }

            } catch (Exception ignored) {
            }
        }

        pendingCameraUri = null;
        pendingCameraFile = null;
    }

    private void persist(Uri uri) {

        try {

            getContentResolver().takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
            );

        } catch (Exception ignored) {
        }
    }

    private void renderPhotos() {

        if (photoContainer == null ||
                photoLabel == null) {
            return;
        }

        photoContainer.removeAllViews();

        photoLabel.setText(
                photos.size() + " عکس انتخاب شده است"
        );

        for (int i = 0; i < photos.size(); i++) {

            final int position = i;

            LinearLayout item = new LinearLayout(this);

            item.setOrientation(LinearLayout.VERTICAL);

            item.setGravity(
                    android.view.Gravity.CENTER
            );

            item.setPadding(
                    dp(5), dp(5), dp(5), dp(5)
            );

            ImageView image = new ImageView(this);

            LinearLayout.LayoutParams imageParams =
                    new LinearLayout.LayoutParams(
                            dp(110),
                            dp(110)
                    );

            image.setScaleType(
                    ImageView.ScaleType.CENTER_CROP
            );

            image.setBackground(roundField());

            item.addView(image, imageParams);

            try {

                Bitmap bitmap = loadThumbnail(
                        photos.get(i)
                );

                if (bitmap != null) {

                    image.setImageBitmap(bitmap);

                } else {

                    image.setImageResource(
                            android.R.drawable.ic_menu_gallery
                    );
                }

            } catch (Exception e) {

                image.setImageResource(
                        android.R.drawable.ic_menu_gallery
                );
            }

            Button remove = new Button(this);

            remove.setText("حذف عکس");
            remove.setTextSize(11);
            remove.setAllCaps(false);
            remove.setTextColor(0xFFFFFFFF);

            remove.setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(
                            0xFFB3261E
                    )
            );

            remove.setOnClickListener(v ->
                    removePhoto(position)
            );

            item.addView(
                    remove,
                    new LinearLayout.LayoutParams(
                            dp(110),
                            dp(44)
                    )
            );

            photoContainer.addView(
                    item,
                    new LinearLayout.LayoutParams(
                            dp(120),
                            -2
                    )
            );
        }
    }

    private Bitmap loadThumbnail(String value)
            throws Exception {

        if (value == null || value.isEmpty()) {
            return null;
        }

        Uri uri;

        if (value.startsWith("content://") ||
                value.startsWith("file://")) {

            uri = Uri.parse(value);

        } else {

            uri = Uri.fromFile(new File(value));
        }

        BitmapFactory.Options bounds =
                new BitmapFactory.Options();

        bounds.inJustDecodeBounds = true;

        try (InputStream input =
                     getContentResolver().openInputStream(uri)) {

            if (input == null) {
                return null;
            }

            BitmapFactory.decodeStream(
                    input,
                    null,
                    bounds
            );
        }

        if (bounds.outWidth <= 0 ||
                bounds.outHeight <= 0) {
            return null;
        }

        BitmapFactory.Options options =
                new BitmapFactory.Options();

        options.inSampleSize = Math.max(
                1,
                Math.min(
                        bounds.outWidth / 300,
                        bounds.outHeight / 300
                )
        );

        try (InputStream input =
                     getContentResolver().openInputStream(uri)) {

            if (input == null) {
                return null;
            }

            return BitmapFactory.decodeStream(
                    input,
                    null,
                    options
            );
        }
    }

    private void removePhoto(int position) {

        if (position < 0 ||
                position >= photos.size()) {
            return;
        }

        String value = photos.remove(position);

        // فقط فایل‌های متعلق به برنامه حذف می‌شوند
        try {

            if (!value.startsWith("content://") &&
                    !value.startsWith("file://")) {

                File file = new File(value);

                File pictures = getExternalFilesDir(
                        Environment.DIRECTORY_PICTURES
                );

                File internal = new File(
                        getFilesDir(),
                        "pictures"
                );

                String path = file.getCanonicalPath();

                boolean isAppPhoto =
                        (pictures != null &&
                                path.startsWith(
                                        pictures.getCanonicalPath()
                                                + File.separator
                                ))
                                ||
                                path.startsWith(
                                        internal.getCanonicalPath()
                                                + File.separator
                                );

                if (isAppPhoto && file.exists()) {
                    file.delete();
                }
            }

        } catch (Exception ignored) {
        }

        renderPhotos();

        Toast.makeText(
                this,
                "عکس از آگهی حذف شد",
                Toast.LENGTH_SHORT
        ).show();
    }

    void updatePhotoLabel() {

        if (photoLabel != null) {

            photoLabel.setText(
                    photos.size() + " عکس انتخاب شده است"
            );
        }
    }

    EditText field(
            LinearLayout parent,
            String hint
    ) {

        EditText edit = new EditText(this);

        edit.setHint(hint);
        edit.setTextColor(0xFFFFFFFF);
        edit.setHintTextColor(0xFFBDBDBD);
        edit.setTextSize(15);
        edit.setPadding(16, 14, 16, 14);
        edit.setMinHeight(dp(56));
        edit.setBackground(roundField());

        if (hint.contains("توضیحات")) {

            edit.setMinHeight(dp(150));
            edit.setSingleLine(false);

            edit.setGravity(
                    android.view.Gravity.TOP |
                            android.view.Gravity.RIGHT
            );

            edit.setInputType(
                    android.text.InputType.TYPE_CLASS_TEXT |
                            android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE |
                            android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            );
        }

        parent.addView(
                edit,
                new LinearLayout.LayoutParams(
                        -1,
                        -2
                )
        );

        return edit;
    }

    Spinner choice(
            LinearLayout parent,
            String hint,
            String[] values
    ) {

        TextView label = new TextView(this);

        label.setText(hint);
        label.setTextColor(0xFFE2BD78);
        label.setTextSize(14);
        label.setPadding(4, 12, 4, 4);

        parent.addView(label);

        Spinner spinner = new Spinner(this);

        spinner.setAdapter(
                spinnerAdapter(values)
        );

        styleSpinner(spinner);

        parent.addView(
                spinner,
                new LinearLayout.LayoutParams(
                        -1,
                        dp(58)
                )
        );

        return spinner;
    }

    ArrayAdapter<String> spinnerAdapter(
            String[] values
    ) {

        return new ArrayAdapter<String>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                values
        ) {

            @Override
            public View getView(
                    int position,
                    View convertView,
                    android.view.ViewGroup parent
            ) {

                TextView view = (TextView)
                        super.getView(
                                position,
                                convertView,
                                parent
                        );

                view.setTextColor(0xFFF4E8CF);
                view.setTextSize(15);

                view.setGravity(
                        android.view.Gravity.CENTER_VERTICAL |
                                android.view.Gravity.RIGHT
                );

                return view;
            }

            @Override
            public View getDropDownView(
                    int position,
                    View convertView,
                    android.view.ViewGroup parent
            ) {

                TextView view = (TextView)
                        super.getDropDownView(
                                position,
                                convertView,
                                parent
                        );

                view.setTextColor(0xFF29231A);

                view.setBackgroundColor(
                        position % 2 == 0
                                ? 0xFFFFFBF3
                                : 0xFFF2EBDD
                );

                return view;
            }
        };
    }

    void styleSpinner(Spinner spinner) {

        android.graphics.drawable.GradientDrawable bg =
                new android.graphics.drawable.GradientDrawable();

        bg.setColor(0xFF24282D);
        bg.setCornerRadius(dp(13));
        bg.setStroke(dp(2), 0xFFD6AD61);

        spinner.setBackground(bg);

        spinner.setPadding(
                dp(8), dp(4), dp(8), dp(4)
        );
    }

    void setChoice(
            Spinner spinner,
            String value
    ) {

        if (value == null) {
            return;
        }

        for (int i = 0;
             i < spinner.getCount();
             i++) {

            if (spinner.getItemAtPosition(i)
                    .toString()
                    .equals(value)) {

                spinner.setSelection(i);
                return;
            }
        }
    }

    void load() {

        JSONObject o = PropertyStorage
                .getProperties(this)
                .optJSONObject(index);

        if (o == null) {
            finish();
            return;
        }

        title.setText(o.optString("title"));
        address.setText(o.optString("address"));
        price.setText(o.optString("price"));
        area.setText(o.optString("area"));
        rooms.setText(o.optString("rooms"));
        phone.setText(o.optString("phone"));
        notes.setText(o.optString("notes"));

        setChoice(
                documentType,
                o.optString("documentType", "-")
        );

        setChoice(
                usageType,
                o.optString("usageType", "-")
        );

        setChoice(
                streetStatus,
                o.optString("streetStatus", "-")
        );

        setChoice(
                waterStatus,
                o.optString("waterStatus", "-")
        );

        setChoice(
                electricityStatus,
                o.optString("electricityStatus", "-")
        );

        setChoice(
                gasStatus,
                o.optString("gasStatus", "-")
        );

        setChoice(
                type,
                o.optString("type")
        );

        if (photos.isEmpty()) {

            JSONArray array = o.optJSONArray("photos");

            if (array != null) {

                for (int i = 0;
                     i < array.length();
                     i++) {

                    String photo = array.optString(i);

                    if (!photo.isEmpty()) {
                        photos.add(photo);
                    }
                }
            }

            if (photos.isEmpty() &&
                    !o.optString("photo").isEmpty()) {

                photos.add(o.optString("photo"));
            }
        }

        updatePhotoLabel();
    }

    android.graphics.drawable.GradientDrawable roundField() {

        android.graphics.drawable.GradientDrawable d =
                new android.graphics.drawable.GradientDrawable();

        d.setColor(0xFF171717);
        d.setCornerRadius(dp(12));
        d.setStroke(dp(1), 0xFFC7A35B);

        return d;
    }

    Button button(String text) {

        Button b = new Button(this);

        b.setText(text);
        b.setAllCaps(false);
        b.setTextColor(0xFF080808);

        b.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(
                        0xFFC7A35B
                )
        );

        return b;
    }

    int dp(int value) {

        return (int) (
                value *
                        getResources()
                                .getDisplayMetrics()
                                .density
                        + .5f
        );
    }

    void save() {

        String t = title.getText()
                .toString()
                .trim();

        String a = address.getText()
                .toString()
                .trim();

        String p = price.getText()
                .toString()
                .trim();

        if (t.isEmpty() ||
                a.isEmpty() ||
                p.isEmpty()) {

            Toast.makeText(
                    this,
                    "عنوان، آدرس و قیمت الزامی است",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        try {

            JSONObject o = new JSONObject();

            o.put("title", t);
            o.put("address", a);
            o.put("price", p);

            o.put(
                    "area",
                    area.getText().toString().trim()
            );

            o.put(
                    "rooms",
                    rooms.getText().toString().trim()
            );

            o.put(
                    "phone",
                    phone.getText().toString().trim()
            );

            o.put(
                    "type",
                    String.valueOf(type.getSelectedItem())
            );

            o.put(
                    "documentType",
                    String.valueOf(documentType.getSelectedItem())
            );

            o.put(
                    "usageType",
                    String.valueOf(usageType.getSelectedItem())
            );

            o.put(
                    "streetStatus",
                    String.valueOf(streetStatus.getSelectedItem())
            );

            o.put(
                    "waterStatus",
                    String.valueOf(waterStatus.getSelectedItem())
            );

            o.put(
                    "electricityStatus",
                    String.valueOf(electricityStatus.getSelectedItem())
            );

            o.put(
                    "gasStatus",
                    String.valueOf(gasStatus.getSelectedItem())
            );

            o.put(
                    "notes",
                    notes.getText().toString().trim()
            );

            JSONArray array = new JSONArray();

            for (String photo : photos) {
                array.put(photo);
            }

            o.put("photos", array);

            o.put(
                    "photo",
                    photos.isEmpty() ? "" : photos.get(0)
            );

            o.put(
                    "updated",
                    System.currentTimeMillis()
            );

            if (index < 0) {

                PropertyStorage.addProperty(
                        this,
                        o
                );

            } else {

                PropertyStorage.updateProperty(
                        this,
                        index,
                        o
                );
            }

            Toast.makeText(
                    this,
                    "آگهی با موفقیت ذخیره شد",
                    Toast.LENGTH_SHORT
            ).show();

            setResult(RESULT_OK);
            finish();

        } catch (Exception e) {

            Toast.makeText(
                    this,
                    "خطا در ذخیره آگهی: " +
                            e.getMessage(),
                    Toast.LENGTH_LONG
            ).show();
        }
    }
}
