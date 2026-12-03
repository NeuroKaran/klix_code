package com.klix.code.editor

/**
 * Supported programming and markup languages in Klix Code.
 */
enum class KlixLanguageId {
    PYTHON,
    KOTLIN,
    JAVA,
    JAVASCRIPT,
    TYPESCRIPT,
    C,
    CPP,
    RUST,
    GO,
    SHELL,
    JSON,
    HTML,
    XML,
    CSS,
    YAML,
    TOML,
    MARKDOWN,
    SQL,
    PLAIN_TEXT
}

/**
 * Declarative syntax and indentation specification for a language.
 */
data class LanguageSpec(
    val id: KlixLanguageId,
    val displayName: String,
    val extensions: Set<String>,
    val indentSize: Int = 4,
    val useTabs: Boolean = false,
    val lineCommentPrefixes: List<String> = emptyList(),
    val blockCommentStart: String? = null,
    val blockCommentEnd: String? = null,
    val keywords: Set<String> = emptySet(),
    val typeKeywords: Set<String> = emptySet(),
    val constants: Set<String> = emptySet(),
    val builtins: Set<String> = emptySet(),
    val supportsTripleQuotes: Boolean = false,
    val supportsBacktickStrings: Boolean = false,
    val supportsSingleQuoteStrings: Boolean = true,
    val supportsAnnotations: Boolean = false,
    val supportsPreprocessor: Boolean = false,
    val supportsShellVars: Boolean = false,
    val indentTriggerColon: Boolean = false,
    val braceBased: Boolean = false,
    val tagBased: Boolean = false,
    val caseInsensitiveKeywords: Boolean = false
)

/**
 * Registry resolving file extensions and Markdown language tags to [LanguageSpec] definitions.
 */
object LanguageRegistry {

    val PYTHON = LanguageSpec(
        id = KlixLanguageId.PYTHON,
        displayName = "Python",
        extensions = setOf("py", "pyw", "pyi"),
        indentSize = 4,
        lineCommentPrefixes = listOf("#"),
        keywords = setOf(
            "and", "as", "assert", "async", "await", "break", "class", "continue",
            "def", "del", "elif", "else", "except", "finally", "for", "from",
            "global", "if", "import", "in", "is", "lambda", "match", "case",
            "nonlocal", "not", "or", "pass", "raise", "return", "try", "while",
            "with", "yield"
        ),
        typeKeywords = setOf(
            "int", "float", "str", "bool", "list", "dict", "set", "tuple",
            "bytes", "bytearray", "object", "type", "Any", "Optional", "Union",
            "List", "Dict", "Set", "Tuple", "Sequence", "Iterable", "Callable"
        ),
        constants = setOf("True", "False", "None", "NotImplemented", "Ellipsis", "self", "cls"),
        builtins = setOf(
            "abs", "all", "any", "bin", "bool", "chr", "dir", "divmod", "enumerate",
            "eval", "filter", "format", "getattr", "hasattr", "hash", "hex", "id",
            "input", "isinstance", "issubclass", "iter", "len", "map", "max", "min",
            "next", "open", "ord", "pow", "print", "range", "repr", "reversed",
            "round", "setattr", "slice", "sorted", "sum", "super", "type", "vars", "zip"
        ),
        supportsTripleQuotes = true,
        supportsBacktickStrings = false,
        supportsSingleQuoteStrings = true,
        supportsAnnotations = true,
        indentTriggerColon = true
    )

    val KOTLIN = LanguageSpec(
        id = KlixLanguageId.KOTLIN,
        displayName = "Kotlin",
        extensions = setOf("kt", "kts"),
        indentSize = 4,
        lineCommentPrefixes = listOf("//"),
        blockCommentStart = "/*",
        blockCommentEnd = "*/",
        keywords = setOf(
            "abstract", "actual", "annotation", "as", "break", "by", "catch", "class",
            "companion", "const", "constructor", "continue", "crossinline", "data",
            "delegate", "do", "dynamic", "else", "enum", "expect", "external", "final",
            "finally", "for", "fun", "get", "if", "import", "in", "infix", "init",
            "inline", "inner", "interface", "internal", "is", "lateinit", "noinline",
            "object", "open", "operator", "out", "override", "package", "private",
            "protected", "public", "reified", "return", "sealed", "set", "suspend",
            "tailrec", "throw", "try", "typealias", "typeof", "val", "var", "vararg",
            "when", "where", "while"
        ),
        typeKeywords = setOf(
            "Any", "Boolean", "Byte", "Char", "Double", "Float", "Int", "Long",
            "Nothing", "Number", "Short", "String", "Unit", "Array", "List",
            "MutableList", "Map", "MutableMap", "Set", "MutableSet", "Pair",
            "Triple", "Sequence", "Result", "Flow", "StateFlow", "Modifier"
        ),
        constants = setOf("true", "false", "null", "this", "super", "it"),
        builtins = setOf(
            "println", "print", "readln", "listOf", "mutableListOf", "mapOf",
            "mutableMapOf", "setOf", "mutableSetOf", "arrayOf", "emptyList",
            "let", "run", "with", "apply", "also", "takeIf", "takeUnless",
            "remember", "LaunchedEffect", "require", "check", "error", "TODO"
        ),
        supportsTripleQuotes = true,
        supportsBacktickStrings = true,
        supportsSingleQuoteStrings = false,
        supportsAnnotations = true,
        braceBased = true
    )

    val JAVA = LanguageSpec(
        id = KlixLanguageId.JAVA,
        displayName = "Java",
        extensions = setOf("java"),
        indentSize = 4,
        lineCommentPrefixes = listOf("//"),
        blockCommentStart = "/*",
        blockCommentEnd = "*/",
        keywords = setOf(
            "abstract", "assert", "break", "case", "catch", "class", "const",
            "continue", "default", "do", "else", "enum", "extends", "final",
            "finally", "for", "goto", "if", "implements", "import", "instanceof",
            "interface", "native", "new", "package", "private", "protected",
            "public", "record", "return", "sealed", "static", "strictfp",
            "switch", "synchronized", "throw", "throws", "transient", "try",
            "var", "volatile", "while", "yield"
        ),
        typeKeywords = setOf(
            "boolean", "byte", "char", "double", "float", "int", "long", "short",
            "void", "String", "Object", "Integer", "Long", "Double", "Boolean",
            "List", "ArrayList", "Map", "HashMap", "Set", "HashSet", "Optional"
        ),
        constants = setOf("true", "false", "null", "this", "super"),
        builtins = setOf("System", "Math", "Arrays", "Collections", "Objects"),
        supportsSingleQuoteStrings = false,
        supportsAnnotations = true,
        braceBased = true
    )

    val JAVASCRIPT = LanguageSpec(
        id = KlixLanguageId.JAVASCRIPT,
        displayName = "JavaScript",
        extensions = setOf("js", "mjs", "cjs", "jsx"),
        indentSize = 2,
        lineCommentPrefixes = listOf("//"),
        blockCommentStart = "/*",
        blockCommentEnd = "*/",
        keywords = setOf(
            "async", "await", "break", "case", "catch", "class", "const",
            "continue", "debugger", "default", "delete", "do", "else", "export",
            "extends", "finally", "for", "from", "function", "if", "import", "in",
            "instanceof", "let", "new", "of", "return", "static", "switch",
            "throw", "try", "typeof", "var", "void", "while", "with", "yield"
        ),
        typeKeywords = setOf(
            "Array", "Boolean", "Date", "Error", "Function", "JSON", "Map",
            "Math", "Number", "Object", "Promise", "RegExp", "Set", "String", "Symbol"
        ),
        constants = setOf("true", "false", "null", "undefined", "NaN", "Infinity", "this", "super"),
        builtins = setOf(
            "console", "parseInt", "parseFloat", "isNaN", "setTimeout",
            "setInterval", "clearTimeout", "fetch", "require", "module", "exports"
        ),
        supportsBacktickStrings = true,
        supportsSingleQuoteStrings = true,
        supportsAnnotations = true,
        braceBased = true
    )

    val TYPESCRIPT = LanguageSpec(
        id = KlixLanguageId.TYPESCRIPT,
        displayName = "TypeScript",
        extensions = setOf("ts", "tsx", "mts", "cts"),
        indentSize = 2,
        lineCommentPrefixes = listOf("//"),
        blockCommentStart = "/*",
        blockCommentEnd = "*/",
        keywords = JAVASCRIPT.keywords + setOf(
            "abstract", "as", "asserts", "declare", "enum", "implements",
            "interface", "is", "keyof", "module", "namespace", "override",
            "private", "protected", "public", "readonly", "satisfies", "type"
        ),
        typeKeywords = JAVASCRIPT.typeKeywords + setOf(
            "any", "bigint", "boolean", "never", "number", "object", "string",
            "symbol", "unknown", "void", "Record", "Partial", "Required", "Readonly"
        ),
        constants = JAVASCRIPT.constants,
        builtins = JAVASCRIPT.builtins,
        supportsBacktickStrings = true,
        supportsSingleQuoteStrings = true,
        supportsAnnotations = true,
        braceBased = true
    )

    val C = LanguageSpec(
        id = KlixLanguageId.C,
        displayName = "C",
        extensions = setOf("c", "h"),
        indentSize = 4,
        lineCommentPrefixes = listOf("//"),
        blockCommentStart = "/*",
        blockCommentEnd = "*/",
        keywords = setOf(
            "auto", "break", "case", "const", "continue", "default", "do",
            "else", "enum", "extern", "for", "goto", "if", "inline", "register",
            "restrict", "return", "sizeof", "static", "struct", "switch",
            "typedef", "union", "volatile", "while"
        ),
        typeKeywords = setOf(
            "char", "double", "float", "int", "long", "short", "signed",
            "unsigned", "void", "size_t", "ssize_t", "int8_t", "int16_t",
            "int32_t", "int64_t", "uint8_t", "uint16_t", "uint32_t", "uint64_t",
            "bool", "FILE"
        ),
        constants = setOf("NULL", "true", "false", "EOF"),
        builtins = setOf(
            "printf", "fprintf", "sprintf", "snprintf", "scanf", "malloc",
            "calloc", "realloc", "free", "memcpy", "memset", "strlen", "strcmp"
        ),
        supportsSingleQuoteStrings = false,
        supportsPreprocessor = true,
        braceBased = true
    )

    val CPP = LanguageSpec(
        id = KlixLanguageId.CPP,
        displayName = "C++",
        extensions = setOf("cpp", "cc", "cxx", "hpp", "hh", "hxx"),
        indentSize = 4,
        lineCommentPrefixes = listOf("//"),
        blockCommentStart = "/*",
        blockCommentEnd = "*/",
        keywords = C.keywords + setOf(
            "alignas", "alignof", "and", "asm", "bool", "catch", "class",
            "co_await", "co_return", "co_yield", "concept", "consteval",
            "constexpr", "constinit", "const_cast", "decltype", "delete",
            "dynamic_cast", "explicit", "export", "final", "friend", "mutable",
            "namespace", "new", "noexcept", "not", "nullptr", "operator", "or",
            "override", "private", "protected", "public", "reinterpret_cast",
            "requires", "static_assert", "static_cast", "template", "this",
            "throw", "try", "typeid", "typename", "using", "virtual"
        ),
        typeKeywords = C.typeKeywords + setOf(
            "std", "string", "vector", "map", "unordered_map", "set",
            "unordered_set", "pair", "tuple", "optional", "variant",
            "unique_ptr", "shared_ptr", "weak_ptr", "span", "string_view"
        ),
        constants = C.constants + setOf("nullptr", "this"),
        builtins = C.builtins + setOf("cout", "cin", "cerr", "endl", "move", "forward", "sort", "make_unique", "make_shared"),
        supportsSingleQuoteStrings = false,
        supportsPreprocessor = true,
        braceBased = true
    )

    val RUST = LanguageSpec(
        id = KlixLanguageId.RUST,
        displayName = "Rust",
        extensions = setOf("rs"),
        indentSize = 4,
        lineCommentPrefixes = listOf("//"),
        blockCommentStart = "/*",
        blockCommentEnd = "*/",
        keywords = setOf(
            "as", "async", "await", "break", "const", "continue", "crate",
            "dyn", "else", "enum", "extern", "fn", "for", "if", "impl", "in",
            "let", "loop", "match", "mod", "move", "mut", "pub", "ref",
            "return", "static", "struct", "super", "trait", "type", "unsafe",
            "use", "where", "while"
        ),
        typeKeywords = setOf(
            "bool", "char", "str", "i8", "i16", "i32", "i64", "i128", "isize",
            "u8", "u16", "u32", "u64", "u128", "usize", "f32", "f64",
            "String", "Vec", "Option", "Result", "Box", "Rc", "Arc", "HashMap", "HashSet"
        ),
        constants = setOf("true", "false", "self", "Self", "Some", "None", "Ok", "Err"),
        builtins = setOf("println", "print", "eprintln", "format", "vec", "panic", "assert", "assert_eq", "dbg"),
        supportsSingleQuoteStrings = false,
        supportsPreprocessor = true,
        braceBased = true
    )

    val GO = LanguageSpec(
        id = KlixLanguageId.GO,
        displayName = "Go",
        extensions = setOf("go"),
        indentSize = 4,
        lineCommentPrefixes = listOf("//"),
        blockCommentStart = "/*",
        blockCommentEnd = "*/",
        keywords = setOf(
            "break", "case", "chan", "const", "continue", "default", "defer",
            "else", "fallthrough", "for", "func", "go", "goto", "if", "import",
            "interface", "map", "package", "range", "return", "select",
            "struct", "switch", "type", "var"
        ),
        typeKeywords = setOf(
            "any", "bool", "byte", "comparable", "complex64", "complex128",
            "error", "float32", "float64", "int", "int8", "int16", "int32",
            "int64", "rune", "string", "uint", "uint8", "uint16", "uint32",
            "uint64", "uintptr"
        ),
        constants = setOf("true", "false", "nil", "iota"),
        builtins = setOf("append", "cap", "close", "complex", "copy", "delete", "imag", "len", "make", "new", "panic", "print", "println", "real", "recover"),
        supportsBacktickStrings = true,
        supportsSingleQuoteStrings = false,
        braceBased = true
    )

    val SHELL = LanguageSpec(
        id = KlixLanguageId.SHELL,
        displayName = "Shell",
        extensions = setOf("sh", "bash", "zsh"),
        indentSize = 2,
        lineCommentPrefixes = listOf("#"),
        keywords = setOf(
            "case", "do", "done", "elif", "else", "esac", "fi", "for",
            "function", "if", "in", "local", "readonly", "return", "select",
            "then", "until", "while", "export", "source"
        ),
        constants = setOf("true", "false"),
        builtins = setOf(
            "echo", "printf", "cd", "pwd", "ls", "cat", "grep", "sed", "awk",
            "find", "mkdir", "rm", "cp", "mv", "chmod", "chown", "exit", "test",
            "apk", "python3", "node", "npm", "git", "clang"
        ),
        supportsBacktickStrings = true,
        supportsSingleQuoteStrings = true,
        supportsShellVars = true
    )

    val JSON = LanguageSpec(
        id = KlixLanguageId.JSON,
        displayName = "JSON",
        extensions = setOf("json", "jsonc"),
        indentSize = 2,
        lineCommentPrefixes = listOf("//"),
        blockCommentStart = "/*",
        blockCommentEnd = "*/",
        constants = setOf("true", "false", "null"),
        supportsSingleQuoteStrings = false,
        braceBased = true
    )

    val HTML = LanguageSpec(
        id = KlixLanguageId.HTML,
        displayName = "HTML",
        extensions = setOf("html", "htm"),
        indentSize = 2,
        blockCommentStart = "<!--",
        blockCommentEnd = "-->",
        supportsSingleQuoteStrings = true,
        tagBased = true
    )

    val XML = LanguageSpec(
        id = KlixLanguageId.XML,
        displayName = "XML",
        extensions = setOf("xml", "svg"),
        indentSize = 2,
        blockCommentStart = "<!--",
        blockCommentEnd = "-->",
        supportsSingleQuoteStrings = true,
        tagBased = true
    )

    val CSS = LanguageSpec(
        id = KlixLanguageId.CSS,
        displayName = "CSS",
        extensions = setOf("css", "scss"),
        indentSize = 2,
        lineCommentPrefixes = listOf("//"),
        blockCommentStart = "/*",
        blockCommentEnd = "*/",
        keywords = setOf(
            "@media", "@import", "@keyframes", "@supports", "@layer", "important",
            "from", "to", "and", "not", "only"
        ),
        constants = setOf(
            "auto", "none", "inherit", "initial", "unset", "block", "inline",
            "flex", "grid", "relative", "absolute", "fixed", "sticky", "center",
            "solid", "transparent", "hidden", "visible", "pointer"
        ),
        supportsSingleQuoteStrings = true,
        braceBased = true
    )

    val YAML = LanguageSpec(
        id = KlixLanguageId.YAML,
        displayName = "YAML",
        extensions = setOf("yml", "yaml"),
        indentSize = 2,
        lineCommentPrefixes = listOf("#"),
        constants = setOf("true", "false", "null", "yes", "no", "on", "off"),
        supportsSingleQuoteStrings = true,
        indentTriggerColon = true
    )

    val TOML = LanguageSpec(
        id = KlixLanguageId.TOML,
        displayName = "TOML",
        extensions = setOf("toml"),
        indentSize = 2,
        lineCommentPrefixes = listOf("#"),
        constants = setOf("true", "false"),
        supportsTripleQuotes = true,
        supportsSingleQuoteStrings = true
    )

    val MARKDOWN = LanguageSpec(
        id = KlixLanguageId.MARKDOWN,
        displayName = "Markdown",
        extensions = setOf("md", "markdown"),
        indentSize = 2,
        blockCommentStart = "<!--",
        blockCommentEnd = "-->",
        supportsBacktickStrings = true,
        supportsSingleQuoteStrings = false
    )

    val SQL = LanguageSpec(
        id = KlixLanguageId.SQL,
        displayName = "SQL",
        extensions = setOf("sql"),
        indentSize = 2,
        lineCommentPrefixes = listOf("--"),
        blockCommentStart = "/*",
        blockCommentEnd = "*/",
        keywords = setOf(
            "select", "from", "where", "and", "or", "not", "in", "is", "as",
            "join", "inner", "left", "right", "full", "outer", "on", "group",
            "by", "having", "order", "asc", "desc", "limit", "offset", "insert",
            "into", "values", "update", "set", "delete", "create", "table",
            "alter", "drop", "index", "primary", "key", "foreign", "references",
            "distinct", "union", "all", "case", "when", "then", "else", "end",
            "exists", "like", "between"
        ),
        typeKeywords = setOf(
            "int", "integer", "bigint", "smallint", "text", "varchar", "char",
            "boolean", "float", "double", "decimal", "date", "timestamp", "json", "blob"
        ),
        constants = setOf("true", "false", "null"),
        builtins = setOf("count", "sum", "avg", "min", "max", "coalesce", "lower", "upper", "length"),
        supportsSingleQuoteStrings = true,
        caseInsensitiveKeywords = true
    )

    val PLAIN_TEXT = LanguageSpec(
        id = KlixLanguageId.PLAIN_TEXT,
        displayName = "Plain Text",
        extensions = emptySet(),
        indentSize = 4,
        supportsSingleQuoteStrings = false
    )

    private val allSpecs = listOf(
        PYTHON, KOTLIN, JAVA, JAVASCRIPT, TYPESCRIPT, C, CPP, RUST, GO,
        SHELL, JSON, HTML, XML, CSS, YAML, TOML, MARKDOWN, SQL
    )

    private val byExtension: Map<String, LanguageSpec> = buildMap {
        allSpecs.forEach { spec ->
            spec.extensions.forEach { ext -> put(ext.lowercase(), spec) }
        }
    }

    private val byNameAlias: Map<String, LanguageSpec> = mapOf(
        "python" to PYTHON,
        "python3" to PYTHON,
        "py" to PYTHON,
        "kotlin" to KOTLIN,
        "kt" to KOTLIN,
        "kts" to KOTLIN,
        "java" to JAVA,
        "javascript" to JAVASCRIPT,
        "js" to JAVASCRIPT,
        "jsx" to JAVASCRIPT,
        "node" to JAVASCRIPT,
        "nodejs" to JAVASCRIPT,
        "typescript" to TYPESCRIPT,
        "ts" to TYPESCRIPT,
        "tsx" to TYPESCRIPT,
        "c" to C,
        "cpp" to CPP,
        "c++" to CPP,
        "cxx" to CPP,
        "cc" to CPP,
        "rust" to RUST,
        "rs" to RUST,
        "go" to GO,
        "golang" to GO,
        "sh" to SHELL,
        "bash" to SHELL,
        "shell" to SHELL,
        "zsh" to SHELL,
        "json" to JSON,
        "jsonc" to JSON,
        "html" to HTML,
        "htm" to HTML,
        "xml" to XML,
        "svg" to XML,
        "css" to CSS,
        "scss" to CSS,
        "yaml" to YAML,
        "yml" to YAML,
        "toml" to TOML,
        "markdown" to MARKDOWN,
        "md" to MARKDOWN,
        "sql" to SQL
    )

    fun forExtension(extension: String): LanguageSpec {
        val clean = extension.trim().trimStart('.').lowercase()
        return byExtension[clean] ?: PLAIN_TEXT
    }

    fun forFileName(fileName: String): LanguageSpec {
        val ext = fileName.substringAfterLast('.', "")
        return forExtension(ext)
    }

    fun forLanguageName(language: String): LanguageSpec {
        val clean = language.trim().lowercase()
        return byNameAlias[clean] ?: byExtension[clean] ?: PLAIN_TEXT
    }
}

