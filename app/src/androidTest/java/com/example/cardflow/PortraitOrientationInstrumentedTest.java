package com.example.cardflow;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.assertEquals;

@RunWith(AndroidJUnit4.class)
public class PortraitOrientationInstrumentedTest {

    @Test
    public void allUserFacingActivitiesRequestPortraitOrientation() throws Exception {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        PackageManager packageManager = context.getPackageManager();
        Class<?>[] activities = {
                MainActivity.class,
                StudyActivity.class,
                RoundCompleteActivity.class,
                ReviewActivity.class,
                WrongReviewActivity.class,
                SpellingPracticeActivity.class
        };

        for (Class<?> activity : activities) {
            ActivityInfo info = packageManager.getActivityInfo(
                    new ComponentName(context, activity), 0);
            assertEquals(
                    activity.getSimpleName() + " must request portrait orientation",
                    ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
                    info.screenOrientation);
        }
    }
}
