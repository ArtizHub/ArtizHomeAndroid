/*
 * Nextcloud - Android Client
 *
 * SPDX-FileCopyrightText: 2021 Andy Scherzinger <info@andy-scherzinger.de>
 * SPDX-License-Identifier: AGPL-3.0-or-later OR GPL-2.0-only
 */
package com.nextcloud.client;

import android.widget.TextView;

import com.nextcloud.test.GrantStoragePermissionRule;
import com.owncloud.android.AbstractIT;
import com.owncloud.android.R;
import com.owncloud.android.authentication.AuthenticatorActivity;
import com.owncloud.android.utils.ScreenshotTest;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TestRule;

import androidx.test.core.app.ActivityScenario;


public class AuthenticatorActivityIT extends AbstractIT {
    private final String testClassName = "com.nextcloud.client.AuthenticatorActivityIT";

    private static final String LOGIN_NAME = "user";

    @Rule
    public final TestRule permissionRule = GrantStoragePermissionRule.grant();

    @Test
    @ScreenshotTest
    public void login() {
        try (ActivityScenario<AuthenticatorActivity> scenario = ActivityScenario.launch(AuthenticatorActivity.class)) {
            scenario.onActivity(sut -> onIdleSync(() -> {
                ((TextView) sut.findViewById(R.id.username_input)).setText(LOGIN_NAME);
                sut.runOnUiThread(() -> sut.getAccountSetupBinding().usernameInput.clearFocus());
                String screenShotName = createName(testClassName + "_" + "login", "");
                screenshotViaName(sut, screenShotName);
            }));
        }
    }
}
