#!/usr/bin/env bash
# Detecteaza JAVAC si JAVA fara cai hardcodate.
# Ordinea de cautare:
#   1. $JAVA_HOME setat explicit de utilizator
#   2. javac din PATH (JDK instalat global)
#   3. JDK-uri instalate de IDE-uri in ~/.jdks/ (IntelliJ, Android Studio etc.)
_find_java() {
    if [ -n "$JAVA_HOME" ] && [ -x "$JAVA_HOME/bin/javac" ]; then
        JAVAC="$JAVA_HOME/bin/javac"
        JAVA="$JAVA_HOME/bin/java"
        return
    fi
    if command -v javac >/dev/null 2>&1; then
        JAVAC=$(command -v javac)
        JAVA=$(command -v java)
        return
    fi
    # glob peste orice versiune din ~/.jdks/ (instalat de IntelliJ / toolchain)
    local found
    found=$(ls ~/.jdks/*/bin/javac 2>/dev/null | head -1)
    if [ -n "$found" ]; then
        JAVAC="$found"
        JAVA="${found%javac}java"
        return
    fi
    echo "Eroare: javac nu a fost gasit. Seteaza variabila JAVA_HOME." >&2
    exit 1
}
_find_java
