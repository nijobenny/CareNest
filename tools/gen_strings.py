#!/usr/bin/env python3
"""Generates Strings*.kt from i18n/<code>.txt and checks placeholders. Run: python3 tools/gen_strings.py"""
import re, sys, os
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
D = os.path.join(ROOT, "i18n")
OUT = os.path.join(ROOT, "shared/src/commonMain/kotlin/com/nijobenny/carenest/i18n")
LISTS = {"months": 12, "weekdays": 7, "tips": 8, "quickRepliesPatient": 4, "quickRepliesDoctor": 4, "adviceChips": 5}
NAMES = {"en": "English", "hi": "Hindi", "bn": "Bengali", "mr": "Marathi", "te": "Telugu", "ta": "Tamil", "gu": "Gujarati",
         "ur": "Urdu", "kn": "Kannada", "or": "Odia", "ml": "Malayalam", "pa": "Punjabi"}

def load(code):
    d = {}
    order = []
    for n, line in enumerate(open(f"{D}/{code}.txt", encoding="utf-8"), 1):
        line = line.rstrip("\n")
        if not line.strip() or line.startswith("#"): continue
        if "=" not in line: raise SystemExit(f"{code}:{n}: no '='")
        k, v = line.split("=", 1)
        if k in d: raise SystemExit(f"{code}:{n}: duplicate {k}")
        d[k] = v; order.append(k)
    return d, order

def kq(s):
    return '"' + s.replace("\\", "\\\\").replace('"', '\\"').replace("$", "\\$") + '"'

def val(k, v):
    if k in LISTS:
        return "listOf(" + ", ".join(kq(x) for x in v.split("|")) + ")"
    return kq(v)

en, order = load("en")
problems = []
def ph(s): return sorted(set(re.findall(r"\{\d\}", s)))

# English data class
lines = ["package com.nijobenny.carenest.i18n", "",
         "// Generated from i18n/*.txt by gen_strings.py. Edit the text files, not this file.", "",
         "/**",
         " * Every piece of UI text. The defaults are English; each language is an object that overrides",
         " * the properties it translates (an open class rather than a data class: a 400+ parameter",
         " * constructor would break the JVM's 255-parameter limit).",
         " */",
         "open class Strings {"]
for k in order:
    t = "List<String>" if k in LISTS else "String"
    lines.append(f"    open val {k}: {t} = {val(k, en[k])}")
lines.append("}")
lines.append("")
lines.append("object English : Strings()")
open(f"{OUT}/Strings.kt", "w", encoding="utf-8").write("\n".join(lines) + "\n")

codes = [c for c in NAMES if c != "en" and os.path.exists(f"{D}/{c}.txt")]
for c in codes:
    tr, _ = load(c)
    for k, v in tr.items():
        if k not in en: problems.append(f"{c}: unknown key {k}"); continue
        if k in LISTS:
            n = len(v.split("|"))
            if n != LISTS[k]: problems.append(f"{c}: {k} has {n} items, want {LISTS[k]}")
        elif ph(v) != ph(en[k]): problems.append(f"{c}: {k} placeholders {ph(v)} != {ph(en[k])}")
    missing = [k for k in order if k not in tr]
    if missing: problems.append(f"{c}: {len(missing)} missing: {missing[:12]}")
    out = ["package com.nijobenny.carenest.i18n", "", "// Generated from i18n/%s.txt by gen_strings.py." % c, "",
           f"object {NAMES[c]} : Strings() {{"]
    for k in order:
        if k in tr:
            t = "List<String>" if k in LISTS else "String"
            out.append(f"    override val {k}: {t} = {val(k, tr[k])}")
    out.append("}")
    open(f"{OUT}/Strings{NAMES[c]}.kt", "w", encoding="utf-8").write("\n".join(out) + "\n")
print("languages:", ["en"] + codes)
print("\n".join(problems) if problems else "no problems")
