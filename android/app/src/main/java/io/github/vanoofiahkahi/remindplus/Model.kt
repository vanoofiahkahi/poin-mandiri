package io.github.vanoofiahkahi.remindplus

import org.json.JSONArray
import org.json.JSONObject

/* Bentuk data sama persis dengan aplikasi web (satu dokumen JSON per akun di tabel app_state). */

class Subj(o: JSONObject) : J(o) {
    var n by str("n"); var t by str("t"); var h by int("h", 220)
    var g: Boolean get() = o.b("g"); set(v) { if (v) o.put("g", true) else o.remove("g") }
}
class TTItem(o: JSONObject) : J(o) {
    val isBreak get() = o.s("k") == "b"
    var s by str("s"); var n by int("n", 1); var min by int("min"); var l by str("l")
    var note: String get() = o.s("note"); set(v) { if (v.isBlank()) o.remove("note") else o.put("note", v) }
}
class TTDay(o: JSONObject) : J(o) {
    var start by str("start", "07:00"); var c by long("c")
    val items: JSONArray get() = o.arr("items")
    fun list() = items.objs().map { TTItem(it) }
}
class Task(o: JSONObject) : J(o) {
    var n by str("n"); var d by str("d"); var p by int("p"); var done by bool("done"); var dl by str("dl"); var c by long("c")
    var at by str("at"); var late by bool("late"); var got by int("got", -1)
    val hw get() = o.has("hw")
}
class Topic(o: JSONObject) : J(o) { var n by str("n"); var d by str("d"); var done by bool("done"); var lg by str("lg") }
class Exam(o: JSONObject) : J(o) {
    var mapel by str("mapel"); var tgl by str("tgl"); var jam by str("jam", "07:00"); var catatan by str("catatan")
    var done by bool("done"); var studied by bool("studied"); var c by long("c")
    val topicsArr: JSONArray get() = o.arr("topics")
    fun topics() = (o.optJSONArray("topics") ?: JSONArray()).objs().map { Topic(it) }
}
class Kas(o: JSONObject) : J(o) {
    var n by str("n"); var amt by int("amt"); var f by str("f", "w"); var dow by int("dow", 1); var dom by int("dom", 1)
    var jam by str("jam", "06:30"); var bonus by int("bonus"); var h1 by bool("h1"); var start by str("start"); var c by long("c")
    val paidArr: JSONArray get() = o.arr("paid")
    fun paid() = paidArr.strs()
}
class KasPay(o: JSONObject) : J(o) { var kasId by str("kasId"); var n by str("n"); var date by str("date"); var amt by int("amt"); var t by str("t"); var ontime by bool("ontime") }
class Rem(o: JSONObject) : J(o) {
    var cat by str("cat", "sekolah"); var t by str("t"); var rep by str("rep", "once"); var end by str("end"); var date by str("date")
    var jam by str("jam", "07:00"); var note by str("note"); var pts by int("pts"); var start by str("start"); var c by long("c")
    fun days() = (o.optJSONArray("days") ?: JSONArray()).ints()
    val doneArr: JSONArray get() = o.arr("done")
    fun done() = doneArr.strs()
    /** "eve" | "both" | menit (0/15/60) */
    val lead: String get() = when (val v = o.opt("lead")) { is Number -> v.toInt().toString(); null -> "0"; else -> v.toString() }
}
class LogE(o: JSONObject) : J(o) { val t by str("t"); val p by int("p"); val what by str("what"); val kind by str("kind"); val min by int("min") }
class Grade(o: JSONObject) : J(o) { var s by str("s"); var n by str("n"); var v by dbl("v"); var max by dbl("max", 100.0); var d by str("d") }
class Vac(o: JSONObject) : J(o) { var n by str("n"); var from by str("from"); var to by str("to") }
class Cd(o: JSONObject) : J(o) { var n by str("n"); var d by str("d"); var h by int("h", 255) }

const val DEF_JSON = """{"v":2,
"diff":[{"n":"Mudah","p":10},{"n":"Sedang","p":25},{"n":"Sulit","p":50},{"n":"Ekstrem","p":100}],
"study":{"p":10,"m":25},"rate":100,
"levels":[{"n":"Pemula","min":0},{"n":"Rajin","min":500},{"n":"Tekun","min":1500},{"n":"Disiplin","min":4000},{"n":"Mandiri","min":10000}],
"rewards":[{"id":"r1","n":"Main game 1 jam","p":60},{"id":"r2","n":"Nonton 1 film","p":120},{"id":"r3","n":"Jajan favorit","p":80}],
"tasks":[],"exams":[],"kas":[],"kasPay":[],"rem":[],"log":[],"earned":0,"balance":0,
"subj":[{"id":"s1","n":"Mathematics","t":"Rizky (RZ)","h":15},{"id":"s2","n":"Bahasa Indonesia","t":"Ahmad (AD)","h":62},{"id":"s3","n":"Biology","t":"Dzihni Andiasari (DZ)","h":109},{"id":"s4","n":"Chemistry","t":"Vinna Octaviana (VO)","h":156},{"id":"s5","n":"Physics","t":"Dyantie (DY)","h":203},{"id":"s6","n":"English Vocabulary","t":"Yuni (YA)","h":250},{"id":"s7","n":"English Reading & Writing","t":"Nurul (NR)","h":297},{"id":"s8","n":"English Listening & Speaking","t":"Keith Langham (KT) / David (DV)","h":344},{"id":"s9","n":"Islamic Studies","t":"Anugrah Nurhakim (AG)","h":31},{"id":"s10","n":"Tahsin & Tahfidz","t":"Ari Fauzi (AF) / Hasan (HA)","h":78},{"id":"s11","n":"Social Studies","t":"Ananda Amalia (AN)","h":125},{"id":"s12","n":"ICT / Computing","t":"Erizka Yolanda (EY)","h":172},{"id":"s13","n":"Physical Education","t":"Irfan Fadhil (IF)","h":219},{"id":"s14","n":"Entrepreneurship","t":"Nunung Setiani (NS)","h":266},{"id":"s15","n":"Civics / Art / Basa Sunda","t":"M. Reza (MR) / Prega Panji (PR) / Sunda Teacher (SU)","h":313},{"id":"s16","n":"Research","t":"Salma (SA) & Ahmad (AD)","h":0},{"id":"s17","n":"TKA Prep: Bahasa Indonesia","t":"Hilwan Faruq (HF)","h":47},{"id":"s18","n":"TKA Prep: Matematika","t":"Maulana Fajar (MF)","h":94},{"id":"s19","n":"Cambridge Checkpoint Try Out","t":"Maulana Fajar (MF) / Dyantie (DY) / Febi (FS)","h":141},{"id":"s20","n":"HRT Session","t":"Dyantie (DY)","h":188},{"id":"s21","n":"Extracurricular","t":"","h":235}],
"tt":{},"ttMin":35,"ttStart":"07:00","grades":[],"freeze":[],"hwAsk":{},"wkSeen":"","vac":[],"cd":[],
"remind":{"exam":"19:00","taskH":24,"latePct":0,"examBonus":20,"siren":true,"ttLead":0,"ttAt":0},
"profile":{"name":""},
"meta":{"modifiedAt":0,"syncedAt":null,"dirty":false}}"""

/** Gabungkan data tersimpan dengan bawaan (sama seperti merge() di web). */
fun mergeState(d: JSONObject?): JSONObject {
    val def = JSONObject(DEF_JSON)
    val src = d ?: JSONObject()
    val s = JSONObject(DEF_JSON)
    for (k in src.keys()) s.put(k, src.opt(k))
    for (k in listOf("remind", "profile", "meta")) {
        val o = def.getJSONObject(k)
        val x = src.optJSONObject(k)
        if (x != null) for (kk in x.keys()) o.put(kk, x.opt(kk))
        s.put(k, o)
    }
    if (s.optJSONObject("tt") == null) s.put("tt", JSONObject())
    if (s.optJSONObject("hwAsk") == null) s.put("hwAsk", JSONObject())
    for (k in listOf("tasks", "exams", "kas", "kasPay", "rem", "log", "rewards", "diff", "levels", "subj", "grades", "freeze", "vac", "cd"))
        if (s.optJSONArray(k) == null) s.put(k, def.getJSONArray(k))
    return s
}
