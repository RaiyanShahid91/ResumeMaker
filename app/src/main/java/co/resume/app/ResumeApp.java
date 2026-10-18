package co.resume.app;

import android.app.Application;

import com.google.android.gms.ads.MobileAds;

import co.resume.analytics.Analytics;
import co.resume.domain.backup.BackupManager;
import dagger.hilt.android.HiltAndroidApp;

@HiltAndroidApp
public class ResumeApp extends Application {

    @Override
    public void onCreate() {
        // Must run before Hilt/Room can open the database (super.onCreate builds the component).
        BackupManager.INSTANCE.applyPendingRestore(this);
        super.onCreate();
        Analytics.init(this);
        MobileAds.initialize(this, initializationStatus -> {});
    }
}
