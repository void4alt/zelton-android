package com.zelton.tools.student

import com.zelton.core.io.SafFileHelper
import com.zelton.domain.model.StatItem
import com.zelton.domain.model.ToolCategory
import com.zelton.domain.model.ToolDefinition
import com.zelton.domain.model.ToolExecutionRequest
import com.zelton.domain.model.ToolExecutionResult
import com.zelton.domain.model.ToolInputType
import com.zelton.domain.model.ToolOption
import com.zelton.domain.model.ToolOutputType
import com.zelton.domain.model.ZeltonTool
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.ElementsIntoSet
import dagger.multibindings.IntoMap
import dagger.multibindings.StringKey
import java.security.SecureRandom
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sqrt

object StudentDescriptors {
    val gpa = ToolDefinition(
        id = "student_gpa",
        name = "GPA Calculator",
        shortDescription = "Calculate credit-weighted GPA from courses, credits and letter or numeric grades",
        category = ToolCategory.STUDENT,
        tags = listOf("gpa", "grades", "credits", "academic", "college"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 11,
        addedOrder = 105,
        sampleInput = "Calculus, 4, A\nData Structures, 4, A-\nPhysics, 3, B+\nEnglish, 2, A",
        options = listOf(
            ToolOption.SelectOption("scale", "Grading Scale", listOf("US 4.0", "10-Point"), "US 4.0")
        ),
        actionLabel = "Calculate GPA",
        specialUiKey = "student_studio_pro",
        usageGuide = "Enter one course per line as: Course, Credits, Grade (e.g. Calculus, 4, A or Math, 4, 9.0).",
        relatedToolIds = listOf("student_cgpa", "student_sgpa", "student_pct_to_cgpa")
    )

    val cgpa = ToolDefinition(
        id = "student_cgpa",
        name = "CGPA Calculator",
        shortDescription = "Compute cumulative CGPA across semesters & convert with university % formulas",
        category = ToolCategory.STUDENT,
        tags = listOf("cgpa", "semester", "gpa", "percentage", "university"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 12,
        addedOrder = 106,
        sampleInput = "Sem 1, 22, 8.4\nSem 2, 24, 8.8\nSem 3, 23, 9.1\nSem 4, 24, 8.9",
        options = listOf(
            ToolOption.SelectOption("formula", "Percentage Formula", listOf("× 9.5 (CBSE)", "(CGPA - 0.75) × 10 (MU/SPPU)", "× 10 (Direct)", "Custom"), "× 9.5 (CBSE)"),
            ToolOption.TextOption("customMultiplier", "Custom Multiplier (if Custom)", "9.5", "9.5"),
            ToolOption.TextOption("customOffset", "Custom Offset (if Custom)", "0", "0")
        ),
        actionLabel = "Calculate CGPA",
        specialUiKey = "student_studio_pro",
        usageGuide = "Enter each semester as: Label, Credits, SGPA (or just SGPA per line for equal-weight average).",
        relatedToolIds = listOf("student_sgpa", "student_pct_to_cgpa", "student_gpa")
    )

    val sgpa = ToolDefinition(
        id = "student_sgpa",
        name = "SGPA Calculator",
        shortDescription = "Compute Semester GPA from subject credits and grade points or letter grades",
        category = ToolCategory.STUDENT,
        tags = listOf("sgpa", "semester", "credits", "grade points"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 19,
        addedOrder = 107,
        sampleInput = "Discrete Math, 4, O\nOS, 4, A+\nDBMS, 3, A\nLab, 2, O",
        options = listOf(
            ToolOption.SelectOption("system", "Grade System", listOf("10-Point (O=10, A+=9, A=8...)", "US 4.0"), "10-Point (O=10, A+=9, A=8...)")
        ),
        actionLabel = "Calculate SGPA",
        specialUiKey = "student_studio_pro",
        usageGuide = "Enter subjects one per line: Subject, Credits, Grade (O/A+/A/B+/B/C/P/F or numeric 0–10).",
        relatedToolIds = listOf("student_cgpa", "student_gpa", "student_marks_pct")
    )

    val pctToCgpa = ToolDefinition(
        id = "student_pct_to_cgpa",
        name = "Percentage ↔ CGPA Converter",
        shortDescription = "Convert Percentage to CGPA and CGPA to Percentage with university formulas",
        category = ToolCategory.STUDENT,
        tags = listOf("percentage", "cgpa", "cbse", "vtu", "sppu", "mu"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 16,
        addedOrder = 108,
        sampleInput = "85.5",
        options = listOf(
            ToolOption.SelectOption("direction", "Direction", listOf("Percentage → CGPA", "CGPA → Percentage"), "Percentage → CGPA"),
            ToolOption.SelectOption("formula", "University Formula", listOf("× 9.5 (CBSE)", "(CGPA - 0.75) × 10 (MU/SPPU)", "× 10 (10-Point)", "US 4.0 Scale"), "× 9.5 (CBSE)"),
            ToolOption.TextOption("customScale", "Custom Multiplier (optional)", "", "")
        ),
        actionLabel = "Convert",
        specialUiKey = "student_studio_pro",
        usageGuide = "Enter a percentage (0–100) or CGPA (0–10 / 0–4) and pick your board or university conversion rule.",
        relatedToolIds = listOf("student_cgpa", "student_marks_pct", "student_exam_grade")
    )

    val marksPercentage = ToolDefinition(
        id = "student_marks_pct",
        name = "Marks Percentage Calculator",
        shortDescription = "Compute subject % with Practical/Internal splits, Maharashtra HSC & MHT-CET/JEE helpers",
        category = ToolCategory.STUDENT,
        tags = listOf("marks", "percentage", "hsc", "maharashtra", "cet", "jee", "practical"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 15,
        addedOrder = 109,
        sampleInput = "English, 68/80, 18/20\nPhysics, 58/70, 28/30\nChemistry, 61/70, 27/30\nMathematics, 72/80, 19/20\nCS, 88/100, 95/100",
        options = listOf(
            ToolOption.SelectOption("preset", "Board / Exam Preset", listOf("Standard / Practical Split", "Maharashtra HSC (650/600/500)", "MHT-CET Score Helper", "JEE Main Percentile Helper"), "Standard / Practical Split"),
            ToolOption.TextOption("totalOverride", "Total Max Marks Override (optional)", "", "")
        ),
        actionLabel = "Calculate Marks %",
        specialUiKey = "student_studio_pro",
        usageGuide = "Enter subjects as: Subject, TheoryScored/TheoryMax, PracticalOrInternalScored/Max (or Scored/Max). Supports HSC & CET/JEE reference estimators.",
        relatedToolIds = listOf("student_pct_to_cgpa", "student_exam_grade", "student_cgpa")
    )

    val examGrade = ToolDefinition(
        id = "student_exam_grade",
        name = "Exam Grade Calculator",
        shortDescription = "Calculate weighted course grade, letter grade (US/UK/ECTS/India) & needed final score",
        category = ToolCategory.STUDENT,
        tags = listOf("grade", "exam", "weighted", "ects", "final"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 23,
        addedOrder = 110,
        sampleInput = "Assignments, 88, 20\nMidterm, 79, 30\nLab, 92, 20",
        options = listOf(
            ToolOption.SelectOption("system", "Grading System", listOf("US Letter (A-F)", "Indian 10-Point", "UK Honours", "European ECTS"), "US Letter (A-F)"),
            ToolOption.TextOption("targetGradePct", "Target Final % (to compute needed final)", "85", "85")
        ),
        actionLabel = "Compute Grade",
        specialUiKey = "student_studio_pro",
        usageGuide = "Enter graded components as: Component, Score%, Weight% (remaining weight is assumed to be your Final Exam).",
        relatedToolIds = listOf("student_gpa", "student_marks_pct", "student_attendance")
    )

    val attendance = ToolDefinition(
        id = "student_attendance",
        name = "Attendance Calculator",
        shortDescription = "Check current attendance % and how many classes you can skip or must attend",
        category = ToolCategory.STUDENT,
        tags = listOf("attendance", "bunk", "college", "lectures", "75%"),
        inputType = ToolInputType.NONE,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 13,
        addedOrder = 111,
        options = listOf(
            ToolOption.TextOption("attended", "Classes Attended", "42", "42"),
            ToolOption.TextOption("total", "Total Classes Held", "54", "54"),
            ToolOption.SelectOption("preset", "College Target Preset", listOf("75% Standard", "80% Strict", "85% Honours", "Custom"), "75% Standard"),
            ToolOption.TextOption("customPct", "Custom Target %", "75", "75")
        ),
        actionLabel = "Check Attendance",
        specialUiKey = "student_studio_pro",
        usageGuide = "Enter attended and total classes held and choose your college attendance threshold.",
        relatedToolIds = listOf("student_req_attendance", "student_timetable", "student_planner")
    )

    val requiredAttendance = ToolDefinition(
        id = "student_req_attendance",
        name = "Required Attendance Calculator",
        shortDescription = "Plan remaining semester lectures to hit target attendance by end of term",
        category = ToolCategory.STUDENT,
        tags = listOf("attendance", "required", "semester", "lectures"),
        inputType = ToolInputType.NONE,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 29,
        addedOrder = 112,
        options = listOf(
            ToolOption.TextOption("attended", "Attended So Far", "30", "30"),
            ToolOption.TextOption("conducted", "Conducted So Far", "45", "45"),
            ToolOption.TextOption("remaining", "Remaining Planned Classes", "35", "35"),
            ToolOption.SliderOption("targetPct", "Target Attendance %", 50f, 95f, 5f, 75f, "%")
        ),
        actionLabel = "Plan Attendance",
        specialUiKey = "student_studio_pro",
        usageGuide = "Enter classes conducted so far plus remaining scheduled classes to know exact attendance requirements.",
        relatedToolIds = listOf("student_attendance", "student_timetable", "student_exam_countdown")
    )

    val timetable = ToolDefinition(
        id = "student_timetable",
        name = "Study Timetable Generator",
        shortDescription = "Build balanced daily and weekly study timetables from subjects & priorities",
        category = ToolCategory.STUDENT,
        tags = listOf("timetable", "schedule", "study", "weekly"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 24,
        addedOrder = 113,
        sampleInput = "Mathematics:High\nPhysics:High\nChemistry:Medium\nCS Lab:Medium\nEnglish:Low",
        options = listOf(
            ToolOption.SliderOption("hoursPerDay", "Study Hours / Day", 2f, 12f, 1f, 5f, " hrs"),
            ToolOption.SelectOption("startHour", "Start Time", listOf("06:00", "08:00", "16:00", "18:00"), "16:00"),
            ToolOption.SliderOption("blockMin", "Session Length", 30f, 90f, 15f, 60f, " min")
        ),
        actionLabel = "Generate Timetable",
        specialUiKey = "student_studio_pro",
        usageGuide = "List subjects one per line as Subject:Priority (High/Medium/Low). Saves cleanly to text or calendar notes.",
        relatedToolIds = listOf("student_planner", "student_pomodoro", "student_exam_countdown")
    )

    val planner = ToolDefinition(
        id = "student_planner",
        name = "Study Planner",
        shortDescription = "Break syllabus topics into daily revision milestones before your target date",
        category = ToolCategory.STUDENT,
        tags = listOf("planner", "syllabus", "revision", "study"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 27,
        addedOrder = 114,
        sampleInput = "Unit 1: Limits & Continuity\nUnit 2: Derivatives\nUnit 3: Integrals\nUnit 4: Differential Equations\nUnit 5: Vectors & 3D",
        options = listOf(
            ToolOption.SliderOption("daysAvailable", "Days Until Exam", 1f, 60f, 1f, 10f, " days"),
            ToolOption.ToggleOption("includeRevision", "Reserve final 20% for mock tests", true)
        ),
        actionLabel = "Build Study Plan",
        specialUiKey = "student_studio_pro",
        usageGuide = "Paste syllabus chapters/topics (one per line) and choose how many days remain.",
        relatedToolIds = listOf("student_timetable", "student_exam_countdown", "student_assignment_tracker")
    )

    val pomodoro = ToolDefinition(
        id = "student_pomodoro",
        name = "Pomodoro Study Timer",
        shortDescription = "Focus timer with 25/5/15 study-break cycles, session counter & ambient log",
        category = ToolCategory.STUDENT,
        tags = listOf("pomodoro", "timer", "focus", "study"),
        inputType = ToolInputType.NONE,
        outputType = ToolOutputType.NONE,
        popularRank = 14,
        addedOrder = 115,
        specialUiKey = "pomodoro_timer",
        actionLabel = "Start Pomodoro",
        usageGuide = "Run 25-minute deep focus blocks followed by 5-minute short breaks or 15-minute long breaks.",
        relatedToolIds = listOf("student_planner", "student_timetable", "student_flashcard_quiz")
    )

    val examCountdown = ToolDefinition(
        id = "student_exam_countdown",
        name = "Exam Countdown",
        shortDescription = "Track days, weeks and study hours remaining for upcoming exams",
        category = ToolCategory.STUDENT,
        tags = listOf("exam", "countdown", "dates", "schedule"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 25,
        addedOrder = 116,
        sampleInput = "Physics Paper 1, 2027-02-18\nMathematics, 2027-02-22\nComputer Science, 2027-02-27",
        options = listOf(
            ToolOption.TextOption("refDate", "Reference Today (YYYY-MM-DD, blank=today)", "", "")
        ),
        actionLabel = "Check Countdowns",
        specialUiKey = "student_studio_pro",
        usageGuide = "Enter exams one per line as: Exam Name, YYYY-MM-DD. Also manage saved exams in Student Hub.",
        relatedToolIds = listOf("student_assignment_tracker", "student_planner", "student_timetable")
    )

    val assignmentTracker = ToolDefinition(
        id = "student_assignment_tracker",
        name = "Assignment Deadline Tracker",
        shortDescription = "Prioritize upcoming assignments by urgency, due date and completion status",
        category = ToolCategory.STUDENT,
        tags = listOf("assignment", "deadline", "tracker", "homework"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 28,
        addedOrder = 117,
        sampleInput = "OS Lab Report | 2027-01-12 | High | Pending\nDBMS ER Diagram | 2027-01-15 | Medium | In Progress\nAI Essay | 2027-01-08 | High | Done",
        options = listOf(
            ToolOption.TextOption("refDate", "Reference Today (YYYY-MM-DD, blank=today)", "", "")
        ),
        actionLabel = "Sort Deadlines",
        specialUiKey = "student_studio_pro",
        usageGuide = "Enter lines as: Title | YYYY-MM-DD | Priority | Status. Persistent assignment tracking is also available in Student Hub.",
        relatedToolIds = listOf("student_exam_countdown", "student_planner", "text_word_count")
    )

    val flashcardCreator = ToolDefinition(
        id = "student_flashcard_creator",
        name = "Flashcard Creator",
        shortDescription = "Create formatted Q&A flashcard decks from notes for instant self-testing",
        category = ToolCategory.STUDENT,
        tags = listOf("flashcard", "deck", "study", "notes"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 31,
        addedOrder = 118,
        sampleInput = "What is Big-O of Binary Search? :: O(log n)\nNewton's 2nd Law :: F = m × a\nMitochondria function :: ATP cellular energy synthesis",
        options = listOf(
            ToolOption.TextOption("deckName", "Deck Name", "Biology & CS", "Study Deck"),
            ToolOption.SelectOption("exportFormat", "Export Format", listOf("Formatted Cards", "CSV (Anki-ready)", "JSON"), "Formatted Cards")
        ),
        actionLabel = "Build Flashcards",
        specialUiKey = "student_studio_pro",
        usageGuide = "Write one card per line using ' :: ' or tab or '=' to separate Front (Question) and Back (Answer).",
        relatedToolIds = listOf("student_flashcard_quiz", "student_mcq_quiz", "student_formula_sheet")
    )

    val flashcardQuiz = ToolDefinition(
        id = "student_flashcard_quiz",
        name = "Flashcard Quiz",
        shortDescription = "Interactive flip-card study session with score tracking & Room-saved decks",
        category = ToolCategory.STUDENT,
        tags = listOf("flashcard", "quiz", "active recall", "study"),
        inputType = ToolInputType.NONE,
        outputType = ToolOutputType.NONE,
        popularRank = 18,
        addedOrder = 119,
        specialUiKey = "flashcard_quiz",
        actionLabel = "Start Quiz",
        usageGuide = "Tap cards to flip between Question and Answer, mark Known vs Needs Review, or create persistent decks.",
        relatedToolIds = listOf("student_flashcard_creator", "student_mcq_quiz", "student_pomodoro")
    )

    val mcqQuiz = ToolDefinition(
        id = "student_mcq_quiz",
        name = "Multiple Choice Quiz Generator",
        shortDescription = "Generate shuffled MCQ practice tests and answer keys from question banks",
        category = ToolCategory.STUDENT,
        tags = listOf("mcq", "quiz", "test", "exam", "practice"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        popularRank = 33,
        addedOrder = 120,
        sampleInput = "Time complexity of Merge Sort? | O(n log n)* | O(n^2) | O(n) | O(log n)\nHTTP default port? | 80* | 443 | 22 | 8080\nPrimary key can be NULL? | False* | True | Sometimes | Depends on RAM",
        options = listOf(
            ToolOption.ToggleOption("shuffleQuestions", "Shuffle question order", true),
            ToolOption.ToggleOption("shuffleChoices", "Shuffle answer options", true),
            ToolOption.ToggleOption("includeAnswerKey", "Include answer key at bottom", true)
        ),
        actionLabel = "Generate MCQ Quiz",
        specialUiKey = "student_studio_pro",
        usageGuide = "Format each line as: Question | CorrectAnswer* | Distractor1 | Distractor2 | Distractor3 (mark correct option with *).",
        relatedToolIds = listOf("student_random_question", "student_flashcard_quiz", "student_flashcard_creator")
    )

    val randomQuestion = ToolDefinition(
        id = "student_random_question",
        name = "Random Question Generator",
        shortDescription = "Draw randomized viva, interview or practice questions from your question bank",
        category = ToolCategory.STUDENT,
        tags = listOf("random", "question", "viva", "practice"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        popularRank = 36,
        addedOrder = 121,
        sampleInput = "Explain ACID properties in DBMS\nCompare TCP and UDP\nWhat is polymorphism?\nDerive time complexity of Quicksort\nDefine Second Law of Thermodynamics",
        options = listOf(
            ToolOption.SliderOption("count", "Questions to Pick", 1f, 20f, 1f, 3f)
        ),
        actionLabel = "Draw Questions",
        specialUiKey = "student_studio_pro",
        usageGuide = "Enter one question/topic per line. Zelton draws a fair, non-repeating random selection using SecureRandom.",
        relatedToolIds = listOf("student_mcq_quiz", "student_flashcard_quiz", "student_formula_sheet")
    )

    val formulaSheet = ToolDefinition(
        id = "student_formula_sheet",
        name = "Formula Sheet Creator",
        shortDescription = "Generate quick revision formula sheets (Calculus, Physics, Chemistry, CS) or custom notes",
        category = ToolCategory.STUDENT,
        tags = listOf("formula", "cheat sheet", "math", "physics", "chemistry"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 20,
        addedOrder = 122,
        sampleInput = "Custom Note: Always check units before substituting into formulas!",
        options = listOf(
            ToolOption.SelectOption("subject", "Built-in Subject Pack", listOf("Calculus & Algebra", "Physics Mechanics & EM", "Chemistry Physical", "Computer Science & DSA", "Custom Input Only"), "Calculus & Algebra")
        ),
        actionLabel = "Create Formula Sheet",
        specialUiKey = "student_studio_pro",
        usageGuide = "Choose a built-in STEM pack and optionally add your own notes/formulas in the input box.",
        relatedToolIds = listOf("student_sci_calc", "student_physics_units", "student_chemistry_molarity")
    )

    val sciCalc = ToolDefinition(
        id = "student_sci_calc",
        name = "Scientific & STEM Calculator",
        shortDescription = "Scientific expressions, base conversion (Bin/Oct/Dec/Hex), derivatives, integrals & stats",
        category = ToolCategory.STUDENT,
        tags = listOf("scientific", "calculator", "binary", "hex", "derivative", "integral", "statistics"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 10,
        addedOrder = 123,
        sampleInput = "sin(30) + cos(60) + sqrt(144) + log10(1000)",
        options = listOf(
            ToolOption.SelectOption("mode", "Mode", listOf("Scientific Expression", "Base Converter (Bin/Oct/Dec/Hex)", "Derivative d/dx (Polynomial)", "Definite Integral ∫ f(x)dx", "Statistics & Probability"), "Scientific Expression"),
            ToolOption.SelectOption("angleUnit", "Angle Unit", listOf("Degrees", "Radians"), "Degrees"),
            ToolOption.TextOption("lowerBound", "Integral Lower Limit a", "0", "0"),
            ToolOption.TextOption("upperBound", "Integral Upper Limit b", "2", "2")
        ),
        actionLabel = "Evaluate",
        specialUiKey = "student_studio_pro",
        usageGuide = "Supports sin/cos/tan/asin/acos/atan, ln/log10/log2, sqrt, ^, !, pi, e; Base conversion (e.g. 255, 0xFF, 0b1010); Polynomial d/dx (e.g. 3x^3 - 2x + 5); Definite integral ∫; or comma-separated stats / nCr(n,r).",
        relatedToolIds = listOf("student_equation_solver", "student_quadratic", "student_matrix_calc")
    )

    val matrixCalc = ToolDefinition(
        id = "student_matrix_calc",
        name = "Matrix Calculator",
        shortDescription = "Compute determinant, inverse, transpose, add, subtract & multiply matrices",
        category = ToolCategory.STUDENT,
        tags = listOf("matrix", "determinant", "inverse", "transpose", "linear algebra"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 21,
        addedOrder = 124,
        sampleInput = "2 1\n5 3",
        options = listOf(
            ToolOption.SelectOption("operation", "Operation", listOf("Determinant & Inverse", "Transpose", "Add (A + B)", "Subtract (A - B)", "Multiply (A × B)"), "Determinant & Inverse"),
            ToolOption.TextOption("matrixB", "Matrix B (for Add/Sub/Multiply)", "1 2\n3 4", "1 2\n3 4", multiline = true)
        ),
        actionLabel = "Compute Matrix",
        specialUiKey = "student_studio_pro",
        usageGuide = "Enter Matrix A rows separated by newlines and values by spaces or commas.",
        relatedToolIds = listOf("student_equation_solver", "student_sci_calc", "student_quadratic")
    )

    val equationSolver = ToolDefinition(
        id = "student_equation_solver",
        name = "Equation Solver",
        shortDescription = "Solve 1-var linear equations, 2×2 / 3×3 systems (Gaussian elimination) & derivatives",
        category = ToolCategory.STUDENT,
        tags = listOf("equation", "solver", "linear", "system", "algebra"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 22,
        addedOrder = 125,
        sampleInput = "2, 1, 5\n1, -1, 1",
        options = listOf(
            ToolOption.SelectOption("mode", "Solver Mode", listOf("Linear System [A|b] Rows", "Single Linear (ax + b = c)", "Symbolic Derivative d/dx"), "Linear System [A|b] Rows")
        ),
        actionLabel = "Solve Equation",
        specialUiKey = "student_studio_pro",
        usageGuide = "For systems, enter each equation's coefficients + constant per line (e.g. 2x+y=5 and x-y=1 -> '2, 1, 5' and '1, -1, 1').",
        relatedToolIds = listOf("student_quadratic", "student_matrix_calc", "student_sci_calc")
    )

    val quadratic = ToolDefinition(
        id = "student_quadratic",
        name = "Quadratic Equation Solver",
        shortDescription = "Solve ax² + bx + c = 0 with discriminant, real/complex roots, vertex & graph info",
        category = ToolCategory.STUDENT,
        tags = listOf("quadratic", "roots", "parabola", "algebra", "discriminant"),
        inputType = ToolInputType.NONE,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 26,
        addedOrder = 126,
        options = listOf(
            ToolOption.TextOption("a", "Coefficient a (x²)", "1", "1"),
            ToolOption.TextOption("b", "Coefficient b (x)", "-5", "-5"),
            ToolOption.TextOption("c", "Constant c", "6", "6")
        ),
        actionLabel = "Solve Quadratic",
        specialUiKey = "student_studio_pro",
        usageGuide = "Enter coefficients a, b, and c (with a != 0). Handles both real and complex conjugate roots.",
        relatedToolIds = listOf("student_equation_solver", "student_sci_calc", "student_matrix_calc")
    )

    val physicsUnits = ToolDefinition(
        id = "student_physics_units",
        name = "Physics Unit Converter",
        shortDescription = "Convert Force, Energy, Pressure, Power, Frequency & Wavelength offline",
        category = ToolCategory.STUDENT,
        tags = listOf("physics", "units", "force", "energy", "pressure", "power"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 32,
        addedOrder = 127,
        sampleInput = "100",
        options = listOf(
            ToolOption.SelectOption("quantity", "Physical Quantity", listOf("Energy (J / kJ / cal / kcal / eV / kWh)", "Force (N / kN / dyn / lbf)", "Pressure (Pa / kPa / bar / atm / psi)", "Power (W / kW / MW / hp)"), "Energy (J / kJ / cal / kcal / eV / kWh)"),
            ToolOption.SelectOption("sourceUnit", "Input Unit", listOf("SI Base (J / N / Pa / W)", "Kilo (kJ / kN / kPa / kW)", "Alt 1 (cal / dyn / bar / hp)", "Alt 2 (eV / lbf / atm / MW)"), "SI Base (J / N / Pa / W)")
        ),
        actionLabel = "Convert Physics Unit",
        specialUiKey = "student_studio_pro",
        usageGuide = "Enter a numeric value, choose the physical quantity, and select the input unit.",
        relatedToolIds = listOf("student_chemistry_molarity", "student_formula_sheet", "util_unit")
    )

    val chemistryMolarity = ToolDefinition(
        id = "student_chemistry_molarity",
        name = "Chemistry Molarity Calculator",
        shortDescription = "Calculate Molarity (M), moles, solute mass, and dilution (C1V1 = C2V2)",
        category = ToolCategory.STUDENT,
        tags = listOf("chemistry", "molarity", "moles", "dilution", "solution"),
        inputType = ToolInputType.NONE,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 34,
        addedOrder = 128,
        options = listOf(
            ToolOption.SelectOption("mode", "Calculation Mode", listOf("Molarity from Mass & Volume", "Required Mass for Target M", "Dilution (C1·V1 = C2·V2)"), "Molarity from Mass & Volume"),
            ToolOption.TextOption("massOrC1", "Mass (g) / C1 (mol/L)", "5.844", "5.844"),
            ToolOption.TextOption("molarMassOrV1", "Molar Mass (g/mol) / V1 (mL)", "58.44", "58.44"),
            ToolOption.TextOption("volumeOrC2", "Solution Volume (L) / Target C2 (mol/L)", "0.5", "0.5")
        ),
        actionLabel = "Calculate Molarity",
        specialUiKey = "student_studio_pro",
        usageGuide = "Compute molarity M = (mass / molarMass) / Volume(L), required grams, or final diluted volume V2.",
        relatedToolIds = listOf("student_periodic_table", "student_physics_units", "student_formula_sheet")
    )

    val periodicTable = ToolDefinition(
        id = "student_periodic_table",
        name = "Periodic Table Explorer",
        shortDescription = "Browse and search all 118 elements with atomic mass, electron config & group",
        category = ToolCategory.STUDENT,
        tags = listOf("periodic table", "elements", "chemistry", "atoms"),
        inputType = ToolInputType.TEXT,
        outputType = ToolOutputType.TEXT,
        supportsLivePreview = true,
        popularRank = 17,
        addedOrder = 129,
        sampleInput = "Carbon",
        options = listOf(
            ToolOption.SelectOption("categoryFilter", "Category Filter", listOf("All", "Nonmetal", "Noble Gas", "Alkali Metal", "Alkaline Earth Metal", "Transition Metal", "Metalloid", "Halogen", "Lanthanide", "Actinide"), "All")
        ),
        actionLabel = "Explore Elements",
        specialUiKey = "student_studio_pro",
        usageGuide = "Search by element name, symbol (e.g. Fe, Au), or atomic number (1–118), or leave blank to list by category.",
        relatedToolIds = listOf("student_chemistry_molarity", "student_formula_sheet", "student_physics_units")
    )

    val all = listOf(
        gpa, cgpa, sgpa, pctToCgpa, marksPercentage,
        examGrade, attendance, requiredAttendance, timetable, planner,
        pomodoro, examCountdown, assignmentTracker, flashcardCreator, flashcardQuiz,
        mcqQuiz, randomQuestion, formulaSheet, sciCalc, matrixCalc,
        equationSolver, quadratic, physicsUnits, chemistryMolarity, periodicTable
    )
}

private fun parseGradePoint(raw: String, tenPoint: Boolean): Double? {
    val t = raw.trim().uppercase(Locale.ROOT)
    t.toDoubleOrNull()?.let { return it }
    return if (tenPoint) {
        when (t) {
            "O", "A++" -> 10.0
            "A+" -> 9.0
            "A" -> 8.0
            "B+" -> 7.0
            "B" -> 6.0
            "C" -> 5.0
            "P", "D" -> 4.0
            "F" -> 0.0
            else -> null
        }
    } else {
        when (t) {
            "A+", "A" -> 4.0
            "A-" -> 3.7
            "B+" -> 3.3
            "B" -> 3.0
            "B-" -> 2.7
            "C+" -> 2.3
            "C" -> 2.0
            "C-" -> 1.7
            "D+" -> 1.3
            "D" -> 1.0
            "F" -> 0.0
            else -> null
        }
    }
}

class GpaCalculatorTool @Inject constructor() : ZeltonTool {
    override val definition = StudentDescriptors.gpa
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        if (request.textInput.isBlank()) return ToolExecutionResult.Error("Enter at least one course (Course, Credits, Grade)")
        val tenPoint = request.optionString("scale", "US 4.0").startsWith("10")
        val maxScale = if (tenPoint) 10.0 else 4.0
        var totalCredits = 0.0
        var weightedSum = 0.0
        val breakdown = mutableListOf<String>()
        request.textInput.lines().map { it.trim() }.filter { it.isNotEmpty() }.forEachIndexed { idx, line ->
            val parts = line.split(',').map { it.trim() }
            if (parts.size < 3) return ToolExecutionResult.Error("Line ${idx + 1}: expected 'Course, Credits, Grade'", idx + 1)
            val credits = parts[1].toDoubleOrNull()?.takeIf { it > 0 && it.isFinite() }
                ?: return ToolExecutionResult.Error("Line ${idx + 1}: invalid credits '${parts[1]}'", idx + 1)
            val gp = parseGradePoint(parts[2], tenPoint)?.takeIf { it in 0.0..maxScale }
                ?: return ToolExecutionResult.Error("Line ${idx + 1}: invalid grade '${parts[2]}'", idx + 1)
            totalCredits += credits
            weightedSum += credits * gp
            breakdown.add("${parts[0]}: ${StudentMathEngine.formatNum(credits)} cr × ${StudentMathEngine.formatNum(gp)} = ${StudentMathEngine.formatNum(credits * gp)}")
        }
        if (totalCredits <= 0.0) return ToolExecutionResult.Error("Total credits must be greater than zero")
        val gpa = weightedSum / totalCredits
        val report = buildString {
            appendLine("GPA: ${String.format(Locale.US, "%.3f", gpa)} / ${maxScale.toInt()}")
            appendLine("Total Credits: ${StudentMathEngine.formatNum(totalCredits)}")
            appendLine("Quality Points: ${String.format(Locale.US, "%.2f", weightedSum)}")
            appendLine()
            appendLine("Course Breakdown:")
            breakdown.forEach { appendLine("• $it") }
        }.trimEnd()
        return ToolExecutionResult.TextOutput(
            text = report,
            stats = listOf(
                StatItem("GPA", String.format(Locale.US, "%.2f", gpa)),
                StatItem("Credits", StudentMathEngine.formatNum(totalCredits))
            )
        )
    }
}

class CgpaCalculatorTool @Inject constructor() : ZeltonTool {
    override val definition = StudentDescriptors.cgpa
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        if (request.textInput.isBlank()) return ToolExecutionResult.Error("Enter semester data (e.g. Sem 1, 22, 8.4)")
        var totalCredits = 0.0
        var weighted = 0.0
        val lines = request.textInput.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val details = mutableListOf<String>()
        lines.forEachIndexed { idx, line ->
            val parts = line.split(',').map { it.trim() }
            when (parts.size) {
                1 -> {
                    val sgpa = parts[0].toDoubleOrNull()?.takeIf { it in 0.0..10.0 }
                        ?: return ToolExecutionResult.Error("Line ${idx + 1}: invalid SGPA", idx + 1)
                    totalCredits += 1.0
                    weighted += sgpa
                    details.add("Sem ${idx + 1}: SGPA ${StudentMathEngine.formatNum(sgpa)}")
                }
                2 -> {
                    val cr = parts[0].toDoubleOrNull()?.takeIf { it > 0 }
                        ?: return ToolExecutionResult.Error("Line ${idx + 1}: invalid credits", idx + 1)
                    val sgpa = parts[1].toDoubleOrNull()?.takeIf { it in 0.0..10.0 }
                        ?: return ToolExecutionResult.Error("Line ${idx + 1}: invalid SGPA", idx + 1)
                    totalCredits += cr
                    weighted += cr * sgpa
                    details.add("Sem ${idx + 1}: $cr cr, SGPA $sgpa")
                }
                else -> {
                    val cr = parts[1].toDoubleOrNull()?.takeIf { it > 0 }
                        ?: return ToolExecutionResult.Error("Line ${idx + 1}: invalid credits", idx + 1)
                    val sgpa = parts[2].toDoubleOrNull()?.takeIf { it in 0.0..10.0 }
                        ?: return ToolExecutionResult.Error("Line ${idx + 1}: invalid SGPA", idx + 1)
                    totalCredits += cr
                    weighted += cr * sgpa
                    details.add("${parts[0]}: $cr cr, SGPA $sgpa")
                }
            }
        }
        val cgpa = weighted / totalCredits
        val formula = request.optionString("formula", "× 9.5 (CBSE)")
        val pct = when {
            formula.startsWith("× 9.5") -> cgpa * 9.5
            formula.startsWith("(CGPA") -> (cgpa - 0.75) * 10.0
            formula.startsWith("× 10") -> cgpa * 10.0
            else -> {
                val m = request.optionFloat("customMultiplier", 9.5f).toDouble()
                val off = request.optionFloat("customOffset", 0f).toDouble()
                (cgpa - off) * m
            }
        }.coerceIn(0.0, 100.0)

        val out = buildString {
            appendLine("Cumulative CGPA: ${String.format(Locale.US, "%.3f", cgpa)}")
            appendLine("Equivalent Percentage ($formula): ${String.format(Locale.US, "%.2f", pct)}%")
            appendLine("Semesters: ${lines.size}")
            appendLine("Total Credits: ${StudentMathEngine.formatNum(totalCredits)}")
            appendLine()
            details.forEach { appendLine("• $it") }
        }.trimEnd()
        return ToolExecutionResult.TextOutput(
            text = out,
            stats = listOf(
                StatItem("CGPA", String.format(Locale.US, "%.2f", cgpa)),
                StatItem("Equiv %", String.format(Locale.US, "%.1f%%", pct))
            )
        )
    }
}

class SgpaCalculatorTool @Inject constructor() : ZeltonTool {
    override val definition = StudentDescriptors.sgpa
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        if (request.textInput.isBlank()) return ToolExecutionResult.Error("Enter subjects as: Subject, Credits, Grade")
        val tenPoint = !request.optionString("system", "").startsWith("US")
        val maxScale = if (tenPoint) 10.0 else 4.0
        var creditsSum = 0.0
        var gpSum = 0.0
        val rows = mutableListOf<String>()
        request.textInput.lines().map { it.trim() }.filter { it.isNotEmpty() }.forEachIndexed { idx, line ->
            val p = line.split(',').map { it.trim() }
            if (p.size < 3) return ToolExecutionResult.Error("Line ${idx + 1}: expected 'Subject, Credits, Grade'", idx + 1)
            val cr = p[1].toDoubleOrNull()?.takeIf { it > 0 }
                ?: return ToolExecutionResult.Error("Line ${idx + 1}: invalid credits", idx + 1)
            val gp = parseGradePoint(p[2], tenPoint)?.takeIf { it in 0.0..maxScale }
                ?: return ToolExecutionResult.Error("Line ${idx + 1}: invalid grade '${p[2]}'", idx + 1)
            creditsSum += cr
            gpSum += cr * gp
            rows.add("${p[0]} (${StudentMathEngine.formatNum(cr)} cr) -> ${p[2]} (${StudentMathEngine.formatNum(gp)})")
        }
        val sgpa = gpSum / creditsSum
        val out = buildString {
            appendLine("SGPA: ${String.format(Locale.US, "%.3f", sgpa)} / ${maxScale.toInt()}")
            appendLine("Total Credits: ${StudentMathEngine.formatNum(creditsSum)}")
            appendLine()
            rows.forEach { appendLine("• $it") }
        }.trimEnd()
        return ToolExecutionResult.TextOutput(
            text = out,
            stats = listOf(
                StatItem("SGPA", String.format(Locale.US, "%.2f", sgpa)),
                StatItem("Credits", StudentMathEngine.formatNum(creditsSum))
            )
        )
    }
}

class PercentageToCgpaTool @Inject constructor() : ZeltonTool {
    override val definition = StudentDescriptors.pctToCgpa
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val raw = request.textInput.trim().removeSuffix("%").toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 }
            ?: return ToolExecutionResult.Error("Enter a valid non-negative number")
        val direction = request.optionString("direction", "Percentage → CGPA")
        val formula = request.optionString("formula", "× 9.5 (CBSE)")
        val customMult = request.options["customScale"]?.trim()?.toDoubleOrNull()?.takeIf { it > 0.0 }

        val text = if (direction.startsWith("Percentage")) {
            if (raw > 100.0) return ToolExecutionResult.Error("Percentage must be between 0 and 100")
            val cgpa = when {
                customMult != null -> raw / customMult
                formula.startsWith("× 9.5") -> raw / 9.5
                formula.startsWith("(CGPA") -> (raw / 10.0) + 0.75
                formula.startsWith("× 10") -> raw / 10.0
                else -> (raw / 100.0) * 4.0
            }
            buildString {
                appendLine("Input Percentage: ${String.format(Locale.US, "%.2f", raw)}%")
                appendLine("Formula: ${customMult?.let { "÷ $it (Custom)" } ?: formula}")
                appendLine("Converted CGPA: ${String.format(Locale.US, "%.3f", cgpa)}")
                appendLine()
                appendLine("All Common University Conversions:")
                appendLine("• CBSE (÷ 9.5): ${String.format(Locale.US, "%.2f", (raw / 9.5).coerceAtMost(10.0))}")
                appendLine("• MU / SPPU ((%/10)+0.75): ${String.format(Locale.US, "%.2f", ((raw / 10.0) + 0.75).coerceAtMost(10.0))}")
                appendLine("• Direct 10-Point (÷ 10): ${String.format(Locale.US, "%.2f", raw / 10.0)}")
                appendLine("• US 4.0 Linear: ${String.format(Locale.US, "%.2f", raw * 4.0 / 100.0)}")
            }.trimEnd()
        } else {
            val pct = when {
                customMult != null -> raw * customMult
                formula.startsWith("× 9.5") -> raw * 9.5
                formula.startsWith("(CGPA") -> (raw - 0.75) * 10.0
                formula.startsWith("× 10") -> raw * 10.0
                else -> (raw / 4.0) * 100.0
            }.coerceIn(0.0, 100.0)
            buildString {
                appendLine("Input CGPA: ${String.format(Locale.US, "%.3f", raw)}")
                appendLine("Formula: ${customMult?.let { "× $it (Custom)" } ?: formula}")
                appendLine("Converted Percentage: ${String.format(Locale.US, "%.2f", pct)}%")
                appendLine()
                appendLine("All Common University Conversions:")
                appendLine("• CBSE (× 9.5): ${String.format(Locale.US, "%.2f", (raw * 9.5).coerceIn(0.0, 100.0))}%")
                appendLine("• MU / SPPU ((CGPA-0.75)×10): ${String.format(Locale.US, "%.2f", ((raw - 0.75) * 10.0).coerceIn(0.0, 100.0))}%")
                appendLine("• Direct 10-Point (× 10): ${String.format(Locale.US, "%.2f", (raw * 10.0).coerceIn(0.0, 100.0))}%")
            }.trimEnd()
        }
        return ToolExecutionResult.TextOutput(text = text)
    }
}

class MarksPercentageTool @Inject constructor() : ZeltonTool {
    override val definition = StudentDescriptors.marksPercentage
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        if (request.textInput.isBlank()) return ToolExecutionResult.Error("Enter marks or score input")
        val preset = request.optionString("preset", "Standard / Practical Split")
        if (preset.startsWith("MHT-CET")) {
            val score = request.textInput.trim().toDoubleOrNull()?.takeIf { it in 0.0..200.0 }
                ?: return ToolExecutionResult.Error("Enter MHT-CET total score between 0 and 200")
            val estPercentile = when {
                score >= 175 -> 99.5 + (score - 175) * 0.02
                score >= 150 -> 98.0 + (score - 150) * 0.06
                score >= 120 -> 93.0 + (score - 120) * 0.166
                score >= 90 -> 80.0 + (score - 90) * 0.43
                score >= 60 -> 55.0 + (score - 60) * 0.83
                else -> (score / 60.0) * 55.0
            }.coerceIn(0.0, 99.99)
            val text = """
                MHT-CET Score Reference Helper
                Score: ${StudentMathEngine.formatNum(score)} / 200 (${String.format(Locale.US, "%.2f", score / 2.0)}%)
                Estimated Reference Percentile Band: ~${String.format(Locale.US, "%.2f", estPercentile)} percentile

                Disclaimer: Official MHT-CET percentiles depend on shift difficulty & normalization across candidates. This is an approximate offline reference based on historical trends, not an official CET Cell percentile.
            """.trimIndent()
            return ToolExecutionResult.TextOutput(text, stats = listOf(StatItem("Score", "${score.toInt()}/200"), StatItem("Est. %ile", String.format(Locale.US, "~%.1f", estPercentile))))
        }
        if (preset.startsWith("JEE Main")) {
            val score = request.textInput.trim().toDoubleOrNull()?.takeIf { it in -75.0..300.0 }
                ?: return ToolExecutionResult.Error("Enter JEE Main score between -75 and 300")
            val estPercentile = when {
                score >= 250 -> 99.9 + (score - 250) * 0.002
                score >= 200 -> 99.2 + (score - 200) * 0.014
                score >= 150 -> 97.0 + (score - 150) * 0.044
                score >= 100 -> 91.0 + (score - 100) * 0.12
                score >= 60 -> 78.0 + (score - 60) * 0.325
                score >= 0 -> (score / 60.0) * 78.0
                else -> 1.0
            }.coerceIn(0.1, 99.999)
            val text = """
                JEE Main Score Reference Helper
                Score: ${StudentMathEngine.formatNum(score)} / 300
                Estimated Reference Percentile Band: ~${String.format(Locale.US, "%.2f", estPercentile)} percentile

                Disclaimer: Official NTA JEE Main percentiles are normalized per shift across test-takers. Use this strictly as a rough benchmark.
            """.trimIndent()
            return ToolExecutionResult.TextOutput(text, stats = listOf(StatItem("Score", "${score.toInt()}/300"), StatItem("Est. %ile", String.format(Locale.US, "~%.1f", estPercentile))))
        }

        var scoredTotal = 0.0
        var maxTotal = 0.0
        var theoryScoredTotal = 0.0
        var theoryMaxTotal = 0.0
        var pracScoredTotal = 0.0
        var pracMaxTotal = 0.0
        val rows = mutableListOf<String>()

        request.textInput.lines().map { it.trim() }.filter { it.isNotEmpty() }.forEachIndexed { idx, line ->
            val parts = line.split(',').map { it.trim() }
            if (parts.size < 2) return ToolExecutionResult.Error("Line ${idx + 1}: expected 'Subject, Scored/Max [, PracticalScored/Max]'", idx + 1)
            fun parseFrac(token: String, defaultMax: Double = 100.0): Pair<Double, Double>? {
                return if (token.contains('/')) {
                    val ab = token.split('/')
                    if (ab.size != 2) return null
                    val s = ab[0].trim().toDoubleOrNull() ?: return null
                    val m = ab[1].trim().toDoubleOrNull()?.takeIf { it > 0 } ?: return null
                    s to m
                } else {
                    val s = token.toDoubleOrNull() ?: return null
                    s to defaultMax
                }
            }
            val (tS, tM) = parseFrac(parts[1]) ?: return ToolExecutionResult.Error("Line ${idx + 1}: invalid mark '${parts[1]}'", idx + 1)
            val (pS, pM) = if (parts.size >= 3) {
                parseFrac(parts[2]) ?: return ToolExecutionResult.Error("Line ${idx + 1}: invalid practical mark '${parts[2]}'", idx + 1)
            } else 0.0 to 0.0
            val subS = tS + pS
            val subM = tM + pM
            val subPct = if (subM > 0) (subS / subM) * 100.0 else 0.0
            scoredTotal += subS
            maxTotal += subM
            theoryScoredTotal += tS
            theoryMaxTotal += tM
            pracScoredTotal += pS
            pracMaxTotal += pM
            val splitTag = if (pM > 0) " [Theory ${StudentMathEngine.formatNum(tS)}/${StudentMathEngine.formatNum(tM)} + Prac/Int ${StudentMathEngine.formatNum(pS)}/${StudentMathEngine.formatNum(pM)}]" else ""
            rows.add("${parts[0]}: ${StudentMathEngine.formatNum(subS)}/${StudentMathEngine.formatNum(subM)} (${String.format(Locale.US, "%.1f", subPct)}%)$splitTag")
        }

        val overrideMax = request.options["totalOverride"]?.trim()?.toDoubleOrNull()?.takeIf { it > 0 }
        val effectiveMax = overrideMax ?: maxTotal
        val pct = (scoredTotal / effectiveMax) * 100.0
        val division = when {
            pct >= 75 -> "Distinction"
            pct >= 60 -> "First Class / Division I"
            pct >= 50 -> "Second Class / Division II"
            pct >= 35 -> "Pass"
            else -> "Below Pass Threshold"
        }

        val out = buildString {
            appendLine("Total Marks: ${StudentMathEngine.formatNum(scoredTotal)} / ${StudentMathEngine.formatNum(effectiveMax)}")
            appendLine("Overall Percentage: ${String.format(Locale.US, "%.2f", pct)}%")
            appendLine("Result Band: $division")
            if (preset.contains("HSC")) {
                appendLine("Maharashtra HSC Note: Passing requires >= 35% aggregate (Theory + Practical/Internal combined per subject).")
            }
            if (pracMaxTotal > 0) {
                appendLine("Theory Total: ${StudentMathEngine.formatNum(theoryScoredTotal)}/${StudentMathEngine.formatNum(theoryMaxTotal)} · Practical/Internal Total: ${StudentMathEngine.formatNum(pracScoredTotal)}/${StudentMathEngine.formatNum(pracMaxTotal)}")
            }
            appendLine()
            appendLine("Subject Breakdown:")
            rows.forEach { appendLine("• $it") }
        }.trimEnd()

        return ToolExecutionResult.TextOutput(
            text = out,
            stats = listOf(
                StatItem("Total", "${StudentMathEngine.formatNum(scoredTotal)}/${StudentMathEngine.formatNum(effectiveMax)}"),
                StatItem("Percentage", String.format(Locale.US, "%.2f%%", pct))
            )
        )
    }
}

class ExamGradeCalculatorTool @Inject constructor() : ZeltonTool {
    override val definition = StudentDescriptors.examGrade
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        if (request.textInput.isBlank()) return ToolExecutionResult.Error("Enter components: Name, Score%, Weight%")
        var weightSum = 0.0
        var weightedScore = 0.0
        val items = mutableListOf<String>()
        request.textInput.lines().map { it.trim() }.filter { it.isNotEmpty() }.forEachIndexed { idx, line ->
            val p = line.split(',').map { it.trim() }
            if (p.size < 3) return ToolExecutionResult.Error("Line ${idx + 1}: expected 'Component, Score%, Weight%'", idx + 1)
            val s = p[1].toDoubleOrNull()?.takeIf { it in 0.0..150.0 }
                ?: return ToolExecutionResult.Error("Line ${idx + 1}: invalid score", idx + 1)
            val w = p[2].toDoubleOrNull()?.takeIf { it > 0.0 && it <= 100.0 }
                ?: return ToolExecutionResult.Error("Line ${idx + 1}: invalid weight", idx + 1)
            weightSum += w
            weightedScore += s * (w / 100.0)
            items.add("${p[0]}: $s% × $w% = ${String.format(Locale.US, "%.2f", s * w / 100.0)} pts")
        }
        if (weightSum > 100.0 + 1e-6) return ToolExecutionResult.Error("Total weights (${StudentMathEngine.formatNum(weightSum)}%) exceed 100%")
        val currentAvg = if (weightSum > 0) (weightedScore / (weightSum / 100.0)) else 0.0
        val system = request.optionString("system", "US Letter (A-F)")
        val gradeLabel = mapGradeLabel(currentAvg, system)
        val remainingWeight = (100.0 - weightSum).coerceAtLeast(0.0)
        val targetPct = request.optionFloat("targetGradePct", 85f).toDouble()

        val out = buildString {
            appendLine("Current Weighted Average: ${String.format(Locale.US, "%.2f", currentAvg)}% ($gradeLabel)")
            appendLine("Earned Points: ${String.format(Locale.US, "%.2f", weightedScore)} / ${StudentMathEngine.formatNum(weightSum)}")
            if (remainingWeight > 0.01) {
                val needed = ((targetPct - weightedScore) / remainingWeight) * 100.0
                appendLine("Remaining Weight: ${StudentMathEngine.formatNum(remainingWeight)}%")
                appendLine("To achieve ${StudentMathEngine.formatNum(targetPct)}% overall, you need ${String.format(Locale.US, "%.2f", needed)}% on remaining work" + if (needed > 100.0) " (above 100% — target unreachable without bonus)." else ".")
            }
            appendLine()
            items.forEach { appendLine("• $it") }
        }.trimEnd()
        return ToolExecutionResult.TextOutput(
            text = out,
            stats = listOf(
                StatItem("Average", String.format(Locale.US, "%.1f%%", currentAvg)),
                StatItem("Grade", gradeLabel)
            )
        )
    }

    private fun mapGradeLabel(pct: Double, system: String): String = when {
        system.startsWith("UK") -> when {
            pct >= 70 -> "First-Class Honours (1st)"
            pct >= 60 -> "Upper Second (2:1)"
            pct >= 50 -> "Lower Second (2:2)"
            pct >= 40 -> "Third-Class (3rd)"
            else -> "Fail"
        }
        system.startsWith("European") -> when {
            pct >= 90 -> "ECTS A (Excellent)"
            pct >= 80 -> "ECTS B (Very Good)"
            pct >= 70 -> "ECTS C (Good)"
            pct >= 60 -> "ECTS D (Satisfactory)"
            pct >= 50 -> "ECTS E (Sufficient)"
            else -> "ECTS F/FX (Fail)"
        }
        system.startsWith("Indian") -> when {
            pct >= 90 -> "O (10)"
            pct >= 80 -> "A+ (9)"
            pct >= 70 -> "A (8)"
            pct >= 60 -> "B+ (7)"
            pct >= 50 -> "B (6)"
            pct >= 40 -> "C/P (4–5)"
            else -> "F (0)"
        }
        else -> when {
            pct >= 93 -> "A"
            pct >= 90 -> "A-"
            pct >= 87 -> "B+"
            pct >= 83 -> "B"
            pct >= 80 -> "B-"
            pct >= 77 -> "C+"
            pct >= 73 -> "C"
            pct >= 70 -> "C-"
            pct >= 60 -> "D"
            else -> "F"
        }
    }
}

class AttendanceCalculatorTool @Inject constructor() : ZeltonTool {
    override val definition = StudentDescriptors.attendance
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val attended = request.optionString("attended", "42").trim().toIntOrNull()?.takeIf { it >= 0 }
            ?: return ToolExecutionResult.Error("Enter valid attended classes count")
        val total = request.optionString("total", "54").trim().toIntOrNull()?.takeIf { it > 0 }
            ?: return ToolExecutionResult.Error("Total classes must be > 0")
        if (attended > total) return ToolExecutionResult.Error("Attended classes cannot exceed total classes")
        val preset = request.optionString("preset", "75% Standard")
        val target = when {
            preset.startsWith("75") -> 75.0
            preset.startsWith("80") -> 80.0
            preset.startsWith("85") -> 85.0
            else -> request.optionString("customPct", "75").toDoubleOrNull()?.takeIf { it in 1.0..99.9 }
                ?: return ToolExecutionResult.Error("Custom target % must be between 1 and 99.9")
        }
        val currentPct = (attended.toDouble() / total) * 100.0
        val tFrac = target / 100.0
        val advice = if (currentPct >= target) {
            val canSkip = floor((attended / tFrac) - total).toInt().coerceAtLeast(0)
            "Safe! You can skip up to $canSkip consecutive class(es) and stay at or above ${StudentMathEngine.formatNum(target)}%."
        } else {
            val need = ceil((tFrac * total - attended) / (1.0 - tFrac)).toInt().coerceAtLeast(1)
            "Shortfall! Attend the next $need consecutive class(es) without missing to reach ${StudentMathEngine.formatNum(target)}%."
        }
        val text = buildString {
            appendLine("Current Attendance: ${String.format(Locale.US, "%.2f", currentPct)}% ($attended / $total)")
            appendLine("Target Threshold: ${StudentMathEngine.formatNum(target)}%")
            appendLine("Status: $advice")
        }.trimEnd()
        return ToolExecutionResult.TextOutput(
            text = text,
            stats = listOf(
                StatItem("Attendance", String.format(Locale.US, "%.1f%%", currentPct)),
                StatItem("Target", "${StudentMathEngine.formatNum(target)}%")
            )
        )
    }
}

class RequiredAttendanceTool @Inject constructor() : ZeltonTool {
    override val definition = StudentDescriptors.requiredAttendance
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val attended = request.optionString("attended", "30").trim().toIntOrNull()?.takeIf { it >= 0 }
            ?: return ToolExecutionResult.Error("Invalid attended count")
        val conducted = request.optionString("conducted", "45").trim().toIntOrNull()?.takeIf { it >= attended }
            ?: return ToolExecutionResult.Error("Conducted classes must be >= attended")
        val remaining = request.optionString("remaining", "35").trim().toIntOrNull()?.takeIf { it >= 0 }
            ?: return ToolExecutionResult.Error("Remaining classes must be >= 0")
        val target = request.optionFloat("targetPct", 75f).toDouble()
        val finalTotal = conducted + remaining
        if (finalTotal <= 0) return ToolExecutionResult.Error("Total semester classes must be > 0")
        val requiredFinalAttended = ceil(finalTotal * (target / 100.0)).toInt()
        val mustAttendFromRemaining = (requiredFinalAttended - attended).coerceAtLeast(0)
        val maxPossibleAttended = attended + remaining
        val maxPossiblePct = (maxPossibleAttended.toDouble() / finalTotal) * 100.0

        val text = buildString {
            appendLine("End-of-Term Total Classes: $finalTotal ($conducted held + $remaining remaining)")
            appendLine("Target (${StudentMathEngine.formatNum(target)}%): Need $requiredFinalAttended total attended")
            if (mustAttendFromRemaining > remaining) {
                appendLine("Warning: Even attending all $remaining remaining classes yields $maxPossibleAttended/$finalTotal (${String.format(Locale.US, "%.2f", maxPossiblePct)}%).")
            } else {
                val allowedAbsences = remaining - mustAttendFromRemaining
                appendLine("Must Attend: $mustAttendFromRemaining of $remaining remaining classes")
                appendLine("Allowed Absences Remaining: $allowedAbsences")
            }
        }.trimEnd()
        return ToolExecutionResult.TextOutput(
            text = text,
            stats = listOf(
                StatItem("Must Attend", "$mustAttendFromRemaining/$remaining"),
                StatItem("Max Possible", String.format(Locale.US, "%.1f%%", maxPossiblePct))
            )
        )
    }
}

class StudyTimetableTool @Inject constructor() : ZeltonTool {
    override val definition = StudentDescriptors.timetable
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        if (request.textInput.isBlank()) return ToolExecutionResult.Error("Enter subjects as: Subject:Priority")
        data class Subj(val name: String, val weight: Int)
        val subjects = request.textInput.lines().map { it.trim() }.filter { it.isNotEmpty() }.map { line ->
            val p = line.split(':')
            val name = p[0].trim()
            val w = when (p.getOrNull(1)?.trim()?.lowercase(Locale.ROOT)) {
                "high", "3" -> 3
                "low", "1" -> 1
                else -> 2
            }
            Subj(name, w)
        }
        val hoursPerDay = request.optionInt("hoursPerDay", 5).coerceIn(1, 16)
        val blockMin = request.optionInt("blockMin", 60).coerceIn(15, 120)
        val startHourStr = request.optionString("startHour", "16:00")
        val startMinTotal = startHourStr.substringBefore(':').toInt() * 60 + startHourStr.substringAfter(':').toInt()
        val slotsPerDay = ((hoursPerDay * 60) / blockMin).coerceAtLeast(1)
        val weightedList = subjects.flatMap { s -> List(s.weight) { s.name } }
        val days = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")

        var cursor = 0
        val out = buildString {
            appendLine("Weekly Study Timetable ($hoursPerDay hrs/day · ${blockMin}m blocks)")
            appendLine()
            days.forEach { day ->
                appendLine("[$day]")
                if (day == "Sunday") {
                    appendLine("  • Revision & Mock Test Review (Light Schedule)")
                } else {
                    for (s in 0 until slotsPerDay) {
                        val tStart = startMinTotal + s * (blockMin + 10)
                        val tEnd = tStart + blockMin
                        val subj = weightedList[cursor % weightedList.size]
                        cursor++
                        appendLine("  ${fmtClock(tStart)} – ${fmtClock(tEnd)} : $subj")
                    }
                }
            }
        }.trimEnd()
        return ToolExecutionResult.TextOutput(out, stats = listOf(StatItem("Subjects", subjects.size.toString()), StatItem("Blocks/Day", slotsPerDay.toString())))
    }

    private fun fmtClock(totalMin: Int): String {
        val m = ((totalMin % 1440) + 1440) % 1440
        return String.format(Locale.US, "%02d:%02d", m / 60, m % 60)
    }
}

class StudyPlannerTool @Inject constructor() : ZeltonTool {
    override val definition = StudentDescriptors.planner
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val topics = request.textInput.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (topics.isEmpty()) return ToolExecutionResult.Error("Enter syllabus topics (one per line)")
        val days = request.optionInt("daysAvailable", 10).coerceIn(1, 365)
        val reserveRev = request.optionBoolean("includeRevision", true)
        val studyDays = if (reserveRev && days >= 5) (days * 0.8).toInt().coerceAtLeast(1) else days
        val out = buildString {
            appendLine("Study Plan (${topics.size} topics across $days days)")
            appendLine()
            for (d in 1..days) {
                if (d <= studyDays) {
                    val startIdx = ((d - 1) * topics.size) / studyDays
                    val endIdx = (d * topics.size) / studyDays
                    val assigned = if (endIdx > startIdx) topics.subList(startIdx, endIdx) else listOf("Review: ${topics[(d - 1) % topics.size]}")
                    appendLine("Day $d: ${assigned.joinToString(" | ")}")
                } else {
                    appendLine("Day $d: Full Syllabus Revision & Timed Mock Practice")
                }
            }
        }.trimEnd()
        return ToolExecutionResult.TextOutput(out, stats = listOf(StatItem("Topics", topics.size.toString()), StatItem("Days", days.toString())))
    }
}

class PomodoroTimerTool @Inject constructor() : ZeltonTool {
    override val definition = StudentDescriptors.pomodoro
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        return ToolExecutionResult.TextOutput(
            text = "Pomodoro Timer Ready\nFocus: 25:00 · Short Break: 05:00 · Long Break: 15:00",
            stats = listOf(StatItem("Focus", "25 min"), StatItem("Break", "5 min"))
        )
    }
}

class ExamCountdownTool @Inject constructor() : ZeltonTool {
    override val definition = StudentDescriptors.examCountdown
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        if (request.textInput.isBlank()) return ToolExecutionResult.Error("Enter exams as: Exam Name, YYYY-MM-DD")
        val refStr = request.options["refDate"]?.trim().orEmpty()
        val today = if (refStr.isBlank()) LocalDate.now() else runCatching { LocalDate.parse(refStr) }.getOrElse {
            return ToolExecutionResult.Error("Invalid reference date '$refStr'. Use YYYY-MM-DD")
        }
        val entries = mutableListOf<Triple<String, LocalDate, Long>>()
        request.textInput.lines().map { it.trim() }.filter { it.isNotEmpty() }.forEachIndexed { idx, line ->
            val p = line.split(',').map { it.trim() }
            if (p.size < 2) return ToolExecutionResult.Error("Line ${idx + 1}: expected 'Exam Name, YYYY-MM-DD'", idx + 1)
            val dt = runCatching { LocalDate.parse(p[1]) }.getOrElse {
                return ToolExecutionResult.Error("Line ${idx + 1}: invalid date '${p[1]}'", idx + 1)
            }
            entries.add(Triple(p[0], dt, ChronoUnit.DAYS.between(today, dt)))
        }
        val sorted = entries.sortedBy { it.third }
        val out = buildString {
            appendLine("Exam Countdown (Reference: $today)")
            appendLine()
            sorted.forEach { (name, dt, days) ->
                val status = when {
                    days > 0 -> "$days day(s) left (~${days * 24} hrs)"
                    days == 0L -> "TODAY!"
                    else -> "${abs(days)} day(s) ago"
                }
                appendLine("• $name ($dt) -> $status")
            }
        }.trimEnd()
        return ToolExecutionResult.TextOutput(out, stats = listOf(StatItem("Exams", sorted.size.toString()), StatItem("Next", sorted.firstOrNull { it.third >= 0 }?.let { "${it.third}d" } ?: "Past")))
    }
}

class AssignmentTrackerTool @Inject constructor() : ZeltonTool {
    override val definition = StudentDescriptors.assignmentTracker
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        if (request.textInput.isBlank()) return ToolExecutionResult.Error("Enter assignments as: Title | YYYY-MM-DD | Priority | Status")
        val refStr = request.options["refDate"]?.trim().orEmpty()
        val today = if (refStr.isBlank()) LocalDate.now() else runCatching { LocalDate.parse(refStr) }.getOrElse {
            return ToolExecutionResult.Error("Invalid reference date")
        }
        data class Item(val title: String, val due: LocalDate, val days: Long, val prio: String, val status: String)
        val list = mutableListOf<Item>()
        request.textInput.lines().map { it.trim() }.filter { it.isNotEmpty() }.forEachIndexed { idx, line ->
            val p = line.split('|').map { it.trim() }
            if (p.size < 2) return ToolExecutionResult.Error("Line ${idx + 1}: expected 'Title | YYYY-MM-DD | Priority | Status'", idx + 1)
            val dt = runCatching { LocalDate.parse(p[1]) }.getOrElse {
                return ToolExecutionResult.Error("Line ${idx + 1}: invalid date '${p[1]}'", idx + 1)
            }
            list.add(Item(p[0], dt, ChronoUnit.DAYS.between(today, dt), p.getOrElse(2) { "Medium" }, p.getOrElse(3) { "Pending" }))
        }
        val ordered = list.sortedWith(compareBy<Item> { it.status.equals("Done", true) }.thenBy { it.days })
        val pendingCount = ordered.count { !it.status.equals("Done", true) }
        val out = buildString {
            appendLine("Assignment Deadlines ($pendingCount pending, ${ordered.size - pendingCount} done)")
            appendLine()
            ordered.forEach { item ->
                val urgency = when {
                    item.status.equals("Done", true) -> "COMPLETED"
                    item.days < 0 -> "OVERDUE by ${abs(item.days)}d"
                    item.days == 0L -> "DUE TODAY"
                    item.days <= 3 -> "URGENT (${item.days}d)"
                    else -> "In ${item.days}d"
                }
                appendLine("• [${item.prio}] ${item.title} — ${item.due} ($urgency) · ${item.status}")
            }
        }.trimEnd()
        return ToolExecutionResult.TextOutput(out, stats = listOf(StatItem("Pending", pendingCount.toString()), StatItem("Total", ordered.size.toString())))
    }
}

class FlashcardCreatorTool @Inject constructor() : ZeltonTool {
    override val definition = StudentDescriptors.flashcardCreator
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        if (request.textInput.isBlank()) return ToolExecutionResult.Error("Enter cards using 'Question :: Answer' per line")
        val deckName = request.optionString("deckName", "Study Deck")
        val fmt = request.optionString("exportFormat", "Formatted Cards")
        val cards = mutableListOf<Pair<String, String>>()
        request.textInput.lines().map { it.trim() }.filter { it.isNotEmpty() }.forEachIndexed { idx, line ->
            val sep = when {
                line.contains("::") -> "::"
                line.contains('\t') -> "\t"
                line.contains('=') -> "="
                else -> return ToolExecutionResult.Error("Line ${idx + 1}: separate front & back with '::', tab, or '='", idx + 1)
            }
            val q = line.substringBefore(sep).trim()
            val a = line.substringAfter(sep).trim()
            if (q.isEmpty() || a.isEmpty()) return ToolExecutionResult.Error("Line ${idx + 1}: question and answer cannot be empty", idx + 1)
            cards.add(q to a)
        }
        val text = when {
            fmt.startsWith("CSV") -> cards.joinToString("\n") { (q, a) ->
                "\"${q.replace("\"", "\"\"")}\",\"${a.replace("\"", "\"\"")}\""
            }
            fmt == "JSON" -> "[\n" + cards.joinToString(",\n") { (q, a) ->
                "  {\"deck\":\"${deckName.replace("\"", "\\\"")}\",\"front\":\"${q.replace("\"", "\\\"")}\",\"back\":\"${a.replace("\"", "\\\"")}\"}"
            } + "\n]"
            else -> buildString {
                appendLine("Deck: $deckName (${cards.size} cards)")
                appendLine()
                cards.forEachIndexed { idx, (q, a) ->
                    appendLine("Card ${idx + 1}")
                    appendLine("  Q: $q")
                    appendLine("  A: $a")
                }
            }.trimEnd()
        }
        return ToolExecutionResult.TextOutput(
            text = text,
            extension = when {
                fmt.startsWith("CSV") -> "csv"
                fmt == "JSON" -> "json"
                else -> "txt"
            },
            stats = listOf(StatItem("Cards", cards.size.toString()), StatItem("Deck", deckName))
        )
    }
}

class FlashcardQuizTool @Inject constructor() : ZeltonTool {
    override val definition = StudentDescriptors.flashcardQuiz
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        return ToolExecutionResult.TextOutput(
            text = "Flashcard Quiz active — flip cards and track Known vs Needs Review.",
            stats = listOf(StatItem("Mode", "Active Recall"))
        )
    }
}

class McqQuizGeneratorTool @Inject constructor() : ZeltonTool {
    override val definition = StudentDescriptors.mcqQuiz
    private val rng = SecureRandom()
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        if (request.textInput.isBlank()) return ToolExecutionResult.Error("Enter MCQ lines: Question | Correct* | Opt2 | Opt3")
        data class Mcq(val q: String, val options: List<String>, val answerIndex: Int)
        val parsed = mutableListOf<Mcq>()
        request.textInput.lines().map { it.trim() }.filter { it.isNotEmpty() }.forEachIndexed { idx, line ->
            val parts = line.split('|').map { it.trim() }.filter { it.isNotEmpty() }
            if (parts.size < 3) return ToolExecutionResult.Error("Line ${idx + 1}: provide question and at least 2 options", idx + 1)
            val rawOpts = parts.drop(1)
            val correctIdx = rawOpts.indexOfFirst { it.endsWith("*") }.let { if (it >= 0) it else 0 }
            val cleanOpts = rawOpts.map { it.removeSuffix("*").trim() }
            val indexed = cleanOpts.mapIndexed { i, opt -> opt to (i == correctIdx) }.toMutableList()
            if (request.optionBoolean("shuffleChoices", true)) indexed.shuffle(rng)
            val newCorrect = indexed.indexOfFirst { it.second }
            parsed.add(Mcq(parts[0], indexed.map { it.first }, newCorrect))
        }
        if (request.optionBoolean("shuffleQuestions", true)) parsed.shuffle(rng)
        val letters = listOf("A", "B", "C", "D", "E", "F")
        val out = buildString {
            parsed.forEachIndexed { idx, mcq ->
                appendLine("Q${idx + 1}. ${mcq.q}")
                mcq.options.forEachIndexed { oIdx, opt ->
                    appendLine("   ${letters.getOrElse(oIdx) { "${oIdx + 1}" }}) $opt")
                }
                appendLine()
            }
            if (request.optionBoolean("includeAnswerKey", true)) {
                appendLine("--- Answer Key ---")
                parsed.forEachIndexed { idx, mcq ->
                    appendLine("Q${idx + 1}: ${letters.getOrElse(mcq.answerIndex) { "?" }} (${mcq.options[mcq.answerIndex]})")
                }
            }
        }.trimEnd()
        return ToolExecutionResult.TextOutput(out, stats = listOf(StatItem("Questions", parsed.size.toString())))
    }
}

class RandomQuestionGeneratorTool @Inject constructor() : ZeltonTool {
    override val definition = StudentDescriptors.randomQuestion
    private val rng = SecureRandom()
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val bank = request.textInput.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (bank.isEmpty()) return ToolExecutionResult.Error("Enter at least one question in the bank")
        val count = request.optionInt("count", 3).coerceIn(1, bank.size)
        val picked = bank.shuffled(rng).take(count)
        val out = picked.mapIndexed { i, q -> "${i + 1}. $q" }.joinToString("\n")
        return ToolExecutionResult.TextOutput(out, stats = listOf(StatItem("Picked", count.toString()), StatItem("Bank", bank.size.toString())))
    }
}

class FormulaSheetCreatorTool @Inject constructor() : ZeltonTool {
    override val definition = StudentDescriptors.formulaSheet
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val subject = request.optionString("subject", "Calculus & Algebra")
        val pack = when {
            subject.startsWith("Calculus") -> """
                # Calculus & Algebra Formula Sheet
                - Quadratic Roots: x = (-b ± √(b² - 4ac)) / (2a)
                - Power Rule: d/dx(xⁿ) = n·xⁿ⁻¹
                - Product Rule: (u·v)' = u'v + uv'
                - Chain Rule: d/dx f(g(x)) = f'(g(x))·g'(x)
                - Integrals: ∫ xⁿ dx = xⁿ⁺¹/(n+1) + C (n ≠ -1); ∫ eˣ dx = eˣ + C; ∫ (1/x) dx = ln|x| + C
                - Trig Identities: sin²θ + cos²θ = 1; sin(2θ) = 2sinθcosθ; cos(2θ) = cos²θ - sin²θ
            """.trimIndent()
            subject.startsWith("Physics") -> """
                # Physics Mechanics & EM Formula Sheet
                - Kinematics: v = u + at; s = ut + ½at²; v² = u² + 2as
                - Newton's 2nd Law: F = m·a; Momentum p = m·v
                - Work & Energy: W = F·d·cosθ; KE = ½mv²; PE = mgh
                - Gravitation: F = G·m₁m₂ / r² (G = 6.674×10⁻¹¹ N·m²/kg²)
                - Ohm's Law & Power: V = I·R; P = V·I = I²R = V²/R
                - Wave Equation: v = f·λ; Photon E = h·f
            """.trimIndent()
            subject.startsWith("Chemistry") -> """
                # Physical Chemistry Formula Sheet
                - Molarity: M = moles of solute / liters of solution
                - Dilution: M₁V₁ = M₂V₂
                - Ideal Gas Law: PV = nRT (R = 0.08206 L·atm/(mol·K) = 8.314 J/(mol·K))
                - pH & pOH: pH = -log₁₀[H⁺]; pH + pOH = 14 (at 25°C)
                - Gibbs Free Energy: ΔG = ΔH - TΔS
            """.trimIndent()
            subject.startsWith("Computer") -> """
                # Computer Science & DSA Formula Sheet
                - Master Theorem: T(n) = aT(n/b) + f(n)
                - Binary Search: O(log n) time, O(1) iterative space
                - Merge Sort / Heap Sort: O(n log n) worst-case
                - Hash Table: O(1) expected lookup, O(n) worst-case
                - Graph BFS / DFS: O(V + E); Dijkstra (binary heap): O((V + E) log V)
                - Bits & Bytes: 2¹⁰ = 1024 B (1 KiB); IPv4 = 32-bit; IPv6 = 128-bit
            """.trimIndent()
            else -> ""
        }
        val custom = request.textInput.trim()
        if (pack.isBlank() && custom.isBlank()) return ToolExecutionResult.Error("Select a subject pack or enter custom formulas")
        val combined = listOf(pack, custom).filter { it.isNotBlank() }.joinToString("\n\n---\n\n")
        return ToolExecutionResult.TextOutput(combined, extension = "md", mimeType = "text/markdown")
    }
}

class ScientificCalculatorTool @Inject constructor() : ZeltonTool {
    override val definition = StudentDescriptors.sciCalc
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val raw = request.textInput.trim()
        if (raw.isEmpty()) return ToolExecutionResult.Error("Enter an expression, number, polynomial, or comma-separated data")
        val mode = request.optionString("mode", "Scientific Expression")
        val deg = request.optionString("angleUnit", "Degrees") == "Degrees"
        return try {
            when {
                mode.startsWith("Base") -> {
                    val clean = raw.replace("_", "")
                    val value = when {
                        clean.startsWith("0x", true) -> clean.substring(2).toLong(16)
                        clean.startsWith("0b", true) -> clean.substring(2).toLong(2)
                        clean.startsWith("0o", true) -> clean.substring(2).toLong(8)
                        else -> clean.toLong()
                    }
                    val out = buildString {
                        appendLine("Decimal (Base 10): $value")
                        appendLine("Binary  (Base 2) : 0b${java.lang.Long.toBinaryString(value)}")
                        appendLine("Octal   (Base 8) : 0o${java.lang.Long.toOctalString(value)}")
                        appendLine("Hex     (Base 16): 0x${java.lang.Long.toHexString(value).uppercase(Locale.ROOT)}")
                    }.trimEnd()
                    ToolExecutionResult.TextOutput(out, stats = listOf(StatItem("Dec", value.toString()), StatItem("Hex", java.lang.Long.toHexString(value).uppercase(Locale.ROOT))))
                }
                mode.startsWith("Derivative") -> {
                    val deriv = StudentMathEngine.symbolicDerivativePolynomial(raw)
                    ToolExecutionResult.TextOutput("f(x) = $raw\nf'(x) = $deriv", stats = listOf(StatItem("d/dx", deriv)))
                }
                mode.startsWith("Definite") -> {
                    val a = request.optionFloat("lowerBound", 0f).toDouble()
                    val b = request.optionFloat("upperBound", 2f).toDouble()
                    val integral = StudentMathEngine.simpsonIntegrate(raw, a, b)
                    val formatted = StudentMathEngine.formatNum(integral)
                    ToolExecutionResult.TextOutput(
                        "Definite Integral (Simpson's Rule, n=200)\n∫[$a to $b] ($raw) dx ≈ $formatted",
                        stats = listOf(StatItem("Integral", formatted))
                    )
                }
                mode.startsWith("Statistics") -> {
                    val upper = raw.lowercase(Locale.ROOT)
                    if (upper.startsWith("ncr(") || upper.startsWith("npr(")) {
                        val nums = upper.substringAfter('(').substringBefore(')').split(',').map { it.trim().toInt() }
                        require(nums.size == 2) { "Use nCr(n, r) or nPr(n, r)" }
                        val res = if (upper.startsWith("ncr")) StudentMathEngine.nCr(nums[0], nums[1]) else StudentMathEngine.nPr(nums[0], nums[1])
                        return ToolExecutionResult.TextOutput("$raw = $res", stats = listOf(StatItem("Result", res.toString())))
                    }
                    val nums = raw.split(Regex("[,\\s]+")).filter { it.isNotBlank() }.map {
                        it.toDoubleOrNull() ?: throw IllegalArgumentException("Invalid number '$it'")
                    }.sorted()
                    require(nums.isNotEmpty()) { "Provide numeric samples" }
                    val mean = nums.average()
                    val median = if (nums.size % 2 == 1) nums[nums.size / 2] else (nums[nums.size / 2 - 1] + nums[nums.size / 2]) / 2.0
                    val counts = nums.groupingBy { it }.eachCount()
                    val maxFreq = counts.values.maxOrNull() ?: 1
                    val modes = if (maxFreq == 1) "None (all unique)" else counts.filterValues { it == maxFreq }.keys.joinToString(", ") { StudentMathEngine.formatNum(it) }
                    val variancePop = nums.sumOf { (it - mean).pow(2) } / nums.size
                    val stdDevPop = sqrt(variancePop)
                    val varianceSamp = if (nums.size > 1) nums.sumOf { (it - mean).pow(2) } / (nums.size - 1) else 0.0
                    val stdDevSamp = sqrt(varianceSamp)
                    val out = buildString {
                        appendLine("Count: ${nums.size}")
                        appendLine("Mean: ${StudentMathEngine.formatNum(mean)}")
                        appendLine("Median: ${StudentMathEngine.formatNum(median)}")
                        appendLine("Mode: $modes")
                        appendLine("Population Variance (σ²): ${StudentMathEngine.formatNum(variancePop)}")
                        appendLine("Population Std Dev (σ): ${StudentMathEngine.formatNum(stdDevPop)}")
                        appendLine("Sample Std Dev (s): ${StudentMathEngine.formatNum(stdDevSamp)}")
                        appendLine("Min: ${StudentMathEngine.formatNum(nums.first())} · Max: ${StudentMathEngine.formatNum(nums.last())}")
                    }.trimEnd()
                    ToolExecutionResult.TextOutput(out, stats = listOf(StatItem("Mean", StudentMathEngine.formatNum(mean)), StatItem("StdDev", StudentMathEngine.formatNum(stdDevPop))))
                }
                else -> {
                    val value = StudentMathEngine.evaluateScientific(raw, angleDeg = deg)
                    val formatted = StudentMathEngine.formatNum(value)
                    val sci = if (value.isFinite() && value != 0.0) String.format(Locale.US, "%.6e", value) else formatted
                    ToolExecutionResult.TextOutput(
                        "Result: $formatted\nScientific Notation: $sci",
                        stats = listOf(StatItem("Value", formatted))
                    )
                }
            }
        } catch (e: Exception) {
            ToolExecutionResult.Error(e.message ?: "Calculation error")
        }
    }
}

class MatrixCalculatorTool @Inject constructor() : ZeltonTool {
    override val definition = StudentDescriptors.matrixCalc
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        if (request.textInput.isBlank()) return ToolExecutionResult.Error("Enter Matrix A rows")
        val op = request.optionString("operation", "Determinant & Inverse")
        return try {
            val a = StudentMathEngine.parseMatrix(request.textInput)
            when {
                op.startsWith("Transpose") -> {
                    val t = StudentMathEngine.transposeMatrix(a)
                    ToolExecutionResult.TextOutput("Transpose (${t.size}×${t[0].size}):\n${StudentMathEngine.formatMatrix(t)}")
                }
                op.startsWith("Add") -> {
                    val b = StudentMathEngine.parseMatrix(request.optionString("matrixB", ""))
                    val r = StudentMathEngine.addMatrices(a, b)
                    ToolExecutionResult.TextOutput("A + B:\n${StudentMathEngine.formatMatrix(r)}")
                }
                op.startsWith("Subtract") -> {
                    val b = StudentMathEngine.parseMatrix(request.optionString("matrixB", ""))
                    val r = StudentMathEngine.subtractMatrices(a, b)
                    ToolExecutionResult.TextOutput("A - B:\n${StudentMathEngine.formatMatrix(r)}")
                }
                op.startsWith("Multiply") -> {
                    val b = StudentMathEngine.parseMatrix(request.optionString("matrixB", ""))
                    val r = StudentMathEngine.multiplyMatrices(a, b)
                    ToolExecutionResult.TextOutput("A × B (${r.size}×${r[0].size}):\n${StudentMathEngine.formatMatrix(r)}")
                }
                else -> {
                    val det = StudentMathEngine.determinant(a)
                    val out = buildString {
                        appendLine("Determinant: ${StudentMathEngine.formatNum(det)}")
                        if (abs(det) < 1e-12) {
                            appendLine("Inverse: Does not exist (singular matrix)")
                        } else {
                            val inv = StudentMathEngine.inverseMatrix(a)
                            appendLine("\nInverse A⁻¹:")
                            appendLine(StudentMathEngine.formatMatrix(inv))
                        }
                    }.trimEnd()
                    ToolExecutionResult.TextOutput(out, stats = listOf(StatItem("det(A)", StudentMathEngine.formatNum(det))))
                }
            }
        } catch (e: Exception) {
            ToolExecutionResult.Error(e.message ?: "Matrix error")
        }
    }
}

class EquationSolverTool @Inject constructor() : ZeltonTool {
    override val definition = StudentDescriptors.equationSolver
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val raw = request.textInput.trim()
        if (raw.isEmpty()) return ToolExecutionResult.Error("Enter equation or augmented matrix rows")
        val mode = request.optionString("mode", "Linear System [A|b] Rows")
        return try {
            when {
                mode.startsWith("Symbolic") -> {
                    val deriv = StudentMathEngine.symbolicDerivativePolynomial(raw)
                    ToolExecutionResult.TextOutput("f(x) = $raw\nf'(x) = $deriv")
                }
                mode.startsWith("Single") -> {
                    // Format: "2x + 5 = 15" or "2, 5, 15"
                    if (raw.contains(',')) {
                        val p = raw.split(',').map { it.trim().toDouble() }
                        require(p.size == 3 && abs(p[0]) > 1e-12) { "Provide a, b, c with a != 0" }
                        val x = (p[2] - p[1]) / p[0]
                        ToolExecutionResult.TextOutput("${p[0]}x + ${p[1]} = ${p[2]}\nStep 1: ${p[0]}x = ${StudentMathEngine.formatNum(p[2] - p[1])}\nStep 2: x = ${StudentMathEngine.formatNum(x)}")
                    } else {
                        val sides = raw.replace(" ", "").split('=')
                        require(sides.size == 2) { "Include '=' in equation (e.g. 2x + 5 = 15)" }
                        val lhs = sides[0]
                        val rhs = sides[1].toDouble()
                        val xIdx = lhs.indexOf('x', ignoreCase = true)
                        require(xIdx >= 0) { "Equation must contain variable x" }
                        val aStr = lhs.substring(0, xIdx)
                        val a = when (aStr) { "", "+" -> 1.0; "-" -> -1.0; else -> aStr.toDouble() }
                        val bStr = lhs.substring(xIdx + 1)
                        val b = if (bStr.isEmpty()) 0.0 else bStr.toDouble()
                        val x = (rhs - b) / a
                        ToolExecutionResult.TextOutput("$raw\n⇒ ${StudentMathEngine.formatNum(a)}x = ${StudentMathEngine.formatNum(rhs - b)}\n⇒ x = ${StudentMathEngine.formatNum(x)}")
                    }
                }
                else -> {
                    val aug = StudentMathEngine.parseMatrix(raw)
                    val sol = StudentMathEngine.solveLinearSystem(aug)
                    val names = listOf("x", "y", "z", "w")
                    val out = buildString {
                        appendLine("Unique Solution (${sol.size} variables):")
                        sol.forEachIndexed { idx, v ->
                            val label = names.getOrElse(idx) { "x${idx + 1}" }
                            appendLine("• $label = ${StudentMathEngine.formatNum(v)}")
                        }
                    }.trimEnd()
                    ToolExecutionResult.TextOutput(out, stats = listOf(StatItem("Variables", sol.size.toString())))
                }
            }
        } catch (e: Exception) {
            ToolExecutionResult.Error(e.message ?: "Unable to solve equation")
        }
    }
}

class QuadraticSolverTool @Inject constructor() : ZeltonTool {
    override val definition = StudentDescriptors.quadratic
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val a = request.optionString("a", "1").toDoubleOrNull() ?: return ToolExecutionResult.Error("Invalid coefficient a")
        val b = request.optionString("b", "-5").toDoubleOrNull() ?: return ToolExecutionResult.Error("Invalid coefficient b")
        val c = request.optionString("c", "6").toDoubleOrNull() ?: return ToolExecutionResult.Error("Invalid constant c")
        if (abs(a) < 1e-12) return ToolExecutionResult.Error("Coefficient 'a' must be non-zero for a quadratic equation")
        val d = b * b - 4 * a * c
        val vx = -b / (2 * a)
        val vy = a * vx * vx + b * vx + c
        val out = buildString {
            appendLine("Equation: ${StudentMathEngine.formatNum(a)}x² + ${StudentMathEngine.formatNum(b)}x + ${StudentMathEngine.formatNum(c)} = 0")
            appendLine("Discriminant (Δ = b² - 4ac): ${StudentMathEngine.formatNum(d)}")
            when {
                d > 1e-12 -> {
                    val r1 = (-b + sqrt(d)) / (2 * a)
                    val r2 = (-b - sqrt(d)) / (2 * a)
                    appendLine("Roots (Two distinct real roots):")
                    appendLine("• x₁ = ${StudentMathEngine.formatNum(r1)}")
                    appendLine("• x₂ = ${StudentMathEngine.formatNum(r2)}")
                }
                abs(d) <= 1e-12 -> {
                    val r = -b / (2 * a)
                    appendLine("Roots (One repeated real root): x = ${StudentMathEngine.formatNum(r)}")
                }
                else -> {
                    val real = -b / (2 * a)
                    val imag = sqrt(-d) / (2 * a)
                    appendLine("Roots (Complex conjugate pair):")
                    appendLine("• x₁ = ${StudentMathEngine.formatNum(real)} + ${StudentMathEngine.formatNum(abs(imag))}i")
                    appendLine("• x₂ = ${StudentMathEngine.formatNum(real)} - ${StudentMathEngine.formatNum(abs(imag))}i")
                }
            }
            appendLine("Vertex: (${StudentMathEngine.formatNum(vx)}, ${StudentMathEngine.formatNum(vy)})")
            appendLine("Axis of Symmetry: x = ${StudentMathEngine.formatNum(vx)}")
        }.trimEnd()
        return ToolExecutionResult.TextOutput(out, stats = listOf(StatItem("Δ", StudentMathEngine.formatNum(d))))
    }
}

class PhysicsUnitConverterTool @Inject constructor() : ZeltonTool {
    override val definition = StudentDescriptors.physicsUnits
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val v = request.textInput.trim().toDoubleOrNull()?.takeIf { it.isFinite() }
            ?: return ToolExecutionResult.Error("Enter a valid finite number")
        val q = request.optionString("quantity", "Energy")
        val src = request.optionString("sourceUnit", "SI Base")
        val out = when {
            q.startsWith("Energy") -> {
                val j = when {
                    src.startsWith("Kilo") -> v * 1000.0
                    src.startsWith("Alt 1") -> v * 4.184
                    src.startsWith("Alt 2") -> v * 1.602176634e-19
                    else -> v
                }
                buildString {
                    appendLine("Joules (J): ${StudentMathEngine.formatNum(j)}")
                    appendLine("Kilojoules (kJ): ${StudentMathEngine.formatNum(j / 1000.0)}")
                    appendLine("Calories (cal): ${StudentMathEngine.formatNum(j / 4.184)}")
                    appendLine("Kilocalories (kcal): ${StudentMathEngine.formatNum(j / 4184.0)}")
                    appendLine("Electronvolts (eV): ${String.format(Locale.US, "%.6e", j / 1.602176634e-19)}")
                    appendLine("Kilowatt-hours (kWh): ${String.format(Locale.US, "%.6e", j / 3.6e6)}")
                }.trimEnd()
            }
            q.startsWith("Force") -> {
                val n = when {
                    src.startsWith("Kilo") -> v * 1000.0
                    src.startsWith("Alt 1") -> v * 1e-5
                    src.startsWith("Alt 2") -> v * 4.448221615
                    else -> v
                }
                buildString {
                    appendLine("Newtons (N): ${StudentMathEngine.formatNum(n)}")
                    appendLine("Kilonewtons (kN): ${StudentMathEngine.formatNum(n / 1000.0)}")
                    appendLine("Dynes (dyn): ${StudentMathEngine.formatNum(n * 1e5)}")
                    appendLine("Pound-force (lbf): ${StudentMathEngine.formatNum(n / 4.448221615)}")
                }.trimEnd()
            }
            q.startsWith("Pressure") -> {
                val pa = when {
                    src.startsWith("Kilo") -> v * 1000.0
                    src.startsWith("Alt 1") -> v * 100_000.0
                    src.startsWith("Alt 2") -> v * 101_325.0
                    else -> v
                }
                buildString {
                    appendLine("Pascals (Pa): ${StudentMathEngine.formatNum(pa)}")
                    appendLine("Kilopascals (kPa): ${StudentMathEngine.formatNum(pa / 1000.0)}")
                    appendLine("Bar: ${StudentMathEngine.formatNum(pa / 100_000.0)}")
                    appendLine("Atmospheres (atm): ${StudentMathEngine.formatNum(pa / 101_325.0)}")
                    appendLine("PSI: ${StudentMathEngine.formatNum(pa / 6894.757)}")
                }.trimEnd()
            }
            else -> {
                val w = when {
                    src.startsWith("Kilo") -> v * 1000.0
                    src.startsWith("Alt 1") -> v * 745.699872
                    src.startsWith("Alt 2") -> v * 1_000_000.0
                    else -> v
                }
                buildString {
                    appendLine("Watts (W): ${StudentMathEngine.formatNum(w)}")
                    appendLine("Kilowatts (kW): ${StudentMathEngine.formatNum(w / 1000.0)}")
                    appendLine("Megawatts (MW): ${StudentMathEngine.formatNum(w / 1_000_000.0)}")
                    appendLine("Mechanical Horsepower (hp): ${StudentMathEngine.formatNum(w / 745.699872)}")
                }.trimEnd()
            }
        }
        return ToolExecutionResult.TextOutput(out)
    }
}

class ChemistryMolarityTool @Inject constructor() : ZeltonTool {
    override val definition = StudentDescriptors.chemistryMolarity
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val mode = request.optionString("mode", "Molarity from Mass & Volume")
        val a = request.optionString("massOrC1", "5.844").toDoubleOrNull()?.takeIf { it > 0 }
            ?: return ToolExecutionResult.Error("Enter positive first parameter")
        val b = request.optionString("molarMassOrV1", "58.44").toDoubleOrNull()?.takeIf { it > 0 }
            ?: return ToolExecutionResult.Error("Enter positive second parameter")
        val c = request.optionString("volumeOrC2", "0.5").toDoubleOrNull()?.takeIf { it > 0 }
            ?: return ToolExecutionResult.Error("Enter positive third parameter")

        val out = when {
            mode.startsWith("Dilution") -> {
                val v2 = (a * b) / c
                "Dilution (C₁V₁ = C₂V₂)\nV₂ = (${StudentMathEngine.formatNum(a)} × ${StudentMathEngine.formatNum(b)}) / ${StudentMathEngine.formatNum(c)} = ${StudentMathEngine.formatNum(v2)} mL\nAdd ${StudentMathEngine.formatNum((v2 - b).coerceAtLeast(0.0))} mL of solvent to ${StudentMathEngine.formatNum(b)} mL stock."
            }
            mode.startsWith("Required") -> {
                // a = target M, b = molar mass (g/mol), c = volume (L)
                val moles = a * c
                val grams = moles * b
                "Required Solute Mass\nMoles needed (n = M·V): ${StudentMathEngine.formatNum(moles)} mol\nMass needed (m = n·MM): ${StudentMathEngine.formatNum(grams)} g"
            }
            else -> {
                val moles = a / b
                val molarity = moles / c
                "Molarity Calculation\nMoles of solute (n = m/MM): ${StudentMathEngine.formatNum(moles)} mol\nMolarity (M = n/V): ${StudentMathEngine.formatNum(molarity)} mol/L (M)"
            }
        }
        return ToolExecutionResult.TextOutput(out)
    }
}

class PeriodicTableExplorerTool @Inject constructor() : ZeltonTool {
    override val definition = StudentDescriptors.periodicTable
    override suspend fun execute(request: ToolExecutionRequest, onProgress: (Float, String) -> Unit): ToolExecutionResult {
        val q = request.textInput.trim().lowercase(Locale.ROOT)
        val cat = request.optionString("categoryFilter", "All")
        val matches = PeriodicTableData.elements.filter { el ->
            val catMatch = cat == "All" || el.category.equals(cat, ignoreCase = true)
            val queryMatch = if (q.isEmpty()) true else {
                el.name.lowercase(Locale.ROOT).contains(q) ||
                    el.symbol.lowercase(Locale.ROOT) == q ||
                    el.number.toString() == q ||
                    el.category.lowercase(Locale.ROOT).contains(q)
            }
            catMatch && queryMatch
        }
        if (matches.isEmpty()) return ToolExecutionResult.Error("No element matched '$q' in category '$cat'")
        val out = if (matches.size <= 5) {
            matches.joinToString("\n\n") { el ->
                """
                ${el.number}. ${el.name} (${el.symbol})
                • Atomic Mass: ${el.atomicMass} u
                • Category: ${el.category}
                • Group / Period: ${el.group?.toString() ?: "f-block"} / ${el.period}
                • Electron Config: ${el.electronConfig}
                • Electronegativity: ${el.electronegativity}
                """.trimIndent()
            }
        } else {
            matches.joinToString("\n") { el ->
                "${el.number.toString().padStart(3)} | ${el.symbol.padEnd(2)} | ${el.name.padEnd(14)} | ${el.atomicMass.padEnd(8)} | ${el.category}"
            }
        }
        return ToolExecutionResult.TextOutput(out, stats = listOf(StatItem("Matches", matches.size.toString()), StatItem("Total", "118")))
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class StudentToolsBindModule {
    @Binds @IntoMap @StringKey("student_gpa") abstract fun b1(t: GpaCalculatorTool): ZeltonTool
    @Binds @IntoMap @StringKey("student_cgpa") abstract fun b2(t: CgpaCalculatorTool): ZeltonTool
    @Binds @IntoMap @StringKey("student_sgpa") abstract fun b3(t: SgpaCalculatorTool): ZeltonTool
    @Binds @IntoMap @StringKey("student_pct_to_cgpa") abstract fun b4(t: PercentageToCgpaTool): ZeltonTool
    @Binds @IntoMap @StringKey("student_marks_pct") abstract fun b5(t: MarksPercentageTool): ZeltonTool
    @Binds @IntoMap @StringKey("student_exam_grade") abstract fun b6(t: ExamGradeCalculatorTool): ZeltonTool
    @Binds @IntoMap @StringKey("student_attendance") abstract fun b7(t: AttendanceCalculatorTool): ZeltonTool
    @Binds @IntoMap @StringKey("student_req_attendance") abstract fun b8(t: RequiredAttendanceTool): ZeltonTool
    @Binds @IntoMap @StringKey("student_timetable") abstract fun b9(t: StudyTimetableTool): ZeltonTool
    @Binds @IntoMap @StringKey("student_planner") abstract fun b10(t: StudyPlannerTool): ZeltonTool
    @Binds @IntoMap @StringKey("student_pomodoro") abstract fun b11(t: PomodoroTimerTool): ZeltonTool
    @Binds @IntoMap @StringKey("student_exam_countdown") abstract fun b12(t: ExamCountdownTool): ZeltonTool
    @Binds @IntoMap @StringKey("student_assignment_tracker") abstract fun b13(t: AssignmentTrackerTool): ZeltonTool
    @Binds @IntoMap @StringKey("student_flashcard_creator") abstract fun b14(t: FlashcardCreatorTool): ZeltonTool
    @Binds @IntoMap @StringKey("student_flashcard_quiz") abstract fun b15(t: FlashcardQuizTool): ZeltonTool
    @Binds @IntoMap @StringKey("student_mcq_quiz") abstract fun b16(t: McqQuizGeneratorTool): ZeltonTool
    @Binds @IntoMap @StringKey("student_random_question") abstract fun b17(t: RandomQuestionGeneratorTool): ZeltonTool
    @Binds @IntoMap @StringKey("student_formula_sheet") abstract fun b18(t: FormulaSheetCreatorTool): ZeltonTool
    @Binds @IntoMap @StringKey("student_sci_calc") abstract fun b19(t: ScientificCalculatorTool): ZeltonTool
    @Binds @IntoMap @StringKey("student_matrix_calc") abstract fun b20(t: MatrixCalculatorTool): ZeltonTool
    @Binds @IntoMap @StringKey("student_equation_solver") abstract fun b21(t: EquationSolverTool): ZeltonTool
    @Binds @IntoMap @StringKey("student_quadratic") abstract fun b22(t: QuadraticSolverTool): ZeltonTool
    @Binds @IntoMap @StringKey("student_physics_units") abstract fun b23(t: PhysicsUnitConverterTool): ZeltonTool
    @Binds @IntoMap @StringKey("student_chemistry_molarity") abstract fun b24(t: ChemistryMolarityTool): ZeltonTool
    @Binds @IntoMap @StringKey("student_periodic_table") abstract fun b25(t: PeriodicTableExplorerTool): ZeltonTool
}

@Module
@InstallIn(SingletonComponent::class)
object StudentDescriptorsModule {
    @Provides
    @ElementsIntoSet
    fun provideStudentDescriptors(): Set<ToolDefinition> = StudentDescriptors.all.toSet()
}
