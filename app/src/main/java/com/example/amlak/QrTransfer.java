package com.example.amlak;

import android.app.Activity;
import android.graphics.Bitmap;
import android.util.Base64;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.GZIPOutputStream;
import java.util.zip.GZIPInputStream;

public final class QrTransfer {
    private static final String PREFIX = "RAMSAR_CITY_QR1:";
    private static final int MAX_COMPRESSED_BYTES = 1800;
    private QrTransfer() {}

    public static String encode(JSONArray selected) throws Exception {
        JSONArray clean = new JSONArray();
        for (int i=0; i<selected.length(); i++) {
            JSONObject source = selected.optJSONObject(i);
            if (source == null) continue;
            JSONObject item = new JSONObject(source.toString());
            // مسیر فایل‌های گوشی فرستنده در گوشی گیرنده معتبر نیست.
            item.remove("photos");
            item.remove("photo");
            item.put("photos", new JSONArray());
            item.put("photo", "");
            clean.put(item);
        }
        JSONObject root = new JSONObject();
        root.put("app", "RAMSAR_CITY");
        root.put("version", 1);
        root.put("properties", clean);

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (GZIPOutputStream gzip = new GZIPOutputStream(bytes)) {
            gzip.write(root.toString().getBytes("UTF-8"));
        }
        byte[] compressed = bytes.toByteArray();
        if (compressed.length > MAX_COMPRESSED_BYTES) {
            throw new Exception("حجم اطلاعات برای یک QR زیاد است. تعداد آگهی‌ها را کمتر کنید.");
        }
        return PREFIX + Base64.encodeToString(compressed, Base64.NO_WRAP);
    }

    public static JSONArray decode(String raw) throws Exception {
        if (raw == null || !raw.startsWith(PREFIX)) throw new Exception("این QR متعلق به انتقال آگهی RAMSAR CITY نیست.");
        String encoded = raw.substring(PREFIX.length()).trim();
        byte[] compressed = Base64.decode(encoded, Base64.DEFAULT);
        if (compressed.length == 0 || compressed.length > MAX_COMPRESSED_BYTES) throw new Exception("حجم QR معتبر نیست.");
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (GZIPInputStream gzip = new GZIPInputStream(new ByteArrayInputStream(compressed))) {
            byte[] buffer = new byte[4096];
            int n;
            while ((n = gzip.read(buffer)) != -1) {
                if (out.size() + n > 2 * 1024 * 1024) throw new Exception("اطلاعات QR بیش از حد مجاز است.");
                out.write(buffer, 0, n);
            }
        }
        JSONObject root = new JSONObject(out.toString("UTF-8"));
        if (!"RAMSAR_CITY".equals(root.optString("app")) || root.optInt("version") != 1) throw new Exception("نسخه اطلاعات QR پشتیبانی نمی‌شود.");
        JSONArray properties = root.optJSONArray("properties");
        if (properties == null || properties.length() == 0) throw new Exception("هیچ آگهی‌ای در QR وجود ندارد.");
        return properties;
    }

    public static Bitmap createBitmap(String contents) throws Exception {
        Map<EncodeHintType,Object> hints = new HashMap<>();
        hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.L);
        hints.put(EncodeHintType.MARGIN, 2);
        BitMatrix matrix = new MultiFormatWriter().encode(contents, BarcodeFormat.QR_CODE, 900, 900, hints);
        Bitmap bitmap = Bitmap.createBitmap(matrix.getWidth(), matrix.getHeight(), Bitmap.Config.ARGB_8888);
        for (int y=0; y<matrix.getHeight(); y++) {
            for (int x=0; x<matrix.getWidth(); x++) bitmap.setPixel(x,y,matrix.get(x,y)?0xFF000000:0xFFFFFFFF);
        }
        return bitmap;
    }

    public static int importProperties(Activity activity, JSONArray incoming) throws Exception {
        JSONArray current = PropertyStorage.getProperties(activity);
        java.util.HashSet<String> existing = new java.util.HashSet<>();
        for (int i=0; i<current.length(); i++) {
            JSONObject item=current.optJSONObject(i);
            if(item!=null) existing.add(fingerprint(item));
        }
        int added=0;
        for(int i=0;i<incoming.length();i++) {
            JSONObject item=incoming.optJSONObject(i);
            if(item==null) continue;
            String type=item.optString("type","").trim();
            String title=item.optString("title","").trim();
            String address=item.optString("address","").trim();
            if(type.isEmpty() || title.isEmpty() || address.isEmpty()) continue;
            String key=fingerprint(item);
            if(existing.contains(key)) continue;
            item.put("photos",new JSONArray());
            item.put("photo","");
            current.put(new JSONObject(item.toString()));
            existing.add(key);
            added++;
        }
        if(added==0) throw new Exception("آگهی جدید و معتبری برای افزودن پیدا نشد.");
        PropertyStorage.saveProperties(activity,current);
        return added;
    }

    private static String fingerprint(JSONObject item) {
        String[] keys={"type","title","address","area","price","phone","documentType","usageType","streetStatus"};
        StringBuilder b=new StringBuilder();
        for(String k:keys) b.append(item.optString(k,"").trim().toLowerCase(java.util.Locale.ROOT)).append('|');
        return b.toString();
    }
}
