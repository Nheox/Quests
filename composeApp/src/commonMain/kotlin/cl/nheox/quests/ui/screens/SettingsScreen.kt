package cl.nheox.quests.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cl.nheox.quests.BuildInfo
import cl.nheox.quests.domain.Energy
import cl.nheox.quests.domain.EnergyMode
import cl.nheox.quests.domain.LaunchView
import cl.nheox.quests.domain.Profile
import cl.nheox.quests.domain.Settings
import cl.nheox.quests.domain.ThemeMode
import cl.nheox.quests.events.FieldPatch
import cl.nheox.quests.events.ProfileFields
import cl.nheox.quests.events.SettingsFields
import cl.nheox.quests.projection.QuestsState
import cl.nheox.quests.ui.AppActions
import cl.nheox.quests.ui.AppState
import cl.nheox.quests.ui.charts.EnergyBar
import cl.nheox.quests.ui.components.ChoiceButton
import cl.nheox.quests.ui.components.PercentSlider
import cl.nheox.quests.ui.components.QuestButton
import cl.nheox.quests.ui.components.QuestSwitch
import cl.nheox.quests.ui.components.ScreenHeader
import cl.nheox.quests.ui.components.ScrollingPage
import cl.nheox.quests.ui.components.SettingRow
import cl.nheox.quests.ui.components.SettingsGroup
import cl.nheox.quests.ui.components.TimeField
import cl.nheox.quests.ui.theme.Radii
import cl.nheox.quests.ui.theme.Space
import cl.nheox.quests.ui.theme.strings
import cl.nheox.quests.ui.theme.theme

/**
 * Settings: one column of groups, each setting a name, a line that says what
 * it does, and its control at the right.
 *
 * Every one of them is an event in the log like any other change, so settings
 * go along to the other computers with the quests. There is no second file of
 * preferences, which would be a second place for the truth to be in. The one
 * exception is opening at login, which belongs to this computer.
 */
@Composable
public fun SettingsScreen(app: AppState, state: QuestsState, actions: AppActions, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize()) {
        ScreenHeader(strings.navSettings)
        ScrollingPage(width = 720.dp) {
            General(app, state.settings, actions)
            EnergySettings(app, state)
            YourData(app, state.settings, actions)
            QuickCapture(app, actions)
            Advanced(app, state.settings, actions)
            About(app)
        }
    }
}

private fun AppState.change(patch: FieldPatch.() -> Unit) = store.changeSettings(FieldPatch().apply(patch))

private fun AppState.changeProfile(patch: FieldPatch.() -> Unit) = store.changeProfile(FieldPatch().apply(patch))

@Composable
private fun General(app: AppState, settings: Settings, actions: AppActions) {
    val text = strings
    SettingsGroup(text.settingsGeneral) {
        SettingRow(text.settingsLaunchView, text.settingsLaunchViewBody, divided = false) {
            ChoiceButton(settings.launchView, LaunchView.entries, text::launchView, onSelect = { view ->
                app.change { setEnum(SettingsFields.LAUNCH_VIEW, view) }
            })
        }
        SettingRow(text.settingsTheme, text.settingsThemeBody) {
            ChoiceButton(settings.theme, ThemeMode.entries, text::themeMode, onSelect = { mode ->
                app.change { setEnum(SettingsFields.THEME, mode) }
            })
        }
        // Asked of the system each time and not kept in the log: it is about this computer, and none of the others'.
        var atLogin by remember { mutableStateOf(actions.openAtLogin()) }
        SettingRow(text.settingsOpenAtLogin, if (atLogin == null) text.settingsOpenAtLoginUnavailable else text.settingsOpenAtLoginBody) {
            atLogin?.let { on ->
                QuestSwitch(on, onCheckedChange = { wanted -> if (actions.setOpenAtLogin(wanted)) atLogin = wanted })
            }
        }
        SettingRow(text.settingsTray, text.settingsTrayBody) {
            QuestSwitch(settings.trayEnabled, onCheckedChange = { app.change { set(SettingsFields.TRAY_ENABLED, it) } })
        }
        SettingRow(text.settingsReminders, text.settingsRemindersBody) {
            QuestSwitch(settings.remindersEnabled, onCheckedChange = { app.change { set(SettingsFields.REMINDERS_ENABLED, it) } })
        }
    }
}

@Composable
private fun EnergySettings(app: AppState, state: QuestsState) {
    val text = strings
    val profile = state.profile
    val manual = profile.energyMode == EnergyMode.MANUAL
    SettingsGroup(text.energy) {
        SettingRow(text.energyHowSet, if (manual) text.energyManualBody else text.energyAutoBody, divided = false) {
            ChoiceButton(
                value = profile.energyMode,
                // The one that needs no attention comes first. It is also the default.
                options = listOf(EnergyMode.SLEEP_SCHEDULE, EnergyMode.MANUAL),
                label = { if (it == EnergyMode.MANUAL) text.energyManual else text.energyAuto },
                onSelect = { mode -> app.changeProfile { setEnum(ProfileFields.ENERGY_MODE, mode) } },
            )
        }
        if (manual) ManualEnergy(app, profile) else Bedtimes(app, profile)
        val energy = app.energy(state)
        SettingRow(text.energyNow, text.energyNote) {
            EnergyBar(energy, Modifier.width(120.dp))
            Text(
                "$energy · ${text.energyBand(Energy.band(energy))}",
                style = MaterialTheme.typography.labelLarge,
                color = theme.textMuted,
            )
        }
    }
}

@Composable
private fun Bedtimes(app: AppState, profile: Profile) {
    val text = strings
    SettingRow(text.energyTimes, text.energyTimesBody) {
        // Neither can be taken away, only changed.
        TimeField(profile.wakeTime, onValueChange = { time ->
            if (time != null) app.changeProfile { setTime(ProfileFields.WAKE_TIME, time) }
        }, clearable = false)
        TimeField(profile.sleepTime, onValueChange = { time ->
            if (time != null) app.changeProfile { setTime(ProfileFields.SLEEP_TIME, time) }
        }, clearable = false)
    }
}

@Composable
private fun ManualEnergy(app: AppState, profile: Profile) {
    val text = strings
    SettingRow(text.energyLevel, text.energyLevelBody) {
        PercentSlider(
            value = profile.manualEnergy ?: USUAL_ENERGY,
            onSet = { app.changeProfile { setIntOrNull(ProfileFields.MANUAL_ENERGY, it) } },
            description = text.energyLevel,
            modifier = Modifier.width(220.dp),
        )
    }
}

/** Where the slider starts for someone who has never moved it. */
private const val USUAL_ENERGY = 70

@Composable
private fun YourData(app: AppState, settings: Settings, actions: AppActions) {
    val text = strings
    SettingsGroup(text.settingsYourData) {
        SettingRow(
            text.settingsDataFolder,
            app.pendingFolder?.let(text::folderSwitchPending) ?: text.settingsDataFolderBody,
            divided = false,
        ) {
            QuestButton(text.actionOpenFolder, onClick = actions.openFolder)
            QuestButton(text.actionChooseFolder, onClick = actions.chooseFolder)
        }
        SettingRow(text.settingsWhere) { Verbatim(app.store.vaultRoot.toString(), widest = 460.dp) }
        SettingRow(text.settingsDevice, text.settingsDeviceShort) { Verbatim(app.store.deviceId) }
        SettingRow(text.settingsCalendarFile, text.settingsCalendarBody) {
            QuestSwitch(settings.icsExportEnabled, onCheckedChange = { app.change { set(SettingsFields.ICS_EXPORT_ENABLED, it) } })
        }
        SettingRow(text.settingsMarkdownFile, text.settingsMarkdownBody) {
            QuestSwitch(settings.markdownExportEnabled, onCheckedChange = { app.change { set(SettingsFields.MARKDOWN_EXPORT_ENABLED, it) } })
        }
        SettingRow(text.actionExportNow, text.settingsExportBody) { QuestButton(text.actionExportNow, onClick = actions.exportNow) }
    }
}

/** The key that opens the capture box from anywhere: set by the app where it can, and otherwise the command to give a key. */
@Composable
private fun QuickCapture(app: AppState, actions: AppActions) {
    val text = strings
    SettingsGroup(text.settingsHotkey) {
        val install = actions.installHotkey
        if (install != null) {
            SettingRow(text.settingsHotkeyInstall, text.settingsHotkeyBody, divided = false) {
                QuestButton(text.settingsHotkeyInstall, onClick = {
                    app.notify(if (install()) text.settingsHotkeyInstalled else text.settingsHotkeyFailed)
                })
            }
        }
        SettingRow(text.settingsCaptureCommand, text.settingsCaptureCommandBody, divided = install != null) {
            Verbatim(actions.captureCommand)
            QuestButton(text.actionCopy, onClick = { if (actions.copyText(actions.captureCommand)) app.notify(text.messageCopied) })
        }
    }
}

@Composable
private fun Advanced(app: AppState, settings: Settings, actions: AppActions) {
    val text = strings
    SettingsGroup(text.settingsAdvanced) {
        SettingRow(text.settingsFailureCosts, text.settingsFailureCostsBody, divided = false) {
            QuestSwitch(settings.failureCostsPoints, onCheckedChange = { app.change { set(SettingsFields.FAILURE_COSTS_POINTS, it) } })
        }
        SettingRow(text.actionReload, text.settingsReloadBody) { QuestButton(text.actionReload, onClick = { app.store.load() }) }
        SettingRow(text.actionCompact, text.settingsCompactBody) {
            QuestButton(text.actionCompact, onClick = { app.notify(actions.compact() ?: text.messageNothingToCompact) })
        }
    }
}

@Composable
private fun About(app: AppState) {
    val text = strings
    val report by app.store.loadReport.collectAsState()
    SettingsGroup(text.settingsAbout) {
        SettingRow("${text.appName} ${BuildInfo.VERSION}", text.settingsLicence, divided = false) {
            Text(text.eventsReplayed(report.events), style = MaterialTheme.typography.bodySmall, color = theme.textMuted)
        }
        if (report.skippedLines > 0) SettingRow(text.skippedLinesWarning(report.skippedLines), text.skippedLinesBody)
    }
}

/** A path, a command or a name the computer reads, in a face where every character is its own. */
@Composable
private fun Verbatim(value: String, widest: Dp = 260.dp) {
    Text(
        value,
        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
        color = theme.textMuted,
        maxLines = 1,
        overflow = TextOverflow.MiddleEllipsis,
        modifier = Modifier
            .widthIn(max = widest)
            .background(theme.track, RoundedCornerShape(Radii.md))
            .padding(horizontal = Space.sm, vertical = 6.dp),
    )
}
