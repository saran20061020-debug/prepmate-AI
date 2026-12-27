package com.example.data

import com.example.model.AptitudeQuestion
import com.example.model.Difficulty
import com.example.model.InterviewQuestion

object QuestionBank {

    val interviewCategories = listOf(
        "All", "HR", "Java", "Python", "C", "SQL", "React", "JavaScript", "HTML/CSS", "Saved"
    )

    val aptitudeCategories = listOf(
        "Mixed", "Quantitative", "Logical", "Verbal"
    )

    val interviewQuestions: List<InterviewQuestion> = listOf(
        // HR & Behavioral
        InterviewQuestion(
            id = "int_hr_01",
            category = "HR",
            difficulty = Difficulty.EASY,
            question = "Tell me about yourself.",
            modelAnswer = "Start with your current degree and core technical focus, highlight 1–2 practical projects with measurable impact, mention key tools you enjoy working with, and close with why you're excited about this role and how you can contribute.",
            keyPoints = listOf("Present → Past → Future structure", "Keep it under 90 seconds", "Mention 1 real project outcome", "Tailor closing to the company"),
            followUpHint = "Which project taught you the most difficult lesson?"
        ),
        InterviewQuestion(
            id = "int_hr_02",
            category = "HR",
            difficulty = Difficulty.EASY,
            question = "What are your greatest strengths and one area you are improving?",
            modelAnswer = "Pick a genuine strength backed by a brief example (e.g., structured debugging or quick learning). For the improvement area, choose a real skill you actively work on—like delegating earlier or refining system-design estimates—and share the concrete habit you use to grow.",
            keyPoints = listOf("Avoid clichés like perfectionism", "Use one concrete story", "Show self-awareness and active growth"),
            followUpHint = "How do you measure progress on that improvement area?"
        ),
        InterviewQuestion(
            id = "int_hr_03",
            category = "HR",
            difficulty = Difficulty.MEDIUM,
            question = "Describe a challenging team conflict and how you resolved it.",
            modelAnswer = "Use the STAR method: explain the project goal, describe the technical or timeline disagreement calmly without blaming teammates, highlight how you listened and proposed a data-backed compromise, and finish with the shipped outcome and strengthened collaboration.",
            keyPoints = listOf("STAR framework (Situation, Task, Action, Result)", "Stay neutral and empathetic", "Focus on facts over ego"),
            followUpHint = "What would you do differently if it happened again?"
        ),
        InterviewQuestion(
            id = "int_hr_04",
            category = "HR",
            difficulty = Difficulty.EASY,
            question = "Why do you want to join our company?",
            modelAnswer = "Connect a specific product, engineering practice, or mission of the company to your own skills and career goals. Show you researched them and explain how your background aligns with the value they deliver.",
            keyPoints = listOf("Reference a real product or domain", "Align with your learning goals", "Show long-term curiosity"),
            followUpHint = "Where do you see your technical skills in 2 years?"
        ),

        // Java
        InterviewQuestion(
            id = "int_java_01",
            category = "Java",
            difficulty = Difficulty.EASY,
            question = "Explain the four pillars of Object-Oriented Programming in Java.",
            modelAnswer = "Encapsulation bundles state and behavior while restricting direct access via private fields and getters/setters. Inheritance lets subclasses reuse and extend superclass behavior. Polymorphism enables one interface to take multiple forms via overriding and overloading. Abstraction hides implementation details using abstract classes and interfaces.",
            keyPoints = listOf("Encapsulation", "Inheritance", "Polymorphism (compile-time vs runtime)", "Abstraction (interface vs abstract class)"),
            followUpHint = "When would you choose composition over inheritance?"
        ),
        InterviewQuestion(
            id = "int_java_02",
            category = "Java",
            difficulty = Difficulty.MEDIUM,
            question = "What is the difference between HashMap and ConcurrentHashMap?",
            modelAnswer = "HashMap is not thread-safe and allows one null key and multiple null values, offering fast single-threaded O(1) average access. ConcurrentHashMap is thread-safe using fine-grained locking/CAS operations without locking the entire map, and it forbids null keys and values to avoid ambiguity in concurrent reads.",
            keyPoints = listOf("Thread safety", "Null key/value rules", "Bucket-level locking vs full lock", "Use ConcurrentHashMap for multithreaded caches"),
            followUpHint = "How does HashMap handle hash collisions in Java 8+?"
        ),
        InterviewQuestion(
            id = "int_java_03",
            category = "Java",
            difficulty = Difficulty.EASY,
            question = "Compare String, StringBuilder, and StringBuffer.",
            modelAnswer = "String is immutable, so every modification creates a new object in memory. StringBuilder is mutable and not synchronized, making it the fastest choice for single-threaded string concatenation. StringBuffer is mutable and synchronized, safe for concurrent threads but slightly slower due to lock overhead.",
            keyPoints = listOf("Immutability & String Pool", "Thread safety", "Performance in loops"),
            followUpHint = "Why are Strings immutable in Java?"
        ),
        InterviewQuestion(
            id = "int_java_04",
            category = "Java",
            difficulty = Difficulty.HARD,
            question = "How does Java Garbage Collection work and what are GC roots?",
            modelAnswer = "JVM garbage collection automatically frees heap objects no longer reachable from GC roots—such as active thread stacks, static fields, and JNI references. Generational collectors like G1 split the heap into Young (Eden + Survivor) and Old regions so short-lived objects are collected cheaply and frequently.",
            keyPoints = listOf("Reachability analysis", "GC Roots definition", "Young vs Old generation", "G1 / stop-the-world pauses"),
            followUpHint = "What causes a memory leak even with garbage collection?"
        ),

        // Python
        InterviewQuestion(
            id = "int_py_01",
            category = "Python",
            difficulty = Difficulty.EASY,
            question = "What is the difference between a list and a tuple in Python?",
            modelAnswer = "Lists are mutable dynamic arrays using square brackets [], ideal when elements change frequently. Tuples are immutable sequences using parentheses (), slightly faster and memory-efficient, and can be used as dictionary keys when they contain only hashable elements.",
            keyPoints = listOf("Mutability", "Syntax [] vs ()", "Hashability for dict keys", "Memory & performance"),
            followUpHint = "Can a tuple hold a mutable list inside it?"
        ),
        InterviewQuestion(
            id = "int_py_02",
            category = "Python",
            difficulty = Difficulty.MEDIUM,
            question = "What are Python decorators and where are they useful?",
            modelAnswer = "A decorator is a higher-order function that wraps another function or class to extend its behavior without modifying its source code, applied with the @syntax. Common uses include authentication checks, logging, caching (functools.lru_cache), timing, and retry logic.",
            keyPoints = listOf("First-class functions", "@wrapper syntax", "Use functools.wraps to preserve metadata", "Real-world use cases"),
            followUpHint = "How do you write a decorator that accepts arguments?"
        ),
        InterviewQuestion(
            id = "int_py_03",
            category = "Python",
            difficulty = Difficulty.MEDIUM,
            question = "Explain the Global Interpreter Lock (GIL) in CPython.",
            modelAnswer = "The GIL is a mutex in CPython that allows only one native thread to execute Python bytecode at a time. It simplifies memory management for C extensions, meaning CPU-bound tasks benefit more from multiprocessing, while I/O-bound tasks still scale well with threading or asyncio.",
            keyPoints = listOf("Only one thread runs bytecode at once", "I/O-bound vs CPU-bound impact", "multiprocessing vs threading vs asyncio"),
            followUpHint = "When is asyncio preferred over threads?"
        ),

        // C
        InterviewQuestion(
            id = "int_c_01",
            category = "C",
            difficulty = Difficulty.EASY,
            question = "What is a pointer in C, and what is a dangling pointer?",
            modelAnswer = "A pointer stores the memory address of another variable. A dangling pointer points to memory that has already been freed or has gone out of scope—dereferencing it causes undefined behavior or crashes. Setting pointers to NULL after free() prevents accidental reuse.",
            keyPoints = listOf("Stores address using & and *", "Freed or out-of-scope memory", "Mitigate by setting ptr = NULL"),
            followUpHint = "How does a dangling pointer differ from a memory leak?"
        ),
        InterviewQuestion(
            id = "int_c_02",
            category = "C",
            difficulty = Difficulty.MEDIUM,
            question = "Explain malloc, calloc, realloc, and free in C.",
            modelAnswer = "malloc allocates uninitialized bytes on the heap; calloc allocates contiguous zero-initialized blocks; realloc resizes an existing heap block while preserving content; free releases allocated heap memory back to the system to prevent leaks.",
            keyPoints = listOf("Uninitialized vs zero-initialized", "Always check NULL return", "Pair every allocation with free()"),
            followUpHint = "Stack memory vs Heap memory lifetime?"
        ),
        InterviewQuestion(
            id = "int_c_03",
            category = "C",
            difficulty = Difficulty.EASY,
            question = "What is the difference between struct and union in C?",
            modelAnswer = "In a struct, every member gets its own separate memory space, so total size is the sum of members plus alignment padding. In a union, all members share the same memory location, so its size equals the largest member and only one member holds a meaningful value at a time.",
            keyPoints = listOf("Separate vs shared memory", "Memory size calculation", "Padding & alignment"),
            followUpHint = "Give a real-world use case for a union."
        ),

        // SQL
        InterviewQuestion(
            id = "int_sql_01",
            category = "SQL",
            difficulty = Difficulty.EASY,
            question = "Explain INNER JOIN, LEFT JOIN, RIGHT JOIN, and FULL OUTER JOIN.",
            modelAnswer = "INNER JOIN returns only rows with matching keys in both tables. LEFT JOIN returns all left rows plus matches from the right (NULL if unmatched). RIGHT JOIN returns all right rows plus matches from the left. FULL OUTER JOIN returns all rows from both tables, filling missing matches with NULL.",
            keyPoints = listOf("Matched vs unmatched rows", "NULL padding behavior", "Practical table example"),
            followUpHint = "When would you use a SELF JOIN?"
        ),
        InterviewQuestion(
            id = "int_sql_02",
            category = "SQL",
            difficulty = Difficulty.MEDIUM,
            question = "What is the difference between WHERE and HAVING clauses?",
            modelAnswer = "WHERE filters individual rows before grouping (GROUP BY) and cannot use aggregate functions like SUM or COUNT. HAVING filters grouped results after GROUP BY runs and is designed for conditions on aggregate metrics (e.g., HAVING COUNT(*) > 5).",
            keyPoints = listOf("Execution order: WHERE → GROUP BY → HAVING", "Row filter vs group filter", "Aggregates allowed only in HAVING"),
            followUpHint = "Write a quick query finding departments with over 5 employees."
        ),
        InterviewQuestion(
            id = "int_sql_03",
            category = "SQL",
            difficulty = Difficulty.MEDIUM,
            question = "What is database normalization (1NF, 2NF, 3NF)?",
            modelAnswer = "Normalization organizes relational tables to reduce redundancy and update anomalies. 1NF requires atomic column values. 2NF eliminates partial dependencies on composite keys. 3NF removes transitive dependencies so non-key columns depend strictly on the primary key.",
            keyPoints = listOf("Reduce redundancy & anomalies", "1NF: atomic values", "2NF: no partial dependency", "3NF: no transitive dependency"),
            followUpHint = "When might you intentionally denormalize a table?"
        ),
        InterviewQuestion(
            id = "int_sql_04",
            category = "SQL",
            difficulty = Difficulty.HARD,
            question = "What are ACID properties in database transactions?",
            modelAnswer = "Atomicity ensures all operations succeed together or roll back entirely. Consistency keeps the database moving between valid constraint states. Isolation prevents concurrent transactions from interfering improperly. Durability guarantees committed data survives crashes or power loss.",
            keyPoints = listOf("Atomicity", "Consistency", "Isolation levels", "Durability via WAL/logs"),
            followUpHint = "What is a dirty read vs a phantom read?"
        ),

        // React
        InterviewQuestion(
            id = "int_react_01",
            category = "React",
            difficulty = Difficulty.EASY,
            question = "What is the Virtual DOM and how does reconciliation work in React?",
            modelAnswer = "The Virtual DOM is a lightweight in-memory JavaScript representation of the real DOM. When state changes, React builds a new tree, diffs it against the previous one using keys and element types (reconciliation), and batches minimal updates to the real DOM for smooth performance.",
            keyPoints = listOf("In-memory tree copy", "Diffing algorithm", "Importance of stable key props", "Batched real DOM commits"),
            followUpHint = "Why shouldn't you use array index as a key for dynamic lists?"
        ),
        InterviewQuestion(
            id = "int_react_02",
            category = "React",
            difficulty = Difficulty.MEDIUM,
            question = "Compare useState, useEffect, and useMemo hooks.",
            modelAnswer = "useState stores reactive component state and triggers re-renders on update. useEffect runs side effects (API calls, subscriptions, timers) after paint and cleans up on unmount or dependency change. useMemo caches the result of an expensive computation between renders until its dependencies change.",
            keyPoints = listOf("State vs side effects vs memoization", "Dependency array pitfalls", "Cleanup function in useEffect"),
            followUpHint = "What happens if you omit the dependency array in useEffect?"
        ),
        InterviewQuestion(
            id = "int_react_03",
            category = "React",
            difficulty = Difficulty.MEDIUM,
            question = "What is the difference between frontend and backend development?",
            modelAnswer = "Frontend covers the client-side UI, layout, accessibility, and user interactions running in the browser or mobile app (e.g., React, HTML/CSS, Jetpack Compose). Backend runs on servers handling business logic, APIs, authentication, security, and databases (e.g., FastAPI, Node.js, SQL).",
            keyPoints = listOf("Client-side UI vs server-side logic", "Communication via REST/GraphQL APIs", "Security & validation on backend"),
            followUpHint = "Why must input validation always be repeated on the backend?"
        ),

        // JavaScript
        InterviewQuestion(
            id = "int_js_01",
            category = "JavaScript",
            difficulty = Difficulty.EASY,
            question = "Explain var, let, and const in JavaScript.",
            modelAnswer = "var is function-scoped and hoisted with undefined, allowing accidental re-declaration. let and const are block-scoped and sit in the Temporal Dead Zone before initialization. let permits reassignment, while const prevents reassigning the binding (though object properties remain mutable).",
            keyPoints = listOf("Function vs block scope", "Hoisting & TDZ", "Reassignment vs immutability"),
            followUpHint = "Can you push items into a const array?"
        ),
        InterviewQuestion(
            id = "int_js_02",
            category = "JavaScript",
            difficulty = Difficulty.MEDIUM,
            question = "What is a closure in JavaScript?",
            modelAnswer = "A closure is a function bundled with references to its lexical environment—it remembers variables from its outer scope even after the outer function has returned. Closures enable data privacy, factory functions, event handlers, and memoization.",
            keyPoints = listOf("Lexical scoping", "Retains outer variables", "Data encapsulation / counters"),
            followUpHint = "How do closures affect memory if references are kept forever?"
        ),
        InterviewQuestion(
            id = "int_js_03",
            category = "JavaScript",
            difficulty = Difficulty.HARD,
            question = "How does the JavaScript Event Loop prioritize microtasks vs macrotasks?",
            modelAnswer = "JavaScript runs synchronously on a single call stack. When the stack empties, the Event Loop drains the entire microtask queue (Promise .then/.catch, queueMicrotask) before pulling the next single macrotask (setTimeout, I/O events, UI rendering).",
            keyPoints = listOf("Call stack runs first", "All microtasks drain before 1 macrotask", "Promise resolves before setTimeout(..., 0)"),
            followUpHint = "Predict the console output order of Promise.resolve vs setTimeout 0."
        ),

        // HTML/CSS
        InterviewQuestion(
            id = "int_web_01",
            category = "HTML/CSS",
            difficulty = Difficulty.EASY,
            question = "What is semantic HTML and why does it matter?",
            modelAnswer = "Semantic HTML uses meaningful tags like <header>, <nav>, <main>, <article>, <section>, and <footer> instead of generic <div> elements. It improves accessibility for screen readers, boosts SEO indexing, and makes code clearer for teams to maintain.",
            keyPoints = listOf("Screen reader accessibility", "SEO value", "Code readability"),
            followUpHint = "When should you use <button> instead of <div> with onClick?"
        ),
        InterviewQuestion(
            id = "int_web_02",
            category = "HTML/CSS",
            difficulty = Difficulty.EASY,
            question = "Compare CSS Flexbox and CSS Grid.",
            modelAnswer = "Flexbox is one-dimensional, designed to align and distribute items along a single row or column (great for navbars, cards, centering). CSS Grid is two-dimensional, defining explicit rows and columns simultaneously (ideal for full page layouts and dashboards).",
            keyPoints = listOf("1D (Flexbox) vs 2D (Grid)", "Can combine both cleanly", "Responsive sizing with fr / minmax"),
            followUpHint = "Explain the CSS Box Model (content, padding, border, margin)."
        )
    )

    val aptitudeQuestions: List<AptitudeQuestion> = listOf(
        // Quantitative Aptitude
        AptitudeQuestion(
            id = "apt_q_01",
            category = "Quantitative",
            difficulty = Difficulty.EASY,
            question = "A train travels 120 km in 2 hours. What is its average speed?",
            options = listOf("45 km/hr", "60 km/hr", "75 km/hr", "80 km/hr"),
            correctIndex = 1,
            solution = "Average Speed = Total Distance / Total Time = 120 km / 2 hr = 60 km/hr.",
            shortcutTip = "Always double-check matching units (km with hr, m with s) before dividing."
        ),
        AptitudeQuestion(
            id = "apt_q_02",
            category = "Quantitative",
            difficulty = Difficulty.EASY,
            question = "If a shirt marked at ₹1,000 is sold after a 20% discount, what is the selling price?",
            options = listOf("₹750", "₹800", "₹820", "₹850"),
            correctIndex = 1,
            solution = "Discount = 20% of 1000 = ₹200. Selling Price = 1000 - 200 = ₹800.",
            shortcutTip = "Multiply directly by (1 - 0.20) = 0.8 to skip the subtraction step."
        ),
        AptitudeQuestion(
            id = "apt_q_03",
            category = "Quantitative",
            difficulty = Difficulty.MEDIUM,
            question = "A can finish a task in 12 days and B in 18 days. Working together, how many days will they take?",
            options = listOf("6.5 days", "7.2 days", "8 days", "9 days"),
            correctIndex = 1,
            solution = "Combined rate = 1/12 + 1/18 = (3 + 2)/36 = 5/36 work/day. Total time = 36/5 = 7.2 days.",
            shortcutTip = "Use the product-over-sum shortcut: (A × B) / (A + B) = (12 × 18) / 30 = 216 / 30 = 7.2."
        ),
        AptitudeQuestion(
            id = "apt_q_04",
            category = "Quantitative",
            difficulty = Difficulty.MEDIUM,
            question = "What is the compound interest on ₹10,000 at 10% per annum for 2 years, compounded annually?",
            options = listOf("₹2,000", "₹2,100", "₹2,200", "₹2,050"),
            correctIndex = 1,
            solution = "Amount = 10000 × (1.1)² = 10000 × 1.21 = ₹12,100. CI = 12,100 - 10,000 = ₹2,100.",
            shortcutTip = "For 2 years, effective % = r + r + (r²/100) = 10 + 10 + 1 = 21%."
        ),
        AptitudeQuestion(
            id = "apt_q_05",
            category = "Quantitative",
            difficulty = Difficulty.EASY,
            question = "The ratio of boys to girls in a class is 3:5. If there are 40 students total, how many are girls?",
            options = listOf("15", "20", "24", "25"),
            correctIndex = 3,
            solution = "Total parts = 3 + 5 = 8. Each part = 40 / 8 = 5. Girls = 5 × 5 = 25.",
            shortcutTip = "Divide total by sum of ratio parts immediately to find the unit multiplier."
        ),
        AptitudeQuestion(
            id = "apt_q_06",
            category = "Quantitative",
            difficulty = Difficulty.MEDIUM,
            question = "A 150 m long train passes a pole in 15 seconds. What is its speed in km/hr?",
            options = listOf("32 km/hr", "36 km/hr", "40 km/hr", "45 km/hr"),
            correctIndex = 1,
            solution = "Speed = 150 / 15 = 10 m/s. Convert to km/hr: 10 × (18/5) = 36 km/hr.",
            shortcutTip = "Remember: m/s → km/hr multiply by 18/5; km/hr → m/s multiply by 5/18."
        ),
        AptitudeQuestion(
            id = "apt_q_07",
            category = "Quantitative",
            difficulty = Difficulty.MEDIUM,
            question = "Two dice are rolled together. What is the probability of getting a sum of 7?",
            options = listOf("1/6", "1/9", "1/12", "5/36"),
            correctIndex = 0,
            solution = "Total outcomes = 36. Favorable pairs: (1,6),(2,5),(3,4),(4,3),(5,2),(6,1) = 6. Probability = 6/36 = 1/6.",
            shortcutTip = "Sum of 7 is the peak probability with 6 pairs out of 36."
        ),
        AptitudeQuestion(
            id = "apt_q_08",
            category = "Quantitative",
            difficulty = Difficulty.HARD,
            question = "The average age of 5 friends is 22 years. When a 6th friend joins, the average becomes 23. How old is the 6th friend?",
            options = listOf("25", "27", "28", "29"),
            correctIndex = 2,
            solution = "Initial sum = 5 × 22 = 110. New sum = 6 × 23 = 138. 6th friend = 138 - 110 = 28 years.",
            shortcutTip = "New age = Old average + (New count × Increase) = 22 + (6 × 1) = 28."
        ),

        // Logical Reasoning
        AptitudeQuestion(
            id = "apt_l_01",
            category = "Logical",
            difficulty = Difficulty.EASY,
            question = "Find the next number in the series: 2, 6, 12, 20, 30, ?",
            options = listOf("40", "42", "44", "46"),
            correctIndex = 1,
            solution = "Differences increase by 2 each step: +4, +6, +8, +10, so next is +12 → 30 + 12 = 42.",
            shortcutTip = "Notice pattern n(n+1): 1×2, 2×3, 3×4, 4×5, 5×6, next 6×7 = 42."
        ),
        AptitudeQuestion(
            id = "apt_l_02",
            category = "Logical",
            difficulty = Difficulty.EASY,
            question = "If CODE is written as DPEF, how is JAVA written in the same pattern?",
            options = listOf("KBWB", "IBUB", "KCWC", "KBXA"),
            correctIndex = 0,
            solution = "Each letter shifts forward by +1: J→K, A→B, V→W, A→B giving KBWB.",
            shortcutTip = "Check the first and last letters first to eliminate distractors fast."
        ),
        AptitudeQuestion(
            id = "apt_l_03",
            category = "Logical",
            difficulty = Difficulty.MEDIUM,
            question = "Pointing to a photo, Arjun says: 'He is the only son of my grandfather's only son.' Who is in the photo?",
            options = listOf("Arjun's uncle", "Arjun's father", "Arjun himself", "Arjun's cousin"),
            correctIndex = 2,
            solution = "Grandfather's only son = Arjun's father. The only son of Arjun's father = Arjun himself.",
            shortcutTip = "Solve blood relations backwards from the end of the sentence."
        ),
        AptitudeQuestion(
            id = "apt_l_04",
            category = "Logical",
            difficulty = Difficulty.MEDIUM,
            question = "Priya walks 10 m North, turns right and walks 10 m, then turns right and walks 10 m. How far is she from her start?",
            options = listOf("0 m", "10 m", "14 m", "20 m"),
            correctIndex = 1,
            solution = "She moves 10 m N, 10 m E, then 10 m S. Net vertical displacement = 0, net horizontal = 10 m East.",
            shortcutTip = "Cancel opposite directions (N cancels S, E cancels W) to find displacement instantly."
        ),
        AptitudeQuestion(
            id = "apt_l_05",
            category = "Logical",
            difficulty = Difficulty.EASY,
            question = "Find the odd one out: 16, 25, 36, 48, 64",
            options = listOf("25", "36", "48", "64"),
            correctIndex = 2,
            solution = "16 (4²), 25 (5²), 36 (6²), and 64 (8²) are perfect squares; 48 is not.",
            shortcutTip = "Always scan for squares, cubes, or primes before checking differences."
        ),
        AptitudeQuestion(
            id = "apt_l_06",
            category = "Logical",
            difficulty = Difficulty.MEDIUM,
            question = "At 3:00 PM, what is the angle between the hour hand and minute hand of a clock?",
            options = listOf("60°", "75°", "90°", "120°"),
            correctIndex = 2,
            solution = "At 3:00, minute hand is at 12 and hour hand at 3. Each hour mark is 30°, so 3 × 30° = 90°.",
            shortcutTip = "General formula: |30H − 5.5M|."
        ),
        AptitudeQuestion(
            id = "apt_l_07",
            category = "Logical",
            difficulty = Difficulty.HARD,
            question = "All engineers are problem solvers. Some problem solvers are designers. Which conclusion MUST be true?",
            options = listOf(
                "All engineers are designers",
                "Some designers are engineers",
                "Every engineer is a problem solver",
                "No designer is an engineer"
            ),
            correctIndex = 2,
            solution = "The first premise explicitly guarantees every engineer lies inside the problem solver set. No overlap between engineers and designers is guaranteed.",
            shortcutTip = "Draw two quick Venn circles; eliminate any conclusion that fails even one valid diagram."
        ),
        AptitudeQuestion(
            id = "apt_l_08",
            category = "Logical",
            difficulty = Difficulty.MEDIUM,
            question = "Find the missing term: 3, 9, 27, ?, 243",
            options = listOf("54", "72", "81", "90"),
            correctIndex = 2,
            solution = "Each term multiplies by 3: 3¹, 3², 3³, 3⁴ = 81, 3⁵ = 243.",
            shortcutTip = "When numbers jump rapidly, test geometric ratios first."
        ),

        // Verbal Ability
        AptitudeQuestion(
            id = "apt_v_01",
            category = "Verbal",
            difficulty = Difficulty.EASY,
            question = "Choose the synonym closest in meaning to 'RESILIENT':",
            options = listOf("Fragile", "Adaptable", "Silent", "Ordinary"),
            correctIndex = 1,
            solution = "'Resilient' means able to recover quickly from difficulties; 'Adaptable' is the closest positive match among the options.",
            shortcutTip = "Eliminate direct antonyms (Fragile) and unrelated tone words immediately."
        ),
        AptitudeQuestion(
            id = "apt_v_02",
            category = "Verbal",
            difficulty = Difficulty.EASY,
            question = "Choose the antonym of 'CONCISE':",
            options = listOf("Brief", "Verbose", "Clear", "Accurate"),
            correctIndex = 1,
            solution = "'Concise' means giving information clearly in few words. 'Verbose' means using more words than needed.",
            shortcutTip = "Recall 'Verb' = words → Verbose = wordy."
        ),
        AptitudeQuestion(
            id = "apt_v_03",
            category = "Verbal",
            difficulty = Difficulty.EASY,
            question = "Fill in the blank: Neither the manager nor the developers _____ happy with the sudden deadline.",
            options = listOf("is", "was", "were", "has been"),
            correctIndex = 2,
            solution = "With 'neither...nor', the verb agrees with the nearest subject ('developers', plural), so 'were' is correct.",
            shortcutTip = "Proximity rule: match the verb to the noun closest to the blank."
        ),
        AptitudeQuestion(
            id = "apt_v_04",
            category = "Verbal",
            difficulty = Difficulty.MEDIUM,
            question = "Identify the grammatically correct sentence:",
            options = listOf(
                "She don't like debugging legacy code.",
                "Each of the candidates have submitted a resume.",
                "The team presented its solution confidently.",
                "He is good in writing SQL queries."
            ),
            correctIndex = 2,
            solution = "'The team' as a single unit takes 'its'. 'Each' takes singular 'has', 'she' takes 'doesn't', and 'good at' is the right idiom.",
            shortcutTip = "Spot preposition idioms ('good at') and singular pronouns ('each → has')."
        ),
        AptitudeQuestion(
            id = "apt_v_05",
            category = "Verbal",
            difficulty = Difficulty.MEDIUM,
            question = "What does the idiom 'hit the ground running' mean?",
            options = listOf(
                "To fail immediately on a task",
                "To start something energetically and effectively",
                "To take a long break first",
                "To switch jobs unexpectedly"
            ),
            correctIndex = 1,
            solution = "It means beginning a new project or job productively with immediate energy and momentum.",
            shortcutTip = "Picture an athlete already in stride—productive from minute one."
        ),
        AptitudeQuestion(
            id = "apt_v_06",
            category = "Verbal",
            difficulty = Difficulty.MEDIUM,
            question = "Choose the correctly spelled word:",
            options = listOf("Accomodate", "Acommodate", "Accommodate", "Acomodate"),
            correctIndex = 2,
            solution = "'Accommodate' has double 'c' and double 'm' (a-c-c-o-m-m-o-d-a-t-e).",
            shortcutTip = "Mnemonic: two Cots (cc) and two Mattresses (mm) accommodate guests."
        ),
        AptitudeQuestion(
            id = "apt_v_07",
            category = "Verbal",
            difficulty = Difficulty.HARD,
            question = "Select the best word to complete: 'Her explanation was so _____ that even non-technical stakeholders understood the architecture.'",
            options = listOf("obscure", "lucid", "ambiguous", "cryptic"),
            correctIndex = 1,
            solution = "'Lucid' means expressed clearly and easy to understand; the other three words mean unclear or confusing.",
            shortcutTip = "Three options are synonyms (obscure, ambiguous, cryptic) — pick the odd one out!"
        ),
        AptitudeQuestion(
            id = "apt_v_08",
            category = "Verbal",
            difficulty = Difficulty.EASY,
            question = "Spot the error: 'He returned back to the office after lunch.'",
            options = listOf("He returned", "back", "to the office", "after lunch"),
            correctIndex = 1,
            solution = "'Returned' already means 'came back', so 'back' is redundant.",
            shortcutTip = "Watch for common redundancies: 'return back', 'repeat again', 'revert back'."
        )
    )
}
