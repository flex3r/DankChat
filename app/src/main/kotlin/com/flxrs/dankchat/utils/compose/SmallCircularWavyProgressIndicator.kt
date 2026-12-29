package com.flxrs.dankchat.utils.compose

import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.Stroke

// The default wave and stroke don't scale with the size
@Composable
fun SmallCircularWavyProgressIndicator(modifier: Modifier = Modifier) {
    CircularWavyProgressIndicator(
        modifier = modifier.size(WavyProgressIndicatorDefaults.CircularContainerSize / 2),
        stroke = WavyProgressIndicatorDefaults.circularIndicatorStroke.halved(),
        trackStroke = WavyProgressIndicatorDefaults.circularTrackStroke.halved(),
        gapSize = WavyProgressIndicatorDefaults.CircularIndicatorTrackGapSize / 2,
        wavelength = WavyProgressIndicatorDefaults.CircularWavelength / 2,
    )
}

private fun Stroke.halved(): Stroke = Stroke(width = width / 2, cap = cap)
