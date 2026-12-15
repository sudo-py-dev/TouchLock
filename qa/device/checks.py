#!/usr/bin/env python3
"""On-device checks for a released TouchLock APK. Drives the app with adb and records evidence."""
import json, os, re, subprocess, sys, time, traceback
import xml.etree.ElementTree as ET

PKG = "com.touchlock"
SVC = PKG + "/" + PKG + ".service.TouchLockAccessibilityService"
OUT = os.environ.get("QA_OUT", "qa-out")
APK_NEW = os.environ["APK_NEW"]
APK_OLD = os.environ["APK_OLD"]
ONLY = [s for s in os.environ.get("QA_ITEMS", "").split(",") if s]
DEVPIN = "2468"
APPPIN = "1357"
os.makedirs(OUT + "/shots", exist_ok=True)
T0 = time.time()


def log(*a):
    line = "[%7.1fs] %s" % (time.time() - T0, " ".join(str(x) for x in a))
    print(line, flush=True)
    with open(OUT + "/run.log", "a") as f:
        f.write(line + "\n")


def adb(*args, timeout=90):
    try:
        p = subprocess.run(["adb"] + list(args), capture_output=True, timeout=timeout)
        return (p.stdout + p.stderr).decode("utf-8", "replace").replace("\r", "")
    except subprocess.TimeoutExpired:
        return "TIMEOUT"


def sh(cmd, timeout=90):
    return adb("shell", cmd, timeout=timeout)


API = int((sh("getprop ro.build.version.sdk").strip() or "0"))


def shot(name):
    try:
        p = subprocess.run(["adb", "exec-out", "screencap", "-p"], capture_output=True, timeout=40)
        with open("%s/shots/api%d-%s.png" % (OUT, API, name), "wb") as f:
            f.write(p.stdout)
    except Exception as e:
        log("screenshot failed", name, e)


def screen():
    t = sh("wm size")
    m = re.findall(r"(\d+)x(\d+)", t)
    w, h = (int(m[-1][0]), int(m[-1][1])) if m else (1080, 2400)
    d = re.findall(r"(\d+)", sh("wm density"))
    dens = int(d[-1]) if d else 420
    return min(w, h), max(w, h), dens


W, H, DENS = screen()
DP = DENS / 160.0


def sleep(s):
    time.sleep(s)


# ---------- window / activity state ----------
def wm_dump():
    return sh("dumpsys window windows", 90) + "\n" + sh("dumpsys window | grep -E 'mCurrentFocus|mFocusedWindow|mFocusedApp'", 30)


def overlay_state(text=None):
    t = text if text is not None else wm_dump()
    best = ("NONE", "")
    for blk in re.split(r"\n\s*Window #\d+ ", "\n" + t):
        head = blk.split("\n", 1)[0]
        if PKG not in head:
            continue
        if "/" in head.split(PKG)[1].split("}")[0]:
            continue  # an activity window, not the overlay
        m = re.search(r"\)\((-?\w+)x(-?\w+)\)", blk)
        if not m:
            continue
        w, h = m.group(1), m.group(2)
        if w in ("fill", "-1", "match") and h in ("fill", "-1", "match"):
            st = "FULL"
        elif w == "1" and h == "1":
            st = "TINY"
        elif w in ("wrap", "-2") or h in ("wrap", "-2"):
            st = "WRAP"
        else:
            st = "OTHER"
        return st, "%s %sx%s" % (head.strip(), w, h)
    return best


def focus(text=None):
    t = text if text is not None else wm_dump()
    m = re.findall(r"mCurrentFocus=(.*)", t)
    return m[-1].strip() if m else ""


def resumed():
    t = sh("dumpsys activity activities | grep -iE 'ResumedActivity|topResumed'", 40)
    m = re.findall(r"([\w.]+/[\w.$]+)", t)
    return m[0] if m else ""


def recovery_records():
    t = sh("dumpsys activity activities | grep -E 'ActivityRecord\\{.*RecoveryActivity'", 40)
    return sorted(set(re.findall(r"ActivityRecord\{(\w+)", t)))


def shade_open(text=None):
    f = focus(text)
    return bool(re.search(r"NotificationShade|StatusBar|QuickSettings", f)), f


def prompt_visible(text=None):
    t = text if text is not None else wm_dump()
    f = focus(t)
    r = resumed()
    vis = re.search(r"AuthContainerView|BiometricPrompt|ConfirmLock|ConfirmDevice|ConfirmCredential|CredentialActivity", f + " " + r) is not None
    return vis, f + " | " + r


def poll(fn, want, timeout, every=0.5):
    t0 = time.time()
    last = None
    while time.time() - t0 < timeout:
        last = fn()
        if want(last):
            return True, time.time() - t0, last
        sleep(every)
    return False, time.time() - t0, last


# ---------- UI automator ----------
want_a11y = False


def a11y_bound():
    t = sh("dumpsys accessibility", 40)
    m = re.search(r"Bound services:\{(.*?)Enabled services", t, re.S)
    return bool(m and "touchlock" in m.group(1).lower())


def a11y(on):
    global want_a11y
    want_a11y = on
    if on:
        # toggle off first: a force-stopped service is left in the 'crashed' list until it is re-enabled
        sh("settings delete secure enabled_accessibility_services")
        sh("settings put secure accessibility_enabled 0")
        sleep(1.5)
        sh("settings put secure enabled_accessibility_services " + SVC)
        sh("settings put secure accessibility_enabled 1")
        ok, dt, _ = poll(a11y_bound, lambda b: b, 15, 1.0)
        log("a11y on -> bound:", ok, "after %.1fs" % dt)
        if not ok:
            log("a11y NOT bound:", sh("dumpsys accessibility | grep -iE 'touchlock|Bound services|Crashed' | head -6").strip().replace("\n", " | ")[:300])
        sleep(1)
    else:
        sh("settings delete secure enabled_accessibility_services")
        sh("settings put secure accessibility_enabled 0")
        sleep(2.5)
        log("a11y off")


def a11y_raw(on):
    if on:
        sh("settings put secure enabled_accessibility_services " + SVC)
        sh("settings put secure accessibility_enabled 1")
    else:
        sh("settings delete secure enabled_accessibility_services")
        sh("settings put secure accessibility_enabled 0")
    sleep(2)


def raw_dump(name=None):
    for attempt in range(4):
        sh("rm -f /data/local/tmp/ui.xml")
        out = sh("uiautomator dump /data/local/tmp/ui.xml", 40)
        x = sh("cat /data/local/tmp/ui.xml", 20)
        m = re.search(r"<\?xml.*</hierarchy>", x, re.S)
        if m:
            if name:
                os.makedirs(OUT + "/ui", exist_ok=True)
                with open("%s/ui/api%d-%s.xml" % (OUT, API, name), "w") as f:
                    f.write(m.group(0))
            return m.group(0)
        log("uiautomator dump failed:", out.strip()[:160].replace("\n", " "), "| file:", x.strip()[:80].replace("\n", " "))
        sleep(1.5)
    return None


def ui_nodes(name=None):
    paused = want_a11y
    if paused:
        a11y_raw(False)
    xml = raw_dump(name)
    if paused:
        a11y_raw(True)
    if not xml:
        return []
    try:
        return list(ET.fromstring(xml).iter("node"))
    except ET.ParseError:
        return []


def bounds(n):
    m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", n.get("bounds", ""))
    return tuple(int(x) for x in m.groups()) if m else None


def center(n):
    b = bounds(n)
    return ((b[0] + b[2]) // 2, (b[1] + b[3]) // 2) if b else None


def match(nodes, label, exact=True):
    lab = label.lower()
    out = []
    for n in nodes:
        for key in ("text", "content-desc"):
            v = (n.get(key) or "").strip().lower()
            if v and ((v == lab) if exact else (lab in v)):
                out.append(n)
                break
    return out


def texts():
    return [((n.get("text") or n.get("content-desc") or "").strip()) for n in ui_nodes() if (n.get("text") or n.get("content-desc"))]


def tap_xy(x, y):
    sh("input tap %d %d" % (x, y))


def tap(label, timeout=10, exact=True, index=0):
    t0 = time.time()
    while True:
        nodes = ui_nodes()
        hits = match(nodes, label, exact) or match(nodes, label, False)
        if hits:
            c = center(hits[min(index, len(hits) - 1)])
            if c:
                tap_xy(*c)
                log("tap", repr(label), c)
                return True
        if time.time() - t0 > timeout:
            log("NOT FOUND", repr(label), "visible:", texts()[:25])
            return False
        sleep(1)


def has(label, timeout=0, exact=False):
    t0 = time.time()
    while True:
        if match(ui_nodes(), label, exact):
            return True
        if time.time() - t0 >= timeout:
            return False
        sleep(1)


def numpad(digits):
    nodes = ui_nodes()
    for d in digits:
        hits = match(nodes, d, True)
        if not hits:
            log("numpad key missing", d)
            return False
        tap_xy(*center(hits[0]))
        sleep(0.25)
    return True


# ---------- device / app helpers ----------
def keyguard_showing():
    t = sh("dumpsys window policy", 40) + sh("dumpsys window | grep -iE 'mShowingLockscreen|isKeyguardShowing|mKeyguardShowing'", 30)
    return bool(re.search(r"(mShowingLockscreen=true|isKeyguardShowing=true|mKeyguardShowing=true|keyguardShowing=true|KeyguardServiceDelegate[\s\S]{0,400}?showing=true)", t))


def wake_unlock(pin=DEVPIN):
    sh("input keyevent KEYCODE_WAKEUP")
    sleep(1)
    if keyguard_showing():
        log("keyguard showing; unlocking with the device PIN")
        sh("input keyevent 82")
        sleep(1)
        sh("input swipe %d %d %d %d 250" % (W // 2, int(H * 0.8), W // 2, int(H * 0.3)))
        sleep(1)
        sh("input text " + pin)
        sleep(0.5)
        sh("input keyevent 66")
        sleep(2.5)


def home():
    sh("input keyevent KEYCODE_HOME")
    sleep(1)


def launch_app():
    sh("am start -n %s/.presentation.setup.SetupActivity" % PKG)
    sleep(2.5)


def grant():
    sh("appops set %s SYSTEM_ALERT_WINDOW allow" % PKG)
    sh("pm grant %s android.permission.POST_NOTIFICATIONS" % PKG)


def button_xy():
    return int(W - 52 * DP), int(80 * DP)


def tap_button():
    tap_xy(*button_xy())
    log("tap overlay button", button_xy())


def go_root():
    out = adb("root").strip()
    adb("wait-for-device")
    sleep(3)
    log("adb root:", out[:60], "|", sh("id").strip()[:40])


def root_sh(cmd):
    return sh(cmd)


DEV_PIN_SET = False


def set_device_pin(on=True):
    global DEV_PIN_SET
    if on and not DEV_PIN_SET:
        out = sh("locksettings set-pin " + DEVPIN).strip()
        log("device pin:", out[:80])
        DEV_PIN_SET = "set to" in out.lower()
    elif not on and DEV_PIN_SET:
        out = sh("locksettings clear --old " + DEVPIN).strip()
        log("device pin clear:", out[:80])
        DEV_PIN_SET = False


def set_app_pin(pin=APPPIN, label="Setup Code"):
    launch_app()
    if not tap(label, 12):
        return False
    if not has("Set Parent PIN", 8):
        return False
    numpad(pin)
    tap("OK")
    sleep(1)
    numpad(pin)
    tap("OK")
    sleep(1)
    ok = tap("Save PIN", 6)
    sleep(1.5)
    return ok


CAL = {}


def center_of(nodes, label):
    hits = match(nodes, label, True)
    return center(hits[0]) if hits else None


def tapc(key):
    c = CAL.get(key)
    if c:
        tap_xy(*c)
        log("tap cached", key, c)
        return True
    return False


def calibrate():
    """Dump the screens once with accessibility off, so later steps can tap without uiautomator (it suppresses the accessibility service)."""
    launch_app()
    n = ui_nodes("cal-setup-home")
    CAL["lock"] = center_of(n, "Lock My Phone")
    CAL["change"] = center_of(n, "Change Code")
    shot("cal-setup-home")
    if CAL["change"]:
        tap_xy(*CAL["change"])
        sleep(1.5)
        n = ui_nodes("cal-setup-verify")
        shot("cal-setup-verify")
        CAL["s_forgot"] = center_of(n, "Forgot Code?")
        CAL["s_cancel"] = center_of(n, "Cancel")
        if CAL["s_cancel"]:
            tap_xy(*CAL["s_cancel"])
            sleep(1)
    if CAL["lock"]:
        tap_xy(*CAL["lock"])
        sleep(2)
        home()
        ok, dt, last = poll(overlay_state, lambda s: s[0] == "FULL", 10)
        log("cal: shield on", ok, last)
        if ok:
            tap_button()
            sleep(1.5)
            n = ui_nodes("cal-overlay-dialog")
            shot("cal-overlay-dialog")
            CAL["o_forgot"] = center_of(n, "Forgot Code?")
            CAL["o_cancel"] = center_of(n, "Cancel")
            CAL["o_ok"] = center_of(n, "OK")
            for d in "0123456789":
                CAL["d" + d] = center_of(n, d)
            if all(CAL.get("d" + d) for d in APPPIN) and CAL.get("o_ok"):
                for d in APPPIN:
                    tap_xy(*CAL["d" + d])
                    sleep(0.25)
                tap_xy(*CAL["o_ok"])
                ok2, dt2, last2 = poll(overlay_state, lambda s: s[0] != "FULL", 8)
                log("cal: unlocked with cached keys", ok2, last2)
    log("calibration:", {k: v for k, v in CAL.items()})
    sh("am force-stop " + PKG)
    sleep(1)
    home()


def lock_shield():
    st = overlay_state()[0]
    if st == "FULL":
        return True
    if st == "WRAP":
        home()
        tap_button()
    else:
        sh("am force-stop " + PKG)
        sleep(1)
        launch_app()
        if want_a11y:
            a11y(True)
        if not tapc("lock") and not tap("Lock My Phone", 10):
            return False
        sleep(1.5)
        home()
    ok, dt, last = poll(overlay_state, lambda s: s[0] == "FULL", 10)
    log("lock_shield ->", last, "%.1fs" % dt)
    return ok


def unlock_shield(pin=APPPIN):
    if overlay_state()[0] != "FULL":
        return True
    tap_button()
    sleep(1.5)
    if all(CAL.get("d" + d) for d in pin) and CAL.get("o_ok"):
        for d in pin:
            tap_xy(*CAL["d" + d])
            sleep(0.25)
        tap_xy(*CAL["o_ok"])
    else:
        if not has("Parent PIN", 8) and not has("Authentication required", 2):
            log("unlock dialog did not show")
            return False
        numpad(pin)
        tap("OK")
    ok, dt, last = poll(overlay_state, lambda s: s[0] != "FULL", 8)
    log("unlock_shield ->", last, "%.1fs" % dt)
    if not ok:
        shot("unlock-failed-%d" % int(time.time() - T0))
    return ok


def open_dialog():
    tap_button()
    sleep(1.5)
    return True


def enter_device_pin():
    sh("input text " + DEVPIN)
    sleep(0.6)
    sh("input keyevent 66")
    sleep(2)
    vis, _ = prompt_visible()
    if vis:
        log("typed PIN did not close the prompt; tapping the on-screen keys")
        nodes = ui_nodes()
        for d in DEVPIN:
            hits = match(nodes, d, True)
            if hits:
                tap_xy(*center(hits[0]))
                sleep(0.2)
        sh("input keyevent 66")
        sleep(2)


def start_recovery():
    """From a full shield, open the code screen and tap Forgot Code. Returns True if the system prompt shows."""
    if not open_dialog():
        return False
    if not tapc("o_forgot") and not tap("Forgot Code?", 6):
        return False
    ok, dt, last = poll(prompt_visible, lambda r: r[0], 15, 1.0)
    log("prompt visible:", ok, "after %.1fs" % dt, last)
    return ok


def cancel_prompt():
    sh("input keyevent KEYCODE_BACK")
    sleep(1.5)


def clean_state():
    """Bring the app back to: shield off, service stopped, device PIN set, app PIN saved."""
    for _ in range(2):
        st = overlay_state()[0]
        vis, _ = prompt_visible()
        if vis:
            cancel_prompt()
            st = overlay_state()[0]
        if st in ("FULL", "TINY"):
            sleep(2)
            if overlay_state()[0] == "FULL" and not unlock_shield():
                break
        elif st == "WRAP":
            break
    sh("am force-stop " + PKG)
    sleep(1)
    sh("settings put system accelerometer_rotation 0")
    sh("settings put system user_rotation 0")
    sleep(1)
    home()


def hard_reset():
    log("hard reset: clearing app data and re-saving the app PIN")
    sh("am force-stop " + PKG)
    sh("pm clear " + PKG)
    grant()
    return set_app_pin()


# ---------- results ----------
results = []


def record(item, status, notes):
    results.append({"item": item, "api": API, "status": status, "notes": notes})
    log("RESULT item %s: %s | %s" % (item, status, " ; ".join(notes)))


def run_item(item, fn):
    if ONLY and item not in ONLY:
        return
    log("===== ITEM %s (API %d) =====" % (item, API))
    sh("logcat -c")
    try:
        fn()
    except Exception as e:
        log(traceback.format_exc())
        record(item, "INCONCLUSIVE", ["harness error: %r" % e])
    try:
        os.makedirs(OUT + "/logcat", exist_ok=True)
        lc = sh("logcat -d -v threadtime", 90)
        keep = [l for l in lc.splitlines() if re.search(r"touchlock|TouchLock|FATAL|ANR in|Accessibility|BiometricPrompt|AuthController|ConfirmDevice|ActivityTaskManager.*(Recovery|Confirm)", l)]
        with open("%s/logcat/api%d-item%s.txt" % (OUT, API, item), "w") as f:
            f.write("\n".join(keep[-1500:]))
    except Exception as e:
        log("logcat save error", e)
    try:
        clean_state()
    except Exception as e:
        log("clean_state error", e)


# ---------- items ----------
def item_1():
    notes = []
    a11y(False)
    if not lock_shield():
        return record("1", "INCONCLUSIVE", ["could not turn the shield on"])
    home()
    out = {}
    variants = (
        ("notifications", "cmd statusbar expand-notifications"),
        ("quick-settings", "cmd statusbar expand-settings"),
        ("swipe-down", "input swipe %d 3 %d %d 350" % (W // 2, W // 2, int(H * 0.6))),
    )
    for name, cmd in variants:
        for mode in ("off", "on"):
            a11y(mode == "on")
            home()
            sh("cmd statusbar collapse")
            sleep(1)
            sh(cmd)
            timeline = []
            t0 = time.time()
            for _ in range(8):
                timeline.append((round(time.time() - t0, 1), shade_open()[0]))
                sleep(0.5)
            shot("1-%s-a11y-%s" % (name, mode))
            fo = focus()
            out[(name, mode)] = timeline
            log("shade", name, "a11y", mode, timeline, fo)
            sh("cmd statusbar collapse")
            sleep(1)
    ok = True
    for name, _ in variants:
        ctrl = out[(name, "off")]
        test = out[(name, "on")]
        ctrl_open = ctrl[-1][1]
        test_open = test[-1][1]
        notes.append("%s: accessibility off -> shade %s at 4s; accessibility on -> shade %s at 4s (timeline %s)" % (name, "stays open" if ctrl_open else "NOT open (control invalid)", "STILL OPEN" if test_open else "closed", test))
        if not ctrl_open:
            ok = None if ok is not False else False
        elif test_open:
            ok = False
    notes.append("Android %d: guard action is %s" % (API, "dismiss-shade (no Back)" if API >= 31 else "Back key"))
    notes.append("Whether Back was avoided on 12+ is read from code (ShadeGuard.kt:28) plus this run's SDK_INT; adb cannot observe the global action itself.")
    record("1", "PASS" if ok else ("INCONCLUSIVE" if ok is None else "FAIL"), notes)


def item_2():
    notes = []
    a11y(True)
    if not lock_shield():
        return record("2", "INCONCLUSIVE", ["could not turn the shield on"])
    sh("am start -a android.settings.SOUND_SETTINGS")
    sleep(3)
    before = resumed()
    panel_seen = []
    for i in range(3):
        sh("input keyevent KEYCODE_VOLUME_UP")
        sleep(0.8)
        t = sh("dumpsys window windows | grep -iE 'volume'", 30)
        panel_seen.append(bool(t.strip()))
        if i == 0:
            shot("2-volume-panel-a11y-on")
            log("volume windows:", t.strip()[:300])
        sleep(1.2)
    after = resumed()
    st = overlay_state()[0]
    notes.append("foreground before %s, after %s; shield %s; volume window seen on each press: %s" % (before, after, st, panel_seen))
    ok = ("settings" in after.lower()) and st == "FULL" and any(panel_seen)
    if "settings" not in after.lower():
        notes.append("Back was probably pressed by the guard: the foreground app left Settings")
    if not any(panel_seen):
        notes.append("no volume window found in dumpsys, panel may not have been shown")
    record("2", "PASS" if ok else ("FAIL" if "settings" not in after.lower() else "INCONCLUSIVE"), notes)


def item_3():
    notes = []
    set_device_pin(True)
    # control: the same flow with accessibility off, so a failure can be pinned on the guard or on the platform
    a11y(False)
    if not lock_shield():
        return record("3", "INCONCLUSIVE", ["could not turn the shield on"])
    ctrl = start_recovery()
    sleep(0.5)
    shot("3-control-a11y-off-prompt")
    sleep(5)
    vis_c, f_c = prompt_visible()
    shot("3-control-a11y-off-after-6s")
    notes.append("control, accessibility OFF: prompt appeared %s, still visible after 6 s %s (%s)" % (ctrl, vis_c, f_c))
    cancel_prompt()
    poll(overlay_state, lambda s: s[0] == "FULL", 8)
    unlock_shield()
    a11y(True)
    if not lock_shield():
        return record("3", "INCONCLUSIVE", notes + ["could not turn the shield on"])
    if not start_recovery():
        shot("3-no-prompt")
        return record("3", "FAIL", notes + ["the phone PIN prompt never appeared after Forgot Code with accessibility on; focus: %s" % (focus(),)])
    shot("3-prompt-shown")
    sleep(6)
    vis, f = prompt_visible()
    shot("3-prompt-after-6s")
    notes.append("accessibility ON: prompt still visible after 6 s: %s (%s)" % (vis, f))
    if not vis:
        return record("3", "FAIL", notes)
    enter_device_pin()
    ok, dt, last = poll(overlay_state, lambda s: s[0] != "FULL" and s[0] != "TINY", 10)
    shot("3-after-device-pin")
    notes.append("after typing the correct phone PIN: overlay %s after %.1fs" % (last, dt))
    record("3", "PASS" if ok else "FAIL", notes)


def enroll_fingerprint():
    feats = sh("pm list features | grep -i finger").strip()
    log("fingerprint features:", feats)
    if "fingerprint" not in feats:
        return False, "no fingerprint hardware feature on this emulator"
    if API < 28:
        return False, "no FINGERPRINT_ENROLL intent before Android 9"
    act = "android.settings.BIOMETRIC_ENROLL" if API >= 30 else "android.settings.FINGERPRINT_ENROLL"
    sh("am start -a %s" % act)
    sleep(3)
    for i in range(40):
        nodes = ui_nodes()
        txt = " | ".join(t for t in texts_from(nodes))[:200]
        if i < 3 or i % 5 == 0:
            log("enroll step", i, txt)
        if any(k in txt.lower() for k in ("pin", "password")) and any(n.get("password") == "true" for n in nodes):
            sh("input text " + DEVPIN)
            sleep(0.5)
            sh("input keyevent 66")
            sleep(2)
            continue
        done = False
        for lab in ("Done", "Got it", "OK"):
            hits = match(nodes, lab, True)
            if hits and ("added" in txt.lower() or "all set" in txt.lower() or "fingerprint added" in txt.lower() or "done" in txt.lower()):
                tap_xy(*center(hits[0]))
                done = True
        if done:
            break
        for lab in ("I agree", "Agree", "Next", "Start", "More", "Get started", "Accept", "Yes, I'm in", "Continue", "Skip"):
            hits = match(nodes, lab, True)
            if hits and lab != "Skip":
                tap_xy(*center(hits[0]))
                sleep(1)
                break
        adb("emu", "finger", "touch", "1")
        sleep(1.2)
    sleep(2)
    prints = sh("dumpsys fingerprint | grep -iE 'prints|count|\"id\"' | head -8").strip()
    log("dumpsys fingerprint:", prints)
    sh("input keyevent KEYCODE_HOME")
    ok = bool(re.search(r'"count"\s*:\s*[1-9]|fingerprints?[^\n]*\b[1-9]\b', prints, re.I)) or ("count\":1" in prints.replace(" ", ""))
    return ok, prints[:200]


def texts_from(nodes):
    return [((n.get("text") or n.get("content-desc") or "").strip()) for n in nodes if (n.get("text") or n.get("content-desc"))]


def item_4():
    notes = []
    a11y(False)
    set_device_pin(True)
    enrolled, info = enroll_fingerprint()
    shot("4-after-enroll")
    notes.append("fingerprint enrollment: %s (%s)" % ("done" if enrolled else "NOT done", info))
    if not enrolled:
        return record("4", "NEEDS-REAL-DEVICE", notes + ["could not enroll a fingerprint on this emulator, so the rejection could not be exercised"])
    # control: the enrolled finger works on the lock screen
    sh("input keyevent KEYCODE_SLEEP")
    sleep(2)
    sh("input keyevent KEYCODE_WAKEUP")
    sleep(2)
    ks_before = keyguard_showing()
    adb("emu", "finger", "touch", "1")
    sleep(3)
    ks_after = keyguard_showing()
    shot("4-control-lockscreen")
    notes.append("control: lock screen showing before touch %s, after touch %s" % (ks_before, ks_after))
    wake_unlock()
    if not lock_shield():
        return record("4", "INCONCLUSIVE", notes + ["could not turn the shield on"])
    if not start_recovery():
        shot("4-no-prompt")
        return record("4", "INCONCLUSIVE", notes + ["prompt did not appear"])
    shot("4-prompt-before-touch")
    for i in range(3):
        adb("emu", "finger", "touch", "1")
        sleep(2)
    shot("4-prompt-after-touch")
    st = overlay_state()
    vis, f = prompt_visible()
    notes.append("after 3 touches of the enrolled finger: overlay %s, prompt visible %s (%s)" % (st, vis, f))
    unlocked = st[0] in ("WRAP", "NONE")
    cancel_prompt()
    if not (ks_before and not ks_after):
        notes.append("control did not show the enrolled finger unlocking the lock screen, so a pass here is weaker")
    record("4", "FAIL" if unlocked else ("PASS" if (ks_before and not ks_after) else "INCONCLUSIVE"), notes)


def item_5():
    notes = []
    ok_all = True
    if not hard_state_ready():
        return record("5", "INCONCLUSIVE", ["no ready state"])
    set_device_pin(True)
    for mode in ("on", "off"):
        a11y(mode == "on")
        if not lock_shield():
            notes.append("a11y %s: could not lock" % mode)
            ok_all = False
            continue
        if not start_recovery():
            notes.append("a11y %s: prompt never showed" % mode)
            ok_all = False
            continue
        sleep(2)
        home()
        t0 = time.time()
        ok, dt, last = poll(overlay_state, lambda s: s[0] == "FULL", 12, 0.5)
        shot("5-after-home-a11y-%s" % mode)
        vis, f = prompt_visible()
        notes.append("accessibility %s: shield back to FULL %s after %.1fs; prompt still on screen: %s; recovery activity records: %s" % (mode, ok, dt, vis, recovery_records()))
        if not ok or vis:
            ok_all = False
        sleep(1)
        unlock_shield()
    record("5", "PASS" if ok_all else "FAIL", notes)


def hard_state_ready():
    return True


def item_6():
    notes = []
    a11y(True)
    set_device_pin(True)
    if not lock_shield():
        return record("6", "INCONCLUSIVE", ["could not lock"])
    if not start_recovery():
        return record("6", "INCONCLUSIVE", ["prompt never showed"])
    t0 = time.time()
    shot("6-prompt-at-start")
    sleep(50)
    vis50, _ = prompt_visible()
    shot("6-prompt-at-50s")
    ok, dt, last = poll(overlay_state, lambda s: s[0] == "FULL", 40, 1.0)
    vis, f = prompt_visible()
    total = time.time() - t0
    shot("6-after-timeout")
    notes.append("prompt visible at 50 s: %s; shield FULL again after %.0f s from prompt: %s; prompt visible afterwards: %s; recovery activity records: %s" % (vis50, total if ok else -1, ok, vis, recovery_records()))
    record("6", "PASS" if (ok and not vis and 50 <= total <= 75) else "FAIL", notes)


def item_7():
    notes = []
    ok_all = True
    a11y(True)
    set_device_pin(True)
    # A: double tap on the overlay code screen
    if not lock_shield():
        return record("7", "INCONCLUSIVE", ["could not lock"])
    if not open_dialog():
        return record("7", "INCONCLUSIVE", ["dialog did not open"])
    if not CAL.get("o_forgot"):
        return record("7", "INCONCLUSIVE", ["Forgot Code? position was not calibrated"])
    x, y = CAL["o_forgot"]
    sh("input tap %d %d & input tap %d %d & wait" % (x, y, x, y))
    sleep(4)
    recs = recovery_records()
    vis, f = prompt_visible()
    shot("7a-after-double-tap")
    notes.append("overlay double tap: recovery activity records %d, prompt visible %s (%s)" % (len(recs), vis, f))
    cancel_prompt()
    ok, dt, last = poll(overlay_state, lambda s: s[0] == "FULL", 10)
    notes.append("after cancelling the prompt: shield FULL %s (%.1fs)" % (ok, dt))
    home()
    sh("cmd statusbar collapse")
    sleep(1)
    sh("cmd statusbar expand-notifications")
    ok2, dt2, last2 = poll(lambda: shade_open()[0], lambda o: not o, 5, 0.5)
    sleep(1.5)
    still = shade_open()[0]
    shot("7a-shade-after-double-tap")
    notes.append("then opening the shade with the guard on: closed %s (open now: %s)" % (ok2 and not still, still))
    sh("cmd statusbar collapse")
    if not (ok and ok2 and not still):
        ok_all = False
    # B: the same in Setup (Change Code asks for the current code first)
    if overlay_state()[0] == "FULL":
        unlock_shield()
    launch_app()
    sleep(1)
    if tapc("change"):
        sleep(1.5)
        if CAL.get("s_forgot"):
            x, y = CAL["s_forgot"]
            sh("input tap %d %d & input tap %d %d & wait" % (x, y, x, y))
            sleep(4)
            recs = recovery_records()
            vis, f = prompt_visible()
            shot("7b-setup-after-double-tap")
            notes.append("Setup double tap: recovery activity records %d, prompt visible %s (%s)" % (len(recs), vis, f))
            cancel_prompt()
            sleep(2)
            sh("input keyevent KEYCODE_BACK")
            sleep(1)
        else:
            notes.append("Setup: Forgot Code? position was not calibrated")
    else:
        notes.append("Setup: could not open Change Code")
    sh("am force-stop " + PKG)
    if lock_shield():
        sh("cmd statusbar collapse")
        sleep(1)
        sh("cmd statusbar expand-notifications")
        ok3, dt3, _ = poll(lambda: shade_open()[0], lambda o: not o, 5, 0.5)
        sleep(1.5)
        still3 = shade_open()[0]
        shot("7b-shade-after-setup-double-tap")
        notes.append("after the Setup double tap: lock, then open the shade: closed %s" % (ok3 and not still3))
        sh("cmd statusbar collapse")
        if not (ok3 and not still3):
            ok_all = False
    else:
        notes.append("Setup variant: could not lock afterwards")
    record("7", "PASS" if ok_all else "FAIL", notes)


def item_8():
    notes = []
    a11y(True)
    set_device_pin(True)
    if not lock_shield():
        return record("8", "INCONCLUSIVE", ["could not lock"])
    if not start_recovery():
        return record("8", "INCONCLUSIVE", ["prompt never showed"])
    shot("8-portrait-prompt")
    sh("settings put system accelerometer_rotation 0")
    sh("settings put system user_rotation 1")
    sleep(4)
    shot("8-landscape-prompt")
    vis, f = prompt_visible()
    recs = recovery_records()
    st = overlay_state()
    notes.append("after rotating to landscape: prompt visible %s (%s), recovery records %d, overlay %s" % (vis, f, len(recs), st))
    if not vis:
        sleep(3)
        vis, f = prompt_visible()
        notes.append("second look after 3 s: prompt visible %s (%s)" % (vis, f))
    enter_device_pin()
    ok, dt, last = poll(overlay_state, lambda s: s[0] not in ("FULL", "TINY"), 10)
    shot("8-after-pin-landscape")
    notes.append("entered the phone PIN in landscape: overlay %s after %.1fs" % (last, dt))
    sh("settings put system user_rotation 0")
    sleep(2)
    if not ok:
        # one more try: maybe a second prompt came up
        vis2, f2 = prompt_visible()
        notes.append("prompt visible after failed entry: %s (%s)" % (vis2, f2))
    record("8", "PASS" if ok else "FAIL", notes)


def wait_boot(timeout=300):
    t0 = time.time()
    sleep(8)
    adb("wait-for-device", timeout=120)
    while time.time() - t0 < timeout:
        if sh("getprop sys.boot_completed", 15).strip() == "1":
            sleep(8)
            return True
        sleep(3)
    return False


def boot_log(tag):
    os.makedirs(OUT + "/logcat", exist_ok=True)
    lc = sh("logcat -d -b all -v threadtime", 90)
    keep = [l for l in lc.splitlines() if re.search(r"touchlock|TouchLock|BootReceiver|BOOT_COMPLETED|FATAL", l)]
    with open("%s/logcat/api%d-boot-%s.txt" % (OUT, API, tag), "w") as f:
        f.write("\n".join(keep[-800:]))
    stopped = sh("dumpsys package %s | grep -E 'stopped=|installed='" % PKG).strip().replace("\n", " ")
    return "boot log %s: %d relevant lines; package state: %s" % (tag, len(keep), stopped)


def reboot():
    log("rebooting")
    adb("reboot")
    ok = wait_boot()
    go_root()
    return ok


def item_9():
    notes = []
    ok_all = True
    # power menu glance while locked
    a11y(True)
    set_device_pin(True)
    if not lock_shield():
        return record("9", "INCONCLUSIVE", ["could not lock"])
    sh("input keyevent --longpress KEYCODE_POWER")
    sleep(2)
    shot("9-power-menu-while-locked")
    sh("input keyevent KEYCODE_BACK")
    sleep(1)
    notes.append("power menu opened while the shield was on (see screenshot); the emulator uses the stock menu, so OEM menus need a real phone")
    # 9a shield on, phone PIN set
    if not reboot():
        return record("9", "INCONCLUSIVE", ["device did not come back after reboot"])
    shot("9a-after-reboot-before-unlock")
    wake_unlock()
    ok, dt, last = poll(overlay_state, lambda s: s[0] == "FULL", 45, 1.5)
    notes.append(boot_log("9a"))
    shot("9a-after-reboot-unlocked")
    notes.append("reboot with shield ON and a phone PIN: shield back FULL %s after the phone was unlocked (%.0fs, %s)" % (ok, dt, last))
    ok_all &= ok
    # 9b shield off: unlock then reboot
    if ok:
        unlock_shield()
    home()
    st = overlay_state()
    notes.append("before the shield-off reboot: overlay %s" % (st,))
    if not reboot():
        return record("9", "INCONCLUSIVE", notes + ["device did not come back after the second reboot"])
    wake_unlock()
    sleep(15)
    st2 = overlay_state()
    shot("9b-after-reboot-shield-off")
    notes.append("reboot with shield OFF (service had been running): overlay %s afterwards" % (st2,))
    if st2[0] != "NONE":
        ok_all = False
    # 9c shield on, no phone PIN
    sh("am force-stop " + PKG)
    sleep(1)
    set_device_pin(False)
    if lock_shield():
        if not reboot():
            return record("9", "INCONCLUSIVE", notes + ["device did not come back after the third reboot"])
        sh("input keyevent KEYCODE_WAKEUP")
        sh("wm dismiss-keyguard")
        ok3, dt3, last3 = poll(overlay_state, lambda s: s[0] == "FULL", 90, 2)
        notes.append(boot_log("9c"))
        shot("9c-after-reboot-no-phone-pin")
        notes.append("reboot with shield ON and no phone PIN: shield back FULL %s (%.0fs, %s)" % (ok3, dt3, last3))
        ok_all &= ok3
        if ok3:
            unlock_shield()
    else:
        notes.append("9c: could not lock without the phone PIN")
    set_device_pin(True)
    record("9", "PASS" if ok_all else "FAIL", notes)


def item_10():
    notes = []
    ok_all = True
    adb("uninstall", PKG)
    # A: 1.0.0 default (volume) -> 1.0.1
    log("install 1.0.0:", adb("install", "-r", "-g", APK_OLD).strip())
    grant()
    launch_app()
    shot("10a-v100-first-run")
    notes.append("1.0.0 first run texts: %s" % texts()[:14])
    if tap("Lock My Phone", 6):
        sleep(2)
        notes.append("1.0.0 lock with the default volume method: overlay %s" % (overlay_state(),))
        shot("10a-v100-locked")
    home()
    pre = root_sh("ls -la /data/data/%s/shared_prefs 2>&1" % PKG)
    log("1.0.0 shared_prefs:", pre)
    out = adb("install", "-r", APK_NEW).strip()
    log("upgrade install:", out)
    notes.append("upgrade install over 1.0.0 (volume default): %s" % out[-60:])
    grant()
    launch_app()
    sleep(2)
    t = texts()
    shot("10a-v101-after-upgrade")
    needs = any("set a pin or pattern" in x.lower() for x in t)
    notes.append("after upgrade (was volume): shows 'Set a PIN or pattern...' prompt %s; texts %s" % (needs, t[:14]))
    tap("Lock My Phone", 4)
    sleep(2)
    st = overlay_state()
    notes.append("tapping Lock My Phone with no PIN saved: overlay %s" % (st,))
    if not needs or st[0] == "FULL":
        ok_all = False
    sh("am force-stop " + PKG)
    # B: 1.0.0 with a PIN -> 1.0.1
    adb("uninstall", PKG)
    adb("install", "-r", "-g", APK_OLD)
    grant()
    launch_app()
    set_ok = False
    if tap("PIN", 8):
        if has("Set Parent PIN", 8):
            numpad(APPPIN)
            tap("OK")
            sleep(1)
            numpad(APPPIN)
            tap("OK")
            sleep(1)
            set_ok = tap("Save PIN", 6)
            sleep(2)
    shot("10b-v100-pin-saved")
    pre2 = root_sh("ls -la /data/data/%s/shared_prefs 2>&1" % PKG)
    log("1.0.0 shared_prefs after saving PIN:", pre2)
    notes.append("1.0.0 PIN saved: %s; shared_prefs before upgrade: %s" % (set_ok, " ".join(pre2.split())[:200]))
    out = adb("install", "-r", APK_NEW).strip()
    notes.append("upgrade install over 1.0.0 (PIN): %s" % out[-60:])
    grant()
    launch_app()
    sleep(2)
    t = texts()
    shot("10b-v101-after-upgrade")
    keeps = any("change code" in x.lower() for x in t) and not any("set a pin or pattern" in x.lower() for x in t)
    notes.append("after upgrade (had PIN): PIN kept (Change Code shown, no 'set a PIN' prompt) %s; texts %s" % (keeps, t[:14]))
    lock_ok = False
    unlock_ok = False
    if tap("Lock My Phone", 6):
        sleep(1.5)
        home()
        lock_ok = poll(overlay_state, lambda s: s[0] == "FULL", 10)[0]
        if lock_ok:
            unlock_ok = unlock_shield(APPPIN)
    notes.append("lock after upgrade: %s; unlock with the old 1.0.0 PIN: %s" % (lock_ok, unlock_ok))
    post = root_sh("ls -la /data/data/%s/shared_prefs 2>&1" % PKG)
    log("1.0.1 shared_prefs after upgrade:", post)
    gone = "touchlock_secure" not in post
    notes.append("touchlock_secure.xml after upgrade: %s (listing: %s)" % ("gone" if gone else "STILL THERE", " ".join(post.split())[:200]))
    if not (keeps and lock_ok and unlock_ok and gone):
        ok_all = False
    if "No such file" in pre2 or "Permission denied" in pre2 or "not found" in pre2.lower():
        notes.append("could not read app data (no root on this image), so the file check is weak")
    record("10", "PASS" if ok_all else "FAIL", notes)


def item_11():
    notes = []
    a11y(True)
    set_device_pin(True)
    if not lock_shield():
        return record("11", "INCONCLUSIVE", ["could not lock"])
    sh("logcat -c")
    pid0 = sh("pidof " + PKG).strip()
    sh("appops set %s SYSTEM_ALERT_WINDOW deny" % PKG)
    sleep(3)
    shot("11-just-after-revoke")
    st = overlay_state()
    pid1 = sh("pidof " + PKG).strip()
    sleep(20)
    pid2 = sh("pidof " + PKG).strip()
    shot("11-20s-after-revoke")
    ws = sh("dumpsys window windows", 60)
    blk = [x for x in re.split(r"\n\s*Window #\d+ ", "\n" + ws) if x.startswith("Window{") and "com.touchlock}" in x.split("\n", 1)[0]]
    vis = re.findall(r"(mAppOpVisibility=\w+|isVisible=\w+|mViewVisibility=\w+|mHasSurface=\w+)", blk[0]) if blk else []
    notes.append("overlay window after revoke: present %s, flags %s; appops: %s" % (bool(blk), vis, sh("appops get %s SYSTEM_ALERT_WINDOW" % PKG).strip()))
    lc = sh("logcat -d -v time | grep -E 'FATAL EXCEPTION|ANR in|Process: %s|Start proc [0-9]+:%s' | head -20" % (PKG, PKG), 40)
    starts = len(re.findall(r"Start proc", lc))
    fatal = len(re.findall(r"FATAL EXCEPTION", lc))
    notes.append("pid before %s, right after revoke %s, 20 s later %s; overlay %s; process starts logged %d; fatal exceptions %d" % (pid0 or "-", pid1 or "-", pid2 or "-", st, starts, fatal))
    launch_app()
    sleep(2)
    t = texts()
    shot("11-app-open-while-revoked")
    notes.append("opening the app while permission is revoked shows: %s" % t[:12])
    sh("appops set %s SYSTEM_ALERT_WINDOW allow" % PKG)
    sleep(2)
    launch_app()
    t2 = texts()
    shot("11-after-regrant")
    notes.append("after granting it again: %s ; overlay %s" % (t2[:12], overlay_state()))
    ok = fatal == 0 and starts <= 3
    if lc.strip():
        notes.append("logcat sample: " + " / ".join(lc.strip().splitlines()[:4]))
    record("11", "PASS" if ok else "FAIL", notes)


def item_12():
    notes = []
    a11y(False)
    set_device_pin(True)
    sh("am force-stop " + PKG)
    sleep(1)
    home()
    # shield flag must be off: the base state saved it off. Record a screen video while the service starts with the flag off.
    rec = subprocess.Popen(["adb", "shell", "screenrecord", "--time-limit", "8", "--bit-rate", "8000000", "/sdcard/flash.mp4"])
    sleep(3)
    out = sh("am start-foreground-service -n %s/%s.presentation.overlay.OverlayService 2>&1; for i in 1 2 3 4 5 6; do dumpsys window windows | grep -A12 'u0 com.touchlock}' | grep -oE '\\([a-z0-9]+x[a-z0-9]+\\)' | head -1; done" % (PKG, PKG))
    seq = out.split()[-8:]
    sleep(3)
    rec.wait(timeout=30)
    shot("12-after-start")
    adb("pull", "/sdcard/flash.mp4", OUT + "/shots/api%d-12-start-while-unlocked.mp4" % API)
    sh("rm /sdcard/flash.mp4")
    notes.append("service started with the shield flag off; start output: %s" % " ".join(out.split())[:120])
    notes.append("window size samples right after the start (fill = full screen, wrap = floating button): %s" % seq)
    notes.append("the video (12-start-while-unlocked.mp4) shows whether a full-screen shield flashes before the floating button")
    record("12", "RECORDED", notes)


def finish():
    crash = sh("logcat -d -v time | grep -E 'FATAL EXCEPTION' -A4 | grep -B1 -A4 %s | head -40" % PKG, 60)
    with open(OUT + "/results-api%d.json" % API, "w") as f:
        json.dump({"api": API, "results": results, "crash_log": crash}, f, indent=2)
    log("wrote results", len(results))


def main():
    log("device:", sh("getprop ro.build.version.release").strip(), "API", API, "model", sh("getprop ro.product.model").strip(), "%dx%d @%d" % (W, H, DENS))
    log("features:", sh("pm list features | grep -iE 'finger|biometric|face'").strip().replace("\n", " "))
    go_root()
    sh("settings put global window_animation_scale 0")
    sh("settings put global transition_animation_scale 0")
    sh("settings put global animator_duration_scale 0")
    sh("svc power stayon true")
    sh("settings put system screen_off_timeout 1800000")
    sh("settings put secure show_ime_with_hard_keyboard 0")
    sh("settings put global hide_error_dialogs 1")
    sh("am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS")
    sleep(20)
    sh("input keyevent KEYCODE_WAKEUP")
    sh("wm dismiss-keyguard")
    log("apk new:", adb("install", "-r", "-g", APK_NEW).strip())
    log("version:", sh("dumpsys package %s | grep -E 'versionName|versionCode' | head -3" % PKG).strip())
    launch_app()
    x = raw_dump("recon")
    log("recon dump ok:", bool(x))
    if not x:
        for cmd in ("uiautomator dump /sdcard/r.xml", "uiautomator dump --compressed /sdcard/r.xml", "ls -l /system/bin/uiautomator", "dumpsys accessibility | head -20"):
            log("recon", cmd, "->", sh(cmd, 40)[:400].replace("\n", " | "))
    log("sdk root available:", sh("which su; id").strip())
    base = [("1", item_1), ("12", item_12), ("2", item_2), ("3", item_3), ("5", item_5), ("7", item_7), ("8", item_8), ("4", item_4), ("11", item_11), ("6", item_6), ("9", item_9)]
    if not ONLY or "10" in ONLY:
        run_item("10", item_10)
    sh("am force-stop " + PKG)
    adb("uninstall", PKG)
    log("install 1.0.1 for the base state:", adb("install", "-r", "-g", APK_NEW).strip())
    grant()
    log("setting up the base state: device PIN and app PIN")
    set_device_pin(True)
    log("app pin saved:", set_app_pin())
    shot("base-after-pin")
    calibrate()
    for key, fn in base:
        run_item(key, fn)
    finish()


if __name__ == "__main__":
    main()
