package com.texcalculator.engine.rules

import java.io.File

fun main(args: Array<String>) {
    val outPath = args.firstOrNull() ?: "app/src/main/assets/rules/bundled_rules.json"
    val file = File(outPath)
    file.parentFile?.mkdirs()
    file.writeText(BundledRuleCatalog.manifestJson(), Charsets.UTF_8)
    println("Wrote bundled rules manifest to ${file.absolutePath}")
}
