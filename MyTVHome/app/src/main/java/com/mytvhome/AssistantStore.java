package com.mytvhome;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Jarvis/Avan assistant state that lives on the TV: editable memory
 * (facts / preferences / unfinished), one shared conversation log for
 * voice AND text (same memory either way), language choice, 30-minute
 * house-check settings, phone-approval queue and self-build queue.
 *
 * Safety: no house secrets here — no Home Assistant token, no mail or
 * bank credentials. The home server holds those; the TV only queues
 * requests and shows what the server decides it may show. Big actions
 * (locks, alarm, spending, sending) are never executed from the TV:
 * they wait in the approval queue for a yes on the owner's phone.
 */
public class AssistantStore {
    private final SharedPreferences p;

    public AssistantStore(Context c) {
        p = c.getSharedPreferences("jarvis_assistant", Context.MODE_PRIVATE);
    }

    // ---- language: auto | en | hi | hinglish --------------------------
    /** Auto-ask "What can I do?" when the launcher opens. Default OFF
     *  (Jarvis off on open, MAYUR 2026-12-23); when the control
     *  website turns it ON it is honoured on the next launcher open
     *  (v2.1 — before, the setting was stored but never acted on). */
    public boolean autoAssistant() { return p.getBoolean("auto_assistant", false); }
    public void setAutoAssistant(boolean on) {
        p.edit().putBoolean("auto_assistant", on).apply();
    }
    public String language() { return p.getString("language", "auto"); }
    public void setLanguage(String lang) { p.edit().putString("language", lang).apply(); }

    // ---- editable memory ----------------------------------------------
    // Each entry: {"kind":"fact|preference|unfinished","text":"...","ts":...}
    public List<JSONObject> memory() { return list("memory"); }

    public void addMemory(String kind, String text) {
        if (text == null || text.trim().isEmpty()) return;
        List<JSONObject> all = memory();
        JSONObject e = new JSONObject();
        try {
            e.put("kind", kind);
            e.put("text", text.trim().length() > 500 ? text.trim().substring(0, 500) : text.trim());
            e.put("ts", System.currentTimeMillis());
        } catch (Exception ignore) {}
        all.add(e);
        saveList("memory", all);
    }

    public void deleteMemory(int index) {
        List<JSONObject> all = memory();
        if (index < 0 || index >= all.size()) return;
        all.remove(index);
        saveList("memory", all);
    }

    /** Delete every entry whose text contains the phrase; returns count. */
    public int forget(String phrase) {
        if (phrase == null || phrase.trim().isEmpty()) return 0;
        String want = phrase.trim().toLowerCase();
        List<JSONObject> all = memory();
        int removed = 0;
        for (int i = all.size() - 1; i >= 0; i--) {
            if (all.get(i).optString("text").toLowerCase().contains(want)) {
                all.remove(i);
                removed++;
            }
        }
        if (removed > 0) saveList("memory", all);
        return removed;
    }

    public List<JSONObject> memoryOfKind(String kind) {
        List<JSONObject> out = new ArrayList<>();
        for (JSONObject e : memory())
            if (kind.equals(e.optString("kind"))) out.add(e);
        return out;
    }

    // ---- shared voice/text conversation log (same memory either way) --
    public List<JSONObject> conversation() { return list("conversation"); }

    public void logTurn(String source, String lang, String text) {
        if (text == null || text.trim().isEmpty()) return;
        List<JSONObject> all = conversation();
        JSONObject e = new JSONObject();
        try {
            e.put("source", source);       // voice | text | chip
            e.put("lang", lang);           // en | hi | hinglish
            e.put("text", text.trim().length() > 500 ? text.trim().substring(0, 500) : text.trim());
            e.put("ts", System.currentTimeMillis());
        } catch (Exception ignore) {}
        all.add(e);
        while (all.size() > 50) all.remove(0);
        saveList("conversation", all);
    }

    // ---- morning brief -------------------------------------------------
    public boolean briefEnabled() { return p.getBoolean("brief_on", true); }
    public String briefTime() { return p.getString("brief_time", "07:30"); }
    public String lastBriefDay() { return p.getString("brief_day", ""); }
    public void saveBrief(boolean on, String time) {
        // v2.2: never store an invalid brief time (it would never
        // match the HH:mm clock check) — keep the previous time.
        String t = time == null ? "" : time.trim();
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("^(\\d{1,2}):([0-5]\\d)$").matcher(t);
        if (m.matches() && Integer.parseInt(m.group(1)) <= 23) {
            String norm = String.format(java.util.Locale.ENGLISH,
                    "%02d:%s", Integer.parseInt(m.group(1)), m.group(2));
            p.edit().putBoolean("brief_on", on)
                    .putString("brief_time", norm).apply();
        } else {
            p.edit().putBoolean("brief_on", on).apply();
        }
    }
    public void markBriefShown(String day) {
        p.edit().putString("brief_day", day).apply();
    }

    // ---- 30-minute house checks (silent unless it matters) ------------
    public boolean checksEnabled() { return p.getBoolean("checks_on", true); }
    public boolean checkDoors() { return p.getBoolean("check_doors", true); }
    public boolean checkLeaks() { return p.getBoolean("check_leaks", true); }
    public boolean checkInternet() { return p.getBoolean("check_internet", true); }
    /** Fixed cadence the owner asked for; server runs it 24/7. */
    public int checkIntervalMinutes() { return 30; }
    public long lastCheckAt() { return p.getLong("last_check", 0); }
    public String lastAlert() { return p.getString("last_alert", ""); }

    public void saveChecks(boolean on, boolean doors, boolean leaks, boolean internet) {
        p.edit().putBoolean("checks_on", on)
                .putBoolean("check_doors", doors)
                .putBoolean("check_leaks", leaks)
                .putBoolean("check_internet", internet).apply();
    }

    public void recordCheck(String alertOrEmpty) {
        SharedPreferences.Editor e = p.edit()
                .putLong("last_check", System.currentTimeMillis());
        if (alertOrEmpty != null && !alertOrEmpty.isEmpty())
            e.putString("last_alert", alertOrEmpty);
        e.apply();
    }

    // ---- approval gate: big actions wait for a phone yes ---------------
    // Entry: {"action":"lock|alarm|spend|send","detail":"...","status":"pending","ts":...}
    public List<JSONObject> approvals() { return list("approvals"); }

    public void requestApproval(String action, String detail) {
        List<JSONObject> all = approvals();
        JSONObject e = new JSONObject();
        try {
            e.put("action", action);
            e.put("detail", detail == null ? "" : detail.trim());
            e.put("status", "pending-phone-yes");
            e.put("ts", System.currentTimeMillis());
        } catch (Exception ignore) {}
        all.add(e);
        saveList("approvals", all);
    }

    public void deleteApproval(int index) {
        List<JSONObject> all = approvals();
        if (index < 0 || index >= all.size()) return;
        all.remove(index);
        saveList("approvals", all);
    }

    // ---- self-build queue: ask -> plan -> approve -> build -> test -----
    // Entry: {"feature":"...","status":"planned-awaiting-approval","ts":...}
    public List<JSONObject> buildQueue() { return list("build_queue"); }

    public void requestBuild(String feature) {
        if (feature == null || feature.trim().isEmpty()) return;
        List<JSONObject> all = buildQueue();
        JSONObject e = new JSONObject();
        try {
            e.put("feature", feature.trim());
            e.put("status", "planned-awaiting-approval");
            e.put("ts", System.currentTimeMillis());
        } catch (Exception ignore) {}
        all.add(e);
        saveList("build_queue", all);
    }

    public void deleteBuild(int index) {
        List<JSONObject> all = buildQueue();
        if (index < 0 || index >= all.size()) return;
        all.remove(index);
        saveList("build_queue", all);
    }

    // ---- side note shown on the home screen ---------------------------
    // Set from the companion control website (phone/PC) or the home
    // server; displayed on Home until cleared or it expires.
    public String sideNoteTitle() { return p.getString("note_title", "Side note"); }
    public String sideNoteText() { return p.getString("note_text", ""); }
    public boolean sideNoteVisible() {
        return p.getBoolean("note_visible", false) && !sideNoteText().isEmpty()
                && (noteExpiresAt() == 0 || System.currentTimeMillis() < noteExpiresAt());
    }
    public long noteExpiresAt() { return p.getLong("note_expires", 0); }
    public long noteUpdatedAt() { return p.getLong("note_updated", 0); }

    public void setSideNote(String title, String text, boolean visible, long expiresAt) {
        p.edit().putString("note_title",
                        title == null || title.trim().isEmpty() ? "Side note" : title.trim())
                .putString("note_text", text == null ? "" : text.trim().length() > 500 ? text.trim().substring(0, 500) : text.trim())
                .putBoolean("note_visible", visible)
                .putLong("note_expires", expiresAt)
                .putLong("note_updated", System.currentTimeMillis()).apply();
    }

    public void clearSideNote() { setSideNote("Side note", "", false, 0); }

    // ---- JSON list helpers ---------------------------------------------
    private List<JSONObject> list(String key) {
        List<JSONObject> out = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(p.getString(key, "[]"));
            for (int i = 0; i < a.length(); i++) out.add(a.getJSONObject(i));
        } catch (Exception ignore) { /* corrupted store reads as empty */ }
        return out;
    }

    private void saveList(String key, List<JSONObject> items) {
        while (items.size() > 200) items.remove(0); // bounded storage (v1.5)
        JSONArray a = new JSONArray();
        for (JSONObject e : items) a.put(e);
        p.edit().putString(key, a.toString()).apply();
    }
}
