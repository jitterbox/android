package io.homeassistant.companion.android.common.data.wear.dashboard.controls

/**
 * High-level Home Assistant control semantics used for Material mapping.
 */
enum class HaControlKind {
    Toggle,
    Press,
    NumericSlider,
    NumericStepper,
    EnumPicker,
    StatusReadOnly,
    ProgressPercent,
    Lock,
    AlarmPanel,
    Climate,
    MediaTransport,
}

/**
 * How frequently a control value should be refreshed on constrained surfaces.
 */
enum class HaRefreshClass {
    Realtime,
    TemplateStream,
    Interval,
    Static,
}
