package com.obsidian.launcher.studio

sealed interface StudioRoute {
    data object Hub : StudioRoute
    data object FullSetup : StudioRoute
    data object Clocks : StudioRoute
    data object Wallpapers : StudioRoute
    data object Apps : StudioRoute
    data object Animations : StudioRoute
    data object Fonts : StudioRoute
    data object Colors : StudioRoute
    data object Notifications : StudioRoute
    data object Compass : StudioRoute
    data object Welcome : StudioRoute
    data object VolumeTools : StudioRoute
    data object SystemDiag : StudioRoute
    data object MotionVault108 : StudioRoute
    data object UiLayouts105 : StudioRoute
    data object ColorFontMix60 : StudioRoute
    data object Security : StudioRoute
    data object PrivateVault : StudioRoute
    data object OsBuilder : StudioRoute
}
