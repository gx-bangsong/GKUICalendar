/*
 * Copyright (C) 2026 The GKUICalendar Project
 */
package com.android.calendar;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import ws.xsoh.etar.R;

/** Quiet empty state for the event-detail pane on large day and week layouts. */
public class LargeScreenDetailPlaceholderFragment extends Fragment {
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_large_screen_detail_placeholder, container, false);
    }
}
