package com.ClockwithSeconds.gigim.basicclockwithseconds;

import android.app.Activity;
import android.view.View;

import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.AdView;
import com.google.android.gms.ads.MobileAds;
import com.google.android.ump.ConsentInformation;
import com.google.android.ump.ConsentRequestParameters;
import com.google.android.ump.UserMessagingPlatform;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Asks for ad consent where the law requires it (EEA, UK, Switzerland) using Google's
 * User Messaging Platform, then starts AdMob and loads the banner. Also tells the app whether
 * it must offer a "Privacy settings" entry so users can change their choice later.
 */
final class AdsConsent {

    private AdsConsent() { }

    /** @param privacyLink optional view shown only when a privacy-settings entry is required (may be null). */
    static void start(Activity activity, AdView adView, View privacyLink) {
        ConsentInformation info = UserMessagingPlatform.getConsentInformation(activity);
        AtomicBoolean started = new AtomicBoolean(false);
        Runnable startAds = () -> {
            if (!info.canRequestAds() || !started.compareAndSet(false, true)) return;
            new Thread(() -> MobileAds.initialize(activity, status -> { })).start();
            adView.loadAd(new AdRequest.Builder().build());
        };
        Runnable refreshPrivacyEntry = () -> {
            boolean required = privacyOptionsRequired(activity);
            if (privacyLink != null) privacyLink.setVisibility(required ? View.VISIBLE : View.GONE);
            activity.invalidateOptionsMenu();
        };
        if (privacyLink != null) privacyLink.setOnClickListener(v -> showPrivacyOptions(activity));
        info.requestConsentInfoUpdate(
                activity,
                new ConsentRequestParameters.Builder().build(),
                () -> UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity, formError -> {
                    startAds.run();
                    refreshPrivacyEntry.run();
                }),
                requestError -> startAds.run());
        // Consent given in an earlier session lets ads start right away.
        startAds.run();
        refreshPrivacyEntry.run();
    }

    static boolean privacyOptionsRequired(Activity activity) {
        return UserMessagingPlatform.getConsentInformation(activity).getPrivacyOptionsRequirementStatus()
                == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED;
    }

    static void showPrivacyOptions(Activity activity) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity, formError -> { });
    }
}
