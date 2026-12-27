/*
 * Copyright (C) 2023 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.settings.security.screenlock;

import static com.android.internal.widget.LockPatternUtils.MIN_AUTO_PIN_REQUIREMENT_LENGTH;

import android.app.admin.DevicePolicyManager;
import android.content.Context;

import androidx.fragment.app.Fragment;
import androidx.preference.Preference;
import androidx.preference.TwoStatePreference;

import com.android.internal.widget.LockPatternUtils;
import com.android.settings.R;
import com.android.settings.core.PreferenceControllerMixin;
import com.android.settings.password.ChooseLockSettingsHelper;
import com.android.settingslib.core.AbstractPreferenceController;

/**
 * Preference controller for the auto_pin_confirm setting.
 */
public class AutoPinConfirmPreferenceController extends AbstractPreferenceController implements
        PreferenceControllerMixin, Preference.OnPreferenceChangeListener {

    private static final String PREF_KEY_PIN_AUTO_CONFIRM = "auto_pin_confirm";

    private final int mUserId;
    private final LockPatternUtils mLockPatternUtils;
    private final Fragment mParentFragment;

    public AutoPinConfirmPreferenceController(Context context, int userId,
            LockPatternUtils lockPatternUtils, Fragment parentFragment) {
        super(context);
        mUserId = userId;
        mLockPatternUtils = lockPatternUtils;
        mParentFragment = parentFragment;
    }

    @Override
    public boolean onPreferenceChange(Preference preference, Object newValue) {
        launchPinConfirmActivity((boolean) newValue);
        return true;
    }

    @Override
    public void updateState(Preference preference) {
        ((TwoStatePreference) preference).setChecked(getPinAutoConfirmSettingState());
    }

    @Override
    public boolean isAvailable() {
        return isPinLock() && isPinLengthEligibleForAutoConfirmation();
    }

    @Override
    public String getPreferenceKey() {
        return PREF_KEY_PIN_AUTO_CONFIRM;
    }

    private boolean isPinLock() {
        final int quality = mLockPatternUtils.getKeyguardStoredPasswordQuality(mUserId);
        return quality == DevicePolicyManager.PASSWORD_QUALITY_NUMERIC
                || quality == DevicePolicyManager.PASSWORD_QUALITY_NUMERIC_COMPLEX;
    }

    private boolean isPinLengthEligibleForAutoConfirmation() {
        return mLockPatternUtils.getPinLength(mUserId) >= MIN_AUTO_PIN_REQUIREMENT_LENGTH;
    }

    private boolean getPinAutoConfirmSettingState() {
        return mLockPatternUtils.isAutoPinConfirmEnabled(mUserId);
    }

    private void launchPinConfirmActivity(boolean newState) {
        if (mParentFragment == null || mParentFragment.getActivity() == null) {
            return;
        }
        new ChooseLockSettingsHelper(mParentFragment.getActivity(), mParentFragment)
                .launchConfirmationActivity(
                        newState
                                ? ScreenLockSettings.AUTO_PIN_SETTING_ENABLING_REQUEST_CODE
                                : ScreenLockSettings.AUTO_PIN_SETTING_DISABLING_REQUEST_CODE,
                        mContext.getString(R.string.unlock_set_unlock_launch_picker_title),
                        null /* header */,
                        mContext.getString(newState
                                ? R.string.auto_confirm_on_pin_verify_description
                                : R.string.auto_confirm_off_pin_verify_description),
                        true /* returnCredentials */,
                        false /* external */,
                        mUserId);
    }
}
