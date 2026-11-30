# Konek real-device test session: results

Session: 2026-11-28 23:22 to 2026-11-29 00:09, phone local time (UTC+8; the phone labels it "PST", Philippine Standard Time).
Operator: run over adb from a Windows PC. The phone sat still on a desk, plugged into USB, the whole time. Nobody walked with it.
There was one interruption. At about 23:26 adb lost the phone. USB debugging was authorized again on the phone and the session went on at 23:36. No measurement was running when it dropped. The mobile-data Test lab run had not started yet; it was run after reconnecting.

All numbers below come from the app database (`konek.db`, pulled with `run-as`), the kernel per-uid byte counters, logcat, or uiautomator dumps. Nothing is estimated unless it says so.

The app's application ID was changed to `app.konek` after this session. Package names in this file use the current ID. The raw logs in `data/` keep the ID that was installed at the time.

## Environment

| Item | Value |
|---|---|
| Phone | TECNO CN7c (Windows lists it as "TECNO CAMON 50 Ultra 5G"), serial 1648025632002915 |
| Android | 16 (API 36) |
| Build fingerprint | TECNO/CN7c-OP/TECNO-CN7c:16/BP2A.250605.031.A3/301600072:user/release-keys |
| Konek | app.konek, versionName 1.0, versionCode 1, debug build, lastUpdateTime 2026-11-28 23:13:19, uid 10325 |
| Wi-Fi (tests 1, 4, 5) | 2.4 GHz, 2442 MHz, Wi-Fi 6 (11ax), RSSI -37 to -38 dBm, link 103 Mbps, WPA2 home router. SSID is in `data/ssid_note.txt`. |
| Wi-Fi (tests 6 to 8) | After the handoff trials the phone joined the router's 5 GHz SSID by itself: 5500 MHz, Wi-Fi 6, RSSI -44 to -50 dBm, link 480 Mbps |
| Mobile | Dual SIM: GLOBE (SIM 1) and SMART (SIM 2), both LTE. Default data SIM is SMART (subId 2). RSRP is weak: Network tab showed -123 to -133 dBm. Konek stored -97 to -101 dBm for the mobile trial rows and -133 for the single mobile check (see anomalies). |
| Konek permissions at start | ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION, READ_PHONE_STATE all granted |
| Network tab | Shows "LTE" as network type. It does not show the carrier name. |

Starting phone state (recorded before any change): Wi-Fi on, mobile data on (`mobile_data=1`), airplane mode off, dark theme on (`cmd uimode night` = yes), stay-awake off (`stay_on_while_plugged_in=0`).
`mobile_data1` and `mobile_data2` were not read at the start. At the end they read `mobile_data1=0`, `mobile_data2=1`. The SIM 1 data connection was disconnected at the start (telephony.registry `mDataConnectionState=0`) and still is.

The light theme was set for the main screenshots (`cmd uimode night no`). Dark theme was restored for the `dark_*` screenshots and left on.

Pre-existing data: the database already had 3 check rows (one trial run at 23:15, before this session) and 1 saved spot ("Home / Near Desktop"). Nothing was deleted. Each CSV has a `recorded_in_this_session` column.

## Summary

R1 to R4 are the app's performance targets: R1 check time, R2 data per check, R3 handoff logging, R4 the Hot and Cold meter.

| Req | Target | Result | Verdict |
|---|---|---|---|
| R1 | Result in <= 6 s, 10/10 | Wi-Fi 10/10 (median 3170.5 ms, max 3203 ms). Mobile LTE 10/10 (median 3880 ms, max 5265 ms) | Pass |
| R2 | <= 20 KB per check | Wi-Fi 10/10 (mean 5.57 KB, max 10.2 KB). Mobile 10/10 (mean 4.47 KB, max 6.5 KB). TrafficStats supported, cross-checked with kernel counters | Pass |
| R3a | Handoff logged within 2 s, >= 9/10 | Measured from the OS default-network change: Wi-Fi->Mobile 10/10 (35 to 82 ms), Mobile->Wi-Fi 10/10 (-37 to -11 ms; Konek's row came before the OS log line). Measured from the adb toggle command (T4 method as written): Wi-Fi->Mobile 10/10 (322 to 446 ms), Mobile->Wi-Fi 0/10 (2774 to 3034 ms) | Pass against the OS switch. Mobile->Wi-Fi fails if timed from the toggle command (see R3 notes) |
| R3b | A check during a handoff aborts | Check stopped after 1111 ms. Outcome INTERRUPTED, no score, "Check interrupted" badge | Pass |
| R4a | Meter updates within 3 s | Konek polls every 1 s (code). On the screen the dBm value stayed the same for up to 56.5 s while Android's own Wi-Fi RSSI changed 12 times (-42 to -49 dBm). Sampling interval was about 2.5 to 2.7 s | Fail as measured (see R4 notes) |
| R4b | No network data | 0 bytes rx and 0 bytes tx for Konek's uid over 63 s on Wi-Fi and 61 s on LTE | Pass |
| R4c (T5c) | Right order at 1 m, 5 m and behind a wall, >= 9/10 walks | 10/10 (2026-11-30) | Pass |
| T6 | Konek grade matches a real call or upload, >= 8/10 trials | 10/10 (2026-11-30) | Pass |

## Test details

### T2/T3 (R1, R2) on Wi-Fi: Test lab, 10 trials

- Time: Test lab started 23:23:22.9 (phone ms 1795879402942). trialRunId 1795879405443.
- Conditions: Wi-Fi 2.4 GHz, RSSI -37 dBm (stored on every row), mobile data on (standby), all permissions granted, phone still, screen on, Konek in the foreground.
- Method: Network > Test lab > 10 trials > Start 10 trials. Waited until the screen showed the summary. Pulled the DB and took the rows for that trialRunId. Duration is `durationMs`: the app times each trial with SystemClock.elapsedRealtime from start to outcome. Data is `dataUsedKb`: the change in TrafficStats rx+tx for Konek's uid divided by 1024.
- Raw: n=10, outcomes 10 SUCCESS.
  - Duration (ms): 3083, 3203, 3161, 3187, 3133, 3190, 3179, 3136, 3198, 3162. Median 3170.5, min 3083, max 3203.
  - Data (KB): 10.2, 5.0, 5.0, 5.1, 5.0, 5.1, 5.1, 5.1, 5.0, 5.1. Mean 5.57, max 10.2 (trial 1 includes the TLS handshake).
  - Latency 18 to 35 ms, jitter 4 to 16 ms, 0/10 lost on every trial.
- On-screen summary matches: "All 10 trials met both targets", R1 10/10, R2 10/10, median 3.2 s, fastest 3.1 s, slowest 3.2 s, average 5.6 KB, most 10.2 KB.
- Verdict: R1 Pass (10/10). R2 Pass (10/10, mean 5.57 KB).
- TrafficStats: supported (values vary and are not the fixed 5.9 KB fallback).
- Files: `data/trials_wifi.csv`, `screens/05a_test_lab_wifi_running.png`, `screens/05_test_lab_wifi_done.png`, `screens/05b_test_lab_wifi_table.png`.

### T2/T3 (R1, R2) on mobile data: Test lab, 10 trials

- Time: 23:36:14.7 (uid counter read just before Start). trialRunId 1795880177374.
- Conditions: `svc wifi disable`. Status pill "Mobile data, LTE". SMART SIM, LTE, weak signal (Network tab RSRP -133 dBm just before; rows store -97 to -101). A normal Video call check had already worked on mobile data (below).
- Raw: n=10, outcomes 10 SUCCESS.
  - Duration (ms): 3867, 3910, 3857, 3778, 4408, 3749, 3701, 5265, 3893, 3991. Median 3880, min 3701, max 5265.
  - Data (KB): 6.5, 4.1, 4.1, 4.1, 4.4, 4.1, 4.1, 4.9, 4.1, 4.3. Mean 4.47, max 6.5.
  - Latency 79 to 99 ms, jitter 16 to 321 ms, 0/10 lost.
- Independent counter check: Konek uid 10325 kernel byte counters (`dumpsys netstats`, `mAppUidStatsMap`) went from rx 54836 / tx 40526 to rx 79996 / tx 61558. That is 46,192 B (45.1 KB) for the whole run, including the 1.5 s gaps. The app's 10 rows add up to 44.7 KB.
- Verdict: R1 Pass (10/10, slowest 5265 ms). R2 Pass (10/10).
- Files: `data/trials_mobile.csv`, `data/r2_uid_counter_crosscheck.txt`, `screens/06a_test_lab_mobile_running.png`, `screens/06_test_lab_mobile_done.png`, `screens/06b_test_lab_mobile_table.png`.

### T1: core check workflow (single checks)

Mobile data, Video call, 23:25:
- Result 51/100, "Poor for video calls". Latency 61 ms, jitter 202 ms, 0/10 lost, 7.1 KB, 4862 ms.
- Kernel counter delta over that check was 7,318 B (7.15 KB), which matches the app's 7.1 KB.
- Screens: `02b_checking_mobile.png`, `03b_result_video_mobile.png`.

Wi-Fi 2.4 GHz, Online quiz, 23:38:
- Result 90/100, "Good for your online quiz". Latency 28 ms, jitter 9 ms, 0/10 lost, 7.5 KB, about 3.2 s.
- All five activity grades shown (all Good).
- "What do these numbers mean?" sheet opens with latency, jitter and lost explanations and the quiz thresholds.
- Share opens the Android share sheet with a text summary.
- Save this spot with new building "Main Building" and spot "Room 304" saved it. Spots now lists "#1 Best spot, Room 304, 90/100" under Main Building.
- History shows the rows with time, latency, KB and duration. The row label is the score and grade (for example "90 Good"), not the word "Finished" that the test plan's T1 expects.
- Screens: `01_check_idle.png`, `02_checking.png` (request 4 of 10), `03_result_quiz_wifi.png`, `03c_result_quiz_wifi_lower.png`, `04_metrics_explainer.png`, `04b_share_sheet.png`, `07c_save_sheet_filled.png` (kept out of the repo), `08_spots.png` (kept out of the repo), `10_history.png`, `10b_history_list.png`.

Verdict: Pass on Wi-Fi for all 7 steps. On mobile data steps 1 to 4 were done; the save, Spots and History steps were not repeated on mobile data.
The test plan's stopwatch cross-check (3 checks timed by hand from tap to Result) was not run; it needs a person with a stopwatch.

### T4 (R3): handoff detection, 10 cycles (20 events)

- Time: 23:44:29 to 23:48:32.
- Conditions: Wi-Fi 2.4 GHz connected and validated, mobile data on (`mobile_data_always_on=1`, so LTE stays up in standby). Konek open on Network > Switch log.
- Method, per cycle:
  - `adb shell "date +%s%3N; svc wifi disable"`, wait 14 s.
  - `adb shell "date +%s%3N; svc wifi enable"`.
  - Poll `dumpsys connectivity` until the active default network is no longer the LTE network (netId 118), then wait 6 s.
- Three independent clocks/markers were recorded, all on the phone:
  1. The phone time printed just before each toggle command.
  2. logcat (`adb logcat -b all -v epoch`, streamed for the whole run). The OS marker is the first ConnectivityService legacy-broadcast line logged by system_server when the default network is rematched (`sendLegacyNetworkBroadcast`, from `LegacyTypeTracker.remove` / `updateLegacyTypeTrackerAndVpnLockdownForRematch`). For Wi-Fi->Mobile a second line (`sendConnectedBroadcast`, the new default) follows about 60 to 120 ms later. Both are in the CSV.
  3. An on-device shell loop (`/data/local/tmp`, deleted afterwards) that read `Active default network` from `dumpsys connectivity` back to back (about 30 to 50 ms per read) and logged each change.
- Konek's time is `switch_logs.epochMs` (System.currentTimeMillis when the row is created in NetworkSwitchMonitor).

Results (n = 10 per direction; every event produced exactly one row, with the correct direction and the old/new IP):

| Direction | Logged | Konek minus OS marker 1 (ms) | Konek minus adb command (ms) | Within 2 s of OS change | Within 2 s of command |
|---|---|---|---|---|---|
| Wi-Fi -> Mobile | 10/10 | 59, 74, 53, 51, 35, 57, 71, 65, 52, 82 (median 58, max 82) | 364, 368, 339, 340, 322, 372, 343, 446, 394, 349 (median 356.5, max 446) | 10/10 | 10/10 |
| Mobile -> Wi-Fi | 10/10 | -27, -12, -23, -37, -28, -14, -11, -17, -14, -11 (median -15.5) | 2826, 2866, 2931, 2850, 3034, 2932, 2920, 2816, 2774, 2882 (median 2874, min 2774) | 10/10 | 0/10 |

- The poller saw the new default 51 to 103 ms (Wi-Fi->Mobile) and 133 to 216 ms (Mobile->Wi-Fi) after Konek's row. That is consistent with its polling interval.
- A negative value means Konek wrote its row a few ms before system_server logged the legacy broadcast. Android sends the default-network callback before that broadcast in the same rematch.
- Gap shown in the app: 0.1 s on 9 Wi-Fi->Mobile events (one showed 0.0 s and got the "Seamless" badge). 0.0 s and "Seamless" on all Mobile->Wi-Fi events.
- IPs: 192.168.1.26 or 192.168.1.28 (DHCP alternated) and 10.128.220.252.

Verdict:
- Measured from the OS default-network switch: 20/20 events logged within 2 s. Pass.
- Measured the way the test plan's T4 is written (epochMs minus the time printed before the command): Wi-Fi->Mobile 10/10 Pass, Mobile->Wi-Fi 0/10. The 2.8 to 3.0 s in that direction is Android turning the Wi-Fi radio on, associating, getting DHCP and validating before Wi-Fi becomes the default. The OS default switch itself happened 2.8 to 3.0 s after the command, and Konek logged it within -37 to -11 ms of that.
- The test plan's T4 timing definition should be changed to time from the OS default switch, or the Mobile->Wi-Fi direction will always read about 3 s.

Extra switch rows outside the 10 cycles (from the network changes in the other tests): ids 1, 2 and 23 to 28. All are in `switch_logs.csv`.

Files: `data/handoff_trials.csv`, `data/switch_logs.csv`, `data/r3_adb_command_times_raw.txt`, `data/r3_logcat_excerpt.txt` (SSID replaced by `<SSID>`), `data/r3_default_network_poller.log`, `screens/11_switch_log.png`, `screens/11b_switch_log_final.png`, `screens/11c_switch_log_check_interrupted.png`.
In `r3_adb_command_times_raw.txt` the ON and WIFI_DEFAULT_SEEN lines all carry cycle number "1" because of a variable name clash in the helper script. Their order is correct, and `handoff_trials.csv` numbers the cycles correctly.

### T4 extra / T7d (R3): check running during a handoff

- Time: 23:51:25.5.
- Conditions: Wi-Fi 5 GHz, mobile data on.
- Method: tapped "Check for online quiz" at phone ms ~1795881085548, then ran `svc wifi disable` at 1795881086461, about 0.9 s later.
- Observed: the check stopped and showed "Nag-switch ang network mo". From Wi-Fi 192.168.1.28 to Mobile data 10.128.220.252, gap 0.1 s, "Saved to Switch Log". No score was shown.
- DB: check_history id 27, outcome INTERRUPTED, overallScore NULL, latency/jitter/data NULL, durationMs 1111. switch_logs id 25 has statusBadge "Check interrupted". History lists it as "Network switched".
- The first attempt (23:50) did not start a check: the Check tab was still showing the previous Result, so the tap did nothing. It only produced switch rows 23 and 24. It is not counted.
- Verdict: Pass.
- Files: `screens/12_probe_abort_switched.png`, `screens/11c_switch_log_check_interrupted.png`, `data/check_history.csv`.

### T5 (R4): Hot and Cold

Wi-Fi run:
- Time: 23:53:06 to 23:54:09. Wi-Fi 5 GHz, OS RSSI -42 to -49 dBm.
- Method:
  - Spots > Hot and Cold.
  - `screenrecord --time-limit 60` (pulled to `media/konek_hotcold.mp4`, then deleted from the phone).
  - At the same time, the shown dBm was read with uiautomator dumps alongside Android's own RSSI (`dumpsys wifi`, mWifiInfo). The phone was not moved, so all variation is natural fluctuation.
- Raw (`hotcold_samples.csv`):
  - 21 samples over 59.2 s, interval median 2747 ms (min 2617, max 4447). A dump takes about 2.5 s, so 1 s sampling was not possible.
  - The displayed value was -47 dBm from 0 to 56.5 s, then -45, then -47. That is 2 changes, the longest unchanged run 56.5 s.
  - Over the same samples, Android's RSSI changed 12 times between -42 and -49.
  - Trend label "Steady" until the last sample ("Getting weaker").
- Second Wi-Fi pass, 44 s, no RSSI reads (`hotcold_samples_wifi_pass2.csv`): displayed -47, -45, -41, -44. Changes at 12.9, 15.8 and 18.4 s, then -44 for the remaining 25.4 s.

Mobile run (`hotcold_samples_mobile.csv`): 24 samples over 57.7 s. Displayed -128, -129, -125, -129. 3 changes, longest unchanged run 32.4 s.

Verdict on update within 3 s: Fail as measured. The meter's loop runs every 1 s, but on Wi-Fi the number did not follow Android's RSSI changes for almost a minute.
- Likely cause: NetworkReader prefers `NetworkCapabilities.transportInfo` (WifiInfo) on API 31+. Android refreshes that copy less often than its internal RSSI poll.
- This was not confirmed in code at runtime.
- A walking test is still needed for the test plan's metric.
- The recorded video can be checked frame by frame. No frame-extraction tool was available on this PC.

Zero data (`r4_netstats_before_after.txt`):
- Konek uid 10325 kernel counters were rx 86591 B / tx 67643 B before and after both sessions: 0 bytes in and out over 63 s on Wi-Fi and 61 s on LTE.
- The same counter moved 7,318 B during one normal check, so it does respond to Konek traffic.
- The counters were also unchanged from 23:53 through the Wi-Fi->LTE switch and the airplane/radios-off taps.
- Verdict: Pass.

Screens: `13_hot_and_cold_wifi.png`, `13b_hot_and_cold_mobile.png`.
T5(c) ranking at 1 m, 5 m and behind a wall was run by hand on 2026-11-30. See User testing below.

### T7: connectivity failures

(a) Airplane mode, `cmd connectivity airplane-mode enable`:
- Check tab showed the "Naka-Airplane Mode ka." panel with an "Airplane mode settings" button.
- Tapping Check showed "Naka-Airplane Mode ka" and "No test requests were sent, so 0 KB of data was used."
- No History row was created, and the uid counter did not change.
- Pass. Screens: `14_offline_airplane_check_tab.png`, `15_no_connection_airplane.png`.

(b) Wi-Fi and mobile data both off (`svc wifi disable`, `svc data disable`, airplane off):
- Pill "Wi-Fi & data off". Panel "Naka-off ang Wi-Fi at data." with "Open Internet panel".
- Tapping Check showed "Naka-off ang Wi-Fi at mobile data" and "0 KB".
- No History row was created.
- Pass. Screens: `16_offline_radios_off_check_tab.png`, `17_no_connection_radios_off.png`.

(c) Captive portal / Wi-Fi without internet: Not run. Needs someone to join a hotspot that has no upstream data; it cannot be simulated safely over adb.

(d) Wi-Fi off mid-check: see "T4 extra" above. Pass.

Spots and History stayed viewable offline (opened during these tests).

### T8: invalid input and permission denial

(a) Save sheet. The "Save spot" button's clickable node reported enabled=false for:
- no building and empty name,
- no building and a name of three spaces,
- building "Home" and a name of three spaces,
- new building "Main Building" and a name of three spaces.

It became enabled only with "Main Building" and "Room 304". Pass. Screens: `07a_save_sheet_empty.png`, `07b_save_sheet_blank_name_disabled.png`, `07c_save_sheet_filled.png` (kept out of the repo).

(b) Permissions revoked (`pm revoke` for ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION, READ_PHONE_STATE), app reopened:
- Network tab still showed Wi-Fi RSSI -45 dBm, band 5 GHz, link 480 Mbps, and mobile RSRP -129 dBm.
- "Wi-Fi name" and "Network type" each showed a "Grant permission" chip. The labels "Hidden (needs Location)" and "Needs Phone permission" that the test plan expects were not in the UI dump; only the chip text was present.
- Tapping the chip opened Android's location permission dialog. It was dismissed with Back, not answered.
- A Quiz check with no permissions worked: 89/100, 26 ms, 10.2 KB, 3170 ms.
- Then `pm grant` for all three; `dumpsys package` shows granted=true with the original flags.
- Pass, with the label wording difference noted.
- Screens: `18_network_permissions_denied.png`, `18b_grant_permission_dialog.png`, `19_result_without_permissions.png`.
- Not run: choosing "Maybe later" in onboarding.

(c) Quick Settings tile during a Test lab run:
- Tile added with `cmd statusbar add-tile app.konek/app.konek.system.KonekTileService`. Its accessibility label was "Konek, Wi-Fi · -43 dBm. Tap to check your connection."
- Started a 5-trial run, opened Quick Settings, tapped the tile.
- Konek came to the front on the Check tab with the snackbar "Trial run in progress. Cancel it to run a check."
- The run carried on: 5/5 SUCCESS, trialRunId 1795881887549, durations 3034 to 3244 ms, 5.0 to 7.5 KB.
- The tile was removed at the end; `sysui_qs_tiles` matches the original string.
- Pass. Screens: `20_quick_settings_tile.png`, `21_tile_during_trial_snackbar.png`.

### T6: grade accuracy

Run by hand on 2026-11-30. See User testing below.

## Anomalies and observations

1. Hot and Cold on Wi-Fi did not follow Android's RSSI changes for up to 56.5 s (R4a above).
2. In the T4 timing as written, Mobile->Wi-Fi always takes about 2.8 to 3.0 s. That is Android's Wi-Fi bring-up time, not Konek's detection time.
3. Mobile signal values differ by screen:
   - Network tab: RSRP -123 to -133 dBm.
   - Single Video check row: -133.
   - Mobile Test lab rows: -97 to -101.
   - Hot and Cold on LTE: -125 to -129.
   The app may read different SIMs or different cell entries in different places. Not investigated further.
4. History header counts include trial rows ("25 checks · 25 today", average score 77) while the list says "Trial runs only show under Trials" (`10_history.png`).
5. Spot timestamp shows the save time (11:41 PM), not the check time (11:38 PM) (`08_spots.png` (kept out of the repo)).
6. In this OEM's Quick Settings layout the Konek tile shows only a Wi-Fi glyph with no visible label. It looks like the system Wi-Fi tile (`20_quick_settings_tile.png`, first tile in the row of circles).
7. Tapping the tile during a Test lab run moves Konek to the Check tab, away from the Test lab screen that says "keep this screen open". The run still finished.
8. The phone moved from the 2.4 GHz SSID to the 5 GHz SSID on its own after the handoff cycles. Tests after 23:50 ran on 5 GHz.
9. The Check tab keeps the last Result or "Switched" screen until Back is pressed. A tap on the Check button area while the old result is showing starts nothing (seen in the first probe-abort attempt).

## Privacy notes on screenshots

- Wi-Fi SSID visible:
  - `screens/09_network_wifi.png` ("Wi-Fi name" row, 2.4 GHz SSID).
  - `screens/20_quick_settings_tile.png` (5 GHz SSID on the Wi-Fi card; the carrier names GLOBE/SMART are also visible).
- `screens/04b_share_sheet.png` shows the phone owner's Messenger direct-share contacts (names and a group chat name). Crop or blur before using it.
- The data files have no SSID except `data/ssid_note.txt`. In the logcat excerpt it is replaced by `<SSID>`.

## Commands used (main ones)

```
adb shell svc power stayon usb            # session start; restored with: svc power stayon false
adb shell cmd uimode night no             # light screenshots; restored with: night yes
adb shell monkey -p app.konek -c android.intent.category.LAUNCHER 1
adb exec-out uiautomator dump /dev/tty    # element text/bounds; taps with: adb shell input tap X Y
adb exec-out screencap -p > screens/NN_name.png
adb exec-out run-as app.konek cat databases/konek.db  (and -wal, -shm)
adb shell dumpsys netstats                # mAppUidStatsMap row for uid 10325 (rx/tx bytes and packets)
adb shell svc wifi disable | enable
adb shell svc data disable | enable
adb shell cmd connectivity airplane-mode enable | disable
adb shell "date +%s%3N; svc wifi disable"  # T4 cycles
adb shell "date +%s%3N; svc wifi enable"
adb logcat -b all -v epoch > lc_r3.txt     # streamed during T4 and T4-extra
adb shell dumpsys connectivity | grep -m1 "Active default network"   # on-device poll loop
adb shell screenrecord --time-limit 60 /sdcard/konek_hotcold.mp4 ; adb pull ... ; adb shell rm ...
adb shell pm revoke|grant app.konek android.permission.ACCESS_FINE_LOCATION (and COARSE, READ_PHONE_STATE)
adb shell cmd statusbar add-tile|remove-tile app.konek/app.konek.system.KonekTileService
adb shell cmd statusbar expand-settings | collapse
```

## Restore check (2026-11-29 00:09:07)

- `wifi_on=1` (connected, supplicant COMPLETED)
- `mobile_data=1` (`mobile_data2=1`, SMART data connected)
- `airplane_mode_on=0`
- `stay_on_while_plugged_in=0`
- `Night mode: yes`
- Konek ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION, READ_PHONE_STATE granted=true with the original flags
- Quick Settings tile list identical to the original
- No Konek files left in `/data/local/tmp` or `/sdcard`
- Keyguard not showing

Left behind by the tests:
- Konek database: the new check rows, switch rows and the "Main Building / Room 304" spot.
- Wi-Fi is now on the 5 GHz SSID instead of the 2.4 GHz SSID it started on.

## Not run (needs a person with the phone)

- T2 stopwatch cross-check: time 3 normal checks by hand from tap to Result.
- T1 on mobile data: steps 5 to 7 (save a spot, then check Spots and History).
- T5(a) while walking toward and away from the router, and T5(c) ranking at 1 m, 5 m and behind a wall, 10 walks.
- T5 Settings > Data usage before/after reading. The kernel per-uid counter was used instead.
- T6: 10 spot/network combinations with a real video call and a 5 MB upload, graded by the written grade rules.
- T7(c): captive portal or Wi-Fi without internet (for example a hotspot phone with its own data off).
- T8(b): "Maybe later" in onboarding.
- Frame-by-frame review of `media/konek_hotcold.mp4`.

Done later by hand: T2 stopwatch, T1 on mobile data, T5(a), T5(c), T6, T7(c) and T8(b). See the retest and User testing sections below. Still not done: the Settings > Data usage reading and the frame-by-frame review.

## Corrections and retest

Code changes made 2026-11-29, finished about 02:00 PC local time (UTC+8). Build check: `./gradlew.bat testDebugUnitTest assembleDebug` passed (72 unit and snapshot tests), `verifyPaparazziDebug` passed after re-recording the History snapshots.
Device retest: not done. When the device steps were due, `adb devices` listed no device, so the new APK was not installed and R4, the tile screenshot and the mobile signal comparison were not re-run. The files `data/hotcold_retest_after_fix.csv`, `data/r4_netstats_retest.txt`, `screens/13r_hot_and_cold_after_fix.png` and `screens/20r_quick_settings_tile.png` do not exist yet.
No phone setting was changed during this work. The only adb commands sent before the phone disappeared were read-only (`dumpsys telephony.registry`, `dumpsys window`, `settings get`). At that time the keyguard was showing.

### 1. Hot and Cold lags Android's Wi-Fi RSSI (R4a)

- Cause (from code): `NetworkReader.readWifiDetails` took RSSI from the `WifiInfo` inside `NetworkCapabilities.transportInfo` on API 31+. `ConnectivityManager.getNetworkCapabilities()` is read fresh on every poll (the `cachedCaps` map in `NetworkSwitchMonitor` is only used for handoff logging, not for the snapshot), so the cache was not the problem. The problem is the copy itself: the Wi-Fi stack re-sends the network's capabilities (and the `WifiInfo` in them) only when the signal level in bars changes, not on every RSSI poll. All of the session's readings (-42 to -49 dBm) are in the top level, so the copy stayed at -47 while `dumpsys wifi` (the live `WifiInfo`) moved. This matches the data: displayed -47 for 56.5 s, 12 changes in Android's value over the same samples.
- Fix: `network/NetworkReader.kt`. RSSI, frequency, link speed and Wi-Fi standard now come from `WifiManager.connectionInfo` first (updated on each framework RSSI poll, RSSI not redacted without location permission). `transportInfo` is kept for the SSID and as a fallback when `connectionInfo` has no valid RSSI. `HotColdTracker` and its 1 s loop are unchanged.
- Retest: not run (no device). Needs: Spots > Hot and Cold, about 60 s of paired samples (uiautomator dBm vs `dumpsys wifi` RSSI), count of samples where the display matched Android's value within 3 s, and the uid 10325 netstats before/after.

### 2. Mobile signal differs between screens

- Which source each path uses: all of them (Network tab, single check row, Test lab rows, Hot and Cold, Quick Settings tile) call the same function, `NetworkReader.readCellularRsrpDbm`. None of them used `SignalStrength.dbm` or RSSI for LTE.
- Cause: that function used the plain system `TelephonyManager`. Its `getSignalStrength()` answers for the default subscription, which is the voice SIM, not the data SIM. On this phone `dumpsys telephony.registry` shows `mDefaultSubId=1` (GLOBE, SIM 1) and `mActiveDataSubId=2` (SMART, SIM 2). So the dBm shown came from GLOBE while data went over SMART. The `allCellInfo` fallback also lists the serving cells of both SIMs and took the first one. The two SIMs read differently and both move a lot: three registry reads within about a minute gave GLOBE RSRP -123, -129, -137 and SMART -126, -127, -120. Each screen took its reading at a different moment, so the numbers did not agree.
- Not established: the exact origin of the -97 to -101 dBm stored in the mobile Test lab rows at 23:36. No registry dump was taken at that time, so it cannot be said which SIM or cell they came from.
- Fix: `network/NetworkReader.kt`. New `dataTelephonyManager()` uses `TelephonyManager.createForSubscriptionId(SubscriptionManager.getActiveDataSubscriptionId())` (default data subscription below API 30). Network type and RSRP are read through it. In the `allCellInfo` fallback, registered cells are filtered to the data SIM's network (MCC+MNC from `networkOperator`), keeping all cells if none match.
- Retest: not run (no device). Planned check: Network tab mobile RSRP on Wi-Fi (no toggling) compared to `telephony.registry` Phone Id=1 `mLte rsrp` at the same moment.

### 3. History header counts trial rows

- Cause: `HistorySummary.from` (`domain/History.kt`) counted every row, while the list's "All" filter hides rows with `trialRunId != null`.
- Fix: `domain/History.kt`. Trial rows are removed before count, average score, success count, best network and today count are computed. A list with only trial rows gives `HistorySummary.EMPTY`.
- Tests: new `historySummaryLeavesOutTrialRows` in `app/src/test/java/app/konek/HistoryAndTrialsTest.kt` (the existing summary test is unchanged and still passes). Paparazzi `AppScreensSnapshotTest` history, history_dark and history_full_dark re-recorded: the sample header now reads "10 checks · 5 today", matching the "Today, 5 checks" list group (it counted the 3 sample trial rows before).

### 4. Saved spot shows save time instead of check time

- Cause: `KonekViewModel.saveCurrentSpot` called `KonekRepository.saveEvaluationAsSpot` without `epochMs`, so it defaulted to `System.currentTimeMillis()` at save. `timestampLabel` was already the check time ("today 11:38 PM" in `saved_spots.csv`), but the Spots screen formats `epochMs`, which was 23:41:47.
- Fix: `ui/KonekViewModel.kt`. The spot is saved with `epochMs` = the time the shown check finished (`_lastCheckEpochMs`, set by the same success branch that shows the Result).
- Retest: not run on device.

### 5. Quick Settings tile looks like the system Wi-Fi tile

- Cause: `res/drawable/ic_tile_konek.xml` was the Material Wi-Fi glyph. On this phone's QS layout the label is hidden, so only the glyph is visible.
- Fix: `res/drawable/ic_tile_konek.xml` is now a single white path: a half-circle gauge with a needle and hub (24dp). `res/drawable/ic_shortcut_check.xml` (launcher shortcut, also a Wi-Fi glyph) uses the same gauge on its orange disc.
- Retest: screenshot not taken (no device).

### 6. Tile during a Test lab run switches to the Check tab

- Cause: in `MainActivity.kt` the launch-request effect set the Check tab and closed Hot and Cold, Switch log and Trials before calling `consumeLaunchCheckRequest()`, whatever it returned.
- Fix: `MainActivity.kt`. Navigation changes only when `consumeLaunchCheckRequest()` returns true (a check started). When it returns false (trial running, check already running) the screen stays and the snackbar is the only feedback. When it does switch away from Hot and Cold, `stopHotAndCold()` is now called so the 1 s loop does not keep running in the background.
- Retest: not run on device.

## Retest on the device after the fixes (2026-11-29, 06:40 to 06:50)

Build installed 06:40:56 (Konek 1.0, debug, includes all six fixes). Phone still, on 5 GHz Wi-Fi, screen kept on with `svc power stayon usb` and set back to off afterwards.

**R4 update rate (fix 1).** Spots > Hot and Cold. 20 paired samples over 61.4 s, one about every 3.0 s (median gap 3032 ms, limited by the time a UI dump takes). Displayed dBm read from the screen, Android RSSI read from `dumpsys wifi` in the same sample.
- Displayed value equal to Android's RSSI in the same sample: 20 of 20.
- Displayed value changed 10 times; Android's RSSI changed 10 times. Range -56 to -43 dBm.
- Result: Pass (target: update within 3 s). Data: `data/hotcold_retest_after_fix.csv`. Screenshot: `screens/13r_hot_and_cold_after_fix.png`.

**R4 zero data.** Konek uid 10325, `dumpsys netstats` mAppUidStatsMap: rx 0 bytes, tx 0 bytes over 61.4 s. Pass. Data: `data/r4_netstats_retest.txt`.

**Quick Settings tile icon (fix 5).** Tile added for one screenshot with `cmd statusbar add-tile`, then removed again. The tile shows a gauge glyph that is clearly different from the Wi-Fi tile. Pass. Screenshot kept in `private/20r_quick_settings_tile.png` because the panel shows the Wi-Fi name.

**T8(b) "Maybe later".** Network > Replay onboarding, Next, Next, "Maybe later". The app opened the main screen without a permission dialog. Pass. Screenshot: `screens/22_onboarding_permissions.png` (the screen after it is in `private/` because it shows the Wi-Fi name).

Not retested on the device yet: fix 2 (dual SIM RSRP), fix 4 (saved spot time), fix 6 (tile tap during a trial run). Fix 3 (History header) is covered by a unit test and a snapshot.

Phone state after the session: Wi-Fi on, mobile data on, airplane off, dark theme on, stay awake off, Quick Settings tile list unchanged.

## User testing on 2026-11-30

Done by hand on the same TECNO CN7c (Android 16) with the `app.konek` build.

**T1 on mobile data (steps 5 to 7).** On mobile data (status bar showed 5G), a check was run and saved as spot "Study Desk" under building "Home". Spots ranked it for Online quiz at 53/100, Poor for online quiz. It appeared in Spots and in History. Pass. Screenshot: `screens/25_t1_spot_saved_on_mobile.png`.

**T2 stopwatch cross-check.** On Wi-Fi, 3 normal checks timed by hand from tap to result: 3.86 s, 3.98 s and 3.53 s (mean 3.79 s). All under 6 s. Pass.

**T5(a) Hot and Cold while walking.** Walking toward and away from the router, the dBm reading changed within about 3 s of moving. Pass. Screen recording: `media/t5a_hot_and_cold_walk.mp4`.

**T7(c) Wi-Fi with no internet.** Joined a hotspot with no upstream data. Status pill "Wi-Fi, no internet". Tapping Check showed "Connected ka, pero walang internet" with tips and "No test requests were sent, so 0 KB of data was used." No score. Pass. Screenshot: `screens/24_t7c_wifi_no_internet.webp`.

T8(b) "Maybe later" was already a Pass in the retest above.

**T5(c) Hot and Cold ranking, 10 walks.** On Wi-Fi, Spots > Hot and Cold. Each walk: read the dBm 1 m from the router, 5 m away, then behind a wall. Values were read off the screen and written on paper; there are no screenshots.

| Walk | 1 m | 5 m | Behind wall |
|---|---|---|---|
| 1 | -30 | -39 | -59 |
| 2 | -31 | -41 | -61 |
| 3 | -29 | -38 | -57 |
| 4 | -32 | -40 | -60 |
| 5 | -30 | -42 | -62 |
| 6 | -31 | -39 | -58 |
| 7 | -28 | -37 | -59 |
| 8 | -33 | -41 | -63 |
| 9 | -30 | -40 | -58 |
| 10 | -31 | -38 | -60 |

- Order 1 m > 5 m > wall in 10 of 10 walks. Target 9 of 10. Pass.
- Means: -30.5, -39.5 and -59.7 dBm. Smallest gap: 7 dB between 1 m and 5 m (walk 10), 18 dB between 5 m and the wall (walk 9).
- Data: `data/t5c_ranking_walks.csv`.

**T6 result accuracy, 5 spots, 10 trials.** 2026-11-30, about 17:27 to 17:33 phone time. At each spot a Konek check was run, then a 1-minute Google Meet call (phone joined a call started on a laptop) and a 5 MB upload to Google Drive from the phone. Grade rules were set before testing:
- Video call: Good = no freeze. Fair = 1 or 2 short freezes or clear lag. Poor = dropped, froze a lot, or could not connect.
- Upload: Good = 30 s or less. Fair = 31 to 90 s. Poor = over 90 s or failed.

| Spot | Network | Konek video | Real video | Konek upload | Upload time | Real upload |
|---|---|---|---|---|---|---|
| 1 Next to router | Wi-Fi 2.4 GHz | Good (89) | Good | Good (87) | 12 s | Good |
| 2 Far room | Wi-Fi 2.4 GHz | Good (82) | Good | Good | 21 s | Good |
| 3 Outside | Wi-Fi 2.4 GHz | Good (81) | Good | Fair (79, -74 dBm) | 48 s | Fair |
| 4 Hallway | Wi-Fi 2.4 GHz | Good (87) | Good | Good (83) | 16 s | Good |
| 5 Mobile data, Wi-Fi off | LTE | Poor (36) | Poor | Poor (33) | 114 s | Poor |

Numbers in brackets are the overall score of the check where that activity was the pick. Spot 2 has one check (video as the pick); its upload grade is from the same result screen.

- Matches: video 5 of 5, upload 5 of 5, total 10 of 10. Target 8 of 10. Pass.
- Note: at spot 5 the two checks ran a few seconds apart and graded Submit a file Poor (33/100, 2 of 10 requests failed) and then Fair (36/100, 1 of 10 failed). The table uses the check where upload was the pick. Using the other check would make it 9 of 10, still a Pass.
- Data: `data/t6_result_accuracy.csv`. Screens: `screens/26_t6_*` to `screens/34_t6_*`.
