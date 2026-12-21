package com.zelton.core.io

import java.util.Locale

object SqlStatementHelper {
    fun splitStatements(sql: String): List<String> {
        val out = mutableListOf<String>()
        val cur = StringBuilder()
        var inSingle = false
        var inDouble = false
        var inLineComment = false
        var inBlockComment = false
        var i = 0
        while (i < sql.length) {
            val c = sql[i]
            val next = sql.getOrNull(i + 1)
            when {
                inLineComment -> {
                    cur.append(c)
                    if (c == '\n') inLineComment = false
                }
                inBlockComment -> {
                    cur.append(c)
                    if (c == '*' && next == '/') {
                        cur.append('/')
                        i++
                        inBlockComment = false
                    }
                }
                inSingle -> {
                    cur.append(c)
                    if (c == '\'' && next == '\'') {
                        cur.append('\'')
                        i++
                    } else if (c == '\'') {
                        inSingle = false
                    }
                }
                inDouble -> {
                    cur.append(c)
                    if (c == '"' && next == '"') {
                        cur.append('"')
                        i++
                    } else if (c == '"') {
                        inDouble = false
                    }
                }
                c == '-' && next == '-' -> {
                    cur.append("--")
                    i++
                    inLineComment = true
                }
                c == '/' && next == '*' -> {
                    cur.append("/*")
                    i++
                    inBlockComment = true
                }
                c == '\'' -> {
                    inSingle = true
                    cur.append(c)
                }
                c == '"' -> {
                    inDouble = true
                    cur.append(c)
                }
                c == ';' -> {
                    val stmt = cur.toString().trim()
                    if (hasNonCommentContent(stmt)) out.add(stmt)
                    cur.setLength(0)
                }
                else -> cur.append(c)
            }
            i++
        }
        val tail = cur.toString().trim()
        if (hasNonCommentContent(tail)) out.add(tail)
        return out
    }

    fun isQueryStatement(stmt: String): Boolean {
        val stripped = stripLeadingComments(stmt).lowercase(Locale.ROOT)
        return listOf("select", "pragma", "with", "explain").any { kw ->
            stripped == kw || stripped.startsWith("$kw ") || stripped.startsWith("$kw\t") ||
                stripped.startsWith("$kw\n") || stripped.startsWith("$kw(")
        }
    }

    private fun hasNonCommentContent(stmt: String): Boolean =
        stripLeadingComments(stmt).isNotEmpty()

    private fun stripLeadingComments(sql: String): String {
        var i = 0
        while (i < sql.length) {
            while (i < sql.length && sql[i].isWhitespace()) i++
            if (i + 1 < sql.length && sql[i] == '-' && sql[i + 1] == '-') {
                i += 2
                while (i < sql.length && sql[i] != '\n') i++
            } else if (i + 1 < sql.length && sql[i] == '/' && sql[i + 1] == '*') {
                val end = sql.indexOf("*/", i + 2)
                i = if (end >= 0) end + 2 else sql.length
            } else {
                break
            }
        }
        return sql.substring(i).trim()
    }
}
