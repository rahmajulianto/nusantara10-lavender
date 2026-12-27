package com.nusantara.stealthlocation;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.location.Location;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class MainActivity extends Activity {
    private static final String PREFS = "stealth_gps_prefs";
    private static final String KEY_FAVS = "favorites_json";
    private static final String KEY_LAST_LAT = "last_lat";
    private static final String KEY_LAST_LNG = "last_lng";

    private final Handler mUi = new Handler(Looper.getMainLooper());
    private final ExecutorService mNet = Executors.newFixedThreadPool(2);

    private WebView mWeb;
    private EditText mSearchInput;
    private ListView mSearchList;
    private View mSearchDropdownCard;
    private TextView mBtnGoogle;
    private TextView mBtnOsm;
    private TextView mBtnSat;
    private TextView mBtnGps;
    private TextView mStatusPill;
    private TextView mStreetTitle;
    private TextView mAreaSubtitle;
    private TextView mCoordLine;
    private Switch mDriftSwitch;
    private Button mStartStopBtn;

    private double mLat = -7.566600;
    private double mLng = 110.816700;
    private String mEngine = "google";
    private boolean mSatellite = false;
    private GeocoderClient.AddressDetail mCurrentDetail = null;
    private final List<GeocoderClient.SearchItem> mSearchResults = new ArrayList<>();
    private Runnable mPendingGeocode;
    private Runnable mPendingSearch;
    private boolean mDark = false;

    private final BroadcastReceiver mStatusRx = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            updateMockUi();
        }
    };

    private int dp(float v) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
    }

    private GradientDrawable pill(int fillColor, int strokeColor, float strokeDp, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fillColor);
        g.setCornerRadius(dp(radiusDp));
        if (strokeDp > 0 && strokeColor != 0) {
            g.setStroke(dp(strokeDp), strokeColor);
        }
        return g;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mDark = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;

        SharedPreferences sp = getSharedPreferences(PREFS, MODE_PRIVATE);
        if (MockLocationService.isPersistedActive(this)) {
            SharedPreferences msp = getSharedPreferences(MockLocationService.PREFS_MOCK, MODE_PRIVATE);
            mLat = MockLocationService.sRunning ? MockLocationService.sActiveLat
                    : Double.longBitsToDouble(msp.getLong(MockLocationService.KEY_LAT, Double.doubleToRawLongBits(-7.566600)));
            mLng = MockLocationService.sRunning ? MockLocationService.sActiveLng
                    : Double.longBitsToDouble(msp.getLong(MockLocationService.KEY_LNG, Double.doubleToRawLongBits(110.816700)));
            MockLocationService.sActiveLat = mLat;
            MockLocationService.sActiveLng = mLng;
            if (!MockLocationService.sRunning) {
                Intent rs = new Intent(this, MockLocationService.class);
                rs.setAction(MockLocationService.ACTION_START);
                rs.putExtra(MockLocationService.EXTRA_LAT, mLat);
                rs.putExtra(MockLocationService.EXTRA_LNG, mLng);
                rs.putExtra(MockLocationService.EXTRA_LABEL, msp.getString(MockLocationService.KEY_LABEL, ""));
                rs.putExtra(MockLocationService.EXTRA_DRIFT, msp.getBoolean(MockLocationService.KEY_DRIFT, true));
                try { startForegroundService(rs); } catch (Throwable ignored) {}
            }
        } else {
            mLat = Double.longBitsToDouble(sp.getLong(KEY_LAST_LAT, Double.doubleToRawLongBits(-7.566600)));
            mLng = Double.longBitsToDouble(sp.getLong(KEY_LAST_LNG, Double.doubleToRawLongBits(110.816700)));
        }

        // Edge-to-edge full-screen MD3 layout
        int flags = View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN;
        if (!mDark) flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        getWindow().getDecorView().setSystemUiVisibility(flags);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(mDark ? 0xFF130B0C : 0xFFFDF8F6);

        // 1. Full-screen WebView Map
        mWeb = new WebView(this);
        WebSettings ws = mWeb.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setDatabaseEnabled(true);
        ws.setCacheMode(WebSettings.LOAD_DEFAULT);
        ws.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        ws.setSupportZoom(true);
        ws.setBuiltInZoomControls(false);
        mWeb.setWebChromeClient(new WebChromeClient());
        mWeb.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                mWeb.evaluateJavascript(
                        String.format(Locale.US, "window.moveToLocation(%.6f, %.6f, 16, true);", mLat, mLng), null);
                updateMockUi();
            }
        });
        mWeb.addJavascriptInterface(new MapJsBridge(), "AndroidBridge");
        ws.setUserAgentString("Mozilla/5.0 (Linux; Android 10; Redmi Note 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36");
        loadBundledMapHtml();
        root.addView(mWeb, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // 1b. Subtle top status bar scrim in Dark Mode so white clock/signal icons stay crisp over bright maps
        if (mDark) {
            View statusScrim = new View(this);
            android.graphics.drawable.GradientDrawable sg = new android.graphics.drawable.GradientDrawable(
                    android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[] { 0xCC130B0C, 0x00130B0C });
            statusScrim.setBackground(sg);
            root.addView(statusScrim, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, dp(42), Gravity.TOP));
        }

        // 2. Top Floating MD3 Search Bar + Engine Toggle Row
        LinearLayout topOverlay = new LinearLayout(this);
        topOverlay.setOrientation(LinearLayout.VERTICAL);
        topOverlay.setPadding(dp(14), dp(38), dp(14), dp(8));

        int surfaceCard = mDark ? 0xF21F1214 : 0xF5FFFFFF;
        int strokeSoft = mDark ? 0x55DC2626 : 0x44B91C1C;
        int txtPri = mDark ? 0xFFFAF2F2 : 0xFF1C1212;
        int txtSec = mDark ? 0xFFC9B2B2 : 0xFF5E4A4A;

        // Floating Search Pill
        LinearLayout searchBar = new LinearLayout(this);
        searchBar.setOrientation(LinearLayout.HORIZONTAL);
        searchBar.setGravity(Gravity.CENTER_VERTICAL);
        searchBar.setBackground(pill(surfaceCard, strokeSoft, 1.2f, 28));
        searchBar.setElevation(dp(6));
        searchBar.setPadding(dp(16), dp(4), dp(8), dp(4));

        mSearchInput = new EditText(this);
        mSearchInput.setHint("Cari jalan, tempat, atau lat, lng...");
        mSearchInput.setHintTextColor(txtSec);
        mSearchInput.setTextColor(txtPri);
        mSearchInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        mSearchInput.setSingleLine(true);
        mSearchInput.setBackground(null);
        mSearchInput.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        mSearchInput.setPadding(0, dp(10), dp(8), dp(10));
        LinearLayout.LayoutParams etLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        searchBar.addView(mSearchInput, etLp);

        TextView clearBtn = makeIconChip("✕", mDark ? 0xFF2D1A1C : 0xFFF5E6E6, txtPri);
        clearBtn.setVisibility(View.GONE);
        clearBtn.setOnClickListener(v -> {
            mSearchInput.setText("");
            hideSearchDropdown();
        });
        searchBar.addView(clearBtn);

        TextView favBtn = makeIconChip("★", 0xFF166534, 0xFFF5C542);
        LinearLayout.LayoutParams favLp = new LinearLayout.LayoutParams(dp(38), dp(38));
        favLp.setMarginStart(dp(6));
        favBtn.setOnClickListener(v -> showFavoritesDialog());
        searchBar.addView(favBtn, favLp);

        topOverlay.addView(searchBar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Search Results Dropdown Card
        mSearchDropdownCard = new FrameLayout(this);
        mSearchDropdownCard.setBackground(pill(surfaceCard, strokeSoft, 1f, 20));
        mSearchDropdownCard.setElevation(dp(8));
        mSearchDropdownCard.setVisibility(View.GONE);
        mSearchList = new ListView(this);
        mSearchList.setDividerHeight(1);
        ((FrameLayout) mSearchDropdownCard).addView(mSearchList, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(240)));
        LinearLayout.LayoutParams ddLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ddLp.topMargin = dp(6);
        topOverlay.addView(mSearchDropdownCard, ddLp);

        // Segmented Map Engine & Layer Row
        LinearLayout chipRow = new LinearLayout(this);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        chipRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams crLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        crLp.topMargin = dp(8);

        mBtnGoogle = makeToggleChip("Google Maps");
        mBtnGoogle.setOnClickListener(v -> {
            mEngine = "google";
            mWeb.evaluateJavascript("window.setEngine('google');", null);
            updateEngineChips();
            if (mCurrentDetail == null || "Offline".equals(mCurrentDetail.source)) scheduleReverseGeocode(mLat, mLng);
        });
        chipRow.addView(mBtnGoogle);

        mBtnOsm = makeToggleChip("OpenStreetMap");
        LinearLayout.LayoutParams osmLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(36));
        osmLp.setMarginStart(dp(8));
        mBtnOsm.setOnClickListener(v -> {
            mEngine = "osm";
            mWeb.evaluateJavascript("window.setEngine('osm');", null);
            updateEngineChips();
            if (mCurrentDetail == null || "Offline".equals(mCurrentDetail.source)) scheduleReverseGeocode(mLat, mLng);
        });
        chipRow.addView(mBtnOsm, osmLp);

        View spacer = new View(this);
        chipRow.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1f));

        mBtnSat = makeToggleChip("Satelit");
        mBtnSat.setOnClickListener(v -> {
            mSatellite = !mSatellite;
            mWeb.evaluateJavascript("window.setSatellite(" + (mSatellite ? "true" : "false") + ");", null);
            updateEngineChips();
        });
        chipRow.addView(mBtnSat);

        mBtnGps = makeToggleChip("GPS");
        TextView myLocBtn = mBtnGps;
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(36));
        glp.setMarginStart(dp(6));
        myLocBtn.setOnClickListener(v -> jumpToCurrentDeviceLocation());
        chipRow.addView(myLocBtn, glp);

        topOverlay.addView(chipRow, crLp);
        root.addView(topOverlay, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP));

        // 2b. Floating Right-Side MD3 Zoom In (+) / Zoom Out (-) Controls
        LinearLayout zoomBox = new LinearLayout(this);
        zoomBox.setOrientation(LinearLayout.VERTICAL);
        zoomBox.setBackground(pill(surfaceCard, mDark ? 0x88DC2626 : 0x55B91C1C, 1.3f, 24));
        zoomBox.setElevation(dp(8));

        TextView btnZoomIn = new TextView(this);
        btnZoomIn.setText("+");
        btnZoomIn.setContentDescription("Zoom In");
        btnZoomIn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        btnZoomIn.setTypeface(Typeface.DEFAULT_BOLD);
        btnZoomIn.setGravity(Gravity.CENTER);
        btnZoomIn.setTextColor(mDark ? 0xFFFAF2F2 : 0xFFB91C1C);
        btnZoomIn.setOnClickListener(v -> mWeb.evaluateJavascript("window.zoomIn();", null));
        zoomBox.addView(btnZoomIn, new LinearLayout.LayoutParams(dp(48), dp(48)));

        View zoomDiv = new View(this);
        zoomDiv.setBackgroundColor(mDark ? 0x44FAF2F2 : 0x22B91C1C);
        LinearLayout.LayoutParams divLp = new LinearLayout.LayoutParams(dp(30), dp(1));
        divLp.gravity = Gravity.CENTER_HORIZONTAL;
        zoomBox.addView(zoomDiv, divLp);

        TextView btnZoomOut = new TextView(this);
        btnZoomOut.setText("−");
        btnZoomOut.setContentDescription("Zoom Out");
        btnZoomOut.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        btnZoomOut.setTypeface(Typeface.DEFAULT_BOLD);
        btnZoomOut.setGravity(Gravity.CENTER);
        btnZoomOut.setTextColor(mDark ? 0xFFFAF2F2 : 0xFFB91C1C);
        btnZoomOut.setOnClickListener(v -> mWeb.evaluateJavascript("window.zoomOut();", null));
        zoomBox.addView(btnZoomOut, new LinearLayout.LayoutParams(dp(48), dp(48)));

        FrameLayout.LayoutParams zLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.END | Gravity.BOTTOM);
        zLp.setMargins(0, 0, dp(14), dp(330));
        root.addView(zoomBox, zLp);

        // 3. Bottom MD3 Street Detail & Start/Stop Control Card
        LinearLayout sheet = new LinearLayout(this);
        sheet.setOrientation(LinearLayout.VERTICAL);
        sheet.setBackground(pill(surfaceCard, mDark ? 0x88DC2626 : 0x55B91C1C, 1.3f, 26));
        sheet.setElevation(dp(12));
        sheet.setPadding(dp(16), dp(14), dp(16), dp(16));

        // Top row of sheet: Status Pill + Micro-Drift Switch
        LinearLayout statusRow = new LinearLayout(this);
        statusRow.setOrientation(LinearLayout.HORIZONTAL);
        statusRow.setGravity(Gravity.CENTER_VERTICAL);

        mStatusPill = new TextView(this);
        mStatusPill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        mStatusPill.setTypeface(Typeface.DEFAULT_BOLD);
        mStatusPill.setPadding(dp(12), dp(5), dp(12), dp(5));
        statusRow.addView(mStatusPill);

        statusRow.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));

        TextView driftLbl = new TextView(this);
        driftLbl.setText("Drift 1m");
        driftLbl.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        driftLbl.setTextColor(txtSec);
        driftLbl.setPadding(0, 0, dp(6), 0);
        statusRow.addView(driftLbl);

        mDriftSwitch = new Switch(this);
        mDriftSwitch.setChecked(MockLocationService.sDriftEnabled);
        mDriftSwitch.setOnCheckedChangeListener((b, c) -> MockLocationService.sDriftEnabled = c);
        statusRow.addView(mDriftSwitch);

        sheet.addView(statusRow, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Street Name Headline
        mStreetTitle = new TextView(this);
        mStreetTitle.setText("Memuat detail jalan...");
        mStreetTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        mStreetTitle.setTypeface(Typeface.DEFAULT_BOLD);
        mStreetTitle.setTextColor(txtPri);
        mStreetTitle.setMaxLines(2);
        mStreetTitle.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams stLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        stLp.topMargin = dp(8);
        sheet.addView(mStreetTitle, stLp);

        // Area / Kelurahan / City / Postcode
        mAreaSubtitle = new TextView(this);
        mAreaSubtitle.setText("Geser peta atau tap lokasi mana saja");
        mAreaSubtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        mAreaSubtitle.setTextColor(txtSec);
        mAreaSubtitle.setMaxLines(2);
        mAreaSubtitle.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams subLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        subLp.topMargin = dp(2);
        sheet.addView(mAreaSubtitle, subLp);

        // Coordinates monospace
        mCoordLine = new TextView(this);
        mCoordLine.setTypeface(Typeface.MONOSPACE);
        mCoordLine.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        mCoordLine.setTextColor(mDark ? 0xFFF5C542 : 0xFFB91C1C);
        mCoordLine.setText(String.format(Locale.US, "%.6f, %.6f", mLat, mLng));
        LinearLayout.LayoutParams coLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        coLp.topMargin = dp(4);
        sheet.addView(mCoordLine, coLp);

        // Copy Action Chips Row (Copy Jalan | Copy Lat,Lng | Copy Detail | Simpan)
        LinearLayout copyRow = new LinearLayout(this);
        copyRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams cpLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cpLp.topMargin = dp(10);

        copyRow.addView(makeActionChip("Copy Jalan", v -> copyToClipboard("Jalan",
                mCurrentDetail != null ? mCurrentDetail.primaryLine() : mStreetTitle.getText().toString())),
                new LinearLayout.LayoutParams(0, dp(38), 1f));

        TextView cCoord = makeActionChip("Copy Lat,Lng", v -> copyToClipboard("Koordinat",
                String.format(Locale.US, "%.6f, %.6f", mLat, mLng)));
        LinearLayout.LayoutParams c2Lp = new LinearLayout.LayoutParams(0, dp(38), 1f);
        c2Lp.setMarginStart(dp(6));
        copyRow.addView(cCoord, c2Lp);

        TextView cFull = makeActionChip("Copy Detail", v -> copyToClipboard("Detail Lokasi",
                mCurrentDetail != null ? mCurrentDetail.copyFullText()
                        : String.format(Locale.US, "%.6f, %.6f", mLat, mLng)));
        LinearLayout.LayoutParams c3Lp = new LinearLayout.LayoutParams(0, dp(38), 1f);
        c3Lp.setMarginStart(dp(6));
        copyRow.addView(cFull, c3Lp);

        TextView cSave = makeActionChip("+ Simpan", v -> saveCurrentFavorite());
        LinearLayout.LayoutParams c4Lp = new LinearLayout.LayoutParams(0, dp(38), 0.9f);
        c4Lp.setMarginStart(dp(6));
        copyRow.addView(cSave, c4Lp);

        sheet.addView(copyRow, cpLp);

        // Prominent MD3 Start / Stop Mock Button
        mStartStopBtn = new Button(this);
        mStartStopBtn.setAllCaps(false);
        mStartStopBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        mStartStopBtn.setTypeface(Typeface.DEFAULT_BOLD);
        mStartStopBtn.setTextColor(Color.WHITE);
        mStartStopBtn.setOnClickListener(v -> toggleMock());
        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(50));
        btnLp.topMargin = dp(12);
        sheet.addView(mStartStopBtn, btnLp);

        FrameLayout.LayoutParams shLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
        shLp.setMargins(dp(12), 0, dp(12), dp(54));
        root.addView(sheet, shLp);

        setContentView(root);

        // Search input listeners
        mSearchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {
                clearBtn.setVisibility(s.length() > 0 ? View.VISIBLE : View.GONE);
                if (mPendingSearch != null) mUi.removeCallbacks(mPendingSearch);
                if (s.length() < 3) {
                    hideSearchDropdown();
                    return;
                }
                final String q = s.toString();
                mPendingSearch = () -> performSearch(q);
                mUi.postDelayed(mPendingSearch, 420);
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        mSearchInput.setOnEditorActionListener((v, actionId, ev) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH ||
                    (ev != null && ev.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
                performSearch(mSearchInput.getText().toString());
                return true;
            }
            return false;
        });

        mSearchList.setOnItemClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < mSearchResults.size()) {
                GeocoderClient.SearchItem item = mSearchResults.get(position);
                hideSearchDropdown();
                hideKeyboard();
                mSearchInput.setText(item.title);
                mLat = item.lat;
                mLng = item.lng;
                saveLastCoord();
                pushLiveMockUpdateIfActive(item.title);
                mWeb.evaluateJavascript(
                        String.format(Locale.US, "window.moveToLocation(%.6f, %.6f, 17, true);", mLat, mLng), null);
                scheduleReverseGeocode(mLat, mLng);
            }
        });

        updateEngineChips();
        updateMockUi();
        scheduleReverseGeocode(mLat, mLng);
    }

    private String readAssetText(String name) {
        try (java.io.InputStream is = getAssets().open(name);
             java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream()) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = is.read(buf)) > 0) baos.write(buf, 0, n);
            return new String(baos.toByteArray(), java.nio.charset.StandardCharsets.UTF_8);
        } catch (Throwable t) {
            return "";
        }
    }

    private void loadBundledMapHtml() {
        String html = readAssetText("map.html");
        String css = readAssetText("leaflet.css");
        String js = readAssetText("leaflet.js");
        html = html.replace("__LEAFLET_CSS__", css)
                .replace("__LEAFLET_JS__", js)
                .replace("__INIT_LAT__", String.format(Locale.US, "%.6f", mLat))
                .replace("__INIT_LNG__", String.format(Locale.US, "%.6f", mLng));
        mWeb.loadDataWithBaseURL("https://stealthgps.nusantara.local/", html, "text/html", "UTF-8", null);
    }

    @Override
    protected void onResume() {
        super.onResume();
        registerReceiver(mStatusRx, new IntentFilter(MockLocationService.ACTION_STATUS));
        updateMockUi();
    }

    @Override
    protected void onPause() {
        super.onPause();
        try { unregisterReceiver(mStatusRx); } catch (Throwable ignored) {}
    }

    private TextView makeIconChip(String text, int bg, int fg) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(fg);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        tv.setGravity(Gravity.CENTER);
        tv.setBackground(pill(bg, 0, 0, 19));
        tv.setLayoutParams(new LinearLayout.LayoutParams(dp(38), dp(38)));
        return tv;
    }

    private TextView makeToggleChip(String label) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(dp(12), dp(6), dp(12), dp(6));
        tv.setElevation(dp(4));
        tv.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(36)));
        return tv;
    }

    private TextView makeActionChip(String label, View.OnClickListener click) {
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setGravity(Gravity.CENTER);
        tv.setTextColor(mDark ? 0xFFFAF2F2 : 0xFF1C1212);
        tv.setBackground(pill(mDark ? 0xFF2D191C : 0xFFF7E8E6, mDark ? 0x66F5C542 : 0x55B91C1C, 1f, 14));
        tv.setOnClickListener(click);
        return tv;
    }

    private void updateEngineChips() {
        int activeBg = mDark ? 0xFFDC2626 : 0xFFB91C1C;
        int idleBg = mDark ? 0xE61F1214 : 0xF0FFFFFF;
        int idleFg = mDark ? 0xFFFAF2F2 : 0xFF1C1212;
        boolean isG = "google".equals(mEngine);
        mBtnGoogle.setBackground(pill(isG ? activeBg : idleBg, isG ? 0xFFF5C542 : 0x44888888, isG ? 1.5f : 1f, 18));
        mBtnGoogle.setTextColor(isG ? Color.WHITE : idleFg);
        mBtnOsm.setBackground(pill(!isG ? activeBg : idleBg, !isG ? 0xFFF5C542 : 0x44888888, !isG ? 1.5f : 1f, 18));
        mBtnOsm.setTextColor(!isG ? Color.WHITE : idleFg);
        mBtnSat.setBackground(pill(mSatellite ? 0xFF166534 : idleBg, mSatellite ? 0xFFF5C542 : 0x44888888, 1.2f, 18));
        mBtnSat.setTextColor(mSatellite ? Color.WHITE : idleFg);
        if (mBtnGps != null) {
            mBtnGps.setBackground(pill(idleBg, 0x66166534, 1.2f, 18));
            mBtnGps.setTextColor(idleFg);
        }
    }

    private void updateMockUi() {
        boolean active = MockLocationService.isPersistedActive(this);
        if (active) {
            mStatusPill.setText("● MOCK AKTIF • Anti-Kill");
            mStatusPill.setTextColor(Color.WHITE);
            mStatusPill.setBackground(pill(0xFF166534, 0xFFF5C542, 1.2f, 16));
            mStartStopBtn.setText("Stop Mock Location");
            mStartStopBtn.setBackground(pill(0xFF166534, 0xFFF5C542, 1.5f, 16));
        } else {
            mStatusPill.setText("Siap Mock • Tanpa Opsi Pengembang");
            mStatusPill.setTextColor(mDark ? 0xFFFAF2F2 : 0xFF5E4A4A);
            mStatusPill.setBackground(pill(mDark ? 0xFF2D1A1C : 0xFFF6E6E5, 0x44B91C1C, 1f, 16));
            mStartStopBtn.setText("Start Mock Location");
            mStartStopBtn.setBackground(pill(mDark ? 0xFFDC2626 : 0xFFB91C1C, 0xFFF5C542, 1.5f, 16));
        }
        if (mWeb != null) {
            mWeb.evaluateJavascript(String.format(Locale.US,
                    "window.setMockActiveVisual(%s, %.6f, %.6f);",
                    active ? "true" : "false",
                    MockLocationService.sActiveLat, MockLocationService.sActiveLng), null);
        }
    }

    private void toggleMock() {
        Intent svc = new Intent(this, MockLocationService.class);
        if (MockLocationService.isPersistedActive(this)) {
            svc.setAction(MockLocationService.ACTION_STOP);
            startService(svc);
            Toast.makeText(this, "Mock location dihentikan", Toast.LENGTH_SHORT).show();
        } else {
            saveLastCoord();
            svc.setAction(MockLocationService.ACTION_START);
            svc.putExtra(MockLocationService.EXTRA_LAT, mLat);
            svc.putExtra(MockLocationService.EXTRA_LNG, mLng);
            svc.putExtra(MockLocationService.EXTRA_LABEL,
                    mCurrentDetail != null ? mCurrentDetail.primaryLine() : mStreetTitle.getText().toString());
            svc.putExtra(MockLocationService.EXTRA_DRIFT, mDriftSwitch.isChecked());
            startForegroundService(svc);
            Toast.makeText(this, "Mock aktif & terkunci Anti-Kill!", Toast.LENGTH_SHORT).show();
        }
        mUi.postDelayed(this::updateMockUi, 250);
    }

    private void saveLastCoord() {
        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                .putLong(KEY_LAST_LAT, Double.doubleToRawLongBits(mLat))
                .putLong(KEY_LAST_LNG, Double.doubleToRawLongBits(mLng))
                .apply();
    }

    private void pushLiveMockUpdateIfActive(String label) {
        if (!MockLocationService.isPersistedActive(this)) return;
        Intent svc = new Intent(MainActivity.this, MockLocationService.class);
        svc.setAction(MockLocationService.ACTION_UPDATE);
        svc.putExtra(MockLocationService.EXTRA_LAT, mLat);
        svc.putExtra(MockLocationService.EXTRA_LNG, mLng);
        if (!TextUtils.isEmpty(label)) {
            svc.putExtra(MockLocationService.EXTRA_LABEL, label);
        }
        svc.putExtra(MockLocationService.EXTRA_DRIFT, mDriftSwitch != null && mDriftSwitch.isChecked());
        try {
            startForegroundService(svc);
        } catch (Throwable ignored) {}
    }

    private void scheduleReverseGeocode(double lat, double lng) {
        mCoordLine.setText(String.format(Locale.US, "%.6f, %.6f", lat, lng));
        mStreetTitle.setText("Mencari alamat jalan...");
        if (mPendingGeocode != null) mUi.removeCallbacks(mPendingGeocode);
        mPendingGeocode = () -> mNet.execute(() -> {
            GeocoderClient.AddressDetail det = GeocoderClient.reverse(lat, lng);
            mUi.post(() -> {
                if (Math.abs(lat - mLat) > 0.001 || Math.abs(lng - mLng) > 0.001) return;
                mCurrentDetail = det;
                mStreetTitle.setText(det.primaryLine());
                String sec = det.secondaryLine();
                mAreaSubtitle.setText(TextUtils.isEmpty(sec) ? det.source : sec);
                pushLiveMockUpdateIfActive(det.primaryLine());
            });
        });
        mUi.postDelayed(mPendingGeocode, 250);
    }

    private void performSearch(String query) {
        if (TextUtils.isEmpty(query)) return;
        mNet.execute(() -> {
            List<GeocoderClient.SearchItem> items = GeocoderClient.search(query);
            mUi.post(() -> {
                mSearchResults.clear();
                mSearchResults.addAll(items);
                if (items.isEmpty()) {
                    hideSearchDropdown();
                    Toast.makeText(this, "Lokasi tidak ditemukan", Toast.LENGTH_SHORT).show();
                    return;
                }
                List<String> labels = new ArrayList<>(items.size());
                for (GeocoderClient.SearchItem it : items) {
                    labels.add(it.title + "\n" + it.subtitle);
                }
                ArrayAdapter<String> ad = new ArrayAdapter<String>(this, android.R.layout.simple_list_item_1, labels) {
                    @Override
                    public View getView(int pos, View convertView, ViewGroup parent) {
                        TextView tv = (TextView) super.getView(pos, convertView, parent);
                        tv.setTextColor(mDark ? 0xFFFAF2F2 : 0xFF1C1212);
                        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
                        tv.setMaxLines(2);
                        tv.setEllipsize(TextUtils.TruncateAt.END);
                        tv.setPadding(dp(14), dp(10), dp(14), dp(10));
                        return tv;
                    }
                };
                mSearchList.setAdapter(ad);
                mSearchDropdownCard.setVisibility(View.VISIBLE);
            });
        });
    }

    private void hideSearchDropdown() {
        mSearchDropdownCard.setVisibility(View.GONE);
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null && mSearchInput != null) {
            imm.hideSoftInputFromWindow(mSearchInput.getWindowToken(), 0);
        }
    }

    private void copyToClipboard(String label, String text) {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText(label, text));
            Toast.makeText(this, label + " disalin", Toast.LENGTH_SHORT).show();
        }
    }

    private void jumpToCurrentDeviceLocation() {
        try {
            LocationManager lm = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
            Location loc = null;
            if (lm != null) {
                loc = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER);
                if (loc == null) loc = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
            }
            if (loc != null) {
                mLat = loc.getLatitude();
                mLng = loc.getLongitude();
                saveLastCoord();
                pushLiveMockUpdateIfActive(null);
                mWeb.evaluateJavascript(
                        String.format(Locale.US, "window.moveToLocation(%.6f, %.6f, 16, true);", mLat, mLng), null);
                scheduleReverseGeocode(mLat, mLng);
            } else {
                Toast.makeText(this, "Belum ada fix GPS, geser peta untuk pilih titik", Toast.LENGTH_SHORT).show();
            }
        } catch (Throwable t) {
            Toast.makeText(this, "Geser peta untuk pilih titik", Toast.LENGTH_SHORT).show();
        }
    }

    private void saveCurrentFavorite() {
        try {
            SharedPreferences sp = getSharedPreferences(PREFS, MODE_PRIVATE);
            JSONArray arr = new JSONArray(sp.getString(KEY_FAVS, "[]"));
            JSONObject obj = new JSONObject();
            obj.put("name", mCurrentDetail != null ? mCurrentDetail.primaryLine() : mStreetTitle.getText().toString());
            obj.put("area", mCurrentDetail != null ? mCurrentDetail.secondaryLine() : "");
            obj.put("lat", mLat);
            obj.put("lng", mLng);
            arr.put(obj);
            sp.edit().putString(KEY_FAVS, arr.toString()).apply();
            Toast.makeText(this, "Tersimpan ke Favorit", Toast.LENGTH_SHORT).show();
        } catch (Throwable ignored) {}
    }

    private void showFavoritesDialog() {
        try {
            SharedPreferences sp = getSharedPreferences(PREFS, MODE_PRIVATE);
            JSONArray arr = new JSONArray(sp.getString(KEY_FAVS, "[]"));
            if (arr.length() == 0) {
                Toast.makeText(this, "Belum ada lokasi tersimpan. Tap '+ Simpan' dulu.", Toast.LENGTH_SHORT).show();
                return;
            }
            String[] titles = new String[arr.length()];
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                titles[i] = o.optString("name", "Lokasi") + " (" +
                        String.format(Locale.US, "%.4f, %.4f", o.optDouble("lat"), o.optDouble("lng")) + ")";
            }
            new AlertDialog.Builder(this)
                    .setTitle("Lokasi Tersimpan")
                    .setItems(titles, (d, which) -> {
                        try {
                            JSONObject o = arr.getJSONObject(which);
                            mLat = o.getDouble("lat");
                            mLng = o.getDouble("lng");
                            saveLastCoord();
                            pushLiveMockUpdateIfActive(o.optString("name", null));
                            mWeb.evaluateJavascript(
                                    String.format(Locale.US, "window.moveToLocation(%.6f, %.6f, 17, true);", mLat, mLng), null);
                            scheduleReverseGeocode(mLat, mLng);
                        } catch (Throwable ignored) {}
                    })
                    .setNegativeButton("Tutup", null)
                    .show();
        } catch (Throwable ignored) {}
    }

    public final class MapJsBridge {
        @JavascriptInterface
        public void onMapPicked(double lat, double lng) {
            mUi.post(() -> {
                mLat = lat;
                mLng = lng;
                saveLastCoord();
                pushLiveMockUpdateIfActive(null);
                scheduleReverseGeocode(lat, lng);
            });
        }

        @JavascriptInterface
        public void onEngineChanged(String engine) {
            mUi.post(() -> {
                mEngine = engine;
                updateEngineChips();
            });
        }
    }
}
