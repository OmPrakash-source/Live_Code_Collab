package com.codeeditor.util;

import java.util.Map;
import java.util.Set;

// Supported programming languages aur unka default "Hello World" starter code
public final class LanguageTemplates {

    public static final String DEFAULT_LANGUAGE = "javascript";

    private static final Set<String> SUPPORTED = Set.of(
            "c", "cpp", "java", "python", "javascript", "php"
    );

    private static final Map<String, String> STARTER_CODE = Map.of(
            "c", "#include <stdio.h>\n\nint main() {\n    printf(\"Hello, World!\\n\");\n    return 0;\n}\n",
            "cpp", "#include <iostream>\nusing namespace std;\n\nint main() {\n    cout << \"Hello, World!\" << endl;\n    return 0;\n}\n",
            "java", "public class Main {\n    public static void main(String[] args) {\n        System.out.println(\"Hello, World!\");\n    }\n}\n",
            "python", "print(\"Hello, World!\")\n",
            "javascript", "console.log(\"Hello, World!\");\n",
            "php", "<?php\necho \"Hello, World!\\n\";\n"
    );

    private LanguageTemplates() {
    }

    public static String normalize(String language) {
        if (language == null || language.isBlank()) {
            return DEFAULT_LANGUAGE;
        }
        String lower = language.trim().toLowerCase();
        if (lower.equals("c++")) {
            return "cpp";
        }
        if (SUPPORTED.contains(lower)) {
            return lower;
        }
        return DEFAULT_LANGUAGE;
    }

    public static boolean isSupported(String language) {
        if (language == null) {
            return false;
        }
        return SUPPORTED.contains(language.trim().toLowerCase());
    }

    public static String getStarterCode(String language) {
        String cleanLang = normalize(language);
        return STARTER_CODE.getOrDefault(cleanLang, "");
    }
}
