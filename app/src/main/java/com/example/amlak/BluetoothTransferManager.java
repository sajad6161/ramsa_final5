package com.example.amlak;

import android.content.Context;
import android.net.Uri;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Locale;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/** Creates and imports complete RAMSAR CITY property-transfer packages. */
public final class BluetoothTransferManager {

    private BluetoothTransferManager() {}

    public static File createPackage(Context context, JSONArray properties) throws Exception {
        if (properties == null || properties.length() == 0) {
            throw new Exception("هیچ آگهی‌ای برای انتقال انتخاب نشده است.");
        }

        File packageFile = new File(context.getCacheDir(),
                "ramsar_transfer_" + System.currentTimeMillis() + ".zip");
        JSONArray exported = new JSONArray();
        JSONArray categories = new JSONArray();
        for (String category : CategoryConfig.names(context)) categories.put(category);

        try (ZipOutputStream zip = new ZipOutputStream(new FileOutputStream(packageFile))) {
            for (int i = 0; i < properties.length(); i++) {
                JSONObject original = properties.optJSONObject(i);
                if (original == null) continue;

                // Keep every property field; only replace sender-local photo paths with ZIP entries.
                JSONObject item = new JSONObject(original.toString());
                JSONArray sourcePhotos = item.optJSONArray("photos");
                if (sourcePhotos == null || sourcePhotos.length() == 0) {
                    sourcePhotos = new JSONArray();
                    String single = item.optString("photo", "");
                    if (!single.trim().isEmpty()) sourcePhotos.put(single);
                }

                JSONArray packagedPhotos = new JSONArray();
                for (int j = 0; j < sourcePhotos.length(); j++) {
                    String source = sourcePhotos.optString(j, "").trim();
                    if (source.isEmpty()) continue;
                    String entryName = "photos/property_" + i + "_" + j + ".jpg";
                    try (InputStream input = openPhoto(context, source)) {
                        if (input == null) {
                            throw new Exception("تصویر آگهی قابل خواندن نیست: " + source);
                        }
                        zip.putNextEntry(new ZipEntry(entryName));
                        byte[] buffer = new byte[16 * 1024];
                        int count;
                        while ((count = input.read(buffer)) != -1) zip.write(buffer, 0, count);
                        zip.closeEntry();
                    } catch (Exception photoError) {
                        throw new Exception("انتقال تصویر آگهی " + (i + 1)
                                + " ناموفق بود. بسته ناقص ساخته نشد. جزئیات: "
                                + photoError.getMessage(), photoError);
                    }
                    packagedPhotos.put("zip:" + entryName);
                }

                item.put("photos", packagedPhotos);
                if (packagedPhotos.length() > 0) item.put("photo", packagedPhotos.optString(0));
                else item.remove("photo");
                exported.put(item);
            }

            if (exported.length() == 0) throw new Exception("آگهی معتبر برای انتقال پیدا نشد.");
            writeZipEntry(zip, "properties.json", exported.toString());
            // Category names/order are part of the package so the receiver can map the
            // source category to its own customized category instead of losing the listing.
            writeZipEntry(zip, "categories.json", categories.toString());
        } catch (Exception e) {
            // Never leave a seemingly valid but incomplete transfer file behind.
            //noinspection ResultOfMethodCallIgnored
            packageFile.delete();
            throw e;
        }
        return packageFile;
    }

    private static void writeZipEntry(ZipOutputStream zip, String name, String value) throws Exception {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(value.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    public static int countPackageProperties(File packageFile) throws Exception {
        try (ZipFile zip = new ZipFile(packageFile)) {
            ZipEntry entry = zip.getEntry("properties.json");
            if (entry == null) throw new Exception("فایل اطلاعات املاک پیدا نشد.");
            return readJsonArray(zip, entry).length();
        }
    }

    private static JSONArray readJsonArray(ZipFile zip, ZipEntry entry) throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (InputStream in = zip.getInputStream(entry)) {
            byte[] buffer = new byte[8192];
            int n;
            while ((n = in.read(buffer)) != -1) {
                if (bytes.size() + n > 32 * 1024 * 1024) {
                    throw new Exception("حجم اطلاعات داخل بسته بیش از حد مجاز است.");
                }
                bytes.write(buffer, 0, n);
            }
        }
        return new JSONArray(new String(bytes.toByteArray(), StandardCharsets.UTF_8));
    }

    private static String fingerprint(JSONObject item) {
        String[] keys = {"type", "title", "address", "area", "price", "phone",
                "documentType", "usageType", "streetStatus"};
        StringBuilder value = new StringBuilder();
        for (String key : keys) {
            value.append(item.optString(key, "").trim().toLowerCase(Locale.ROOT)).append('|');
        }
        if (value.toString().replace("|", "").trim().isEmpty()) return item.toString();
        return value.toString();
    }

    public static int importPackage(Context context, File packageFile) throws Exception {
        JSONArray current = PropertyStorage.getProperties(context);
        HashSet<String> existing = new HashSet<>();
        for (int i = 0; i < current.length(); i++) {
            JSONObject old = current.optJSONObject(i);
            if (old != null) existing.add(fingerprint(old));
        }

        int imported = 0;
        try (ZipFile zip = new ZipFile(packageFile)) {
            ZipEntry jsonEntry = zip.getEntry("properties.json");
            if (jsonEntry == null) throw new Exception("فایل اطلاعات املاک پیدا نشد.");
            JSONArray properties = readJsonArray(zip, jsonEntry);
            JSONArray sourceCategories = new JSONArray();
            ZipEntry categoryEntry = zip.getEntry("categories.json");
            if (categoryEntry != null) sourceCategories = readJsonArray(zip, categoryEntry);

            for (int i = 0; i < properties.length(); i++) {
                JSONObject item = properties.optJSONObject(i);
                if (item == null) continue;

                // Resolve the source type into a category that actually exists on the receiver.
                String sourceType = item.optString("type", "").trim();
                if (!sourceType.isEmpty()) {
                    String destinationType = resolveDestinationCategory(context, sourceType, sourceCategories);
                    item.put("type", destinationType);
                }

                // Check duplicates before restoring image files so repeated imports do not
                // leave unreferenced copies in the receiver's private storage.
                String key = fingerprint(item);
                if (existing.contains(key)) continue;

                JSONArray photos = item.optJSONArray("photos");
                JSONArray restoredPhotos = new JSONArray();
                if (photos != null) {
                    for (int j = 0; j < photos.length(); j++) {
                        String value = photos.optString(j, "");
                        if (!value.startsWith("zip:")) continue;
                        String entryName = value.substring(4);
                        // Reject path traversal and references outside the photos directory.
                        if (!entryName.startsWith("photos/") || entryName.contains("..") || entryName.startsWith("/")) {
                            throw new Exception("مسیر تصویر داخل فایل انتقال معتبر نیست.");
                        }
                        ZipEntry photoEntry = zip.getEntry(entryName);
                        if (photoEntry == null) throw new Exception("یکی از تصاویر آگهی در بسته پیدا نشد: " + entryName);

                        File destination = new File(context.getFilesDir(),
                                "received_" + UUID.randomUUID() + ".jpg");
                        try (InputStream input = zip.getInputStream(photoEntry);
                             OutputStream output = new FileOutputStream(destination)) {
                            byte[] buffer = new byte[16 * 1024];
                            int count;
                            while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
                        } catch (Exception e) {
                            //noinspection ResultOfMethodCallIgnored
                            destination.delete();
                            throw new Exception("ذخیره یکی از تصاویر در گوشی مقصد ناموفق بود.", e);
                        }
                        restoredPhotos.put(destination.getAbsolutePath());
                    }
                }

                item.put("photos", restoredPhotos);
                if (restoredPhotos.length() > 0) item.put("photo", restoredPhotos.optString(0));
                else item.remove("photo");

                current.put(new JSONObject(item.toString()));
                existing.add(key);
                imported++;
            }
        }

        if (imported == 0) throw new Exception("آگهی جدید و معتبری برای افزودن پیدا نشد؛ ممکن است همه آگهی‌ها قبلاً دریافت شده باشند.");
        PropertyStorage.saveProperties(context, current);
        return imported;
    }

    /**
     * Match an imported listing to the same category on the receiving device.
     * Category positions are deliberately never used: users may reorder or
     * customize their category lists independently on each device.
     */
    private static String resolveDestinationCategory(Context context, String sourceType,
                                                       JSONArray sourceCategories) throws Exception {
        String source = sourceType == null ? "" : sourceType.trim();
        if (source.isEmpty() || "همه املاک".equals(source)) {
            throw new Exception("دسته‌بندی آگهی انتقالی معتبر نیست.");
        }

        String sourceKey = normalizeCategory(source);
        String[] destination = CategoryConfig.names(context);

        // Exact semantic match after removing Persian/Arabic typography differences.
        for (String name : destination) {
            if (!"همه املاک".equals(name)
                    && normalizeCategory(name).equals(sourceKey)) {
                return name;
            }
        }

        // Preserve compatibility with the two usual labels for land/old buildings.
        if (isLandCategory(source)) {
            for (String name : destination) {
                if (isLandCategory(name)) return name;
            }
        }

        // A renamed/custom category cannot safely be guessed by its row number.
        // Add the sender's exact label so the imported listing remains accessible
        // from a correctly named category instead of appearing under another type.
        if (destination.length >= 20) {
            throw new Exception("در برنامه مقصد ظرفیت دسته‌بندی جدید وجود ندارد. ابتدا یک دسته‌بندی آزاد کنید.");
        }
        if (source.length() > 32 || source.indexOf('\n') >= 0 || source.indexOf('\r') >= 0) {
            throw new Exception("نام دسته‌بندی انتقالی معتبر نیست یا بیش از حد طولانی است.");
        }

        String[] destinationIcons = CategoryConfig.icons(context);
        String[] names = new String[destination.length + 1];
        String[] icons = new String[destination.length + 1];
        System.arraycopy(destination, 0, names, 0, destination.length);
        System.arraycopy(destinationIcons, 0, icons, 0, destination.length);
        names[destination.length] = source;
        icons[destination.length] = "◆";

        if (!CategoryConfig.save(context, joinLines(names), joinLines(icons))) {
            throw new Exception("ذخیره دسته‌بندی «" + source + "» در گوشی مقصد ناموفق بود.");
        }
        return source;
    }

    /** Normalize invisible characters and common Arabic/Persian letter variants. */
    private static String normalizeCategory(String value) {
        if (value == null) return "";
        return value.trim()
                .replace(String.valueOf((char) 0x200c), "")
                .replace(String.valueOf((char) 0x200f), "")
                .replace(String.valueOf((char) 0x200e), "")
                .replace("ي", "ی")
                .replace("ك", "ک")
                .replace(" ", "")
                .replace("ـ", "")
                .toLowerCase(Locale.ROOT);
    }

    private static boolean isLandCategory(String value) {
        if (value == null) return false;
        String normalized = normalizeCategory(value).replace("و", "");
        return normalized.contains("زمین") && normalized.contains("کلنگی");
    }

    private static String joinLines(String[] values) {
        StringBuilder out = new StringBuilder();
        for (String value : values) {
            if (out.length() > 0) out.append('\n');
            out.append(value);
        }
        return out.toString();
    }

    private static InputStream openPhoto(Context context, String path) throws Exception {
        if (path.startsWith("content://")) return context.getContentResolver().openInputStream(Uri.parse(path));
        if (path.startsWith("file://")) return new FileInputStream(new File(Uri.parse(path).getPath()));
        return new FileInputStream(new File(path));
    }
}
