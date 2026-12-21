package com.zelton.tools.developer

import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sqrt

data class PythonRunResult(
    val stdout: String,
    val stepsExecuted: Int,
    val lastValue: String?
)

class PythonSubsetVm(
    private val maxSteps: Int = 50_000,
    private val maxRecursionDepth: Int = 128
) {
    private sealed interface PyVal {
        data object NoneVal : PyVal
        data class BoolVal(val v: Boolean) : PyVal
        data class IntVal(val v: Long) : PyVal
        data class FloatVal(val v: Double) : PyVal
        data class StrVal(val v: String) : PyVal
        data class ListVal(val items: MutableList<PyVal>) : PyVal
        data class DictVal(val entries: LinkedHashMap<String, PyVal>) : PyVal
        data class FuncVal(
            val name: String,
            val params: List<Pair<String, String?>>,
            val body: List<Stmt>,
            val closure: Env
        ) : PyVal
        data class LambdaVal(
            val params: List<String>,
            val expr: String,
            val closure: Env
        ) : PyVal
    }

    private class Env(val parent: Env? = null) {
        val vars = LinkedHashMap<String, PyVal>()
        fun get(name: String): PyVal? = vars[name] ?: parent?.get(name)
        fun set(name: String, v: PyVal) { vars[name] = v }
    }

    private sealed interface Stmt {
        val line: Int
        data class Assign(override val line: Int, val target: String, val op: String, val expr: String) : Stmt
        data class ExprStmt(override val line: Int, val expr: String) : Stmt
        data class ReturnStmt(override val line: Int, val expr: String?) : Stmt
        data class BreakStmt(override val line: Int) : Stmt
        data class ContinueStmt(override val line: Int) : Stmt
        data class PassStmt(override val line: Int) : Stmt
        data class IfStmt(override val line: Int, val branches: List<Pair<String?, List<Stmt>>>) : Stmt
        data class WhileStmt(override val line: Int, val cond: String, val body: List<Stmt>) : Stmt
        data class ForStmt(override val line: Int, val varName: String, val iterExpr: String, val body: List<Stmt>) : Stmt
        data class DefStmt(override val line: Int, val name: String, val params: List<Pair<String, String?>>, val body: List<Stmt>) : Stmt
    }

    private class ReturnSignal(val value: PyVal) : RuntimeException()
    private class BreakSignal : RuntimeException()
    private class ContinueSignal : RuntimeException()

    private var steps = 0
    private var depth = 0
    private val out = StringBuilder()

    fun run(code: String): PythonRunResult {
        steps = 0
        depth = 0
        out.setLength(0)
        val lines = preprocessLines(code)
        val stmts = parseBlock(lines, 0, 0).first
        val global = Env()
        var lastVal: PyVal? = null
        for (s in stmts) {
            lastVal = execStmt(s, global)
        }
        val renderedLast = lastVal?.takeIf { it !is PyVal.NoneVal }?.let { repr(it) }
        return PythonRunResult(out.toString().trimEnd('\n'), steps, renderedLast)
    }

    private data class LineItem(val lineNo: Int, val indent: Int, val text: String)

    private fun preprocessLines(code: String): List<LineItem> {
        val result = mutableListOf<LineItem>()
        code.lines().forEachIndexed { idx, raw ->
            val stripped = stripCommentOutsideQuotes(raw)
            if (stripped.isBlank()) return@forEachIndexed
            val indent = raw.takeWhile { it == ' ' || it == '\t' }.fold(0) { acc, c -> acc + if (c == '\t') 4 else 1 }
            result.add(LineItem(idx + 1, indent, stripped.trim()))
        }
        return result
    }

    private fun stripCommentOutsideQuotes(line: String): String {
        var inSingle = false
        var inDouble = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            if (c == '\\') { i += 2; continue }
            if (c == '\'' && !inDouble) inSingle = !inSingle
            else if (c == '"' && !inSingle) inDouble = !inDouble
            else if (c == '#' && !inSingle && !inDouble) return line.substring(0, i)
            i++
        }
        return line
    }

    private fun parseBlock(lines: List<LineItem>, startIdx: Int, minIndent: Int): Pair<List<Stmt>, Int> {
        val stmts = mutableListOf<Stmt>()
        var i = startIdx
        while (i < lines.size) {
            val item = lines[i]
            if (item.indent < minIndent) break
            if (item.indent > minIndent && stmts.isEmpty()) {
                throw IllegalArgumentException("Line ${item.lineNo}: unexpected indentation")
            }
            if (item.indent > minIndent) break
            val t = item.text
            when {
                t == "pass" -> { stmts.add(Stmt.PassStmt(item.lineNo)); i++ }
                t == "break" -> { stmts.add(Stmt.BreakStmt(item.lineNo)); i++ }
                t == "continue" -> { stmts.add(Stmt.ContinueStmt(item.lineNo)); i++ }
                t == "return" || t.startsWith("return ") -> {
                    val expr = t.removePrefix("return").trim().ifEmpty { null }
                    stmts.add(Stmt.ReturnStmt(item.lineNo, expr)); i++
                }
                t.startsWith("import ") || t.startsWith("from ") -> {
                    // Built-in math/json/random namespaces are already exposed
                    stmts.add(Stmt.PassStmt(item.lineNo)); i++
                }
                t.startsWith("if ") && t.endsWith(":") -> {
                    val branches = mutableListOf<Pair<String?, List<Stmt>>>()
                    val cond0 = t.removePrefix("if ").removeSuffix(":").trim()
                    val (b0, nextIdx) = parseIndentedBody(lines, i + 1, item.indent)
                    branches.add(cond0 to b0)
                    i = nextIdx
                    while (i < lines.size && lines[i].indent == item.indent) {
                        val nt = lines[i].text
                        if (nt.startsWith("elif ") && nt.endsWith(":")) {
                            val c = nt.removePrefix("elif ").removeSuffix(":").trim()
                            val (bb, ni) = parseIndentedBody(lines, i + 1, item.indent)
                            branches.add(c to bb)
                            i = ni
                        } else if (nt == "else:") {
                            val (bb, ni) = parseIndentedBody(lines, i + 1, item.indent)
                            branches.add(null to bb)
                            i = ni
                            break
                        } else break
                    }
                    stmts.add(Stmt.IfStmt(item.lineNo, branches))
                }
                t.startsWith("while ") && t.endsWith(":") -> {
                    val cond = t.removePrefix("while ").removeSuffix(":").trim()
                    val (body, ni) = parseIndentedBody(lines, i + 1, item.indent)
                    stmts.add(Stmt.WhileStmt(item.lineNo, cond, body))
                    i = ni
                }
                t.startsWith("for ") && t.endsWith(":") -> {
                    val inner = t.removePrefix("for ").removeSuffix(":").trim()
                    val inIdx = inner.indexOf(" in ")
                    if (inIdx <= 0) throw IllegalArgumentException("Line ${item.lineNo}: invalid for-loop syntax")
                    val varName = inner.substring(0, inIdx).trim()
                    val iterExpr = inner.substring(inIdx + 4).trim()
                    val (body, ni) = parseIndentedBody(lines, i + 1, item.indent)
                    stmts.add(Stmt.ForStmt(item.lineNo, varName, iterExpr, body))
                    i = ni
                }
                t.startsWith("def ") && t.endsWith(":") -> {
                    val sig = t.removePrefix("def ").removeSuffix(":").trim()
                    val openP = sig.indexOf('(')
                    val closeP = sig.lastIndexOf(')')
                    if (openP <= 0 || closeP < openP) throw IllegalArgumentException("Line ${item.lineNo}: invalid def signature")
                    val fname = sig.substring(0, openP).trim()
                    val paramsRaw = sig.substring(openP + 1, closeP).trim()
                    val params = if (paramsRaw.isEmpty()) emptyList() else splitTopLevel(paramsRaw, ',').map { p ->
                        val eq = findTopLevelOp(p, "=")
                        if (eq >= 0) p.substring(0, eq).trim() to p.substring(eq + 1).trim()
                        else p.trim() to null
                    }
                    val (body, ni) = parseIndentedBody(lines, i + 1, item.indent)
                    stmts.add(Stmt.DefStmt(item.lineNo, fname, params, body))
                    i = ni
                }
                else -> {
                    val assign = findAssignOp(t)
                    if (assign != null) {
                        val (target, op, expr) = assign
                        stmts.add(Stmt.Assign(item.lineNo, target, op, expr))
                    } else {
                        stmts.add(Stmt.ExprStmt(item.lineNo, t))
                    }
                    i++
                }
            }
        }
        return stmts to i
    }

    private fun parseIndentedBody(lines: List<LineItem>, startIdx: Int, parentIndent: Int): Pair<List<Stmt>, Int> {
        if (startIdx >= lines.size || lines[startIdx].indent <= parentIndent) {
            throw IllegalArgumentException("Expected indented block after line ${lines.getOrNull(startIdx - 1)?.lineNo ?: startIdx}")
        }
        return parseBlock(lines, startIdx, lines[startIdx].indent)
    }

    private fun step(lineNo: Int) {
        if (++steps > maxSteps) {
            throw IllegalStateException("Execution halted at line $lineNo: exceeded step budget ($maxSteps steps — check for infinite loop)")
        }
    }

    private fun execStmt(s: Stmt, env: Env): PyVal? {
        step(s.line)
        when (s) {
            is Stmt.PassStmt -> return null
            is Stmt.BreakStmt -> throw BreakSignal()
            is Stmt.ContinueStmt -> throw ContinueSignal()
            is Stmt.ReturnStmt -> throw ReturnSignal(s.expr?.let { eval(it, env) } ?: PyVal.NoneVal)
            is Stmt.ExprStmt -> return eval(s.expr, env)
            is Stmt.DefStmt -> {
                env.set(s.name, PyVal.FuncVal(s.name, s.params, s.body, env))
                return null
            }
            is Stmt.Assign -> {
                val rhs = eval(s.expr, env)
                if (s.op == "=") {
                    assignTarget(s.target, rhs, env)
                } else {
                    val cur = eval(s.target, env)
                    val combined = when (s.op) {
                        "+=" -> addVals(cur, rhs)
                        "-=" -> numOp(cur, rhs) { a, b -> a - b }
                        "*=" -> mulVals(cur, rhs)
                        "/=" -> divVal(cur, rhs)
                        "%=" -> numOp(cur, rhs) { a, b -> a % b }
                        else -> throw IllegalArgumentException("Unsupported assignment ${s.op}")
                    }
                    assignTarget(s.target, combined, env)
                }
                return null
            }
            is Stmt.IfStmt -> {
                for ((cond, body) in s.branches) {
                    if (cond == null || isTruthy(eval(cond, env))) {
                        for (bs in body) execStmt(bs, env)
                        break
                    }
                }
                return null
            }
            is Stmt.WhileStmt -> {
                while (isTruthy(eval(s.cond, env))) {
                    step(s.line)
                    try {
                        for (bs in s.body) execStmt(bs, env)
                    } catch (_: ContinueSignal) {
                        continue
                    } catch (_: BreakSignal) {
                        break
                    }
                }
                return null
            }
            is Stmt.ForStmt -> {
                val iter = toList(eval(s.iterExpr, env))
                val targets = splitTopLevel(s.varName, ',')
                for (item in iter) {
                    step(s.line)
                    if (targets.size > 1 && item is PyVal.ListVal) {
                        targets.forEachIndexed { idx, tn -> env.set(tn.trim(), item.items.getOrElse(idx) { PyVal.NoneVal }) }
                    } else {
                        env.set(s.varName.trim(), item)
                    }
                    try {
                        for (bs in s.body) execStmt(bs, env)
                    } catch (_: ContinueSignal) {
                        continue
                    } catch (_: BreakSignal) {
                        break
                    }
                }
                return null
            }
        }
    }

    private fun assignTarget(target: String, value: PyVal, env: Env) {
        val t = target.trim()
        val br = t.lastIndexOf('[')
        if (br > 0 && t.endsWith("]")) {
            val container = eval(t.substring(0, br), env)
            val key = eval(t.substring(br + 1, t.length - 1), env)
            when (container) {
                is PyVal.ListVal -> {
                    val idx = asInt(key).toInt()
                    val realIdx = if (idx < 0) container.items.size + idx else idx
                    container.items[realIdx] = value
                }
                is PyVal.DictVal -> container.entries[asStr(key)] = value
                else -> throw IllegalArgumentException("Target does not support item assignment")
            }
            return
        }
        val names = splitTopLevel(t, ',')
        if (names.size > 1 && value is PyVal.ListVal) {
            names.forEachIndexed { i, n -> env.set(n.trim(), value.items.getOrElse(i) { PyVal.NoneVal }) }
        } else {
            env.set(t, value)
        }
    }

    private fun eval(raw: String, env: Env): PyVal {
        val expr = stripOuterParens(raw.trim())
        if (expr.isEmpty()) return PyVal.NoneVal

        // Lambda
        if (expr.startsWith("lambda ")) {
            val colon = findTopLevelOp(expr, ":")
            if (colon > 0) {
                val params = expr.substring(7, colon).split(',').map { it.trim() }.filter { it.isNotEmpty() }
                val body = expr.substring(colon + 1).trim()
                return PyVal.LambdaVal(params, body, env)
            }
        }

        // Inline ternary: A if C else B
        findTopLevelKeyword(expr, " if ")?.let { ifIdx ->
            val elseIdx = findTopLevelKeyword(expr.substring(ifIdx + 4), " else ")
            if (elseIdx != null) {
                val trueExpr = expr.substring(0, ifIdx)
                val condExpr = expr.substring(ifIdx + 4, ifIdx + 4 + elseIdx)
                val falseExpr = expr.substring(ifIdx + 4 + elseIdx + 6)
                return if (isTruthy(eval(condExpr, env))) eval(trueExpr, env) else eval(falseExpr, env)
            }
        }

        // Logical or / and / not
        findTopLevelKeyword(expr, " or ")?.let { idx ->
            val l = eval(expr.substring(0, idx), env)
            return if (isTruthy(l)) l else eval(expr.substring(idx + 4), env)
        }
        findTopLevelKeyword(expr, " and ")?.let { idx ->
            val l = eval(expr.substring(0, idx), env)
            return if (!isTruthy(l)) l else eval(expr.substring(idx + 5), env)
        }
        if (expr.startsWith("not ")) {
            return PyVal.BoolVal(!isTruthy(eval(expr.substring(4), env)))
        }

        // Comparisons
        for (op in listOf("==", "!=", "<=", ">=", " not in ", " in ", "<", ">")) {
            val idx = if (op.startsWith(" ")) findTopLevelKeyword(expr, op) else findTopLevelOpRight(expr, op)
            if (idx != null && idx > 0) {
                val l = eval(expr.substring(0, idx), env)
                val r = eval(expr.substring(idx + op.length), env)
                return PyVal.BoolVal(compareVals(l, r, op.trim()))
            }
        }

        // + and -
        findTopLevelPlusMinus(expr)?.let { (idx, op) ->
            val l = eval(expr.substring(0, idx), env)
            val r = eval(expr.substring(idx + 1), env)
            return if (op == '+') addVals(l, r) else numOp(l, r) { a, b -> a - b }
        }

        // *, /, //, %
        findTopLevelMulDiv(expr)?.let { (idx, op) ->
            val l = eval(expr.substring(0, idx), env)
            val r = eval(expr.substring(idx + op.length), env)
            return when (op) {
                "*" -> mulVals(l, r)
                "//" -> {
                    val b = asDouble(r); require(b != 0.0) { "ZeroDivisionError" }
                    PyVal.IntVal(floor(asDouble(l) / b).toLong())
                }
                "/" -> divVal(l, r)
                "%" -> numOp(l, r) { a, b -> a % b }
                else -> error("Unknown op $op")
            }
        }

        // Unary - / +
        if (expr.startsWith("-") && !expr.startsWith("--")) {
            return when (val v = eval(expr.substring(1), env)) {
                is PyVal.IntVal -> PyVal.IntVal(-v.v)
                is PyVal.FloatVal -> PyVal.FloatVal(-v.v)
                else -> throw IllegalArgumentException("Bad unary '-'")
            }
        }
        if (expr.startsWith("+")) return eval(expr.substring(1), env)

        // Power ** (right-associative)
        val powIdx = findTopLevelOp(expr, "**")
        if (powIdx > 0) {
            val baseVal = eval(expr.substring(0, powIdx), env)
            val l = asDouble(baseVal)
            val r = asDouble(eval(expr.substring(powIdx + 2), env))
            val res = l.pow(r)
            return if (baseVal is PyVal.IntVal && r >= 0 && r == floor(r)) {
                PyVal.IntVal(res.toLong())
            } else {
                PyVal.FloatVal(res)
            }
        }

        // Tuple literal without outer parens
        val commaParts = splitTopLevel(expr, ',')
        if (commaParts.size > 1) {
            return PyVal.ListVal(commaParts.map { eval(it, env) }.toMutableList())
        }

        // List literal or list comprehension
        if (expr.startsWith("[") && expr.endsWith("]")) {
            val inner = expr.substring(1, expr.length - 1).trim()
            if (inner.isEmpty()) return PyVal.ListVal(mutableListOf())
            findTopLevelKeyword(inner, " for ")?.let { fIdx ->
                val itemExpr = inner.substring(0, fIdx).trim()
                val rest = inner.substring(fIdx + 5).trim()
                val ifIdx = findTopLevelKeyword(rest, " if ")
                val loopPart = if (ifIdx != null) rest.substring(0, ifIdx).trim() else rest
                val filterPart = if (ifIdx != null) rest.substring(ifIdx + 4).trim() else null
                val inIdx = loopPart.indexOf(" in ")
                require(inIdx > 0) { "Invalid list comprehension" }
                val varName = loopPart.substring(0, inIdx).trim()
                val iterExpr = loopPart.substring(inIdx + 4).trim()
                val outList = mutableListOf<PyVal>()
                for (el in toList(eval(iterExpr, env))) {
                    step(0)
                    val local = Env(env)
                    local.set(varName, el)
                    if (filterPart == null || isTruthy(eval(filterPart, local))) {
                        outList.add(eval(itemExpr, local))
                    }
                }
                return PyVal.ListVal(outList)
            }
            return PyVal.ListVal(splitTopLevel(inner, ',').map { eval(it, env) }.toMutableList())
        }

        // Dict literal
        if (expr.startsWith("{") && expr.endsWith("}")) {
            val inner = expr.substring(1, expr.length - 1).trim()
            val map = LinkedHashMap<String, PyVal>()
            if (inner.isNotEmpty()) {
                splitTopLevel(inner, ',').forEach { pair ->
                    val c = findTopLevelOp(pair, ":")
                    require(c > 0) { "Invalid dict entry '$pair'" }
                    val k = asStr(eval(pair.substring(0, c), env))
                    val v = eval(pair.substring(c + 1), env)
                    map[k] = v
                }
            }
            return PyVal.DictVal(map)
        }

        // String literal or f-string
        if ((expr.startsWith("f\"") && expr.endsWith("\"")) || (expr.startsWith("f'") && expr.endsWith("'"))) {
            val rawStr = expr.substring(2, expr.length - 1)
            val sb = StringBuilder()
            var i = 0
            while (i < rawStr.length) {
                if (rawStr[i] == '{') {
                    val end = rawStr.indexOf('}', i + 1)
                    if (end > i) {
                        sb.append(asStr(eval(rawStr.substring(i + 1, end), env)))
                        i = end + 1
                        continue
                    }
                }
                sb.append(rawStr[i])
                i++
            }
            return PyVal.StrVal(sb.toString())
        }
        if ((expr.startsWith("\"") && expr.endsWith("\"")) || (expr.startsWith("'") && expr.endsWith("'"))) {
            return PyVal.StrVal(unescapeStr(expr.substring(1, expr.length - 1)))
        }

        // Primitives
        when (expr) {
            "True" -> return PyVal.BoolVal(true)
            "False" -> return PyVal.BoolVal(false)
            "None" -> return PyVal.NoneVal
        }
        expr.toLongOrNull()?.let { return PyVal.IntVal(it) }
        expr.toDoubleOrNull()?.let { return PyVal.FloatVal(it) }

        // Postfix chaining: calls, indexing, methods
        return evalPostfix(expr, env)
    }

    private fun evalPostfix(expr: String, env: Env): PyVal {
        // Check trailing (...) or [...] or .attr
        val lastCloseParen = expr.endsWith(")")
        val lastCloseBr = expr.endsWith("]")
        if (lastCloseParen) {
            val openIdx = findMatchingOpen(expr, expr.length - 1, '(', ')')
            if (openIdx > 0) {
                val target = expr.substring(0, openIdx).trim()
                val argsRaw = expr.substring(openIdx + 1, expr.length - 1).trim()
                val args = if (argsRaw.isEmpty()) emptyList() else splitTopLevel(argsRaw, ',').map { eval(it, env) }
                // Check method call obj.method(...)
                val dotIdx = findLastTopLevelDot(target)
                if (dotIdx > 0) {
                    val objExpr = target.substring(0, dotIdx)
                    val method = target.substring(dotIdx + 1)
                    return callMethod(objExpr, method, args, env)
                }
                return callFunc(target, args, env)
            }
        }
        if (lastCloseBr) {
            val openIdx = findMatchingOpen(expr, expr.length - 1, '[', ']')
            if (openIdx > 0) {
                val obj = eval(expr.substring(0, openIdx), env)
                val sliceSpec = expr.substring(openIdx + 1, expr.length - 1).trim()
                val colon = findTopLevelOp(sliceSpec, ":")
                return if (colon >= 0) {
                    val startStr = sliceSpec.substring(0, colon).trim()
                    val endStr = sliceSpec.substring(colon + 1).trim()
                    val size = when (obj) {
                        is PyVal.ListVal -> obj.items.size
                        is PyVal.StrVal -> obj.v.length
                        else -> throw IllegalArgumentException("Object is not sliceable")
                    }
                    val start = if (startStr.isEmpty()) 0 else normalizeSliceIdx(asInt(eval(startStr, env)).toInt(), size)
                    val end = if (endStr.isEmpty()) size else normalizeSliceIdx(asInt(eval(endStr, env)).toInt(), size)
                    when (obj) {
                        is PyVal.ListVal -> PyVal.ListVal(if (start >= end) mutableListOf() else obj.items.subList(start, end).toMutableList())
                        is PyVal.StrVal -> PyVal.StrVal(if (start >= end) "" else obj.v.substring(start, end))
                        else -> PyVal.NoneVal
                    }
                } else {
                    val key = eval(sliceSpec, env)
                    when (obj) {
                        is PyVal.ListVal -> {
                            val idx = asInt(key).toInt()
                            val ri = if (idx < 0) obj.items.size + idx else idx
                            obj.items.getOrElse(ri) { throw IndexOutOfBoundsException("List index $idx out of range") }
                        }
                        is PyVal.StrVal -> {
                            val idx = asInt(key).toInt()
                            val ri = if (idx < 0) obj.v.length + idx else idx
                            PyVal.StrVal(obj.v[ri].toString())
                        }
                        is PyVal.DictVal -> obj.entries[asStr(key)] ?: throw KeyError(asStr(key))
                        else -> throw IllegalArgumentException("Object is not subscriptable")
                    }
                }
            }
        }
        val dotIdx = findLastTopLevelDot(expr)
        if (dotIdx > 0) {
            val left = expr.substring(0, dotIdx).trim()
            val attr = expr.substring(dotIdx + 1).trim()
            if (left == "math") {
                return when (attr) {
                    "pi" -> PyVal.FloatVal(kotlin.math.PI)
                    "e" -> PyVal.FloatVal(kotlin.math.E)
                    else -> throw IllegalArgumentException("Unknown math.$attr")
                }
            }
        }
        return env.get(expr) ?: throw IllegalArgumentException("NameError: name '$expr' is not defined")
    }

    private class KeyError(msg: String) : RuntimeException("KeyError: '$msg'")

    private fun callMethod(objExpr: String, method: String, args: List<PyVal>, env: Env): PyVal {
        if (objExpr == "math") {
            val x = asDouble(args.first())
            return PyVal.FloatVal(
                when (method) {
                    "sqrt" -> sqrt(x)
                    "sin" -> sin(x)
                    "cos" -> cos(x)
                    "floor" -> floor(x)
                    "ceil" -> ceil(x)
                    "log" -> ln(x)
                    "fabs" -> abs(x)
                    "pow" -> x.pow(asDouble(args[1]))
                    else -> throw IllegalArgumentException("Unsupported math.$method")
                }
            )
        }
        val obj = eval(objExpr, env)
        return when (obj) {
            is PyVal.StrVal -> when (method) {
                "upper" -> PyVal.StrVal(obj.v.uppercase(Locale.ROOT))
                "lower" -> PyVal.StrVal(obj.v.lowercase(Locale.ROOT))
                "strip" -> PyVal.StrVal(obj.v.trim())
                "split" -> {
                    val sep = args.firstOrNull()?.let { asStr(it) }
                    val parts = if (sep == null) obj.v.trim().split(Regex("\\s+")).filter { it.isNotEmpty() } else obj.v.split(sep)
                    PyVal.ListVal(parts.map { PyVal.StrVal(it) }.toMutableList())
                }
                "join" -> {
                    val items = toList(args.first()).map { asStr(it) }
                    PyVal.StrVal(items.joinToString(obj.v))
                }
                "replace" -> PyVal.StrVal(obj.v.replace(asStr(args[0]), asStr(args[1])))
                "startswith" -> PyVal.BoolVal(obj.v.startsWith(asStr(args[0])))
                "endswith" -> PyVal.BoolVal(obj.v.endsWith(asStr(args[0])))
                else -> throw IllegalArgumentException("Unsupported str.$method")
            }
            is PyVal.ListVal -> when (method) {
                "append" -> { obj.items.add(args.first()); PyVal.NoneVal }
                "pop" -> if (args.isEmpty()) obj.items.removeAt(obj.items.lastIndex) else obj.items.removeAt(asInt(args[0]).toInt())
                "reverse" -> { obj.items.reverse(); PyVal.NoneVal }
                "sort" -> { obj.items.sortWith(pyComparator); PyVal.NoneVal }
                else -> throw IllegalArgumentException("Unsupported list.$method")
            }
            is PyVal.DictVal -> when (method) {
                "get" -> obj.entries[asStr(args[0])] ?: args.getOrElse(1) { PyVal.NoneVal }
                "keys" -> PyVal.ListVal(obj.entries.keys.map { PyVal.StrVal(it) }.toMutableList())
                "values" -> PyVal.ListVal(obj.entries.values.toMutableList())
                "items" -> PyVal.ListVal(obj.entries.entries.map { (k, v) -> PyVal.ListVal(mutableListOf(PyVal.StrVal(k), v)) }.toMutableList())
                else -> throw IllegalArgumentException("Unsupported dict.$method")
            }
            else -> throw IllegalArgumentException("Unsupported method .$method")
        }
    }

    private fun callFunc(name: String, args: List<PyVal>, env: Env): PyVal {
        when (name) {
            "print" -> {
                out.appendLine(args.joinToString(" ") { asStr(it) })
                return PyVal.NoneVal
            }
            "len" -> return PyVal.IntVal(
                when (val v = args.first()) {
                    is PyVal.StrVal -> v.v.length.toLong()
                    is PyVal.ListVal -> v.items.size.toLong()
                    is PyVal.DictVal -> v.entries.size.toLong()
                    else -> throw IllegalArgumentException("Object has no len()")
                }
            )
            "range" -> {
                val (start, stop, step) = when (args.size) {
                    1 -> Triple(0L, asInt(args[0]), 1L)
                    2 -> Triple(asInt(args[0]), asInt(args[1]), 1L)
                    3 -> Triple(asInt(args[0]), asInt(args[1]), asInt(args[2]))
                    else -> throw IllegalArgumentException("range() expects 1..3 args")
                }
                require(step != 0L) { "range() step must not be zero" }
                val list = mutableListOf<PyVal>()
                var cur = start
                var guard = 0
                while ((step > 0 && cur < stop) || (step < 0 && cur > stop)) {
                    if (++guard > 10_000) throw IllegalStateException("range() size limit exceeded")
                    list.add(PyVal.IntVal(cur))
                    cur += step
                }
                return PyVal.ListVal(list)
            }
            "sum" -> {
                val items = toList(args.first())
                val hasFloat = items.any { it is PyVal.FloatVal }
                return if (hasFloat) PyVal.FloatVal(items.sumOf { asDouble(it) }) else PyVal.IntVal(items.sumOf { asInt(it) })
            }
            "min" -> {
                val items = if (args.size == 1 && args[0] is PyVal.ListVal) (args[0] as PyVal.ListVal).items else args
                return items.minBy { asDouble(it) }
            }
            "max" -> {
                val items = if (args.size == 1 && args[0] is PyVal.ListVal) (args[0] as PyVal.ListVal).items else args
                return items.maxBy { asDouble(it) }
            }
            "abs" -> return when (val v = args.first()) {
                is PyVal.IntVal -> PyVal.IntVal(abs(v.v))
                else -> PyVal.FloatVal(abs(asDouble(v)))
            }
            "round" -> {
                val d = asDouble(args[0])
                return if (args.size == 1) PyVal.IntVal(d.roundToLong())
                else {
                    val p = 10.0.pow(asInt(args[1]).toDouble())
                    PyVal.FloatVal((d * p).roundToLong() / p)
                }
            }
            "int" -> return PyVal.IntVal(
                when (val v = args.first()) {
                    is PyVal.IntVal -> v.v
                    is PyVal.FloatVal -> v.v.toLong()
                    is PyVal.BoolVal -> if (v.v) 1L else 0L
                    is PyVal.StrVal -> v.v.trim().toLong()
                    else -> throw IllegalArgumentException("Cannot convert to int")
                }
            )
            "float" -> return PyVal.FloatVal(asDouble(args.first()))
            "str" -> return PyVal.StrVal(asStr(args.first()))
            "bool" -> return PyVal.BoolVal(isTruthy(args.first()))
            "list" -> return PyVal.ListVal(toList(args.first()).toMutableList())
            "sorted" -> return PyVal.ListVal(toList(args.first()).sortedWith(pyComparator).toMutableList())
            "reversed" -> return PyVal.ListVal(toList(args.first()).reversed().toMutableList())
            "enumerate" -> return PyVal.ListVal(toList(args.first()).mapIndexed { i, v -> PyVal.ListVal(mutableListOf(PyVal.IntVal(i.toLong()), v)) }.toMutableList())
            "zip" -> {
                val lists = args.map { toList(it) }
                val minLen = lists.minOfOrNull { it.size } ?: 0
                return PyVal.ListVal((0 until minLen).map { idx -> PyVal.ListVal(lists.map { it[idx] }.toMutableList()) }.toMutableList())
            }
            "any" -> return PyVal.BoolVal(toList(args.first()).any { isTruthy(it) })
            "all" -> return PyVal.BoolVal(toList(args.first()).all { isTruthy(it) })
            "type" -> return PyVal.StrVal(
                when (args.first()) {
                    is PyVal.IntVal -> "<class 'int'>"
                    is PyVal.FloatVal -> "<class 'float'>"
                    is PyVal.StrVal -> "<class 'str'>"
                    is PyVal.BoolVal -> "<class 'bool'>"
                    is PyVal.ListVal -> "<class 'list'>"
                    is PyVal.DictVal -> "<class 'dict'>"
                    else -> "<class 'object'>"
                }
            )
        }
        val target = env.get(name) ?: throw IllegalArgumentException("NameError: '$name' is not defined")
        return when (target) {
            is PyVal.LambdaVal -> {
                val local = Env(target.closure)
                target.params.forEachIndexed { idx, pn -> local.set(pn, args.getOrElse(idx) { PyVal.NoneVal }) }
                eval(target.expr, local)
            }
            is PyVal.FuncVal -> {
                if (++depth > maxRecursionDepth) throw IllegalStateException("RecursionError: maximum recursion depth ($maxRecursionDepth) exceeded")
                try {
                    val local = Env(target.closure)
                    target.params.forEachIndexed { idx, (pn, defExpr) ->
                        val v = if (idx < args.size) args[idx]
                        else if (defExpr != null) eval(defExpr, target.closure)
                        else throw IllegalArgumentException("${target.name}() missing argument '$pn'")
                        local.set(pn, v)
                    }
                    try {
                        for (s in target.body) execStmt(s, local)
                        PyVal.NoneVal
                    } catch (r: ReturnSignal) {
                        r.value
                    }
                } finally {
                    depth--
                }
            }
            else -> throw IllegalArgumentException("'$name' is not callable")
        }
    }

    private fun toList(v: PyVal): List<PyVal> = when (v) {
        is PyVal.ListVal -> v.items
        is PyVal.StrVal -> v.v.map { PyVal.StrVal(it.toString()) }
        is PyVal.DictVal -> v.entries.keys.map { PyVal.StrVal(it) }
        else -> throw IllegalArgumentException("Object is not iterable")
    }

    private fun isTruthy(v: PyVal): Boolean = when (v) {
        PyVal.NoneVal -> false
        is PyVal.BoolVal -> v.v
        is PyVal.IntVal -> v.v != 0L
        is PyVal.FloatVal -> v.v != 0.0
        is PyVal.StrVal -> v.v.isNotEmpty()
        is PyVal.ListVal -> v.items.isNotEmpty()
        is PyVal.DictVal -> v.entries.isNotEmpty()
        else -> true
    }

    private fun asInt(v: PyVal): Long = when (v) {
        is PyVal.IntVal -> v.v
        is PyVal.BoolVal -> if (v.v) 1L else 0L
        is PyVal.FloatVal -> v.v.toLong()
        else -> throw IllegalArgumentException("Expected integer")
    }

    private fun asDouble(v: PyVal): Double = when (v) {
        is PyVal.IntVal -> v.v.toDouble()
        is PyVal.FloatVal -> v.v
        is PyVal.BoolVal -> if (v.v) 1.0 else 0.0
        is PyVal.StrVal -> v.v.toDouble()
        else -> throw IllegalArgumentException("Expected numeric value")
    }

    private val pyComparator = Comparator<PyVal> { a, b ->
        if (isNum(a) && isNum(b)) {
            asDouble(a).compareTo(asDouble(b))
        } else {
            asStr(a).compareTo(asStr(b))
        }
    }

    private fun asStr(v: PyVal): String = when (v) {
        PyVal.NoneVal -> "None"
        is PyVal.BoolVal -> if (v.v) "True" else "False"
        is PyVal.IntVal -> v.v.toString()
        is PyVal.FloatVal -> v.v.toString()
        is PyVal.StrVal -> v.v
        is PyVal.ListVal -> "[" + v.items.joinToString(", ") { repr(it) } + "]"
        is PyVal.DictVal -> "{" + v.entries.entries.joinToString(", ") { (k, dv) -> "'$k': ${repr(dv)}" } + "}"
        is PyVal.FuncVal -> "<function ${v.name}>"
        is PyVal.LambdaVal -> "<lambda>"
    }

    private fun repr(v: PyVal): String = if (v is PyVal.StrVal) "'${v.v}'" else asStr(v)

    private fun addVals(l: PyVal, r: PyVal): PyVal = when {
        l is PyVal.StrVal && r is PyVal.StrVal -> PyVal.StrVal(l.v + r.v)
        l is PyVal.ListVal && r is PyVal.ListVal -> PyVal.ListVal((l.items + r.items).toMutableList())
        l is PyVal.IntVal && r is PyVal.IntVal -> PyVal.IntVal(l.v + r.v)
        else -> PyVal.FloatVal(asDouble(l) + asDouble(r))
    }

    private fun mulVals(l: PyVal, r: PyVal): PyVal = when {
        l is PyVal.StrVal && r is PyVal.IntVal -> PyVal.StrVal(l.v.repeat(r.v.toInt().coerceAtLeast(0)))
        l is PyVal.IntVal && r is PyVal.StrVal -> PyVal.StrVal(r.v.repeat(l.v.toInt().coerceAtLeast(0)))
        l is PyVal.ListVal && r is PyVal.IntVal -> {
            val out = mutableListOf<PyVal>()
            repeat(r.v.toInt().coerceAtLeast(0)) { out.addAll(l.items) }
            PyVal.ListVal(out)
        }
        l is PyVal.IntVal && r is PyVal.IntVal -> PyVal.IntVal(l.v * r.v)
        else -> PyVal.FloatVal(asDouble(l) * asDouble(r))
    }

    private fun divVal(l: PyVal, r: PyVal): PyVal {
        val b = asDouble(r)
        require(b != 0.0) { "ZeroDivisionError: division by zero" }
        return PyVal.FloatVal(asDouble(l) / b)
    }

    private inline fun numOp(l: PyVal, r: PyVal, op: (Double, Double) -> Double): PyVal {
        val res = op(asDouble(l), asDouble(r))
        return if (l is PyVal.IntVal && r is PyVal.IntVal && res == floor(res)) PyVal.IntVal(res.toLong()) else PyVal.FloatVal(res)
    }

    private fun compareVals(l: PyVal, r: PyVal, op: String): Boolean = when (op) {
        "==" -> asStr(l) == asStr(r) && (l::class == r::class || (isNum(l) && isNum(r) && asDouble(l) == asDouble(r)))
        "!=" -> !compareVals(l, r, "==")
        "<" -> asDouble(l) < asDouble(r)
        ">" -> asDouble(l) > asDouble(r)
        "<=" -> asDouble(l) <= asDouble(r)
        ">=" -> asDouble(l) >= asDouble(r)
        "in" -> when (r) {
            is PyVal.StrVal -> r.v.contains(asStr(l))
            is PyVal.ListVal -> r.items.any { compareVals(l, it, "==") }
            is PyVal.DictVal -> r.entries.containsKey(asStr(l))
            else -> false
        }
        "not in" -> !compareVals(l, r, "in")
        else -> false
    }

    private fun isNum(v: PyVal): Boolean = v is PyVal.IntVal || v is PyVal.FloatVal || v is PyVal.BoolVal

    private fun normalizeSliceIdx(idx: Int, size: Int): Int =
        (if (idx < 0) size + idx else idx).coerceIn(0, size)

    private fun unescapeStr(s: String): String =
        s.replace("\\n", "\n").replace("\\t", "\t").replace("\\\"", "\"").replace("\\'", "'").replace("\\\\", "\\")

    private fun stripOuterParens(s: String): String {
        var cur = s
        while (cur.startsWith("(") && cur.endsWith(")")) {
            val match = findMatchingOpen(cur, cur.length - 1, '(', ')')
            if (match == 0) cur = cur.substring(1, cur.length - 1).trim() else break
        }
        return cur
    }

    private fun findMatchingOpen(s: String, closeIdx: Int, openCh: Char, closeCh: Char): Int {
        var depth = 0
        var inS = false; var inD = false
        for (i in closeIdx downTo 0) {
            val c = s[i]
            var backslashes = 0
            var k = i - 1
            while (k >= 0 && s[k] == '\\') {
                backslashes++
                k--
            }
            val unescaped = (backslashes % 2) == 0
            if (c == '\'' && !inD && unescaped) inS = !inS
            else if (c == '"' && !inS && unescaped) inD = !inD
            else if (!inS && !inD) {
                if (c == closeCh) depth++
                else if (c == openCh) {
                    depth--
                    if (depth == 0) return i
                }
            }
        }
        return -1
    }

    private fun splitTopLevel(s: String, sep: Char): List<String> {
        val out = mutableListOf<String>()
        var p = 0; var b = 0; var c = 0
        var inS = false; var inD = false
        var start = 0
        var i = 0
        while (i < s.length) {
            val ch = s[i]
            if (ch == '\\') { i += 2; continue }
            if (ch == '\'' && !inD) inS = !inS
            else if (ch == '"' && !inS) inD = !inD
            else if (!inS && !inD) {
                when (ch) {
                    '(' -> p++; ')' -> p--
                    '[' -> b++; ']' -> b--
                    '{' -> c++; '}' -> c--
                    sep -> if (p == 0 && b == 0 && c == 0) {
                        out.add(s.substring(start, i))
                        start = i + 1
                    }
                }
            }
            i++
        }
        out.add(s.substring(start))
        return out
    }

    private fun findAssignOp(s: String): Triple<String, String, String>? {
        for (op in listOf("+=", "-=", "*=", "/=", "%=", "=")) {
            var p = 0; var b = 0; var c = 0
            var inS = false; var inD = false
            var i = 0
            while (i <= s.length - op.length) {
                val ch = s[i]
                if (ch == '\\') { i += 2; continue }
                if (ch == '\'' && !inD) inS = !inS
                else if (ch == '"' && !inS) inD = !inD
                else if (!inS && !inD) {
                    when (ch) {
                        '(' -> p++; ')' -> p--
                        '[' -> b++; ']' -> b--
                        '{' -> c++; '}' -> c--
                        else -> if (p == 0 && b == 0 && c == 0 && s.startsWith(op, i)) {
                            if (op == "=" && (s.getOrNull(i + 1) == '=' || s.getOrNull(i - 1) in listOf('!', '<', '>', '+', '-', '*', '/', '%'))) {
                                i++; continue
                            }
                            return Triple(s.substring(0, i).trim(), op, s.substring(i + op.length).trim())
                        }
                    }
                }
                i++
            }
        }
        return null
    }

    private fun findTopLevelOp(s: String, op: String): Int {
        var p = 0; var b = 0; var c = 0
        var inS = false; var inD = false
        var i = 0
        while (i <= s.length - op.length) {
            val ch = s[i]
            if (ch == '\\') { i += 2; continue }
            if (ch == '\'' && !inD) inS = !inS
            else if (ch == '"' && !inS) inD = !inD
            else if (!inS && !inD) {
                when (ch) {
                    '(' -> p++; ')' -> p--
                    '[' -> b++; ']' -> b--
                    '{' -> c++; '}' -> c--
                    else -> if (p == 0 && b == 0 && c == 0 && s.startsWith(op, i)) return i
                }
            }
            i++
        }
        return -1
    }

    private fun findTopLevelOpRight(s: String, op: String): Int? {
        var p = 0; var b = 0; var c = 0
        var inS = false; var inD = false
        for (i in s.length - 1 downTo 0) {
            val ch = s[i]
            if (ch == '\'' && !inD && (i == 0 || s[i - 1] != '\\')) inS = !inS
            else if (ch == '"' && !inS && (i == 0 || s[i - 1] != '\\')) inD = !inD
            else if (!inS && !inD) {
                when (ch) {
                    ')' -> p++; '(' -> p--
                    ']' -> b++; '[' -> b--
                    '}' -> c++; '{' -> c--
                    else -> if (p == 0 && b == 0 && c == 0 && i <= s.length - op.length && s.startsWith(op, i)) {
                        if (op == "<" && s.getOrNull(i + 1) == '=') continue
                        if (op == ">" && (s.getOrNull(i + 1) == '=' || s.getOrNull(i - 1) == '<')) continue
                        return i
                    }
                }
            }
        }
        return null
    }

    private fun findTopLevelKeyword(s: String, kw: String): Int? {
        var p = 0; var b = 0; var c = 0
        var inS = false; var inD = false
        var i = 0
        while (i <= s.length - kw.length) {
            val ch = s[i]
            if (ch == '\\') { i += 2; continue }
            if (ch == '\'' && !inD) inS = !inS
            else if (ch == '"' && !inS) inD = !inD
            else if (!inS && !inD) {
                when (ch) {
                    '(' -> p++; ')' -> p--
                    '[' -> b++; ']' -> b--
                    '{' -> c++; '}' -> c--
                    else -> if (p == 0 && b == 0 && c == 0 && s.startsWith(kw, i)) return i
                }
            }
            i++
        }
        return null
    }

    private fun findTopLevelPlusMinus(s: String): Pair<Int, Char>? {
        var p = 0; var b = 0; var c = 0
        var inS = false; var inD = false
        for (i in s.length - 1 downTo 1) {
            val ch = s[i]
            if (ch == '\'' && !inD) inS = !inS
            else if (ch == '"' && !inS) inD = !inD
            else if (!inS && !inD) {
                when (ch) {
                    ')' -> p++; '(' -> p--
                    ']' -> b++; '[' -> b--
                    '}' -> c++; '{' -> c--
                    '+', '-' -> if (p == 0 && b == 0 && c == 0) {
                        val prev = s.substring(0, i).trimEnd().lastOrNull()
                        val isSciExponent = (prev == 'e' || prev == 'E') &&
                            i >= 2 && s[i - 1] == prev && (s[i - 2].isDigit() || s[i - 2] == '.')
                        if (!isSciExponent && prev != null && prev !in listOf('+', '-', '*', '/', '%', '=', '<', '>', '!', ',', '(', '[')) {
                            return i to ch
                        }
                    }
                }
            }
        }
        return null
    }

    private fun findTopLevelMulDiv(s: String): Pair<Int, String>? {
        var p = 0; var b = 0; var c = 0
        var inS = false; var inD = false
        var i = s.length - 1
        while (i >= 1) {
            val ch = s[i]
            if (ch == '\'' && !inD) inS = !inS
            else if (ch == '"' && !inS) inD = !inD
            else if (!inS && !inD) {
                when (ch) {
                    ')' -> p++; '(' -> p--
                    ']' -> b++; '[' -> b--
                    '}' -> c++; '{' -> c--
                    '*', '/', '%' -> if (p == 0 && b == 0 && c == 0) {
                        if (ch == '/' && s.getOrNull(i - 1) == '/') return (i - 1) to "//"
                        if (ch == '*' && s.getOrNull(i - 1) == '*') { i -= 2; continue }
                        return i to ch.toString()
                    }
                }
            }
            i--
        }
        return null
    }

    private fun findLastTopLevelDot(s: String): Int {
        var p = 0; var b = 0; var c = 0
        var inS = false; var inD = false
        for (i in s.length - 1 downTo 1) {
            val ch = s[i]
            if (ch == '\'' && !inD) inS = !inS
            else if (ch == '"' && !inS) inD = !inD
            else if (!inS && !inD) {
                when (ch) {
                    ')' -> p++; '(' -> p--
                    ']' -> b++; '[' -> b--
                    '}' -> c++; '{' -> c--
                    '.' -> if (p == 0 && b == 0 && c == 0 && s[i - 1].isLetterOrDigit().not().not() || (p == 0 && b == 0 && c == 0 && (s[i - 1] == ')' || s[i - 1] == ']' || s[i - 1] == '"' || s[i - 1] == '\'' || s[i - 1].isLetterOrDigit()))) {
                        // Avoid splitting float literals like 3.14
                        val before = s.substring(0, i)
                        if (before.all { it.isDigit() }) continue
                        return i
                    }
                }
            }
        }
        return -1
    }
}
