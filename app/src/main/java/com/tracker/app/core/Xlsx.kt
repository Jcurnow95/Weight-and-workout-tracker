package com.tracker.app.core

import org.xml.sax.Attributes
import org.xml.sax.InputSource
import org.xml.sax.helpers.DefaultHandler
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.zip.ZipInputStream
import javax.xml.parsers.SAXParserFactory

/** One worksheet: row number (1-based) -> column index (0-based) -> value (String or Double). */
class Sheet(val name: String, val rows: Map<Int, Map<Int, Any>>) {
    fun cell(row: Int, col: Int): Any? = rows[row]?.get(col)
    val rowNumbers: List<Int> get() = rows.keys.sorted()
}

/** A small reader for .xlsx files: values only, no styles. */
object Xlsx {
    private const val MAX_ENTRY_BYTES = 30L * 1024 * 1024

    fun read(input: InputStream): List<Sheet> {
        val files = HashMap<String, ByteArray>()
        ZipInputStream(input).use { zip ->
            var total = 0L
            while (true) {
                val e = zip.nextEntry ?: break
                val name = e.name
                if (e.isDirectory || !(name.endsWith(".xml") || name.endsWith(".rels"))) continue
                val out = ByteArrayOutputStream()
                val buf = ByteArray(8192)
                while (true) {
                    val n = zip.read(buf)
                    if (n < 0) break
                    total += n
                    if (total > MAX_ENTRY_BYTES) throw IllegalArgumentException("Spreadsheet is too large to import")
                    out.write(buf, 0, n)
                }
                files[name] = out.toByteArray()
            }
        }
        val workbook = files["xl/workbook.xml"] ?: throw IllegalArgumentException("This is not an Excel .xlsx file")

        val shared = ArrayList<String>()
        files["xl/sharedStrings.xml"]?.let { parse(it, SharedStringsHandler(shared)) }

        val targets = HashMap<String, String>()
        files["xl/_rels/workbook.xml.rels"]?.let {
            parse(it, object : DefaultHandler() {
                override fun startElement(uri: String?, localName: String?, qName: String, a: Attributes) {
                    if (qName.substringAfter(':') == "Relationship") {
                        val id = a.getValue("Id")
                        val target = a.getValue("Target")
                        if (id != null && target != null) targets[id] = target
                    }
                }
            })
        }

        val sheetRefs = ArrayList<Pair<String, String>>()
        parse(workbook, object : DefaultHandler() {
            override fun startElement(uri: String?, localName: String?, qName: String, a: Attributes) {
                if (qName.substringAfter(':') == "sheet") {
                    val name = a.getValue("name") ?: return
                    val rid = a.getValue("r:id") ?: (0 until a.length).firstOrNull { a.getQName(it).endsWith(":id") }?.let { a.getValue(it) } ?: return
                    sheetRefs.add(name to rid)
                }
            }
        })

        val sheets = ArrayList<Sheet>()
        for ((name, rid) in sheetRefs) {
            val target = targets[rid] ?: continue
            val path = if (target.startsWith("/")) target.substring(1) else "xl/$target"
            val bytes = files[path] ?: continue
            val handler = SheetHandler(shared)
            parse(bytes, handler)
            sheets.add(Sheet(name, handler.rows))
        }
        return sheets
    }

    private fun parse(bytes: ByteArray, handler: DefaultHandler) {
        val factory = SAXParserFactory.newInstance()
        factory.isNamespaceAware = false
        try {
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
        } catch (e: Exception) {
            // Not every parser knows this feature; spreadsheets never need a doctype either way.
        }
        factory.newSAXParser().parse(InputSource(ByteArrayInputStream(bytes)), handler)
    }

    private class SharedStringsHandler(val out: MutableList<String>) : DefaultHandler() {
        private var sb = StringBuilder()
        private var inT = false
        private var phonetic = 0

        override fun startElement(uri: String?, localName: String?, qName: String, a: Attributes) {
            when (qName.substringAfter(':')) {
                "si" -> sb = StringBuilder()
                "rPh" -> phonetic++
                "t" -> inT = phonetic == 0
            }
        }

        override fun characters(ch: CharArray, start: Int, length: Int) {
            if (inT) sb.append(ch, start, length)
        }

        override fun endElement(uri: String?, localName: String?, qName: String) {
            when (qName.substringAfter(':')) {
                "si" -> out.add(sb.toString())
                "rPh" -> phonetic--
                "t" -> inT = false
            }
        }
    }

    private class SheetHandler(val shared: List<String>) : DefaultHandler() {
        val rows = HashMap<Int, MutableMap<Int, Any>>()
        private var row = 0
        private var col = -1
        private var type = ""
        private var text = StringBuilder()
        private var capture = false

        override fun startElement(uri: String?, localName: String?, qName: String, a: Attributes) {
            when (qName.substringAfter(':')) {
                "row" -> {
                    row = a.getValue("r")?.toIntOrNull() ?: (row + 1)
                    col = -1
                }
                "c" -> {
                    val ref = a.getValue("r")
                    col = if (ref != null) colIndex(ref) else col + 1
                    type = a.getValue("t") ?: ""
                    text = StringBuilder()
                }
                "v", "t" -> capture = true
            }
        }

        override fun characters(ch: CharArray, start: Int, length: Int) {
            if (capture) text.append(ch, start, length)
        }

        override fun endElement(uri: String?, localName: String?, qName: String) {
            when (qName.substringAfter(':')) {
                "v", "t" -> capture = false
                "c" -> {
                    val raw = text.toString()
                    if (raw.isEmpty()) return
                    val value: Any? = when (type) {
                        "s" -> raw.trim().toIntOrNull()?.let { shared.getOrNull(it) }
                        "str", "inlineStr" -> raw
                        "b" -> if (raw.trim() == "1") "TRUE" else "FALSE"
                        "e" -> null
                        else -> raw.trim().toDoubleOrNull() ?: raw
                    }
                    if (value != null && !(value is String && value.isEmpty())) {
                        rows.getOrPut(row) { HashMap() }[col] = value
                    }
                }
            }
        }

        private fun colIndex(ref: String): Int {
            var n = 0
            for (c in ref) {
                if (c in 'A'..'Z') n = n * 26 + (c - 'A' + 1)
                else if (c in 'a'..'z') n = n * 26 + (c - 'a' + 1)
                else break
            }
            return n - 1
        }
    }
}
