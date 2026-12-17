/*
 * Copyright (C) 2026 The Etar Calendar Authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 */
package com.android.calendar.subscription.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.android.calendar.lunar.AlmanacProvider
import com.google.android.material.materialswitch.MaterialSwitch
import ws.xsoh.etar.R

/** Controls which rows appear in the independent 万年历宜忌 subscription. */
class AlmanacSettingsFragment : Fragment() {
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_almanac_settings, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val context = requireContext()
        bind(view.findViewById(R.id.almanac_show_yi), AlmanacProvider.isYiEnabled(context)) {
            AlmanacProvider.setYiEnabled(context, it)
        }
        bind(view.findViewById(R.id.almanac_show_ji), AlmanacProvider.isJiEnabled(context)) {
            AlmanacProvider.setJiEnabled(context, it)
        }
    }

    private fun bind(toggle: MaterialSwitch, enabled: Boolean, onChange: (Boolean) -> Unit) {
        toggle.isChecked = enabled
        toggle.setOnCheckedChangeListener { _, checked -> onChange(checked) }
    }
}
