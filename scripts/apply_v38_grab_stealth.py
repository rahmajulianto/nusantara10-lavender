#!/usr/bin/env python3
from pathlib import Path

AOSP = Path("/serverhive3/labubuwashere1/nusantara-lavender-a10")

# 1. StealthLocation: MockLocationService.java — realistic per-provider telemetry
mls = AOSP / "packages/apps/StealthLocation/src/com/nusantara/stealthlocation/MockLocationService.java"
src = mls.read_text(encoding="utf-8")

old_reg = """                mLm.addTestProvider(
                        p,
                        false, false, false, false,
                        true, true, true,
                        Criteria.POWER_LOW,
                        Criteria.ACCURACY_FINE);"""
new_reg = """                int pwr = LocationManager.GPS_PROVIDER.equals(p) ? Criteria.POWER_HIGH : Criteria.POWER_LOW;
                boolean hasAlt = !LocationManager.NETWORK_PROVIDER.equals(p);
                boolean hasSpd = !LocationManager.NETWORK_PROVIDER.equals(p);
                boolean hasBear = !LocationManager.NETWORK_PROVIDER.equals(p);
                mLm.addTestProvider(
                        p,
                        false, false, false, false,
                        hasAlt, hasSpd, hasBear,
                        pwr,
                        Criteria.ACCURACY_FINE);"""
if old_reg in src:
    src = src.replace(old_reg, new_reg, 1)

old_push = """    private void pushLocationOnce() {
        if (mLm == null) return;
        double lat = sActiveLat;
        double lng = sActiveLng;
        if (sDriftEnabled) {
            lat += (mRand.nextDouble() - 0.5) * 0.000014;
            lng += (mRand.nextDouble() - 0.5) * 0.000014;
        }
        long nowMs = System.currentTimeMillis();
        long nowNanos = SystemClock.elapsedRealtimeNanos();
        float acc = 2.8f + mRand.nextFloat() * 1.4f;
        for (String p : PROVIDERS) {
            try {
                Location loc = new Location(p);
                loc.setLatitude(lat);
                loc.setLongitude(lng);
                loc.setAltitude(18.0 + mRand.nextDouble() * 0.6);
                loc.setAccuracy(acc);
                loc.setBearing(mRand.nextFloat() * 360f);
                loc.setSpeed(0.0f);
                loc.setTime(nowMs);
                loc.setElapsedRealtimeNanos(nowNanos);
                loc.setIsFromMockProvider(false);
                mLm.setTestProviderLocation(p, loc);
            } catch (Throwable t) {
                try {
                    registerProviders();
                } catch (Throwable ignored) {}
            }
        }
    }"""

new_push = """    private void pushLocationOnce() {
        if (mLm == null) return;
        double baseLat = sActiveLat;
        double baseLng = sActiveLng;
        if (sDriftEnabled) {
            baseLat += (mRand.nextDouble() - 0.5) * 0.000014;
            baseLng += (mRand.nextDouble() - 0.5) * 0.000014;
        }
        long nowMs = System.currentTimeMillis();
        long nowNanos = SystemClock.elapsedRealtimeNanos();
        for (String p : PROVIDERS) {
            try {
                Location loc = new Location(p);
                if (LocationManager.NETWORK_PROVIDER.equals(p)) {
                    // Network provider: coarser accuracy (14-26m), slight spatial/time offset, no alt/speed/bearing
                    double netLat = baseLat + (mRand.nextDouble() - 0.5) * 0.000045;
                    double netLng = baseLng + (mRand.nextDouble() - 0.5) * 0.000045;
                    long dtMs = 90L + mRand.nextInt(140);
                    loc.setLatitude(netLat);
                    loc.setLongitude(netLng);
                    loc.setAccuracy(14.0f + mRand.nextFloat() * 12.0f);
                    loc.setTime(nowMs - dtMs);
                    loc.setElapsedRealtimeNanos(Math.max(1L, nowNanos - dtMs * 1_000_000L));
                } else {
                    boolean isFused = LocationManager.FUSED_PROVIDER.equals(p);
                    double j = isFused ? 0.000004 : 0.0;
                    long dtMs = isFused ? (15L + mRand.nextInt(30)) : 0L;
                    loc.setLatitude(baseLat + (mRand.nextDouble() - 0.5) * j);
                    loc.setLongitude(baseLng + (mRand.nextDouble() - 0.5) * j);
                    loc.setAltitude(18.0 + (mRand.nextDouble() - 0.5) * 0.8);
                    loc.setAccuracy((isFused ? 3.8f : 3.2f) + mRand.nextFloat() * 2.6f);
                    loc.setVerticalAccuracyMeters((isFused ? 4.5f : 3.6f) + mRand.nextFloat() * 4.0f);
                    loc.setSpeed(0.02f + mRand.nextFloat() * 0.12f);
                    loc.setSpeedAccuracyMetersPerSecond(0.25f + mRand.nextFloat() * 0.45f);
                    loc.setBearing(mRand.nextFloat() * 360f);
                    loc.setBearingAccuracyDegrees(6.5f + mRand.nextFloat() * 9.0f);
                    loc.setElapsedRealtimeUncertaintyNanos(25000.0 + mRand.nextDouble() * 55000.0);
                    loc.setTime(nowMs - dtMs);
                    loc.setElapsedRealtimeNanos(Math.max(1L, nowNanos - dtMs * 1_000_000L));
                }
                loc.setIsFromMockProvider(false);
                mLm.setTestProviderLocation(p, loc);
            } catch (Throwable t) {
                try {
                    registerProviders();
                } catch (Throwable ignored) {}
            }
        }
    }"""
if old_push in src:
    src = src.replace(old_push, new_push, 1)
    mls.write_text(src, encoding="utf-8")
    print("MockLocationService.java: UPDATED")
else:
    print("MockLocationService.java: ALREADY or MISMATCH")

# 2. LocationManagerService.java — clear mock flag on passed location + fill missing vAcc/sAcc/bAcc
lms = AOSP / "frameworks/base/services/core/java/com/android/server/LocationManagerService.java"
lsrc = lms.read_text(encoding="utf-8")
old_lms = """            if (isTrustedStealthMockCaller(opPackageName)) {
                Location clean = new Location(location);
                clean.setIsFromMockProvider(false);
                if (clean.getTime() == 0L) clean.setTime(System.currentTimeMillis());
                if (clean.getElapsedRealtimeNanos() == 0L) {
                    clean.setElapsedRealtimeNanos(SystemClock.elapsedRealtimeNanos());
                }
                mStealthMockLocation = clean;
                mStealthMockActive = true;
                if (!mStealthKeepaliveScheduled) {
                    mStealthKeepaliveScheduled = true;
                    mHandler.removeCallbacks(mStealthKeepaliveRunnable);
                    mHandler.postDelayed(mStealthKeepaliveRunnable, 1000L);
                }
                for (String pName : new String[] { LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.FUSED_PROVIDER }) {
                    Location cp = new Location(clean);
                    cp.setProvider(pName);
                    mLastLocation.put(pName, cp);
                    mLastLocationCoarseInterval.put(pName, cp);
                }
            }
            ((MockLocationProvider) testProvider).setLocationLocked(location);"""

new_lms = """            if (isTrustedStealthMockCaller(opPackageName)) {
                location.setIsFromMockProvider(false);
                Location clean = new Location(location);
                clean.setIsFromMockProvider(false);
                if (clean.getTime() == 0L) clean.setTime(System.currentTimeMillis());
                if (clean.getElapsedRealtimeNanos() == 0L) {
                    clean.setElapsedRealtimeNanos(SystemClock.elapsedRealtimeNanos());
                }
                if (!LocationManager.NETWORK_PROVIDER.equals(providerName)) {
                    if (!clean.hasVerticalAccuracy()) clean.setVerticalAccuracyMeters(4.5f);
                    if (!clean.hasSpeedAccuracy()) clean.setSpeedAccuracyMetersPerSecond(0.4f);
                    if (!clean.hasBearingAccuracy()) clean.setBearingAccuracyDegrees(9.5f);
                }
                if (LocationManager.GPS_PROVIDER.equals(providerName) || mStealthMockLocation == null) {
                    mStealthMockLocation = clean;
                }
                mStealthMockActive = true;
                if (!mStealthKeepaliveScheduled) {
                    mStealthKeepaliveScheduled = true;
                    mHandler.removeCallbacks(mStealthKeepaliveRunnable);
                    mHandler.postDelayed(mStealthKeepaliveRunnable, 1000L);
                }
                Location cp = new Location(clean);
                cp.setProvider(providerName);
                mLastLocation.put(providerName, cp);
                mLastLocationCoarseInterval.put(providerName, cp);
            }
            ((MockLocationProvider) testProvider).setLocationLocked(location);"""
if old_lms in lsrc:
    lsrc = lsrc.replace(old_lms, new_lms, 1)
    lms.write_text(lsrc, encoding="utf-8")
    print("LocationManagerService.java: UPDATED")
else:
    print("LocationManagerService.java: ALREADY or MISMATCH")

# 3. DisplayManager.java — hide TYPE_VIRTUAL / TYPE_OVERLAY / TYPE_WIFI displays from enrolled user apps (anti ScreenSharing 30001)
dm = AOSP / "frameworks/base/core/java/android/hardware/display/DisplayManager.java"
dsrc = dm.read_text(encoding="utf-8")
marker_dm = "/* rom_stealth_hide_virtual_displays */"
if marker_dm not in dsrc:
    old_dm = """                if (category == null) {
                    addAllDisplaysLocked(mTempDisplays, displayIds);
                } else if (category.equals(DISPLAY_CATEGORY_PRESENTATION)) {
                    addPresentationDisplaysLocked(mTempDisplays, displayIds, Display.TYPE_WIFI);
                    addPresentationDisplaysLocked(mTempDisplays, displayIds, Display.TYPE_HDMI);
                    addPresentationDisplaysLocked(mTempDisplays, displayIds, Display.TYPE_OVERLAY);
                    addPresentationDisplaysLocked(mTempDisplays, displayIds, Display.TYPE_VIRTUAL);
                }
                return mTempDisplays.toArray(new Display[mTempDisplays.size()]);"""
    new_dm = """                if (category == null) {
                    addAllDisplaysLocked(mTempDisplays, displayIds);
                } else if (category.equals(DISPLAY_CATEGORY_PRESENTATION)) {
                    addPresentationDisplaysLocked(mTempDisplays, displayIds, Display.TYPE_WIFI);
                    addPresentationDisplaysLocked(mTempDisplays, displayIds, Display.TYPE_HDMI);
                    addPresentationDisplaysLocked(mTempDisplays, displayIds, Display.TYPE_OVERLAY);
                    addPresentationDisplaysLocked(mTempDisplays, displayIds, Display.TYPE_VIRTUAL);
                }
                /* rom_stealth_hide_virtual_displays */
                if (android.app.StealthProfileHook.isEnrolled() && mTempDisplays.size() > 0) {
                    for (int idx = mTempDisplays.size() - 1; idx >= 0; idx--) {
                        Display d = mTempDisplays.get(idx);
                        if (d != null && d.getDisplayId() != Display.DEFAULT_DISPLAY) {
                            int t = d.getType();
                            if (t == Display.TYPE_VIRTUAL || t == Display.TYPE_OVERLAY || t == Display.TYPE_WIFI) {
                                mTempDisplays.remove(idx);
                            }
                        }
                    }
                }
                return mTempDisplays.toArray(new Display[mTempDisplays.size()]);"""
    assert old_dm in dsrc, "DisplayManager anchor not found"
    dsrc = dsrc.replace(old_dm, new_dm, 1)
    dm.write_text(dsrc, encoding="utf-8")
    print("DisplayManager.java: UPDATED")
else:
    print("DisplayManager.java: ALREADY")

# 4. Kernel fs/proc_namespace.c — hide usb-ffs / /adb / magisk / kernelsu mounts from user apps (uid >= 10000)
pn = AOSP / "kernel/xiaomi/sdm660/fs/proc_namespace.c"
psrc = pn.read_text(encoding="utf-8")
marker_pn = "rom_stealth_hide_mount"
if marker_pn not in psrc:
    inc_anchor = '#include "internal.h"'
    helper = """#include <linux/cred.h>

static inline bool rom_stealth_hide_mount(const char *dev, const char *mp)
{
\tif (from_kuid(&init_user_ns, current_uid()) < 10000U)
\t\treturn false;
\tif (dev && (strstr(dev, "usb-ffs") || strstr(dev, "/adb") ||
\t\t    strstr(dev, "magisk") || strstr(dev, "kernelsu") ||
\t\t    !strcmp(dev, "adb")))
\t\treturn true;
\tif (mp && (strstr(mp, "usb-ffs") || strstr(mp, "/adb") ||
\t\t   strstr(mp, "magisk") || strstr(mp, "kernelsu")))
\t\treturn true;
\treturn false;
}
"""
    assert inc_anchor in psrc, "proc_namespace include anchor not found"
    psrc = psrc.replace(inc_anchor, inc_anchor + "\n" + helper, 1)

    old_vfs = """\tstruct path mnt_path = { .dentry = mnt->mnt_root, .mnt = mnt };
\tstruct super_block *sb = mnt_path.dentry->d_sb;

\tif (sb->s_op->show_devname) {"""
    new_vfs = """\tstruct path mnt_path = { .dentry = mnt->mnt_root, .mnt = mnt };
\tstruct super_block *sb = mnt_path.dentry->d_sb;

\tif (rom_stealth_hide_mount(r->mnt_devname, mnt->mnt_root ? mnt->mnt_root->d_name.name : NULL))
\t\treturn SEQ_SKIP;

\tif (sb->s_op->show_devname) {"""
    assert old_vfs in psrc, "show_vfsmnt anchor not found"
    psrc = psrc.replace(old_vfs, new_vfs, 1)

    old_mi = """\tstruct path mnt_path = { .dentry = mnt->mnt_root, .mnt = mnt };
\tint err = 0;

\tseq_printf(m, "%i %i %u:%u ", r->mnt_id, r->mnt_parent->mnt_id,"""
    new_mi = """\tstruct path mnt_path = { .dentry = mnt->mnt_root, .mnt = mnt };
\tint err = 0;

\tif (rom_stealth_hide_mount(r->mnt_devname, mnt->mnt_root ? mnt->mnt_root->d_name.name : NULL))
\t\treturn SEQ_SKIP;

\tseq_printf(m, "%i %i %u:%u ", r->mnt_id, r->mnt_parent->mnt_id,"""
    assert old_mi in psrc, "show_mountinfo anchor not found"
    psrc = psrc.replace(old_mi, new_mi, 1)

    pn.write_text(psrc, encoding="utf-8")
    print("proc_namespace.c: UPDATED")
else:
    print("proc_namespace.c: ALREADY")
