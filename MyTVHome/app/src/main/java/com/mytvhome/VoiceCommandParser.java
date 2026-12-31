package com.mytvhome;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pure parser for Jarvis voice / typed commands (no Android dependencies,
 * so the grammar is easy to review and test).
 *
 * Examples:
 *   "open YouTube" / "launch Netflix" / "YouTube kholo"
 *   "play Arijit Singh songs" / "play Arijit Singh songs on YouTube"
 *   "watch RRR on Netflix"  -> title search inside Netflix
 *   "close YouTube" / "go home" / "weather" / "lights off"
 *   "cricket" / "news" / "guest mode on" / "next wallpaper"
 * Assistant (English / Hindi / Hinglish, voice or text, same memory):
 *   "remember that ..." / "yaad rakho ..." / Devanagari equivalent
 *   "what do you remember" / "meri memory dikhao" / "forget ..."
 *   "morning brief" / "subah ki brief" / "my day" / "mera din"
 *   "check the house" / "ghar check karo" (doors, leaks, internet)
 *   "lock the door" / "alarm on" / "send ..." / "pay ..." -> approval
 *        gate: queued for a yes on the owner's phone, never run from TV
 *   "build a feature ..." / "naya feature banao ..." -> self-build queue
 *   "stop" / "ruko" (open-palm gesture equivalent), "memory map zoom"
 */
public final class VoiceCommandParser {

    public enum Type {
        OPEN_APP, PLAY_SEARCH, WATCH_TITLE, CLOSE_APP, SCREEN, HOME,
        WEATHER, LIGHTS, MUSIC, GUEST_ON, GUEST_OFF, WALLPAPER_NEXT,
        GOOD_NIGHT, HELP, UNKNOWN,
        REMEMBER, FORGET, MORNING_BRIEF, DAY, HOUSE_CHECK,
        APPROVAL, BUILD_REQUEST, STOP, MEMORY_ZOOM
    }

    /** Detected language of the raw input: en | hi | hinglish. */
    public enum Lang { EN, HI, HINGLISH }

    public static final class Command {
        public final Type type;
        /** App name, screen name, or on/off/dim/play/pause/next. */
        public final String target;
        /** Search query / title for PLAY_SEARCH and WATCH_TITLE. */
        public final String query;
        /** youtube / spotify / netflix / prime / hotstar / disney, or "". */
        public final String service;
        public final String raw;
        public final Lang lang;

        Command(Type t, String target, String query, String service, String raw) {
            this(t, target, query, service, raw, detectLang(raw));
        }

        Command(Type t, String target, String query, String service, String raw, Lang lang) {
            this.type = t; this.target = target == null ? "" : target;
            this.query = query == null ? "" : query;
            this.service = service == null ? "" : service;
            this.raw = raw == null ? "" : raw;
            this.lang = lang == null ? Lang.EN : lang;
        }
    }

    private VoiceCommandParser() {}

    private static final String SERVICES =
            "youtube|spotify|netflix|prime video|amazon prime|prime|hotstar|disney plus|disney";

    // Common Devanagari command words -> the Hinglish forms the grammar
    // already knows, so Hindi speech parses like Hinglish speech.
    private static final String[][] DEVANAGARI = {
            {"यूट्यूब", "youtube"}, {"नेटफ्लिक्स", "netflix"},
            {"खोलो", "kholo"}, {"खोल", "kholo"}, {"चलाओ", "chalao"},
            {"बंद करो", "band karo"}, {"बंद", "band"},
            {"मौसम", "mausam"}, {"घर", "ghar"}, {"गाने", "gaane"},
            {"गाना", "gaana"}, {"याद रखो", "yaad rakho"}, {"याद", "yaad"},
            {"भूल जाओ", "bhool jao"}, {"सुबह", "subah"}, {"मेरा दिन", "mera din"},
            {"दिखाओ", "dikhao"}, {"रुको", "ruko"}, {"चुप", "chup"},
            {"लाइट", "light"}, {"दरवाज़ा", "darwaza"}, {"दरवाजा", "darwaza"},
            {"ताला", "taala"}, {"भेजो", "bhejo"}, {"बनाओ", "banao"},
            {"नया", "naya"}, {"चेक करो", "check karo"}, {"मेरी", "meri"},
            {"मेमोरी", "memory"}, {"ब्रीफ", "brief"},
    };

    private static final String[] HINGLISH_WORDS = {
            "kholo", "chalao", "band", "karo", "mausam", "ghar", "gaane",
            "yaad", "rakho", "bhool", "subah", "mera", "meri", "dikhao",
            "ruko", "chup", "agla", "badlo", "bhejo", "banao", "naya",
            "darwaza", "taala", "jala", "buja", "ke", "ki", "hai", "do",
    };

    /** Devanagari script -> HI; roman Hindi words -> HINGLISH; else EN. */
    public static Lang detectLang(String s) {
        if (s == null) return Lang.EN;
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch >= '\u0900' && ch <= '\u097F') return Lang.HI;
        }
        String t = " " + s.toLowerCase(Locale.ENGLISH)
                .replaceAll("[^a-z ]", " ") + " ";
        for (String w : HINGLISH_WORDS)
            if (t.contains(" " + w + " ")) return Lang.HINGLISH;
        return Lang.EN;
    }

    public static String normalize(String s) {
        if (s == null) return "";
        String t = s.toLowerCase(Locale.ENGLISH).trim();
        for (String[] pair : DEVANAGARI) t = t.replace(pair[0], " " + pair[1] + " ");
        t = t.replace("+", " plus ");
        t = t.replaceAll("[^a-z0-9 ]", " ");
        t = t.replaceAll("\\s+", " ").trim();
        t = t.replaceFirst("^(hey|hi|ok|okay) (jarvis|avan) ", "");
        t = t.replaceFirst("^(jarvis|avan) ", "");
        t = t.replaceFirst(" please$", "");
        return t.trim();
    }

    /** Canonical service key, or "" if not a known service name. */
    public static String serviceKey(String s) {
        String t = normalize(s);
        if (t.equals("youtube") || t.equals("you tube")) return "youtube";
        if (t.equals("spotify")) return "spotify";
        if (t.equals("netflix")) return "netflix";
        if (t.equals("prime") || t.equals("prime video") || t.equals("amazon prime")
                || t.equals("amazon prime video")) return "prime";
        if (t.equals("hotstar") || t.equals("disney hotstar")) return "hotstar";
        if (t.equals("disney") || t.equals("disney plus")) return "disney";
        return "";
    }

    private static Command cmd(Type t, String target, String q, String svc, String raw) {
        return new Command(t, target, q, svc, raw);
    }

    public static Command parse(String rawInput) {
        String raw = rawInput == null ? "" : rawInput.trim();
        String t = normalize(raw);
        if (t.isEmpty()) return cmd(Type.UNKNOWN, "", "", "", raw);

        Matcher m;

        // --- assistant: stop (open-palm equivalent) ---------------------
        if (t.equals("stop") || t.equals("ruko") || t.equals("chup")
                || t.equals("stop talking") || t.equals("bas"))
            return cmd(Type.STOP, "", "", "", raw);

        // --- assistant: memory ------------------------------------------
        // Hindi memory text is kept in Devanagari, not transliterated away.
        if (raw.contains("याद रखो")) {
            String q = raw.substring(raw.indexOf("याद रखो") + "याद रखो".length())
                    .trim().replaceFirst("^कि\\s+", "");
            if (!q.isEmpty()) return cmd(Type.REMEMBER, "fact", q, "", raw);
        }

        m = Pattern.compile("^(?:remember(?: that)?|yaad rakho(?: ki)?|note kar lo)\\s+(.+)$")
                .matcher(t);
        if (m.matches()) return cmd(Type.REMEMBER, "fact", m.group(1).trim(), "", raw);
        m = Pattern.compile("^(?:i prefer|meri pasand hai|mujhe pasand hai)\\s+(.+)$")
                .matcher(t);
        if (m.matches()) return cmd(Type.REMEMBER, "preference", m.group(1).trim(), "", raw);
        m = Pattern.compile("^(?:remind me to|yaad dilana)\\s+(.+)$").matcher(t);
        if (m.matches()) return cmd(Type.REMEMBER, "unfinished", m.group(1).trim(), "", raw);
        m = Pattern.compile("^(?:forget|bhool jao|delete memory)\\s+(.+)$").matcher(t);
        if (m.matches()) return cmd(Type.FORGET, "", m.group(1).trim(), "", raw);
        if (t.contains("memory map") || t.equals("zoom memory")
                || t.contains("memory zoom"))
            return cmd(Type.MEMORY_ZOOM, "Memory", "", "", raw);
        if (t.equals("memory") || t.contains("what do you remember")
                || t.contains("meri memory") || t.contains("memory dikhao")
                || t.equals("show memory") || t.equals("yaad kya hai"))
            return cmd(Type.SCREEN, "Memory", "", "", raw);

        // --- assistant: morning brief / my day ---------------------------
        if (t.contains("morning brief") || t.contains("subah ki brief")
                || t.equals("brief") || t.equals("brief dikhao"))
            return cmd(Type.MORNING_BRIEF, "Brief", "", "", raw);
        if (t.equals("my day") || t.equals("mera din") || t.contains("aaj ka din")
                || t.equals("calendar") || t.equals("email") || t.equals("mail")
                || t.contains("car charge") || t.contains("car ki charge")
                || t.contains("investment") || t.contains("mera calendar"))
            return cmd(Type.DAY, "Day", "", "", raw);

        // --- assistant: 30-minute house checks ---------------------------
        if (t.contains("check the house") || t.contains("ghar check")
                || t.equals("house check") || t.equals("check karo")
                || t.contains("doors and leaks") || t.equals("checks"))
            return cmd(Type.HOUSE_CHECK, "Checks", "", "", raw);

        // --- assistant: approval gate (never executed from the TV) -------
        // Locks, alarm, spending and sending wait for a yes on the phone.
        if (t.contains("lock") || t.contains("taala") || t.contains("darwaza band"))
            return cmd(Type.APPROVAL, "lock", t, "", raw);
        if (t.contains("alarm"))
            return cmd(Type.APPROVAL, "alarm", t, "", raw);
        m = Pattern.compile("^(?:send|bhejo|message|whatsapp|email karo)\\s+(.+)$").matcher(t);
        if (m.matches()) return cmd(Type.APPROVAL, "send", t, "", raw);
        m = Pattern.compile("^(?:pay|buy|order|spend|kharido)\\s+(.+)$").matcher(t);
        if (m.matches()) return cmd(Type.APPROVAL, "spend", t, "", raw);

        // --- assistant: self-build queue ---------------------------------
        m = Pattern.compile("^(?:build(?: a)?(?: new)? feature|naya feature banao|"
                + "feature banao|build yourself|khud ko update karo)\\s*(.*)$").matcher(t);
        if (m.matches())
            return cmd(Type.BUILD_REQUEST, "Build", m.group(1).trim(), "", raw);

        // --- help / home / weather -------------------------------------
        if (t.equals("help") || t.equals("what can you do") || t.equals("commands"))
            return cmd(Type.HELP, "", "", "", raw);
        if (t.equals("home") || t.equals("go home") || t.equals("home screen")
                || t.equals("go to home") || t.equals("back home") || t.equals("ghar"))
            return cmd(Type.HOME, "Home", "", "", raw);
        if (t.contains("weather") || t.contains("mausam") || t.contains("temperature"))
            return cmd(Type.WEATHER, "", "", "", raw);
        if (t.equals("good night") || t.equals("goodnight"))
            return cmd(Type.GOOD_NIGHT, "", "", "", raw);

        // --- guest mode -------------------------------------------------
        if (t.contains("guest mode") || t.equals("guest on") || t.equals("guest off")) {
            boolean off = t.contains("off") || t.contains("disable") || t.contains("band");
            return cmd(off ? Type.GUEST_OFF : Type.GUEST_ON, "", "", "", raw);
        }

        // --- wallpaper --------------------------------------------------
        if (t.contains("wallpaper") && (t.contains("next") || t.contains("change")
                || t.contains("agla") || t.contains("badlo") || t.equals("wallpaper")))
            return cmd(Type.WALLPAPER_NEXT, "", "", "", raw);

        // --- lights (before generic close/open: "lights band karo") -----
        if (t.contains("light") || t.contains("lights")) {
            if (t.contains("off") || t.contains("band") || t.contains("buja"))
                return cmd(Type.LIGHTS, "off", "", "", raw);
            if (t.contains("warm"))
                return cmd(Type.LIGHTS, "warm", "", "", raw);
            if (t.contains("dim"))
                return cmd(Type.LIGHTS, "dim", "", "", raw);
            if (t.contains("on") || t.contains("chalu") || t.contains("jala"))
                return cmd(Type.LIGHTS, "on", "", "", raw);
            return cmd(Type.SCREEN, "Lights", "", "", raw);
        }

        // --- watch / play <title> on <service> --------------------------
        m = Pattern.compile("^(?:watch|play|put on)\\s+(.+?)\\s+on\\s+(" + SERVICES + ")$")
                .matcher(t);
        if (m.matches()) {
            String title = m.group(1).trim();
            String svc = serviceKey(m.group(2));
            // "play <x> songs on youtube/spotify" is a music search.
            if (svc.equals("youtube") || svc.equals("spotify"))
                return cmd(Type.PLAY_SEARCH, "", title, svc, raw);
            return cmd(Type.WATCH_TITLE, "", title, svc, raw);
        }

        // --- play <artist> songs / music search -------------------------
        m = Pattern.compile("^play\\s+(.+?)\\s+(songs|song|music|gaane|gane)$").matcher(t);
        if (m.matches())
            return cmd(Type.PLAY_SEARCH, "", m.group(1).trim() + " songs", "", raw);
        m = Pattern.compile("^play\\s+(?:songs|music|gaane)\\s+(?:by|of)\\s+(.+)$").matcher(t);
        if (m.matches())
            return cmd(Type.PLAY_SEARCH, "", m.group(1).trim() + " songs", "", raw);
        m = Pattern.compile("^(.+?)\\s+(?:ke\\s+)?(?:gaane|gane|songs)\\s+(?:chalao|bajao|play karo)$")
                .matcher(t);
        if (m.matches())
            return cmd(Type.PLAY_SEARCH, "", m.group(1).trim() + " songs", "", raw);

        // --- generic music transport ------------------------------------
        if (t.equals("play music") || t.equals("music chalao") || t.equals("music play karo"))
            return cmd(Type.MUSIC, "play", "", "", raw);
        if (t.equals("pause music") || t.equals("music pause") || t.equals("pause")
                || t.equals("music band karo") || t.equals("stop music"))
            return cmd(Type.MUSIC, "pause", "", "", raw);
        if (t.equals("next song") || t.equals("next track") || t.equals("agla gaana"))
            return cmd(Type.MUSIC, "next", "", "", raw);

        // --- close a specific app ---------------------------------------
        m = Pattern.compile("^(?:close|exit|quit|stop|kill)\\s+(.+)$").matcher(t);
        if (m.matches()) {
            String app = stripAppSuffix(m.group(1).trim());
            if (app.equals("app") || app.isEmpty())
                return cmd(Type.HOME, "Home", "", "", raw);
            return cmd(Type.CLOSE_APP, app, "", "", raw);
        }
        m = Pattern.compile("^(.+?)\\s+(?:band karo|band kar do|close karo)$").matcher(t);
        if (m.matches())
            return cmd(Type.CLOSE_APP, stripAppSuffix(m.group(1).trim()), "", "", raw);

        // --- screens by name --------------------------------------------
        String screen = screenFor(t);
        if (screen != null) return cmd(Type.SCREEN, screen, "", "", raw);

        // --- open / launch an app ---------------------------------------
        m = Pattern.compile("^(?:open|launch|start|go to|watch|play|chalao|kholo)\\s+(.+)$").matcher(t);
        if (m.matches()) {
            String app = stripAppSuffix(m.group(1).trim());
            String scr = screenFor(app);
            // "open cricket/news" -> screen; "open settings" -> Android Settings app.
            if (scr != null && !app.equals("settings"))
                return cmd(Type.SCREEN, scr, "", "", raw);
            if (app.equals("home")) return cmd(Type.HOME, "Home", "", "", raw);
            return cmd(Type.OPEN_APP, app, "", serviceKey(app), raw);
        }
        m = Pattern.compile("^(.+?)\\s+(?:kholo|chalao|open karo|launch karo|start karo)$").matcher(t);
        if (m.matches()) {
            String app = stripAppSuffix(m.group(1).trim());
            return cmd(Type.OPEN_APP, app, "", serviceKey(app), raw);
        }
        // Bare known service name: "youtube", "netflix"
        if (!serviceKey(t).isEmpty())
            return cmd(Type.OPEN_APP, t, "", serviceKey(t), raw);

        return cmd(Type.UNKNOWN, "", "", "", raw);
    }

    private static String stripAppSuffix(String s) {
        return s.replaceFirst("\\s+(app|application)$", "").trim();
    }

    /** Screen name for a bare / "show x" / "open x" phrase, else null. */
    private static String screenFor(String t) {
        // Not "open": "open settings" must reach the app branch (Android
        // Settings), while "show settings" is the launcher Settings screen.
        String s = t.replaceFirst("^(show|go to)\\s+", "");
        switch (s) {
            case "lights": return "Lights";
            case "music": return "Music";
            case "cricket": case "cricket score": case "score": return "Cricket";
            case "news": case "headlines": return "News";
            case "apps": case "all apps": case "media wall": case "media": return "Media Wall";
            case "settings": return "Settings";
            case "input": case "inputs": case "input devices": case "source": case "hdmi": return "Input";
            case "account": case "profile": case "my account": return "Account";
            case "car": return "Car";
            case "energy": return "Energy";
            case "security": return "Security";
            case "prayer": return "Prayer";
            case "try it": return "Try it";
            case "guest": return "Guest";
            case "jarvis": case "ask jarvis": case "ask avan": return "Jarvis";
            case "memory": case "meri memory": return "Memory";
            case "brief": case "morning brief": return "Brief";
            case "day": case "my day": case "mera din": return "Day";
            case "checks": case "house check": return "Checks";
            case "approvals": case "approval": return "Approvals";
            case "build": case "self build": return "Build";
            case "gestures": case "gesture": return "Gestures";
            default: return null;
        }
    }
}
