package com.ClockwithSeconds.gigim.basicclockwithseconds;

import android.app.Activity;

import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.MobileAds;
import com.google.android.ump.ConsentInformation;
import com.google.android.ump.ConsentRequestParameters;
import com.google.android.ump.UserMessagingPlatform;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Asks for ad consent where the law requires it (EEA, UK, Switzerland) using Google's
 * User Messaging Platform, then starts AdMob and loads the banner.
 */
final class AdsConsent {

    private AdsConsent() { }

    static void start(Activity activity, AdView adView) {
        ConsentInformation info = UserMessagingPlatform.getConsentInformation(activity);
        AtomicBoolean started = new AtomicBoolean(false);
        Runnable startAds = () -> {
            if (!info.canRequestAds() || !started.compareAndSet(false, true)) return;
            new Thread(() -> MobileAds.initialize(activity, status -> { })).start();
            adView.loadAd(new AdRequest.Builder().build());
        };
        info.requestConsentInfoUpdate(
                activity,
                new ConsentRequestParameters.Builder().build(),
                () -> UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity, formError -> startAds.run()),
                requestError -> startAds.run());
        // Consent given in an earlier session lets ads start right away.
        startAds.run();
    }
}
