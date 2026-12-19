package co.resume.app;

import android.app.Application;

import com.google.android.gms.ads.MobileAds;

import co.resume.ai.AiQuota;
import co.resume.analytics.Analytics;
import co.resume.domain.backup.BackupManager;
import co.resume.utils.CropScreenInsets;
import dagger.hilt.android.HiltAndroidApp;

@HiltAndroidApp
public class ResumeApp extends Application {

    @Override
    public void onCreate() {
        // Must run before Hilt/Room can open the database (super.onCreate builds the component).
        BackupManager.INSTANCE.applyPendingRestore(this);
        super.onCreate();
        Analytics.init(this);
        AiQuota.INSTANCE.init(this);
        registerActivityLifecycleCallbacks(CropScreenInsets.INSTANCE);
        MobileAds.initialize(this, initializationStatus -> {});
    }
}
