package com.nusantara.stealthlocation;

import android.text.TextUtils;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class GeocoderClient {
    public static final class AddressDetail {
        public final double lat;
        public final double lng;
        public final String road;
        public final String area;
        public final String city;
        public final String state;
        public final String postcode;
        public final String fullAddress;
        public final String source;

        public AddressDetail(double lat, double lng, String road, String area, String city,
                             String state, String postcode, String fullAddress, String source) {
            this.lat = lat;
            this.lng = lng;
            this.road = road;
            this.area = area;
            this.city = city;
            this.state = state;
            this.postcode = postcode;
            this.fullAddress = fullAddress;
            this.source = source;
        }

        public String primaryLine() {
            if (!TextUtils.isEmpty(road)) return road;
            if (!TextUtils.isEmpty(area)) return area;
            if (!TextUtils.isEmpty(city)) return city;
            return String.format(Locale.US, "%.6f, %.6f", lat, lng);
        }

        public String secondaryLine() {
            StringBuilder sb = new StringBuilder();
            appendPart(sb, area);
            appendPart(sb, city);
            appendPart(sb, state);
            appendPart(sb, postcode);
            if (sb.length() == 0 && !TextUtils.isEmpty(fullAddress)) return fullAddress;
            return sb.toString();
        }

        public String copyFullText() {
            StringBuilder sb = new StringBuilder();
            if (!TextUtils.isEmpty(road)) sb.append("Jalan: ").append(road).append("\n");
            if (!TextUtils.isEmpty(area)) sb.append("Kelurahan/Kec: ").append(area).append("\n");
            if (!TextUtils.isEmpty(city)) sb.append("Kota/Kab: ").append(city).append("\n");
            if (!TextUtils.isEmpty(state)) sb.append("Provinsi: ").append(state).append("\n");
            if (!TextUtils.isEmpty(postcode)) sb.append("Kode Pos: ").append(postcode).append("\n");
            if (!TextUtils.isEmpty(fullAddress)) sb.append("Alamat: ").append(fullAddress).append("\n");
            sb.append(String.format(Locale.US, "Koordinat: %.6f, %.6f", lat, lng));
            return sb.toString();
        }

        private static void appendPart(StringBuilder sb, String s) {
            if (TextUtils.isEmpty(s)) return;
            if (sb.length() > 0) sb.append(", ");
            sb.append(s);
        }
    }

    public static final class SearchItem {
        public final String title;
        public final String subtitle;
        public final double lat;
        public final double lng;

        public SearchItem(String title, String subtitle, double lat, double lng) {
            this.title = title;
            this.subtitle = subtitle;
            this.lat = lat;
            this.lng = lng;
        }
    }

    private static String httpGet(String urlStr) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setConnectTimeout(6000);
        conn.setReadTimeout(7000);
        conn.setRequestMethod("GET");
        conn.setRequestProperty("User-Agent", "NusantaraStealthGPS/1.0 (Android 10)");
        conn.setRequestProperty("Accept-Language", "id,en;q=0.8");
        int code = conn.getResponseCode();
        if (code != 200) {
            conn.disconnect();
            throw new Exception("HTTP " + code);
        }
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
        } finally {
            conn.disconnect();
        }
        return sb.toString();
    }

    public static AddressDetail reverse(double lat, double lng) {
        // 1. OpenStreetMap Nominatim Open API
        try {
            String u = String.format(Locale.US,
                    "https://nominatim.openstreetmap.org/reverse?format=jsonv2&addressdetails=1&lat=%.6f&lon=%.6f&zoom=18",
                    lat, lng);
            JSONObject obj = new JSONObject(httpGet(u));
            JSONObject addr = obj.optJSONObject("address");
            String road = "";
            String area = "";
            String city = "";
            String state = "";
            String postcode = "";
            if (addr != null) {
                String house = addr.optString("house_number", "");
                road = firstNonEmpty(addr, "road", "pedestrian", "footway", "residential", "amenity", "building");
                if (!TextUtils.isEmpty(house) && !TextUtils.isEmpty(road)) {
                    road = road + " No. " + house;
                }
                area = firstNonEmpty(addr, "village", "suburb", "neighbourhood", "city_district", "hamlet");
                city = firstNonEmpty(addr, "city", "town", "county", "municipality", "regency");
                state = firstNonEmpty(addr, "state", "region");
                postcode = addr.optString("postcode", "");
            }
            String full = obj.optString("display_name", "");
            return new AddressDetail(lat, lng, road, area, city, state, postcode, full, "OpenStreetMap Nominatim");
        } catch (Throwable ignored) {}

        // 2. Photon Komoot Open API fallback
        try {
            String u = String.format(Locale.US,
                    "https://photon.komoot.io/reverse?lat=%.6f&lon=%.6f", lat, lng);
            JSONObject obj = new JSONObject(httpGet(u));
            JSONArray feats = obj.optJSONArray("features");
            if (feats != null && feats.length() > 0) {
                JSONObject p = feats.getJSONObject(0).optJSONObject("properties");
                if (p != null) {
                    String road = firstNonEmpty(p, "street", "name");
                    String area = firstNonEmpty(p, "district", "locality");
                    String city = firstNonEmpty(p, "city", "county");
                    String state = p.optString("state", "");
                    String pc = p.optString("postcode", "");
                    String full = joinNonEmpty(", ", road, area, city, state, pc);
                    return new AddressDetail(lat, lng, road, area, city, state, pc, full, "Photon Open API");
                }
            }
        } catch (Throwable ignored) {}

        return new AddressDetail(lat, lng, "", "", "", "", "",
                String.format(Locale.US, "%.6f, %.6f", lat, lng), "Offline");
    }

    public static List<SearchItem> search(String query) {
        List<SearchItem> out = new ArrayList<>();
        if (TextUtils.isEmpty(query)) return out;
        String q = query.trim();

        // Direct lat, lng coordinate input support
        String[] parts = q.split("[,\\s]+");
        if (parts.length == 2) {
            try {
                double la = Double.parseDouble(parts[0]);
                double lo = Double.parseDouble(parts[1]);
                if (la >= -90 && la <= 90 && lo >= -180 && lo <= 180) {
                    out.add(new SearchItem(
                            String.format(Locale.US, "Koordinat %.6f, %.6f", la, lo),
                            "Langsung pindah pin ke koordinat", la, lo));
                    return out;
                }
            } catch (Throwable ignored) {}
        }

        // 1. Nominatim search
        try {
            String enc = URLEncoder.encode(q, "UTF-8");
            String body = httpGet("https://nominatim.openstreetmap.org/search?format=jsonv2&limit=6&addressdetails=1&q=" + enc);
            JSONArray arr = new JSONArray(body);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                double la = Double.parseDouble(o.getString("lat"));
                double lo = Double.parseDouble(o.getString("lon"));
                String disp = o.optString("display_name", "");
                String name = o.optString("name", "");
                if (TextUtils.isEmpty(name)) {
                    int comma = disp.indexOf(',');
                    name = comma > 0 ? disp.substring(0, comma) : disp;
                }
                out.add(new SearchItem(name, disp, la, lo));
            }
            if (!out.isEmpty()) return out;
        } catch (Throwable ignored) {}

        // 2. Photon Komoot search fallback
        try {
            String enc = URLEncoder.encode(q, "UTF-8");
            JSONObject root = new JSONObject(httpGet("https://photon.komoot.io/api/?limit=6&q=" + enc));
            JSONArray feats = root.optJSONArray("features");
            if (feats != null) {
                for (int i = 0; i < feats.length(); i++) {
                    JSONObject f = feats.getJSONObject(i);
                    JSONArray coords = f.getJSONObject("geometry").getJSONArray("coordinates");
                    double lo = coords.getDouble(0);
                    double la = coords.getDouble(1);
                    JSONObject p = f.getJSONObject("properties");
                    String title = firstNonEmpty(p, "name", "street", "city");
                    String sub = joinNonEmpty(", ", p.optString("street", ""), p.optString("district", ""),
                            p.optString("city", ""), p.optString("state", ""), p.optString("country", ""));
                    out.add(new SearchItem(TextUtils.isEmpty(title) ? sub : title, sub, la, lo));
                }
            }
        } catch (Throwable ignored) {}

        return out;
    }

    private static String firstNonEmpty(JSONObject obj, String... keys) {
        for (String k : keys) {
            String v = obj.optString(k, "");
            if (!TextUtils.isEmpty(v)) return v;
        }
        return "";
    }

    private static String joinNonEmpty(String sep, String... items) {
        StringBuilder sb = new StringBuilder();
        for (String it : items) {
            if (!TextUtils.isEmpty(it)) {
                if (sb.length() > 0) sb.append(sep);
                sb.append(it);
            }
        }
        return sb.toString();
    }
}
