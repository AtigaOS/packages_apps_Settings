/*
 * Copyright (C) 2018 The Android Open Source Project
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

package com.android.settings.homepage;

import static com.android.settings.search.actionbar.SearchMenuController.NEED_SEARCH_ICON_IN_ACTION_BAR;
import static com.android.settingslib.search.SearchIndexable.MOBILE;

import android.app.settings.SettingsEnums;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.PorterDuff;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.DrawableWrapper;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.ShapeDrawable;
import android.os.Bundle;
import android.provider.SearchIndexableResource;
import android.provider.Settings;

import androidx.fragment.app.Fragment;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceGroup;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.android.settings.core.SubSettingLauncher;
import com.android.settings.dashboard.DashboardFragment;
import com.android.settings.search.BaseSearchIndexProvider;
import com.android.settings.support.SupportPreferenceController;
import com.android.settingslib.core.instrumentation.Instrumentable;
import com.android.settingslib.search.SearchIndexable;
import com.android.settingslib.widget.AdaptiveIconShapeDrawable;

import id.my.atigaproject.atigasettings.util.MonetController;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@SearchIndexable(forTarget = MOBILE)
public class TopLevelSettings extends DashboardFragment implements
        PreferenceFragmentCompat.OnPreferenceStartFragmentCallback {

    private static final String TAG = "TopLevelSettings";

    private final Runnable mMonetListener = this::onMonetChanged;
    private final Map<String, Integer> mDefaultIconPlateColors = new HashMap<>();
    private final Map<String, Drawable.ConstantState> mDefaultForegroundStates = new HashMap<>();

    public TopLevelSettings() {
        final Bundle args = new Bundle();
        // Disable the search icon because this page uses a full search view in actionbar.
        args.putBoolean(NEED_SEARCH_ICON_IN_ACTION_BAR, false);
        setArguments(args);
    }

    @Override
    protected int getPreferenceScreenResId() {
        return R.xml.top_level_settings;
    }

    @Override
    protected String getLogTag() {
        return TAG;
    }

    @Override
    public int getMetricsCategory() {
        return SettingsEnums.DASHBOARD_SUMMARY;
    }

    @Override
    public void onAttach(Context context) {
        super.onAttach(context);
        use(SupportPreferenceController.class).setActivity(getActivity());
    }

    @Override
    public void onStart() {
        super.onStart();
        MonetController.get(getContext()).addListener(mMonetListener);
        applyMonetIcons();
    }

    @Override
    public void onStop() {
        MonetController.get(getContext()).removeListener(mMonetListener);
        super.onStop();
    }

    private void onMonetChanged() {
        applyMonetIcons();
    }

    private void applyMonetIcons() {
        final PreferenceScreen screen = getPreferenceScreen();
        if (screen == null || getContext() == null) {
            return;
        }
        final MonetController monet = MonetController.get(getContext());
        final boolean themed = Settings.Secure.getInt(getContext().getContentResolver(),
                MonetController.THEMED_ICON_KEY, 0) != 0;
        final int[] colors = monet.getColors();
        final boolean changed = applyMonetIcons(screen, themed, colors);
        if (changed && getListView() != null) {
            getListView().post(() -> {
                if (getListView() != null && getListView().getAdapter() != null) {
                    getListView().getAdapter().notifyDataSetChanged();
                }
            });
        }
    }

    private boolean applyMonetIcons(PreferenceGroup group, boolean themed, int[] colors) {
        boolean changed = false;
        for (int i = 0; i < group.getPreferenceCount(); i++) {
            final Preference preference = group.getPreference(i);
            if (preference instanceof PreferenceGroup) {
                changed |= applyMonetIcons((PreferenceGroup) preference, themed, colors);
                continue;
            }
            final Drawable icon = preference.getIcon();
            if (!(icon instanceof LayerDrawable)) {
                continue;
            }
            final LayerDrawable layerDrawable = (LayerDrawable) icon;
            if (layerDrawable.getNumberOfLayers() < 2) {
                continue;
            }
            final Drawable plate = layerDrawable.getDrawable(0);
            if (!(plate instanceof AdaptiveIconShapeDrawable)) {
                continue;
            }
            final String key = preference.getKey();
            Integer defaultPlateColor = mDefaultIconPlateColors.get(key);
            if (defaultPlateColor == null) {
                defaultPlateColor = ((ShapeDrawable) plate).getPaint().getColor();
                mDefaultIconPlateColors.put(key, defaultPlateColor);
            }
            plate.mutate();
            ((ShapeDrawable) plate).getPaint().setColor(
                    themed ? colors[0] : defaultPlateColor);
            plate.invalidateSelf();
            final Drawable foreground = layerDrawable.getDrawable(1);
            final Drawable tintTarget = getTintTarget(foreground);
            if (!mDefaultForegroundStates.containsKey(key)) {
                final Drawable.ConstantState defaultState = tintTarget.getConstantState();
                if (defaultState != null) {
                    mDefaultForegroundStates.put(key, defaultState);
                }
            }
            if (themed) {
                tintTarget.mutate();
                tintTarget.setTintMode(PorterDuff.Mode.SRC_IN);
                tintTarget.setTintList(ColorStateList.valueOf(colors[1]));
                tintTarget.invalidateSelf();
            } else {
                final Drawable.ConstantState defaultState = mDefaultForegroundStates.get(key);
                if (defaultState != null) {
                    layerDrawable.setDrawable(1, defaultState.newDrawable(getResources()).mutate());
                } else {
                    tintTarget.mutate();
                    tintTarget.setTintMode(PorterDuff.Mode.SRC_IN);
                    tintTarget.setTintList(null);
                    tintTarget.clearColorFilter();
                    tintTarget.invalidateSelf();
                }
            }
            changed = true;
        }
        return changed;
    }

    private static Drawable getTintTarget(Drawable drawable) {
        Drawable target = drawable;
        while (target instanceof DrawableWrapper) {
            final Drawable inner = ((DrawableWrapper) target).getDrawable();
            if (inner == null) {
                break;
            }
            target = inner;
        }
        return target;
    }

    @Override
    protected PreferenceGroup getDashboardTileGroup(PreferenceScreen screen) {
        final Preference card = screen.findPreference("top_level_category_accounts");
        if (card instanceof PreferenceGroup) {
            return (PreferenceGroup) card;
        }
        return super.getDashboardTileGroup(screen);
    }

    @Override
    public int getHelpResource() {
        // Disable the help icon because this page uses a full search view in actionbar.
        return 0;
    }

    @Override
    public Fragment getCallbackFragment() {
        return this;
    }

    @Override
    public boolean onPreferenceStartFragment(PreferenceFragmentCompat caller, Preference pref) {
        new SubSettingLauncher(getActivity())
                .setDestination(pref.getFragment())
                .setArguments(pref.getExtras())
                .setSourceMetricsCategory(caller instanceof Instrumentable
                        ? ((Instrumentable) caller).getMetricsCategory()
                        : Instrumentable.METRICS_CATEGORY_UNKNOWN)
                .setTitleRes(-1)
                .launch();
        return true;
    }

    @Override
    protected boolean shouldForceRoundedIcon() {
        return getContext().getResources()
                .getBoolean(R.bool.config_force_rounded_icon_TopLevelSettings);
    }

    public static final SearchIndexProvider SEARCH_INDEX_DATA_PROVIDER =
            new BaseSearchIndexProvider() {
                @Override
                public List<SearchIndexableResource> getXmlResourcesToIndex(
                        Context context, boolean enabled) {
                    final SearchIndexableResource sir = new SearchIndexableResource(context);
                    sir.xmlResId = R.xml.top_level_settings;
                    return Arrays.asList(sir);
                }

                @Override
                protected boolean isPageSearchEnabled(Context context) {
                    // Never searchable, all entries in this page are already indexed elsewhere.
                    return false;
                }
            };
}
